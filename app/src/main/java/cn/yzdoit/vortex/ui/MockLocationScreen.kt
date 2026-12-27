package cn.yzdoit.vortex.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import cn.yzdoit.vortex.mock.hasFavoriteExternalStoragePermission
import cn.yzdoit.vortex.mock.isMockLocationAppSelected
import cn.yzdoit.vortex.mock.openDeveloperSettings
import cn.yzdoit.vortex.mock.openFavoriteExternalStorageSettings
import cn.yzdoit.vortex.ui.components.VortexBottomNavBar
import cn.yzdoit.vortex.ui.components.VortexBottomNavItem
import cn.yzdoit.vortex.ui.components.VortexBrandMark
import cn.yzdoit.vortex.ui.components.VortexCard
import cn.yzdoit.vortex.ui.components.VortexCircleIconButton
import cn.yzdoit.vortex.ui.components.VortexCompactActionChip
import cn.yzdoit.vortex.ui.components.VortexIconTile
import cn.yzdoit.vortex.ui.components.VortexInputField
import cn.yzdoit.vortex.ui.components.VortexPrimaryPillButton
import cn.yzdoit.vortex.ui.components.VortexPulsingStatusDot
import cn.yzdoit.vortex.ui.components.VortexSecondaryPillButton
import cn.yzdoit.vortex.ui.components.VortexSectionHeader
import cn.yzdoit.vortex.ui.theme.VortexTheme
import cn.yzdoit.vortex.ui.theme.tabular
import cn.yzdoit.vortex.ui.theme.vortexColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class VortexTab(val id: String, val label: String) {
    MOCK("mock", "模拟"),
    MAP("map", "地图")
}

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
    providers.joinToString(" · ") { provider ->
        when (provider) {
            "gps" -> "GPS"
            "network" -> "Network"
            "fused" -> "Fused"
            else -> provider.replaceFirstChar { it.uppercase() }
        }
    }

private fun copyPlainText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount <= 0) return null
    return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
}

private fun formatCompactNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

@Composable
fun MockLocationScreen() {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val favoriteStore = remember(context) { FavoriteLocationStore(context) }

    val mockState by MockLocationRepository.state.collectAsState()
    val initialSync = remember(favoriteStore) { favoriteStore.sync() }
    var favorites by remember { mutableStateOf(initialSync.favorites) }
    var hasStoragePermission by remember { mutableStateOf(hasFavoriteExternalStoragePermission(context)) }
    var pendingStorageFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(initialSync) {
        if (initialSync.restoredCount > 0) {
            snackbarHostState.showSnackbar("已从本地自动恢复 ${initialSync.restoredCount} 个收藏位置")
        }
    }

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
    var selectedTab by rememberSaveable { mutableStateOf(VortexTab.MOCK) }
    var mapPickerInitialLat by rememberSaveable { mutableStateOf(DEFAULT_LATITUDE.toDouble()) }
    var mapPickerInitialLng by rememberSaveable { mutableStateOf(DEFAULT_LONGITUDE.toDouble()) }

    var showSaveFavoriteDialog by remember { mutableStateOf(false) }
    var favoriteNameInput by remember { mutableStateOf("") }
    var pendingFavoriteCoord by remember { mutableStateOf<GeoCoordinate?>(null) }

    fun openMapTab() {
        focusManager.clearFocus()
        val parsedInitial = CoordinateParser.parse(latInput, lngInput)
        mapPickerInitialLat = (parsedInitial as? CoordinateParseResult.Success)?.coordinate?.latitude
            ?: DEFAULT_LATITUDE.toDouble()
        mapPickerInitialLng = (parsedInitial as? CoordinateParseResult.Success)?.coordinate?.longitude
            ?: DEFAULT_LONGITUDE.toDouble()
        selectedTab = VortexTab.MAP
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isMockAppSelected = isMockLocationAppSelected(context)
                hasLocationPermission = hasAnyLocationPermission(context)
                val grantedNow = hasFavoriteExternalStoragePermission(context)
                hasStoragePermission = grantedNow
                val syncResult = favoriteStore.sync()
                favorites = syncResult.favorites
                if (syncResult.restoredCount > 0) {
                    pendingStorageFeedback = false
                    scope.launch {
                        snackbarHostState.showSnackbar("已从本地自动恢复 ${syncResult.restoredCount} 个收藏位置")
                    }
                } else if (pendingStorageFeedback && grantedNow) {
                    pendingStorageFeedback = false
                    scope.launch {
                        val message = if (syncResult.favorites.isNotEmpty()) {
                            "已开启本地持久化，收藏将自动同步"
                        } else {
                            "已开启本地持久化，重装不丢失收藏"
                        }
                        snackbarHostState.showSnackbar(message)
                    }
                } else if (pendingStorageFeedback) {
                    pendingStorageFeedback = false
                }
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

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.READ_EXTERNAL_STORAGE] == true &&
            results[Manifest.permission.WRITE_EXTERNAL_STORAGE] == true
        hasStoragePermission = granted || hasFavoriteExternalStoragePermission(context)
        val syncResult = favoriteStore.sync()
        favorites = syncResult.favorites
        scope.launch {
            val message = when {
                syncResult.restoredCount > 0 ->
                    "已从本地自动恢复 ${syncResult.restoredCount} 个收藏位置"
                hasStoragePermission && syncResult.favorites.isNotEmpty() ->
                    "已开启本地持久化，收藏将自动同步"
                hasStoragePermission ->
                    "已开启本地持久化，重装不丢失收藏"
                else ->
                    "未授予存储权限，收藏暂仅保存在应用内"
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pendingStorageFeedback = true
            if (!openFavoriteExternalStorageSettings(context)) {
                pendingStorageFeedback = false
                scope.launch {
                    snackbarHostState.showSnackbar("无法打开系统存储权限设置，请手动授予所有文件访问权限")
                }
            }
        } else {
            storagePermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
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

                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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

    fun handlePasteFromClipboard() {
        val raw = readClipboardText(context)
        if (raw.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar("剪贴板为空")
            }
            return
        }
        val split = CoordinateParser.trySplitCoordinatePair(raw)
        if (split != null) {
            latInput = split.first
            lngInput = split.second
            latError = null
            lngError = null
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch {
                snackbarHostState.showSnackbar("已从剪贴板填入坐标")
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("剪贴板中未找到有效经纬度")
            }
        }
    }

    fun handleToggleFavoriteForInputs() {
        when (val result = CoordinateParser.parse(latInput, lngInput)) {
            is CoordinateParseResult.Error -> {
                latError = result.latitudeError
                lngError = result.longitudeError
            }

            is CoordinateParseResult.Success -> {
                val coord = result.coordinate
                val existing = FavoriteLocationCodec.findNearby(
                    favorites,
                    coord.latitude,
                    coord.longitude
                )
                if (existing != null) {
                    favorites = favoriteStore.remove(existing.id)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        val snackResult = snackbarHostState.showSnackbar(
                            message = "已取消收藏「${existing.name}」",
                            actionLabel = "撤销",
                            duration = SnackbarDuration.Short
                        )
                        if (snackResult == SnackbarResult.ActionPerformed) {
                            favorites = favoriteStore.restore(existing)
                        }
                    }
                } else {
                    pendingFavoriteCoord = coord
                    favoriteNameInput = "收藏点 ${CoordinateParser.formatCoordinate(coord.latitude)}, " +
                        CoordinateParser.formatCoordinate(coord.longitude)
                    showSaveFavoriteDialog = true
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
    val navItems = remember(mockState.isRunning, selectedTab) {
        listOf(
            VortexBottomNavItem(
                id = VortexTab.MOCK.id,
                label = VortexTab.MOCK.label,
                iconRes = R.drawable.ic_mock_location,
                showActiveDot = mockState.isRunning && selectedTab != VortexTab.MOCK
            ),
            VortexBottomNavItem(
                id = VortexTab.MAP.id,
                label = VortexTab.MAP.label,
                iconRes = R.drawable.ic_map
            )
        )
    }

    val mockScrollState = rememberScrollState()
    val mockBackdropLayer = rememberGraphicsLayer()
    var mockBackdropRootOffset by remember { mutableStateOf(Offset.Zero) }

    Scaffold(
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = colors.darkPill,
                    contentColor = colors.onDarkPill,
                    actionColor = colors.brandBlue,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        },
        bottomBar = {
            if (!isImeVisible) {
                VortexBottomNavBar(
                    items = navItems,
                    selectedId = selectedTab.id,
                    backdropLayer = if (selectedTab == VortexTab.MOCK) mockBackdropLayer else null,
                    backdropRootOffset = mockBackdropRootOffset,
                    backdropInvalidation = {
                        mockScrollState.value * 31 +
                            mockScrollState.maxValue * 17 +
                            favorites.size * 7 +
                            mockState.injectedCount.hashCode() +
                            (if (isMockAppSelected) 1 else 0)
                    },
                    onSelect = { tabId ->
                        val target = if (tabId == VortexTab.MAP.id) VortexTab.MAP else VortexTab.MOCK
                        if (target != selectedTab) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (target == VortexTab.MAP) {
                                openMapTab()
                            } else {
                                focusManager.clearFocus()
                                selectedTab = VortexTab.MOCK
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        val bottomBarPadding = innerPadding.calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                VortexTab.MOCK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { mockBackdropRootOffset = it.positionInRoot() }
                            .drawWithContent {
                                mockBackdropLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(mockBackdropLayer)
                            }
                    ) {
                        MockLocationContent(
                            mockState = mockState,
                            isMockAppSelected = isMockAppSelected,
                            hasStoragePermission = hasStoragePermission,
                            favorites = favorites,
                            latInput = latInput,
                            lngInput = lngInput,
                            altInput = altInput,
                            accInput = accInput,
                            latError = latError,
                            lngError = lngError,
                            altError = altError,
                            accError = accError,
                            bottomBarPadding = bottomBarPadding,
                            isImeVisible = isImeVisible,
                            scrollState = mockScrollState,
                            onOpenDeveloperSettings = {
                                if (!openDeveloperSettings(context)) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("无法打开系统设置，请手动进入开发者选项")
                                    }
                                }
                            },
                            onRequestStoragePermission = ::requestStoragePermission,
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
                            onPasteCoordinates = ::handlePasteFromClipboard,
                            onToggleFavoriteForInputs = ::handleToggleFavoriteForInputs,
                            onCopyActiveCoordinate = { coordText ->
                                copyPlainText(context, "模拟坐标", coordText)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    snackbarHostState.showSnackbar("已复制模拟坐标")
                                }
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
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                            onOpenMapTab = ::openMapTab,
                            onSubmit = { submitCoordinate() },
                            onStop = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                MockLocationService.stop(context)
                            }
                        )
                    }
                }

                VortexTab.MAP -> {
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
                        onBack = {
                            focusManager.clearFocus()
                            selectedTab = VortexTab.MOCK
                        },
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
                            if (startImmediately) {
                                submitCoordinate(lat = formattedLat, lng = formattedLng)
                                if (!isMockAppSelected) {
                                    selectedTab = VortexTab.MOCK
                                }
                            } else {
                                selectedTab = VortexTab.MOCK
                                scope.launch {
                                    snackbarHostState.showSnackbar("已填入地图坐标 (WGS-84)")
                                }
                            }
                        },
                        shouldRenderMap = true,
                        isBackEnabled = true,
                        showBackButton = false,
                        bottomOverlayPadding = bottomBarPadding,
                        applyNavigationBarPadding = false
                    )
                }
            }
        }
    }

    if (showSaveFavoriteDialog) {
        val coord = pendingFavoriteCoord
        val saveAction = {
            val trimmedName = favoriteNameInput.trim()
            if (coord != null && trimmedName.isNotEmpty()) {
                favorites = favoriteStore.add(
                    name = trimmedName,
                    address = "",
                    latitude = coord.latitude,
                    longitude = coord.longitude
                )
                showSaveFavoriteDialog = false
                pendingFavoriteCoord = null
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                    snackbarHostState.showSnackbar("已收藏「$trimmedName」")
                }
            }
        }
        AlertDialog(
            onDismissRequest = {
                showSaveFavoriteDialog = false
                pendingFavoriteCoord = null
            },
            shape = RoundedCornerShape(22.dp),
            containerColor = colors.cardSurface,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "收藏坐标",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    VortexInputField(
                        value = favoriteNameInput,
                        onValueChange = { favoriteNameInput = it },
                        label = "位置名称",
                        placeholder = "例如：公司、家",
                        monospace = false,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { saveAction() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (coord != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.pillSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "WGS-84：${CoordinateParser.formatCoordinate(coord.latitude)}, " +
                                    CoordinateParser.formatCoordinate(coord.longitude),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ).tabular(),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            },
            dismissButton = {
                VortexSecondaryPillButton(
                    text = "取消",
                    onClick = {
                        showSaveFavoriteDialog = false
                        pendingFavoriteCoord = null
                    },
                    height = 42.dp
                )
            },
            confirmButton = {
                VortexPrimaryPillButton(
                    text = "保存收藏",
                    enabled = favoriteNameInput.isNotBlank() && coord != null,
                    height = 42.dp,
                    onClick = saveAction
                )
            }
        )
    }
}

@Composable
private fun MockLocationContent(
    mockState: MockLocationState,
    isMockAppSelected: Boolean,
    hasStoragePermission: Boolean,
    favorites: List<FavoriteLocation>,
    latInput: String,
    lngInput: String,
    altInput: String,
    accInput: String,
    latError: String?,
    lngError: String?,
    altError: String?,
    accError: String?,
    bottomBarPadding: Dp,
    isImeVisible: Boolean,
    scrollState: ScrollState = rememberScrollState(),
    onOpenDeveloperSettings: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onLatChange: (String) -> Unit,
    onLngChange: (String) -> Unit,
    onAltChange: (String) -> Unit,
    onAccChange: (String) -> Unit,
    onPasteCoordinates: () -> Unit,
    onToggleFavoriteForInputs: () -> Unit,
    onCopyActiveCoordinate: (String) -> Unit,
    onFillFavorite: (FavoriteLocation) -> Unit,
    onMockFavorite: (FavoriteLocation) -> Unit,
    onDeleteFavorite: (FavoriteLocation) -> Unit,
    onOpenMapTab: () -> Unit,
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

    val parsedInputCoord = remember(latInput, lngInput, altInput, accInput) {
        (CoordinateParser.parse(latInput, lngInput, altInput, accInput) as? CoordinateParseResult.Success)?.coordinate
    }
    val parsedLatLng = remember(latInput, lngInput) {
        (CoordinateParser.parse(latInput, lngInput) as? CoordinateParseResult.Success)?.coordinate
    }
    val inputMatchedFavorite = remember(favorites, parsedLatLng) {
        parsedLatLng?.let {
            FavoriteLocationCodec.findNearby(favorites, it.latitude, it.longitude)
        }
    }
    val isInputDirty = remember(activeCoord, parsedInputCoord) {
        if (activeCoord == null) {
            false
        } else if (parsedInputCoord == null) {
            true
        } else {
            abs(activeCoord.latitude - parsedInputCoord.latitude) > 1e-6 ||
                abs(activeCoord.longitude - parsedInputCoord.longitude) > 1e-6 ||
                abs(activeCoord.altitude - parsedInputCoord.altitude) > 1e-2 ||
                abs(activeCoord.accuracy - parsedInputCoord.accuracy) > 1e-2f
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        VortexTopBar(
            isMockAppSelected = isMockAppSelected,
            onOpenDeveloperSettings = onOpenDeveloperSettings
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (isImeVisible) Modifier.imePadding() else Modifier),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AnimatedVisibility(
                    visible = !isMockAppSelected,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                ) {
                    MockSetupBanner(onOpenDeveloperSettings = onOpenDeveloperSettings)
                }

                StatusCard(
                    mockState = mockState,
                    matchedFavoriteName = activeFavorite?.name,
                    onCopyCoordinate = onCopyActiveCoordinate,
                    onStop = onStop
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VortexSectionHeader(
                        title = "收藏位置",
                        badge = favorites.size.takeIf { it > 0 }?.toString(),
                        trailing = if (!hasStoragePermission) {
                            {
                                VortexCompactActionChip(
                                    text = "开启防丢失",
                                    leadingIconRes = R.drawable.ic_shield,
                                    onClick = onRequestStoragePermission,
                                    containerColor = colors.statusAmberSoft,
                                    contentColor = colors.statusAmber,
                                    borderColor = colors.statusAmber.copy(alpha = 0.35f)
                                )
                            }
                        } else {
                            null
                        }
                    )
                    FavoriteLocationsCard(
                        favorites = favorites,
                        activeFavoriteId = activeFavorite?.id,
                        hasStoragePermission = hasStoragePermission,
                        onRequestStoragePermission = onRequestStoragePermission,
                        onOpenMapTab = onOpenMapTab,
                        onFillFavorite = onFillFavorite,
                        onMockFavorite = onMockFavorite,
                        onDeleteFavorite = onDeleteFavorite
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VortexSectionHeader(
                        title = "坐标配置 · WGS-84",
                        trailing = {
                            VortexCompactActionChip(
                                text = "粘贴",
                                leadingIconRes = R.drawable.ic_paste,
                                onClick = onPasteCoordinates,
                                containerColor = colors.cardSurface,
                                contentColor = colors.textSecondary,
                                borderColor = colors.borderSubtle
                            )
                            val isSaved = inputMatchedFavorite != null
                            VortexCompactActionChip(
                                text = if (isSaved) "已收藏" else "收藏",
                                leadingIconRes = if (isSaved) R.drawable.ic_star else R.drawable.ic_star_border,
                                onClick = onToggleFavoriteForInputs,
                                containerColor = if (isSaved) colors.statusAmberSoft else colors.cardSurface,
                                contentColor = if (isSaved) colors.statusAmber else colors.textSecondary,
                                borderColor = if (isSaved) {
                                    colors.statusAmber.copy(alpha = 0.35f)
                                } else {
                                    colors.borderSubtle
                                }
                            )
                        }
                    )
                    CoordinateInputCard(
                        latInput = latInput,
                        lngInput = lngInput,
                        altInput = altInput,
                        accInput = accInput,
                        latError = latError,
                        lngError = lngError,
                        altError = altError,
                        accError = accError,
                        isRunning = mockState.isRunning,
                        isInputDirty = isInputDirty,
                        onLatChange = onLatChange,
                        onLngChange = onLngChange,
                        onAltChange = onAltChange,
                        onAccChange = onAccChange,
                        onSubmit = onSubmit
                    )
                }

                Spacer(modifier = Modifier.height(16.dp + if (isImeVisible) 0.dp else bottomBarPadding))
            }
        }
    }
}

@Composable
private fun VortexTopBar(
    isMockAppSelected: Boolean,
    onOpenDeveloperSettings: () -> Unit
) {
    val colors = MaterialTheme.vortexColors
    Surface(
        color = colors.canvas,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VortexBrandMark(size = 32.dp)
                    Text(
                        text = "Vortex",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary
                    )
                }

                if (!isMockAppSelected) {
                    VortexCompactActionChip(
                        text = "需授权",
                        leadingIconRes = R.drawable.ic_shield,
                        onClick = onOpenDeveloperSettings,
                        containerColor = colors.statusAmberSoft,
                        contentColor = colors.statusAmber,
                        borderColor = colors.statusAmber.copy(alpha = 0.35f)
                    )
                } else {
                    VortexCircleIconButton(
                        iconRes = R.drawable.ic_shield,
                        contentDescription = "开发者选项",
                        onClick = onOpenDeveloperSettings,
                        size = 40.dp,
                        iconSize = 19.dp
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
        cornerRadius = 18.dp,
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
                text = "前往开发者选项",
                onClick = onOpenDeveloperSettings,
                height = 44.dp,
                containerColor = colors.statusAmberSoft,
                contentColor = colors.statusAmber,
                borderColor = colors.statusAmber.copy(alpha = 0.28f),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatusCard(
    mockState: MockLocationState,
    matchedFavoriteName: String?,
    onCopyCoordinate: (String) -> Unit,
    onStop: () -> Unit
) {
    val colors = MaterialTheme.vortexColors
    val active = mockState.activeCoordinate.takeIf { mockState.isRunning }
    val isRunning = active != null

    VortexCard(
        cornerRadius = 20.dp,
        containerColor = colors.cardSurface,
        borderColor = if (isRunning) {
            colors.statusGreen.copy(alpha = 0.30f)
        } else {
            colors.borderSubtle
        },
        modifier = Modifier.animateContentSize(animationSpec = tween(durationMillis = 220))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VortexIconTile(
                    iconRes = R.drawable.ic_mock_location,
                    contentDescription = null,
                    containerColor = if (isRunning) colors.statusGreenSoft else colors.pillSurface,
                    iconTint = if (isRunning) colors.statusGreen else colors.textSecondary,
                    size = 44.dp,
                    iconSize = 22.dp,
                    cornerRadius = 12.dp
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
                        val coordText = "${CoordinateParser.formatCoordinate(active.latitude)}, " +
                            CoordinateParser.formatCoordinate(active.longitude)
                        Text(
                            text = coordText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            ).tabular(),
                            color = colors.brandBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "选择收藏位置、输入坐标或地图选点后开始",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                if (active != null) {
                    val coordText = "${CoordinateParser.formatCoordinate(active.latitude)}, " +
                        CoordinateParser.formatCoordinate(active.longitude)
                    VortexCircleIconButton(
                        iconRes = R.drawable.ic_copy,
                        contentDescription = "复制模拟坐标",
                        onClick = { onCopyCoordinate(coordText) },
                        size = 38.dp,
                        iconSize = 18.dp,
                        containerColor = colors.pillSurface,
                        borderColor = Color.Transparent,
                        iconTint = colors.textSecondary
                    )
                }
            }

            if (active != null) {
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VortexPulsingStatusDot(
                            color = colors.statusGreen,
                            isPulsing = true,
                            size = 7.dp
                        )
                        Text(
                            text = "已注入 ${mockState.injectedCount} 次",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ).tabular(),
                            color = colors.statusGreen
                        )
                    }
                    Text(
                        text = "$providersText · $timeText",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ).tabular(),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                VortexSecondaryPillButton(
                    text = "停止模拟",
                    leadingIconRes = R.drawable.ic_stop,
                    onClick = onStop,
                    height = 44.dp,
                    containerColor = colors.statusRedSoft,
                    contentColor = colors.statusRed,
                    borderColor = colors.statusRed.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(
                visible = !mockState.errorMessage.isNullOrBlank(),
                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.statusRedSoft,
                    border = BorderStroke(1.dp, colors.statusRed.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = mockState.errorMessage.orEmpty(),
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
private fun CoordinateInputCard(
    latInput: String,
    lngInput: String,
    altInput: String,
    accInput: String,
    latError: String?,
    lngError: String?,
    altError: String?,
    accError: String?,
    isRunning: Boolean,
    isInputDirty: Boolean,
    onLatChange: (String) -> Unit,
    onLngChange: (String) -> Unit,
    onAltChange: (String) -> Unit,
    onAccChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val colors = MaterialTheme.vortexColors
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(altError, accError) {
        if (!altError.isNullOrBlank() || !accError.isNullOrBlank()) {
            showAdvanced = true
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (showAdvanced) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "advancedChevron"
    )

    val altSummary = altInput.trim().toDoubleOrNull()?.let(::formatCompactNumber) ?: "0"
    val accSummary = accInput.trim().toDoubleOrNull()?.let(::formatCompactNumber) ?: "3"

    VortexCard(cornerRadius = 18.dp) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    imeAction = if (showAdvanced) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = if (showAdvanced) {
                    KeyboardActions.Default
                } else {
                    KeyboardActions(onDone = { onSubmit() })
                },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "支持直接粘贴「纬度, 经度」自动拆分",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = colors.dividerHairline
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { showAdvanced = !showAdvanced }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "高级参数",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textPrimary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "海拔 ${altSummary}m · 精度 ${accSummary}m",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = colors.textMuted
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_expand_more),
                    contentDescription = if (showAdvanced) "收起高级参数" else "展开高级参数",
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        AnimatedVisibility(
            visible = showAdvanced,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VortexInputField(
                    value = altInput,
                    onValueChange = onAltChange,
                    label = "海拔 (m)",
                    placeholder = "默认 0",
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
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)
        ) {
            VortexPrimaryPillButton(
                text = when {
                    !isRunning -> "开始模拟位置"
                    isInputDirty -> "更新模拟坐标"
                    else -> "重新注入坐标"
                },
                onClick = onSubmit,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FavoriteLocationsCard(
    favorites: List<FavoriteLocation>,
    activeFavoriteId: String?,
    hasStoragePermission: Boolean,
    onRequestStoragePermission: () -> Unit,
    onOpenMapTab: () -> Unit,
    onFillFavorite: (FavoriteLocation) -> Unit,
    onMockFavorite: (FavoriteLocation) -> Unit,
    onDeleteFavorite: (FavoriteLocation) -> Unit
) {
    val colors = MaterialTheme.vortexColors

    VortexCard(
        cornerRadius = 18.dp,
        modifier = Modifier.animateContentSize(animationSpec = tween(durationMillis = 200))
    ) {
        if (favorites.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable(onClick = onOpenMapTab)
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
                        text = "在地图页面或上方坐标栏点击星标即可保存常用地点",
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

            if (!hasStoragePermission) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                    thickness = 0.75.dp,
                    color = colors.dividerHairline
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable(onClick = onRequestStoragePermission)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        cornerRadius = 11.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "开启本地持久存储",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "自动同步至 Documents/Vortex，重装自动恢复",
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
            }
        } else {
            favorites.forEachIndexed { index, favorite ->
                val isActive = favorite.id == activeFavoriteId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .background(
                            if (isActive) colors.statusGreenSoft.copy(alpha = 0.40f) else Color.Transparent
                        )
                        .clickable { onFillFavorite(favorite) }
                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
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
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = favorite.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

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
                                fontFamily = FontFamily.Monospace
                            ).tabular(),
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                onClick = { onMockFavorite(favorite) },
                                shape = CircleShape,
                                color = if (isActive) colors.statusGreenSoft else colors.pillSurface,
                                tonalElevation = 0.dp,
                                modifier = Modifier.height(36.dp)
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
                        }

                        IconButton(
                            onClick = { onDeleteFavorite(favorite) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_delete),
                                contentDescription = "删除收藏",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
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
private fun MockLocationPreviewShell(
    darkTheme: Boolean,
    mockState: MockLocationState,
    isMockAppSelected: Boolean,
    favorites: List<FavoriteLocation>
) {
    VortexTheme(darkTheme = darkTheme) {
        val navItems = listOf(
            VortexBottomNavItem(
                id = VortexTab.MOCK.id,
                label = VortexTab.MOCK.label,
                iconRes = R.drawable.ic_mock_location
            ),
            VortexBottomNavItem(
                id = VortexTab.MAP.id,
                label = VortexTab.MAP.label,
                iconRes = R.drawable.ic_map
            )
        )
        Scaffold(
            containerColor = MaterialTheme.vortexColors.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                VortexBottomNavBar(
                    items = navItems,
                    selectedId = VortexTab.MOCK.id,
                    onSelect = {}
                )
            }
        ) { innerPadding ->
            MockLocationContent(
                mockState = mockState,
                isMockAppSelected = isMockAppSelected,
                hasStoragePermission = true,
                favorites = favorites,
                latInput = DEFAULT_LATITUDE,
                lngInput = DEFAULT_LONGITUDE,
                altInput = DEFAULT_ALTITUDE,
                accInput = DEFAULT_ACCURACY,
                latError = null,
                lngError = null,
                altError = null,
                accError = null,
                bottomBarPadding = innerPadding.calculateBottomPadding(),
                isImeVisible = false,
                onOpenDeveloperSettings = {},
                onRequestStoragePermission = {},
                onLatChange = {},
                onLngChange = {},
                onAltChange = {},
                onAccChange = {},
                onPasteCoordinates = {},
                onToggleFavoriteForInputs = {},
                onCopyActiveCoordinate = {},
                onFillFavorite = {},
                onMockFavorite = {},
                onDeleteFavorite = {},
                onOpenMapTab = {},
                onSubmit = {},
                onStop = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Light - Running")
@Composable
private fun MockLocationScreenPreview() {
    MockLocationPreviewShell(
        darkTheme = false,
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
        )
    )
}

@Preview(showBackground = true, name = "Light - Idle")
@Composable
private fun MockLocationScreenIdlePreview() {
    MockLocationPreviewShell(
        darkTheme = false,
        mockState = MockLocationState(isRunning = false),
        isMockAppSelected = true,
        favorites = emptyList()
    )
}

@Preview(showBackground = true, name = "Dark - Running")
@Composable
private fun MockLocationScreenDarkPreview() {
    MockLocationPreviewShell(
        darkTheme = true,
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
        )
    )
}
