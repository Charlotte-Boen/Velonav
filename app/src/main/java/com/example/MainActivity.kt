package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppThemeStyle
import com.example.model.ThemeMode
import com.example.model.TrackingState
import com.example.ui.TelemetryViewModel
import com.example.ui.screens.CompassScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.LocalAppThemeStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.VeloNavTheme
import com.example.ui.theme.oneUiCardBorder
import com.example.ui.theme.oneUiFloatingBarBorder
import com.example.util.LocaleHelper
import com.example.util.RefreshRateManager
import com.example.util.RequestPreferredRefreshRate
import kotlinx.coroutines.launch

enum class MainDestination(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(
        titleRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        testTag = "nav_tab_dashboard"
    ),
    WEATHER(
        titleRes = R.string.nav_weather,
        selectedIcon = Icons.Rounded.WbSunny,
        unselectedIcon = Icons.Outlined.WbSunny,
        testTag = "nav_tab_weather"
    ),
    COMPASS(
        titleRes = R.string.nav_compass,
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_tab_compass"
    ),
    SETTINGS(
        titleRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
}

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RefreshRateManager.configureWindowForHighRefreshRate(this)
        setContent {
            val viewModel: TelemetryViewModel = viewModel()
            // Collect preferences separately so 1Hz GPS ticks never recompose the root theme
            val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()

            // Keep screen on preference
            DisposableEffect(preferences.keepScreenOn) {
                if (preferences.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            VeloNavTheme(
                themeMode = preferences.themeMode,
                themeStyle = preferences.themeStyle
            ) {
                VeloNavApp(
                    viewModel = viewModel,
                    onRecreateForLocale = { recreate() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VeloNavApp(
    viewModel: TelemetryViewModel,
    onRecreateForLocale: () -> Unit
) {
    // Isolate shell-level state from 1Hz GPS updates so TopAppBar, NavRail & BottomBar stay skipped
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()
    val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()
    val hasLocationPermission by viewModel.hasLocationPermissionState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var currentDestination by rememberSaveable { mutableStateOf(MainDestination.DASHBOARD) }
    var permissionDeniedOnce by rememberSaveable { mutableStateOf(false) }
    var pendingBgServiceStart by rememberSaveable { mutableStateOf(false) }

    // Android 15/16/17 ARR frame-rate voting: request 120Hz on live gauge/compass screens,
    // and let ARR scale down smoothly on static screens.
    RequestPreferredRefreshRate(
        highMotion = currentDestination == MainDestination.DASHBOARD ||
            currentDestination == MainDestination.COMPASS
    )

    val coordsCopiedMsg = stringResource(R.string.coordinates_copied)
    val tripResetMsg = stringResource(R.string.trip_reset_done)

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshMicPermissionStatus()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Start foreground location tracking service regardless of notification grant on Android 13+
        viewModel.setBackgroundServiceEnabled(true)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (result[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        permissionDeniedOnce = !granted
        viewModel.refreshPermissionStatus()
        if (granted && pendingBgServiceStart) {
            pendingBgServiceStart = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setBackgroundServiceEnabled(true)
            }
        } else {
            pendingBgServiceStart = false
        }
    }

    // Request foreground location automatically on initial launch if not yet granted
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Lifecycle binding for foreground location updates
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onForegroundStarted()
                Lifecycle.Event.ON_STOP -> viewModel.onForegroundStopped()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (currentDestination != MainDestination.DASHBOARD) {
        BackHandler {
            currentDestination = MainDestination.DASHBOARD
        }
    }

    val requestLocationPermission = remember(locationPermissionLauncher) {
        {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val handleToggleBackgroundService: (Boolean) -> Unit = remember(
        viewModel,
        hasLocationPermission,
        context,
        locationPermissionLauncher,
        notificationPermissionLauncher
    ) {
        { enable ->
            if (!enable) {
                pendingBgServiceStart = false
                viewModel.setBackgroundServiceEnabled(false)
            } else if (!hasLocationPermission) {
                pendingBgServiceStart = true
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setBackgroundServiceEnabled(true)
            }
        }
    }

    val cycleThemeMode: () -> Unit = remember(viewModel, preferences.themeMode) {
        {
            val modes = ThemeMode.entries
            val next = modes[(modes.indexOf(preferences.themeMode) + 1) % modes.size]
            viewModel.setThemeMode(next)
        }
    }

    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)

    // Reset expanded One UI viewing header when switching tabs
    LaunchedEffect(currentDestination) {
        topAppBarState.heightOffset = 0f
        topAppBarState.contentOffset = 0f
    }

    val isOneUi = LocalAppThemeStyle.current == AppThemeStyle.ONE_UI
    val isDark = LocalIsDarkTheme.current
    val primaryWash = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val topAmbientBrush = remember(primaryWash, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                primaryWash.copy(alpha = if (isDark) 0.13f else 0.07f),
                Color.Transparent
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        if (isOneUi) {
            // Subtle Samsung One UI 9 luminous viewing-area ambient wash
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(topAmbientBrush)
            )
        }

        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    containerColor = if (isOneUi) Color.Transparent else bgColor
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    MainDestination.entries.forEach { dest ->
                        val selected = currentDestination == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentDestination = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.titleRes)
                                )
                            },
                            label = { Text(stringResource(dest.titleRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    // Samsung One UI 9 Expandable Viewing Area -> Collapsing Action Bar
                    LargeTopAppBar(
                        title = {
                            Text(
                                text = when (currentDestination) {
                                    MainDestination.DASHBOARD -> stringResource(R.string.app_name)
                                    MainDestination.WEATHER -> stringResource(R.string.weather_title)
                                    MainDestination.COMPASS -> stringResource(R.string.compass_title)
                                    MainDestination.SETTINGS -> stringResource(R.string.settings_title)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
                        actions = {
                            val icon = when (preferences.themeMode) {
                                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                            }
                            if (isOneUi) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(
                                        alpha = if (isDark) 0.88f else 0.92f
                                    ),
                                    border = oneUiCardBorder(),
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    IconButton(
                                        onClick = cycleThemeMode,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("quick_theme_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = stringResource(R.string.theme_mode_label),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = cycleThemeMode,
                                    modifier = Modifier.testTag("quick_theme_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = stringResource(R.string.theme_mode_label),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        },
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.largeTopAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = if (isOneUi) {
                                bgColor.copy(alpha = 0.90f)
                            } else {
                                bgColor
                            },
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        if (isOneUi) {
                            OneUi9FloatingBottomBar(
                                currentDestination = currentDestination,
                                onSelectDestination = { currentDestination = it }
                            )
                        } else {
                            Column {
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    tonalElevation = 0.dp
                                ) {
                                    MainDestination.entries.forEach { dest ->
                                        val selected = currentDestination == dest
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentDestination = dest },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.titleRes)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(dest.titleRes),
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentDestination) {
                        MainDestination.DASHBOARD -> {
                            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                            DashboardScreen(
                                uiState = uiState,
                                compassState = viewModel.compassState,
                                environmentState = viewModel.environmentState,
                                permissionDeniedOnce = permissionDeniedOnce,
                                onRequestLocationPermission = requestLocationPermission,
                                onRequestMicPermission = remember(audioPermissionLauncher) {
                                    { audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                },
                                onOpenAppSettings = remember(context) {
                                    {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        context.startActivity(intent)
                                    }
                                },
                                onToggleBackgroundService = handleToggleBackgroundService,
                                onToggleChartRecording = remember(viewModel) { { viewModel.setChartRecordingEnabled(it) } },
                                onCycleSpeedUnit = remember(viewModel) { { viewModel.cycleSpeedUnit() } },
                                onSelectSpeedDialRange = remember(viewModel) { { viewModel.setSpeedDialRange(it) } },
                                onToggleAltitudeUnit = remember(viewModel) { { viewModel.toggleAltitudeUnit() } },
                                onToggleTemperatureUnit = remember(viewModel) { { viewModel.toggleTemperatureUnit() } },
                                onToggleCoordinateFormat = remember(viewModel) { { viewModel.toggleCoordinateFormat() } },
                                onCopyCoordinates = remember(clipboardManager, coroutineScope, snackbarHostState, coordsCopiedMsg) {
                                    { coordsText ->
                                        clipboardManager.setText(AnnotatedString(coordsText))
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(coordsCopiedMsg)
                                        }
                                    }
                                },
                                onResetTrip = remember(viewModel, coroutineScope, snackbarHostState, tripResetMsg) {
                                    {
                                        viewModel.resetTripStats()
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(tripResetMsg)
                                        }
                                    }
                                },
                                onOpenCompass = remember { { currentDestination = MainDestination.COMPASS } }
                            )
                        }

                        MainDestination.WEATHER -> {
                            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                            val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
                            WeatherScreen(
                                telemetryState = uiState,
                                weatherState = weatherState,
                                onSearchQueryChange = remember(viewModel) { { viewModel.updateWeatherSearchQuery(it) } },
                                onSearchCities = remember(viewModel) { { viewModel.searchCities() } },
                                onSelectManualCity = remember(viewModel) { { viewModel.selectManualCity(it) } },
                                onClearManualCity = remember(viewModel) { { viewModel.clearManualCity() } },
                                onRefreshWeather = remember(viewModel) { { viewModel.refreshWeather() } },
                                onSelectForecastDays = remember(viewModel) { { viewModel.setForecastDays(it) } },
                                onToggleTemperatureUnit = remember(viewModel) { { viewModel.toggleTemperatureUnit() } },
                                onRequestLocationPermission = requestLocationPermission
                            )
                        }

                        MainDestination.COMPASS -> {
                            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                            CompassScreen(
                                uiState = uiState,
                                compassState = viewModel.compassState
                            )
                        }

                        MainDestination.SETTINGS -> SettingsScreen(
                            preferences = preferences,
                            isBackgroundServiceActive = trackingState == TrackingState.BACKGROUND_SERVICE,
                            onSelectThemeMode = remember(viewModel) { { viewModel.setThemeMode(it) } },
                            onSelectThemeStyle = remember(viewModel) { { viewModel.setThemeStyle(it) } },
                            onSelectLanguage = remember(viewModel, preferences.appLanguage, onRecreateForLocale) {
                                { lang ->
                                    if (lang != preferences.appLanguage) {
                                        viewModel.setAppLanguage(lang) {
                                            onRecreateForLocale()
                                        }
                                    }
                                }
                            },
                            onSelectSpeedUnit = remember(viewModel) { { viewModel.setSpeedUnit(it) } },
                            onSelectSpeedDialRange = remember(viewModel) { { viewModel.setSpeedDialRange(it) } },
                            onSelectAltitudeUnit = remember(viewModel) { { viewModel.setAltitudeUnit(it) } },
                            onSelectTemperatureUnit = remember(viewModel) { { viewModel.setTemperatureUnit(it) } },
                            onSelectCoordinateFormat = remember(viewModel) { { viewModel.setCoordinateFormat(it) } },
                            onToggleBackgroundService = handleToggleBackgroundService,
                            onToggleKeepScreenOn = remember(viewModel) { { viewModel.setKeepScreenOn(it) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUi9FloatingBottomBar(
    currentDestination: MainDestination,
    onSelectDestination: (MainDestination) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bgColor = MaterialTheme.colorScheme.background
    val capsuleColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(
        alpha = if (isDark) 0.90f else 0.95f
    )
    val bottomFadeBrush = remember(bgColor) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                bgColor.copy(alpha = 0.85f),
                bgColor
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bottomFadeBrush)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = capsuleColor,
            shadowElevation = if (isDark) 12.dp else 8.dp,
            border = oneUiFloatingBarBorder()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainDestination.entries.forEach { dest ->
                    val selected = currentDestination == dest
                    val pillColorState: State<Color> = animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.92f else 0.85f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "oneui_nav_pill"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "oneui_nav_tint"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .drawBehind { drawRect(pillColorState.value) }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = { onSelectDestination(dest) }
                            )
                            .padding(horizontal = 4.dp, vertical = 7.dp)
                            .testTag(dest.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.titleRes),
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(dest.titleRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

