package cn.yzdoit.vortex.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.yzdoit.vortex.R
import cn.yzdoit.vortex.mock.CoordinateParseResult
import cn.yzdoit.vortex.mock.CoordinateParser
import cn.yzdoit.vortex.mock.FavoriteLocation
import cn.yzdoit.vortex.mock.FavoriteLocationCodec
import cn.yzdoit.vortex.mock.FavoriteLocationStore
import cn.yzdoit.vortex.mock.GeoCoordinate
import cn.yzdoit.vortex.mock.MockLocationRepository
import cn.yzdoit.vortex.mock.MockLocationService
import cn.yzdoit.vortex.mock.MockLocationState
import cn.yzdoit.vortex.mock.isMockLocationAppSelected
import cn.yzdoit.vortex.mock.openDeveloperSettings
import cn.yzdoit.vortex.ui.components.VortexBrandMark
import cn.yzdoit.vortex.ui.components.VortexCard
import cn.yzdoit.vortex.ui.components.VortexCircleIconButton
import cn.yzdoit.vortex.ui.components.VortexIconTile
import cn.yzdoit.vortex.ui.components.VortexInputField
import cn.yzdoit.vortex.ui.components.VortexPrimaryPillButton
import cn.yzdoit.vortex.ui.components.VortexSecondaryPillButton
import cn.yzdoit.vortex.ui.components.VortexSectionHeader
import cn.yzdoit.vortex.ui.components.VortexStatusDot
import cn.yzdoit.vortex.ui.theme.VortexTheme
import cn.yzdoit.vortex.ui.theme.vortexColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PREFS_NAME = "vortex_mock_prefs"
private const val KEY_LATITUDE = "latitude"
private const val KEY_LONGITUDE = "longitude"
private const val KEY_ALTITUDE = "altitude"
private const val KEY_ACCURACY = "accuracy"

private const val DEFAULT_LATITUDE = "39.908722"
private const val DEFAULT_LONGITUDE = "116.397499"
private const val DEFAULT_ALTITUDE = "0"
private const val DEFAULT_ACCURACY = "3"

private fun hasAnyLocationPermission(context: Context): Boolean {
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fineGranted || coarseGranted
}

private fun formatTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return formatter.format(Date(millis))
}

private fun formatProviderNames(providers: List<String>): String =
    providers.joinToString(" / ") { provider ->
        when (provider) {
            "gps" -> "GPS"
            "network" -> "Network"
            "fused" -> "Fused"
            else -> provider.replaceFirstChar { it.uppercase() }
        }
    }

@Composable
fun MockLocationScreen() {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val favoriteStore = remember(context) { FavoriteLocationStore(context) }

    val mockState by MockLocationRepository.state.collectAsState()
    var favorites by remember { mutableStateOf(favoriteStore.load()) }

    var latInput by rememberSaveable {
        mutableStateOf(prefs.getString(KEY_LATITUDE, DEFAULT_LATITUDE) ?: DEFAULT_LATITUDE)
    }
    var lngInput by rememberSaveable {
        mutableStateOf(prefs.getString(KEY_LONGITUDE, DEFAULT_LONGITUDE) ?: DEFAULT_LONGITUDE)
    }
    var altInput by rememberSaveable {
        mutableStateOf(prefs.getString(KEY_ALTITUDE, DEFAULT_ALTITUDE) ?: DEFAULT_ALTITUDE)
    }
    var accInput by rememberSaveable {
        mutableStateOf(prefs.getString(KEY_ACCURACY, DEFAULT_ACCURACY) ?: DEFAULT_ACCURACY)
    }

    var latError by remember { mutableStateOf<String?>(null) }
    var lngError by remember { mutableStateOf<String?>(null) }
    var altError by remember { mutableStateOf<String?>(null) }
    var accError by remember { mutableStateOf<String?>(null) }

    var isMockAppSelected by remember { mutableStateOf(isMockLocationAppSelected(context)) }
    var hasLocationPermission by remember { mutableStateOf(hasAnyLocationPermission(context)) }
    var pendingCoordinate by remember { mutableStateOf<GeoCoordinate?>(null) }
    var showMapPicker by rememberSaveable { mutableStateOf(false) }
    var mapPickerInitialLat by rememberSaveable { mutableStateOf(DEFAULT_LATITUDE.toDouble()) }
    var mapPickerInitialLng by rememberSaveable { mutableStateOf(DEFAULT_LONGITUDE.toDouble()) }

    fun openMapPicker() {
        focusManager.clearFocus()
        val parsedInitial = CoordinateParser.parse(latInput, lngInput)
        mapPickerInitialLat = (parsedInitial as? CoordinateParseResult.Success)?.coordinate?.latitude
            ?: DEFAULT_LATITUDE.toDouble()
        mapPickerInitialLng = (parsedInitial as? CoordinateParseResult.Success)?.coordinate?.longitude
            ?: DEFAULT_LONGITUDE.toDouble()
        showMapPicker = true
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isMockAppSelected = isMockLocationAppSelected(context)
                hasLocationPermission = hasAnyLocationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun startOrUpdateService(coordinate: GeoCoordinate) {
        MockLocationRepository.clearError()
        MockLocationService.startOrUpdate(context, coordinate)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = fineGranted || coarseGranted || hasAnyLocationPermission(context)

        val pending = pendingCoordinate
        pendingCoordinate = null

        if (hasLocationPermission && pending != null) {
            startOrUpdateService(pending)
        } else if (!hasLocationPermission) {
            scope.launch {
                snackbarHostState.showSnackbar("需要定位权限才能启动前台模拟位置服务")
            }
        }
    }

    fun submitCoordinate(
        lat: String = latInput,
        lng: String = lngInput,
        alt: String = altInput,
        acc: String = accInput
    ) {
        focusManager.clearFocus()
        when (val result = CoordinateParser.parse(lat, lng, alt, acc)) {
            is CoordinateParseResult.Error -> {
                latError = result.latitudeError
                lngError = result.longitudeError
                altError = result.altitudeError
                accError = result.accuracyError
            }

            is CoordinateParseResult.Success -> {
                latError = null
                lngError = null
                altError = null
                accError = null

                val coordinate = result.coordinate
                prefs.edit()
                    .putString(KEY_LATITUDE, lat.trim())
                    .putString(KEY_LONGITUDE, lng.trim())
                    .putString(KEY_ALTITUDE, alt.trim())
                    .putString(KEY_ACCURACY, acc.trim())
                    .apply()

                if (hasAnyLocationPermission(context)) {
                    hasLocationPermission = true
                    startOrUpdateService(coordinate)
                } else {
                    pendingCoordinate = coordinate
                    val permissions = buildList {
                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    permissionLauncher.launch(permissions.toTypedArray())
                }
            }
        }
    }

    LaunchedEffect(mockState.errorMessage) {
        val error = mockState.errorMessage
        if (!error.isNullOrBlank()) {
            isMockAppSelected = isMockLocationAppSelected(context)
        }
    }

    val colors = MaterialTheme.vortexColors
    val enterEasing = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }
    val underlyingOffset by animateDpAsState(
        targetValue = if (showMapPicker) (-36).dp else 0.dp,
        animationSpec = tween(durationMillis = 320, easing = enterEasing),
        label = "underlyingOffset"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (showMapPicker) 0.14f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "scrimAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = underlyingOffset.toPx() }
        ) {
            MockLocationContent(
                mockState = mockState,
                isMockAppSelected = isMockAppSelected,
                favorites = favorites,
                latInput = latInput,
                lngInput = lngInput,
                altInput = altInput,
                accInput = accInput,
                latError = latError,
                lngError = lngError,
                altError = altError,
                accError = accError,
                snackbarHostState = snackbarHostState,
                onOpenDeveloperSettings = {
                    if (!openDeveloperSettings(context)) {
                        scope.launch {
                            snackbarHostState.showSnackbar("无法打开系统设置，请手动进入开发者选项")
                        }
                    }
                },
                onLatChange = { newValue ->
                    val split = CoordinateParser.trySplitCoordinatePair(newValue)
                    if (split != null) {
                        latInput = split.first
                        lngInput = split.second
                        latError = null
                        lngError = null
                    } else {
                        latInput = newValue
                        latError = null
                    }
                },
                onLngChange = { newValue ->
                    val split = CoordinateParser.trySplitCoordinatePair(newValue)
                    if (split != null) {
                        latInput = split.first
                        lngInput = split.second
                        latError = null
                        lngError = null
                    } else {
                        lngInput = newValue
                        lngError = null
                    }
                },
                onAltChange = { newValue ->
                    altInput = newValue
                    altError = null
                },
                onAccChange = { newValue ->
                    accInput = newValue
                    accError = null
                },
                onFillFavorite = { favorite ->
                    val formattedLat = CoordinateParser.formatCoordinate(favorite.latitude)
                    val formattedLng = CoordinateParser.formatCoordinate(favorite.longitude)
                    latInput = formattedLat
                    lngInput = formattedLng
                    latError = null
                    lngError = null
                    prefs.edit()
                        .putString(KEY_LATITUDE, formattedLat)
                        .putString(KEY_LONGITUDE, formattedLng)
                        .apply()
                    scope.launch {
                        snackbarHostState.showSnackbar("已填入「${favorite.name}」坐标")
                    }
                },
                onMockFavorite = { favorite ->
                    val formattedLat = CoordinateParser.formatCoordinate(favorite.latitude)
                    val formattedLng = CoordinateParser.formatCoordinate(favorite.longitude)
                    latInput = formattedLat
                    lngInput = formattedLng
                    latError = null
                    lngError = null
                    prefs.edit()
                        .putString(KEY_LATITUDE, formattedLat)
                        .putString(KEY_LONGITUDE, formattedLng)
                        .apply()
                    submitCoordinate(lat = formattedLat, lng = formattedLng)
                },
                onDeleteFavorite = { favorite ->
                    favorites = favoriteStore.remove(favorite.id)
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "已删除「${favorite.name}」",
                            actionLabel = "撤销",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            favorites = favoriteStore.restore(favorite)
                        }
                    }
                },
                onOpenMapPicker = ::openMapPicker,
                onSubmit = { submitCoordinate() },
                onStop = {
                    MockLocationService.stop(context)
                }
            )
        }

        if (showMapPicker || scrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    }
            )
        }

        AnimatedVisibility(
            visible = showMapPicker,
            enter = slideInHorizontally(
                animationSpec = tween(durationMillis = 320, easing = enterEasing)
            ) { fullWidth -> fullWidth } + fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = slideOutHorizontally(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ) { fullWidth -> fullWidth } + fadeOut(animationSpec = tween(durationMillis = 220))
        ) {
            val shouldRenderMap = transition.currentState == EnterExitState.Visible &&
                transition.targetState == EnterExitState.Visible
            val isTransitioningOut = transition.targetState == EnterExitState.PostExit

            MapPickerScreen(
                fallbackWgs84Lat = mapPickerInitialLat,
                fallbackWgs84Lng = mapPickerInitialLng,
                activeMockCoordinate = mockState.activeCoordinate.takeIf { mockState.isRunning },
                favorites = favorites,
                onAddFavorite = { name, address, wgsLat, wgsLng ->
                    favorites = favoriteStore.add(
                        name = name,
                        address = address,
                        latitude = wgsLat,
                        longitude = wgsLng
                    )
                },
                onRemoveFavorite = { id ->
                    favorites = favoriteStore.remove(id)
                },
                onBack = { showMapPicker = false },
                onConfirmPick = { wgsLat, wgsLng, startImmediately ->
                    val formattedLat = CoordinateParser.formatCoordinate(wgsLat)
                    val formattedLng = CoordinateParser.formatCoordinate(wgsLng)
                    latInput = formattedLat
                    lngInput = formattedLng
                    latError = null
                    lngError = null
                    prefs.edit()
                        .putString(KEY_LATITUDE, formattedLat)
                        .putString(KEY_LONGITUDE, formattedLng)
                        .apply()
                    showMapPicker = false
                    if (startImmediately) {
                        submitCoordinate(lat = formattedLat, lng = formattedLng)
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("已拾取地图坐标 (WGS-84)")
                        }
                    }
                },
                shouldRenderMap = shouldRenderMap,
                isBackEnabled = !isTransitioningOut
            )
        }
    }
}

@Composable
private fun MockLocationContent(
    mockState: MockLocationState,
    isMockAppSelected: Boolean,
    favorites: List<FavoriteLocation>,
    latInput: String,
    lngInput: String,
    altInput: String,
    accInput: String,
    latError: String?,
    lngError: String?,
    altError: String?,
    accError: String?,
    snackbarHostState: SnackbarHostState,
    onOpenDeveloperSettings: () -> Unit,
    onLatChange: (String) -> Unit,
    onLngChange: (String) -> Unit,
    onAltChange: (String) -> Unit,
    onAccChange: (String) -> Unit,
    onFillFavorite: (FavoriteLocation) -> Unit,
    onMockFavorite: (FavoriteLocation) -> Unit,
    onDeleteFavorite: (FavoriteLocation) -> Unit,
    onOpenMapPicker: () -> Unit,
    onSubmit: () -> Unit,
    onStop: () -> Unit
) {
    val colors = MaterialTheme.vortexColors
    val activeCoord = mockState.activeCoordinate.takeIf { mockState.isRunning }
    val activeFavorite = remember(favorites, activeCoord) {
        activeCoord?.let {
            FavoriteLocationCodec.findNearby(favorites, it.latitude, it.longitude)
        }
    }

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
            VortexTopBar(
                isRunning = mockState.isRunning,
                isMockAppSelected = isMockAppSelected,
                onOpenMapPicker = onOpenMapPicker,
                onOpenDeveloperSettings = onOpenDeveloperSettings
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = colors.darkPill,
                    contentColor = colors.onDarkPill,
                    actionColor = colors.brandBlue,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        },
        bottomBar = {
            BottomActionDock(
                isRunning = mockState.isRunning,
                onSubmit = onSubmit,
                onStop = onStop,
                onOpenMapPicker = onOpenMapPicker
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (!isMockAppSelected) {
                MockSetupBanner(onOpenDeveloperSettings = onOpenDeveloperSettings)
            }

            StatusCard(
                mockState = mockState,
                matchedFavoriteName = activeFavorite?.name
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VortexSectionHeader(
                    title = "收藏位置",
                    badge = favorites.size.takeIf { it > 0 }?.toString(),
                    actionLabel = "地图选点",
                    onActionClick = onOpenMapPicker
                )
                FavoriteLocationsCard(
                    favorites = favorites,
                    activeFavoriteId = activeFavorite?.id,
                    onOpenMapPicker = onOpenMapPicker,
                    onFillFavorite = onFillFavorite,
                    onMockFavorite = onMockFavorite,
                    onDeleteFavorite = onDeleteFavorite
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VortexSectionHeader(title = "地球坐标 · WGS-84")
                CoordinateInputCard(
                    latInput = latInput,
                    lngInput = lngInput,
                    altInput = altInput,
                    accInput = accInput,
                    latError = latError,
                    lngError = lngError,
                    altError = altError,
                    accError = accError,
                    onLatChange = onLatChange,
                    onLngChange = onLngChange,
                    onAltChange = onAltChange,
                    onAccChange = onAccChange,
                    onOpenMapPicker = onOpenMapPicker,
                    onDone = onSubmit
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun VortexTopBar(
    isRunning: Boolean,
    isMockAppSelected: Boolean,
    onOpenMapPicker: () -> Unit,
    onOpenDeveloperSettings: () -> Unit
) {
    val colors = MaterialTheme.vortexColors
    Surface(
        color = colors.canvas,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VortexBrandMark(size = 34.dp)

                Surface(
                    shape = CircleShape,
                    color = if (isRunning) colors.statusGreenSoft else colors.pillSurface,
                    border = if (isRunning) {
                        BorderStroke(1.dp, colors.statusGreen.copy(alpha = 0.25f))
                    } else {
                        null
                    },
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VortexStatusDot(
                            color = if (isRunning) colors.statusGreen else colors.textMuted,
                            size = 7.dp
                        )
                        Text(
                            text = if (isRunning) "模拟运行中" else "未启动",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isRunning) colors.statusGreen else colors.textPrimary
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VortexCircleIconButton(
                    iconRes = R.drawable.ic_map,
                    contentDescription = "地图选点",
                    onClick = onOpenMapPicker,
                    size = 40.dp,
                    iconSize = 19.dp
                )
                VortexCircleIconButton(
                    iconRes = R.drawable.ic_shield,
                    contentDescription = "开发者选项",
                    onClick = onOpenDeveloperSettings,
                    size = 40.dp,
                    iconSize = 19.dp,
                    showBadgeDot = !isMockAppSelected,
                    badgeColor = colors.statusAmber
                )
            }
        }
    }
}

@Composable
private fun BottomActionDock(
    isRunning: Boolean,
    onSubmit: () -> Unit,
    onStop: () -> Unit,
    onOpenMapPicker: () -> Unit
) {
    val colors = MaterialTheme.vortexColors
    Surface(
        color = colors.canvas.copy(alpha = 0.96f),
        tonalElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = colors.dividerHairline
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRunning) {
                    VortexPrimaryPillButton(
                        text = "更新模拟坐标",
                        onClick = onSubmit,
                        height = 50.dp,
                        modifier = Modifier.weight(1f)
                    )
                    VortexSecondaryPillButton(
                        text = "停止",
                        leadingIconRes = R.drawable.ic_stop,
                        onClick = onStop,
                        height = 50.dp,
                        containerColor = colors.statusRedSoft,
                        contentColor = colors.statusRed,
                        borderColor = colors.statusRed.copy(alpha = 0.25f)
                    )
                } else {
                    VortexPrimaryPillButton(
                        text = "开始模拟位置",
                        onClick = onSubmit,
                        height = 50.dp,
                        modifier = Modifier.weight(1f)
                    )
                    VortexCircleIconButton(
                        iconRes = R.drawable.ic_map,
                        contentDescription = "地图选点",
                        onClick = onOpenMapPicker,
                        size = 50.dp,
                        iconSize = 21.dp,
                        shadowElevation = 1.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun MockSetupBanner(onOpenDeveloperSettings: () -> Unit) {
    val colors = MaterialTheme.vortexColors
    VortexCard(
        cornerRadius = 22.dp,
        containerColor = colors.cardSurface,
        borderColor = colors.statusAmber.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VortexIconTile(
                    iconRes = R.drawable.ic_shield,
                    contentDescription = null,
                    containerColor = colors.statusAmberSoft,
                    iconTint = colors.statusAmber,
                    size = 40.dp,
                    iconSize = 20.dp,
                    cornerRadius = 12.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "尚未授权模拟位置应用",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "前往「开发者选项 → 选择模拟位置信息应用」并选中 Vortex",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            VortexSecondaryPillButton(
                text = "打开开发者选项",
                onClick = onOpenDeveloperSettings,
                height = 42.dp,
                containerColor = colors.statusAmberSoft,
                contentColor = colors.statusAmber,
                borderColor = colors.statusAmber.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatusCard(
    mockState: MockLocationState,
    matchedFavoriteName: String?
) {
    val colors = MaterialTheme.vortexColors
    val active = mockState.activeCoordinate.takeIf { mockState.isRunning }
    val isRunning = active != null

    VortexCard(
        cornerRadius = 24.dp,
        containerColor = colors.cardSurface,
        borderColor = if (isRunning) {
            colors.statusGreen.copy(alpha = 0.28f)
        } else {
            colors.borderSubtle
        }
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VortexIconTile(
                    iconRes = R.drawable.ic_mock_location,
                    contentDescription = null,
                    containerColor = if (isRunning) colors.statusGreenSoft else colors.pillSurface,
                    iconTint = if (isRunning) colors.statusGreen else colors.textSecondary,
                    size = 44.dp,
                    iconSize = 22.dp,
                    cornerRadius = 13.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = when {
                            isRunning && !matchedFavoriteName.isNullOrBlank() -> matchedFavoriteName
                            isRunning -> "正在模拟位置"
                            else -> "未启动模拟"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (active != null) {
                        Text(
                            text = "${CoordinateParser.formatCoordinate(active.latitude)}, " +
                                CoordinateParser.formatCoordinate(active.longitude),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.brandBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "输入坐标或从地图选点开始模拟",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (isRunning) {
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = colors.dividerHairline
                )
                val providersText = formatProviderNames(mockState.activeProviders)
                    .ifBlank { "GPS" }
                val timeText = mockState.lastInjectedAtMillis?.let(::formatTimestamp) ?: "--:--:--"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VortexStatusDot(color = colors.statusGreen, size = 7.dp)
                        Text(
                            text = "已注入 ${mockState.injectedCount} 次",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.statusGreen
                        )
                    }
                    Text(
                        text = "$providersText · $timeText",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!mockState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.statusRedSoft,
                    border = BorderStroke(1.dp, colors.statusRed.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = mockState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.statusRed,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteLocationsCard(
    favorites: List<FavoriteLocation>,
    activeFavoriteId: String?,
    onOpenMapPicker: () -> Unit,
    onFillFavorite: (FavoriteLocation) -> Unit,
    onMockFavorite: (FavoriteLocation) -> Unit,
    onDeleteFavorite: (FavoriteLocation) -> Unit
) {
    val colors = MaterialTheme.vortexColors

    VortexCard(cornerRadius = 22.dp) {
        if (favorites.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenMapPicker)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VortexIconTile(
                    iconRes = R.drawable.ic_map,
                    contentDescription = null,
                    containerColor = colors.brandBlueSoft,
                    iconTint = colors.brandBlue,
                    size = 40.dp,
                    iconSize = 20.dp,
                    cornerRadius = 11.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "从地图选点并收藏",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.brandBlue
                    )
                    Text(
                        text = "在地图页面点击星标即可保存常用地点",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            favorites.forEachIndexed { index, favorite ->
                val isActive = favorite.id == activeFavoriteId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VortexIconTile(
                        iconRes = R.drawable.ic_star,
                        contentDescription = null,
                        containerColor = if (isActive) colors.statusGreenSoft else colors.pillSurface,
                        iconTint = if (isActive) colors.statusGreen else colors.textSecondary,
                        size = 40.dp,
                        iconSize = 19.dp,
                        cornerRadius = 11.dp
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onFillFavorite(favorite) },
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = favorite.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isActive) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.statusGreenSoft
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VortexStatusDot(color = colors.statusGreen, size = 5.dp)
                                        Text(
                                            text = "运行中",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.statusGreen
                                        )
                                    }
                                }
                            }
                        }

                        if (favorite.address.isNotBlank()) {
                            Text(
                                text = favorite.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = "${CoordinateParser.formatCoordinate(favorite.latitude)}, " +
                                CoordinateParser.formatCoordinate(favorite.longitude),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp
                            ),
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onMockFavorite(favorite) },
                            shape = CircleShape,
                            color = if (isActive) colors.statusGreenSoft else colors.pillSurface,
                            tonalElevation = 0.dp,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isActive) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_check),
                                        contentDescription = null,
                                        tint = colors.statusGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (isActive) "模拟中" else "模拟",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (isActive) colors.statusGreen else colors.textPrimary
                                )
                            }
                        }

                        Surface(
                            onClick = { onDeleteFavorite(favorite) },
                            shape = CircleShape,
                            color = androidx.compose.ui.graphics.Color.Transparent,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_delete),
                                contentDescription = "删除收藏",
                                tint = colors.textMuted,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }

                if (index < favorites.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                        thickness = 0.75.dp,
                        color = colors.dividerHairline
                    )
                }
            }
        }
    }
}

@Composable
private fun CoordinateInputCard(
    latInput: String,
    lngInput: String,
    altInput: String,
    accInput: String,
    latError: String?,
    lngError: String?,
    altError: String?,
    accError: String?,
    onLatChange: (String) -> Unit,
    onLngChange: (String) -> Unit,
    onAltChange: (String) -> Unit,
    onAccChange: (String) -> Unit,
    onOpenMapPicker: () -> Unit,
    onDone: () -> Unit
) {
    val colors = MaterialTheme.vortexColors

    VortexCard(cornerRadius = 22.dp) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "支持直接粘贴「纬度, 经度」自动拆分",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            VortexInputField(
                value = latInput,
                onValueChange = onLatChange,
                label = "纬度 (Latitude)",
                placeholder = "39.908722",
                errorText = latError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            VortexInputField(
                value = lngInput,
                onValueChange = onLngChange,
                label = "经度 (Longitude)",
                placeholder = "116.397499",
                errorText = lngError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VortexInputField(
                    value = altInput,
                    onValueChange = onAltChange,
                    label = "海拔 (m)",
                    placeholder = "可选",
                    errorText = altError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.weight(1f)
                )

                VortexInputField(
                    value = accInput,
                    onValueChange = onAccChange,
                    label = "精度 (m)",
                    placeholder = "默认 3",
                    errorText = accError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = colors.dividerHairline
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenMapPicker)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VortexIconTile(
                iconRes = R.drawable.ic_map,
                contentDescription = null,
                containerColor = colors.brandBlueSoft,
                iconTint = colors.brandBlue,
                size = 38.dp,
                iconSize = 19.dp,
                cornerRadius = 11.dp
            )
            Text(
                text = "在地图上选点拾取坐标",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.brandBlue,
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Light")
@Composable
private fun MockLocationScreenPreview() {
    VortexTheme(darkTheme = false) {
        MockLocationContent(
            mockState = MockLocationState(
                isRunning = true,
                activeCoordinate = GeoCoordinate(39.908722, 116.397499),
                activeProviders = listOf("gps", "network", "fused"),
                injectedCount = 12,
                lastInjectedAtMillis = System.currentTimeMillis()
            ),
            isMockAppSelected = false,
            favorites = listOf(
                FavoriteLocation(
                    id = "1",
                    name = "公司",
                    address = "北京市海淀区中关村",
                    latitude = 39.908722,
                    longitude = 116.397499
                ),
                FavoriteLocation(
                    id = "2",
                    name = "家",
                    address = "上海市浦东新区",
                    latitude = 31.239666,
                    longitude = 121.499809
                )
            ),
            latInput = DEFAULT_LATITUDE,
            lngInput = DEFAULT_LONGITUDE,
            altInput = DEFAULT_ALTITUDE,
            accInput = DEFAULT_ACCURACY,
            latError = null,
            lngError = null,
            altError = null,
            accError = null,
            snackbarHostState = remember { SnackbarHostState() },
            onOpenDeveloperSettings = {},
            onLatChange = {},
            onLngChange = {},
            onAltChange = {},
            onAccChange = {},
            onFillFavorite = {},
            onMockFavorite = {},
            onDeleteFavorite = {},
            onOpenMapPicker = {},
            onSubmit = {},
            onStop = {}
        )
    }
}

@Preview(showBackground = true, name = "Dark")
@Composable
private fun MockLocationScreenDarkPreview() {
    VortexTheme(darkTheme = true) {
        MockLocationContent(
            mockState = MockLocationState(
                isRunning = true,
                activeCoordinate = GeoCoordinate(39.908722, 116.397499),
                activeProviders = listOf("gps", "network"),
                injectedCount = 48,
                lastInjectedAtMillis = System.currentTimeMillis()
            ),
            isMockAppSelected = true,
            favorites = listOf(
                FavoriteLocation(
                    id = "1",
                    name = "公司",
                    address = "北京市海淀区中关村",
                    latitude = 39.908722,
                    longitude = 116.397499
                )
            ),
            latInput = DEFAULT_LATITUDE,
            lngInput = DEFAULT_LONGITUDE,
            altInput = DEFAULT_ALTITUDE,
            accInput = DEFAULT_ACCURACY,
            latError = null,
            lngError = null,
            altError = null,
            accError = null,
            snackbarHostState = remember { SnackbarHostState() },
            onOpenDeveloperSettings = {},
            onLatChange = {},
            onLngChange = {},
            onAltChange = {},
            onAccChange = {},
            onFillFavorite = {},
            onMockFavorite = {},
            onDeleteFavorite = {},
            onOpenMapPicker = {},
            onSubmit = {},
            onStop = {}
        )
    }
}
