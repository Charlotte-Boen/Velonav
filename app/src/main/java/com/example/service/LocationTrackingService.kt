package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.UserPreferencesRepository
import com.example.location.LocationTelemetryCoordinator
import com.example.model.TelemetryData
import com.example.model.TelemetryFormatter
import com.example.model.UserPreferences
import com.example.util.LocaleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class LocationTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var notificationJob: Job? = null
    private lateinit var preferencesRepository: UserPreferencesRepository

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_TRACKING) {
            stopTrackingAndSelf()
            return START_NOT_STICKY
        }

        val hasLocationPermission = hasLocationPermission(this)
        if (!hasLocationPermission) {
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification = buildNotification(
            telemetry = LocationTelemetryCoordinator.telemetry.value,
            prefs = UserPreferences(appLanguage = LocaleHelper.getSavedLanguageSync(this))
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        LocationTelemetryCoordinator.onBackgroundServiceStart(applicationContext, hasLocationPermission)
        observeTelemetryForNotification()

        return START_STICKY
    }

    private fun observeTelemetryForNotification() {
        if (notificationJob != null) return
        val manager = getSystemService(NotificationManager::class.java)
        notificationJob = serviceScope.launch {
            combine(
                LocationTelemetryCoordinator.telemetry,
                preferencesRepository.preferencesFlow
            ) { telemetry, prefs ->
                telemetry to prefs
            }.collect { (telemetry, prefs) ->
                manager.notify(NOTIFICATION_ID, buildNotification(telemetry, prefs))
            }
        }
    }

    private fun buildNotification(telemetry: TelemetryData, prefs: UserPreferences): Notification {
        val localizedContext = LocaleHelper.wrapContext(this, prefs.appLanguage)

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, LocationTrackingService::class.java).apply {
            action = ACTION_STOP_TRACKING
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = localizedContext.getString(R.string.notification_title_active)
        val body = if (!telemetry.hasLocationFix || telemetry.latitude == null || telemetry.longitude == null) {
            localizedContext.getString(R.string.notification_waiting_fix)
        } else {
            val speedUnitStr = localizedContext.getString(prefs.speedUnit.symbolRes)
            val speedText = "${TelemetryFormatter.formatSpeedValue(telemetry.speedMps, prefs.speedUnit)} $speedUnitStr"
            val altUnitStr = localizedContext.getString(prefs.altitudeUnit.symbolRes)
            val altText = telemetry.altitudeMeters?.let {
                "${TelemetryFormatter.formatAltitudeValue(it, prefs.altitudeUnit)} $altUnitStr"
            } ?: localizedContext.getString(R.string.no_fix_placeholder)
            val coordsText = "${TelemetryFormatter.formatLatitude(telemetry.latitude, prefs.coordinateFormat)}, " +
                TelemetryFormatter.formatLongitude(telemetry.longitude, prefs.coordinateFormat)

            localizedContext.getString(
                R.string.notification_body_format,
                speedText,
                altText,
                coordsText
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                localizedContext.getString(R.string.notification_action_stop),
                stopPendingIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val localizedContext = LocaleHelper.wrapContext(this)
            val channel = NotificationChannel(
                CHANNEL_ID,
                localizedContext.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = localizedContext.getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun stopTrackingAndSelf() {
        LocationTelemetryCoordinator.onBackgroundServiceStop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        LocationTelemetryCoordinator.onBackgroundServiceStop()
        notificationJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "velonav_location_tracking"
        const val NOTIFICATION_ID = 4102
        const val ACTION_STOP_TRACKING = "com.example.action.STOP_TRACKING"

        fun start(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_STOP_TRACKING
            }
            context.startService(intent)
        }

        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }
    }
}
