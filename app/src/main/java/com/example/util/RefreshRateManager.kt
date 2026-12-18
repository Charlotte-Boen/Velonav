package com.example.util

import android.app.Activity
import android.os.Build
import android.view.Display
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import kotlin.math.abs

/**
 * Configures high refresh rate (120Hz+) and Android 15/16/17 Adaptive Refresh Rate (ARR)
 * window & view frame-rate hints cleanly across API 24 through API 37+.
 *
 * - On Android 15+ (API 35+, including Android 16 & Android 17):
 *   Preserves ARR power-savings balance, enables immediate touch-boost to peak refresh rate,
 *   and votes per-view via [View.setRequestedFrameRate] so live high-motion telemetry
 *   (speedometer needle, 120Hz compass rose, spirit level, scrubbing charts) runs at 120Hz
 *   while calmer screens can drop down automatically via ARR.
 * - On Android 11–14 (API 30–34) and older (API 24–29):
 *   Selects the best supported [Display.Mode] matching the active resolution (preferring 120Hz
 *   or highest available refresh rate) and sets preferredRefreshRate / preferredDisplayModeId.
 */
object RefreshRateManager {
    private const val TARGET_HIGH_HZ = 120f

    fun configureWindowForHighRefreshRate(activity: Activity) {
        val window: Window = activity.window ?: return
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager?.defaultDisplay
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // Android 15 / 16 / 17 Adaptive Refresh Rate (ARR):
            // Keep balanced ARR active and ensure touch/scroll immediately boosts to 120Hz+.
            runCatching {
                window.isFrameRatePowerSavingsBalanced = true
                window.frameRateBoostOnTouchEnabled = true
            }
            // On OEM devices or non-ARR displays that still default to 60Hz, nudge preferred
            // display mode toward the highest matching-resolution refresh rate (120Hz preferred)
            // only if the display does not advertise ARR support.
            val supportsArr = hasArrSupportCompat(display)
            if (!supportsArr && display != null) {
                applyBestHighRefreshMode(window, display)
            }
        } else if (display != null) {
            applyBestHighRefreshMode(window, display)
        }
    }

    /**
     * Checks Display.hasArrSupport() introduced on newer Android 16/17 builds safely
     * without breaking compilation or runtime on API 35.
     */
    private fun hasArrSupportCompat(display: Display?): Boolean {
        if (display == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return false
        }
        return runCatching {
            val method = Display::class.java.getMethod("hasArrSupport")
            (method.invoke(display) as? Boolean) == true
        }.getOrDefault(false)
    }

    private fun applyBestHighRefreshMode(window: Window, display: Display) {
        val currentMode = display.mode ?: return
        val supportedModes = display.supportedModes ?: return
        if (supportedModes.isEmpty()) return

        // Keep exact physical resolution to avoid unintended display mode scaling flickers.
        val sameResolutionModes = supportedModes.filter { mode ->
            mode.physicalWidth == currentMode.physicalWidth &&
                mode.physicalHeight == currentMode.physicalHeight
        }.ifEmpty { supportedModes.toList() }

        // Prefer a mode closest to 120Hz (or highest refresh rate >= 90Hz if 120Hz isn't present).
        val bestMode = sameResolutionModes.maxWithOrNull(
            compareBy<Display.Mode> { mode ->
                // Prioritize >= 119Hz modes, then prefer exact 120Hz over ultra-high battery modes,
                // otherwise pick highest available refresh rate.
                if (abs(mode.refreshRate - TARGET_HIGH_HZ) <= 2f) 1 else 0
            }.thenBy { it.refreshRate }
        ) ?: return

        val attrs = window.attributes
        var changed = false
        if (attrs.preferredDisplayModeId != bestMode.modeId) {
            attrs.preferredDisplayModeId = bestMode.modeId
            changed = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            attrs.preferredRefreshRate != bestMode.refreshRate
        ) {
            attrs.preferredRefreshRate = bestMode.refreshRate
            changed = true
        }
        if (changed) {
            window.attributes = attrs
        }
    }

    fun applyViewFrameRateHint(view: View, highMotion: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching {
                // On Android 15/16/17 ARR, explicitly request 120Hz during active high-frequency
                // telemetry (live speedometer needle, 120Hz compass dial, spirit level bubble),
                // and let ARR scale down automatically on calmer screens.
                view.requestedFrameRate = if (highMotion) {
                    TARGET_HIGH_HZ
                } else {
                    View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
                }
            }
        }
    }
}

/**
 * Dynamically votes for 120Hz frame rate via Android 15/16/17 ARR [View.setRequestedFrameRate]
 * while high-motion screens (Dashboard gauges, Compass / Spirit Level) are visible, and
 * resets to [View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT] on static screens or disposal.
 */
@Composable
fun RequestPreferredRefreshRate(highMotion: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, highMotion) {
        RefreshRateManager.applyViewFrameRateHint(view, highMotion = highMotion)
        onDispose {
            if (highMotion) {
                RefreshRateManager.applyViewFrameRateHint(view, highMotion = false)
            }
        }
    }
}
