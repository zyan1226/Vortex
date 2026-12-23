package cn.yzdoit.vortex.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.yzdoit.vortex.R
import cn.yzdoit.vortex.map.AmapSdkInitializer
import cn.yzdoit.vortex.map.DeviceLocationClient
import cn.yzdoit.vortex.map.DeviceLocationResult
import cn.yzdoit.vortex.mock.CoordinateParser
import cn.yzdoit.vortex.mock.CoordinateTransform
import cn.yzdoit.vortex.mock.FavoriteLocation
import cn.yzdoit.vortex.mock.FavoriteLocationCodec
import cn.yzdoit.vortex.mock.GeoCoordinate
import cn.yzdoit.vortex.mock.LatLngPoint
import cn.yzdoit.vortex.ui.components.VortexCircleIconButton
import cn.yzdoit.vortex.ui.components.VortexIconTile
import cn.yzdoit.vortex.ui.components.VortexInputField
import cn.yzdoit.vortex.ui.components.VortexPrimaryPillButton
import cn.yzdoit.vortex.ui.components.VortexSecondaryPillButton
import cn.yzdoit.vortex.ui.components.VortexStatusDot
import cn.yzdoit.vortex.ui.theme.vortexColors
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.model.BitmapDescriptor
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.CameraPosition
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.Marker
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.services.core.AMapException
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.geocoder.GeocodeResult
import com.amap.api.services.geocoder.GeocodeSearch
import com.amap.api.services.geocoder.RegeocodeQuery
import com.amap.api.services.geocoder.RegeocodeResult
import com.amap.api.services.help.Inputtips
import com.amap.api.services.help.InputtipsQuery
import com.amap.api.services.help.Tip
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

private const val MAP_PICKER_TAG = "MapPickerScreen"
private const val DEFAULT_MAP_ZOOM = 16f
private const val REAL_LOCATION_COLOR = 0xFF1A73E8.toInt()
private const val REAL_LOCATION_HALO_COLOR = 0x381A73E8
private const val MOCK_LOCATION_COLOR = 0xFFE65100.toInt()
private const val MOCK_LOCATION_HALO_COLOR = 0x38E65100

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

private fun createLocationDotDescriptor(
    context: Context,
    fillColor: Int,
    haloColor: Int
): BitmapDescriptor {
    val density = context.resources.displayMetrics.density
    val sizePx = (26f * density).toInt().coerceAtLeast(26)
    val center = sizePx / 2f
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = haloColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, center, haloPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, 8f * density, ringPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, 5.5f * density, dotPaint)

    return BitmapDescriptorFactory.fromBitmap(bitmap)
}

@Composable
fun MapPickerScreen(
    fallbackWgs84Lat: Double,
    fallbackWgs84Lng: Double,
    activeMockCoordinate: GeoCoordinate?,
    favorites: List<FavoriteLocation>,
    onAddFavorite: (name: String, address: String, wgs84Lat: Double, wgs84Lng: Double) -> Unit,
    onRemoveFavorite: (id: String) -> Unit,
    onBack: () -> Unit,
    onConfirmPick: (wgs84Lat: Double, wgs84Lng: Double, startImmediately: Boolean) -> Unit,
    shouldRenderMap: Boolean = true,
    isBackEnabled: Boolean = true
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    remember(context) {
        AmapSdkInitializer.ensureInitialized(context.applicationContext)
        true
    }

    val isMockRunning = activeMockCoordinate != null
    val activeMockGcj02 = remember(activeMockCoordinate) {
        activeMockCoordinate?.let { CoordinateTransform.wgs84ToGcj02(it.latitude, it.longitude) }
    }
    val initialCenterGcj02 = remember(activeMockGcj02, fallbackWgs84Lat, fallbackWgs84Lng) {
        activeMockGcj02 ?: CoordinateTransform.wgs84ToGcj02(fallbackWgs84Lat, fallbackWgs84Lng)
    }

    var aMapState by remember { mutableStateOf<AMap?>(null) }
    var isMapReady by remember { mutableStateOf(false) }
    var selectedGcj02 by remember(initialCenterGcj02) { mutableStateOf(initialCenterGcj02) }
    var isCameraMoving by remember { mutableStateOf(false) }
    var isSatellite by remember { mutableStateOf(false) }

    var realDeviceGcj02 by remember { mutableStateOf<LatLngPoint?>(null) }
    var isLocatingRealDevice by remember { mutableStateOf(false) }
    var locationStatusNotice by remember { mutableStateOf<String?>(null) }
    var hasUserInteracted by remember { mutableStateOf(false) }
    var hasAutoCenteredToReal by remember { mutableStateOf(false) }
    var pendingMoveToRealAfterLocate by remember { mutableStateOf(false) }

    var realLocationMarker by remember { mutableStateOf<Marker?>(null) }
    var mockLocationMarker by remember { mutableStateOf<Marker?>(null) }

    var resolvedTitle by remember { mutableStateOf<String?>(null) }
    var resolvedAddress by remember { mutableStateOf<String?>(null) }
    var isResolvingAddress by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var suppressedSearchQuery by remember { mutableStateOf<String?>(null) }
    var searchResults by remember { mutableStateOf<List<Tip>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var showSearchResults by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    var skipNextGeocode by remember { mutableStateOf(false) }

    var showFavoriteDialog by remember { mutableStateOf(false) }
    var favoriteNameInput by remember { mutableStateOf("") }

    val selectedWgs84 = remember(selectedGcj02) {
        CoordinateTransform.gcj02ToWgs84(selectedGcj02.latitude, selectedGcj02.longitude)
    }
    val matchedFavorite = remember(favorites, selectedWgs84) {
        FavoriteLocationCodec.findNearby(favorites, selectedWgs84.latitude, selectedWgs84.longitude)
    }
    val isInChina = remember(selectedGcj02) {
        !CoordinateTransform.isOutOfChina(selectedGcj02.latitude, selectedGcj02.longitude)
    }

    val deviceLocationClient = remember(context) { DeviceLocationClient(context) }
    DisposableEffect(deviceLocationClient) {
        onDispose {
            deviceLocationClient.destroy()
        }
    }

    fun moveToPoint(point: LatLngPoint, animate: Boolean = true) {
        selectedGcj02 = point
        val target = LatLng(point.latitude, point.longitude)
        runCatching {
            val update = CameraUpdateFactory.newLatLngZoom(target, DEFAULT_MAP_ZOOM)
            if (animate) {
                aMapState?.animateCamera(update)
            } else {
                aMapState?.moveCamera(update)
            }
        }
    }

    fun requestRealLocation(
        autoCenterOnSuccess: Boolean,
        forceMoveOnSuccess: Boolean,
        showErrorOnFailure: Boolean
    ) {
        isLocatingRealDevice = true
        if (showErrorOnFailure) {
            locationStatusNotice = null
        }
        deviceLocationClient.requestRealLocation(bypassMockProviders = isMockRunning) { result ->
            isLocatingRealDevice = false
            when (result) {
                is DeviceLocationResult.Success -> {
                    realDeviceGcj02 = result.gcj02Point
                    locationStatusNotice = null
                    val shouldMove = forceMoveOnSuccess ||
                        (autoCenterOnSuccess && !isMockRunning && !hasUserInteracted && !hasAutoCenteredToReal)
                    if (shouldMove) {
                        hasAutoCenteredToReal = true
                        if (aMapState != null) {
                            moveToPoint(result.gcj02Point, animate = forceMoveOnSuccess)
                        } else {
                            selectedGcj02 = result.gcj02Point
                        }
                    }
                }

                is DeviceLocationResult.Error -> {
                    Log.w(MAP_PICKER_TAG, "Real location error (${result.errorCode}): ${result.message}")
                    if (showErrorOnFailure) {
                        locationStatusNotice = if (isMockRunning) {
                            "模拟运行中未能获取真实网络位置：${result.message}"
                        } else {
                            "获取当前位置失败：${result.message}"
                        }
                    }
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val granted = fineGranted || coarseGranted || hasAnyLocationPermission(context)
        val shouldMove = pendingMoveToRealAfterLocate
        pendingMoveToRealAfterLocate = false
        if (granted) {
            requestRealLocation(
                autoCenterOnSuccess = shouldMove && !isMockRunning,
                forceMoveOnSuccess = shouldMove,
                showErrorOnFailure = shouldMove
            )
        } else if (shouldMove) {
            locationStatusNotice = "未授予定位权限，无法定位到设备真实位置"
        }
    }

    fun triggerLocateRealDevice() {
        focusManager.clearFocus()
        showSearchResults = false
        if (hasAnyLocationPermission(context)) {
            realDeviceGcj02?.let { cached ->
                hasAutoCenteredToReal = true
                moveToPoint(cached, animate = true)
            }
            requestRealLocation(
                autoCenterOnSuccess = false,
                forceMoveOnSuccess = true,
                showErrorOnFailure = true
            )
        } else {
            pendingMoveToRealAfterLocate = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        val shouldAutoCenter = !isMockRunning
        if (hasAnyLocationPermission(context)) {
            requestRealLocation(
                autoCenterOnSuccess = shouldAutoCenter,
                forceMoveOnSuccess = false,
                showErrorOnFailure = false
            )
        } else {
            pendingMoveToRealAfterLocate = shouldAutoCenter
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(locationStatusNotice) {
        if (locationStatusNotice != null) {
            delay(4000L)
            locationStatusNotice = null
        }
    }

    BackHandler(enabled = isBackEnabled) {
        when {
            showFavoriteDialog -> showFavoriteDialog = false
            showSearchResults -> {
                showSearchResults = false
                focusManager.clearFocus()
            }
            else -> onBack()
        }
    }

    LaunchedEffect(aMapState, activeMockGcj02) {
        val aMap = aMapState ?: return@LaunchedEffect
        if (activeMockGcj02 == null) {
            runCatching { mockLocationMarker?.remove() }
            mockLocationMarker = null
            return@LaunchedEffect
        }
        val latLng = LatLng(activeMockGcj02.latitude, activeMockGcj02.longitude)
        val existing = mockLocationMarker
        if (existing != null) {
            runCatching { existing.position = latLng }
        } else {
            runCatching {
                val icon = createLocationDotDescriptor(
                    context = context,
                    fillColor = MOCK_LOCATION_COLOR,
                    haloColor = MOCK_LOCATION_HALO_COLOR
                )
                mockLocationMarker = aMap.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title("当前模拟位置")
                        .icon(icon)
                        .anchor(0.5f, 0.5f)
                        .zIndex(12f)
                )
            }.onFailure { e -> Log.e(MAP_PICKER_TAG, "Failed to add mock location marker", e) }
        }
    }

    LaunchedEffect(aMapState, realDeviceGcj02) {
        val aMap = aMapState ?: return@LaunchedEffect
        val point = realDeviceGcj02 ?: return@LaunchedEffect
        val latLng = LatLng(point.latitude, point.longitude)
        val existing = realLocationMarker
        if (existing != null) {
            runCatching { existing.position = latLng }
        } else {
            runCatching {
                val icon = createLocationDotDescriptor(
                    context = context,
                    fillColor = REAL_LOCATION_COLOR,
                    haloColor = REAL_LOCATION_HALO_COLOR
                )
                realLocationMarker = aMap.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title("真实位置")
                        .icon(icon)
                        .anchor(0.5f, 0.5f)
                        .zIndex(10f)
                )
            }.onFailure { e -> Log.e(MAP_PICKER_TAG, "Failed to add real location marker", e) }
        }

        if (!isMockRunning && !hasUserInteracted && !hasAutoCenteredToReal) {
            hasAutoCenteredToReal = true
            moveToPoint(point, animate = false)
        }
    }

    val geocodeSearch = remember(context) {
        runCatching { GeocodeSearch(context.applicationContext) }
            .onFailure { e -> Log.e(MAP_PICKER_TAG, "Failed to create GeocodeSearch", e) }
            .getOrNull()
    }
    val geocodeRequestCounter = remember { AtomicLong(0L) }
    val latestGeocodePoint = remember { AtomicReference<LatLonPoint?>(null) }

    DisposableEffect(geocodeSearch) {
        geocodeSearch?.setOnGeocodeSearchListener(object : GeocodeSearch.OnGeocodeSearchListener {
            override fun onRegeocodeSearched(result: RegeocodeResult?, rCode: Int) {
                val expected = latestGeocodePoint.get() ?: return
                val actual = result?.regeocodeQuery?.point
                if (actual != null && (abs(actual.latitude - expected.latitude) > 1e-6 ||
                        abs(actual.longitude - expected.longitude) > 1e-6)
                ) {
                    return
                }
                isResolvingAddress = false
                if (rCode == AMapException.CODE_AMAP_SUCCESS && result?.regeocodeAddress != null) {
                    val addr = result.regeocodeAddress
                    val title = addr.pois?.firstOrNull()?.title?.takeIf { it.isNotBlank() }
                        ?: addr.aois?.firstOrNull()?.aoiName?.takeIf { it.isNotBlank() }
                        ?: addr.building?.takeIf { it.isNotBlank() }
                        ?: addr.neighborhood?.takeIf { it.isNotBlank() }
                    val formatted = addr.formatAddress?.takeIf { it.isNotBlank() }
                    resolvedTitle = title
                    resolvedAddress = formatted
                } else {
                    resolvedTitle = null
                    resolvedAddress = "未能解析详细地址，可直接拾取坐标"
                }
            }

            override fun onGeocodeSearched(result: GeocodeResult?, rCode: Int) = Unit
        })
        onDispose {
            latestGeocodePoint.set(null)
            geocodeSearch?.setOnGeocodeSearchListener(null)
        }
    }

    LaunchedEffect(selectedGcj02, geocodeSearch) {
        if (geocodeSearch == null) return@LaunchedEffect
        if (skipNextGeocode) {
            skipNextGeocode = false
            return@LaunchedEffect
        }
        delay(300L)
        val requestId = geocodeRequestCounter.incrementAndGet()
        val point = LatLonPoint(selectedGcj02.latitude, selectedGcj02.longitude)
        latestGeocodePoint.set(point)
        isResolvingAddress = true
        runCatching {
            val query = RegeocodeQuery(
                point,
                200f,
                GeocodeSearch.AMAP
            )
            geocodeSearch.getFromLocationAsyn(query)
        }.onFailure { e ->
            if (geocodeRequestCounter.get() == requestId) {
                isResolvingAddress = false
                resolvedTitle = null
                resolvedAddress = "未能解析详细地址，可直接拾取坐标"
            }
            Log.e(MAP_PICKER_TAG, "Reverse geocode request failed", e)
        }
    }

    val searchRequestCounter = remember { AtomicLong(0L) }

    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            searchRequestCounter.incrementAndGet()
            searchResults = emptyList()
            searchError = null
            isSearching = false
            showSearchResults = false
            suppressedSearchQuery = null
            return@LaunchedEffect
        }

        if (suppressedSearchQuery != null && suppressedSearchQuery == trimmed) {
            suppressedSearchQuery = null
            return@LaunchedEffect
        }

        delay(350L)
        val requestId = searchRequestCounter.incrementAndGet()
        isSearching = true
        searchError = null
        showSearchResults = true

        runCatching {
            val query = InputtipsQuery(trimmed, "")
            val inputtips = Inputtips(context.applicationContext, query)
            inputtips.setInputtipsListener { tipList, rCode ->
                if (searchRequestCounter.get() != requestId) return@setInputtipsListener
                isSearching = false
                if (rCode == AMapException.CODE_AMAP_SUCCESS) {
                    searchResults = tipList.orEmpty().filter { it.point != null }
                    searchError = null
                    showSearchResults = true
                } else {
                    searchResults = emptyList()
                    searchError = "搜索失败（错误码：$rCode）"
                    showSearchResults = true
                }
            }
            inputtips.requestInputtipsAsyn()
        }.onFailure { e ->
            if (searchRequestCounter.get() == requestId) {
                isSearching = false
                searchResults = emptyList()
                searchError = "搜索服务异常：${e.localizedMessage ?: e.javaClass.simpleName}"
                showSearchResults = true
            }
            Log.e(MAP_PICKER_TAG, "Inputtips request failed", e)
        }
    }

    val pinLiftOffset by animateDpAsState(
        targetValue = if (isCameraMoving) (-6).dp else 0.dp,
        label = "pinLiftOffset"
    )
    val colors = MaterialTheme.vortexColors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        if (shouldRenderMap) {
            AmapCanvasHost(
                isMockRunning = isMockRunning,
                isSatellite = isSatellite,
                initialCenterGcj02 = initialCenterGcj02,
                realDeviceGcj02 = realDeviceGcj02,
                hasUserInteracted = hasUserInteracted,
                onMarkAutoCenteredToReal = { hasAutoCenteredToReal = true },
                onMarkUserInteracted = { hasUserInteracted = true },
                onCameraMovingChange = { isCameraMoving = it },
                onSelectedGcj02Change = { selectedGcj02 = it },
                onMapClickDismissUi = {
                    focusManager.clearFocus()
                    showSearchResults = false
                },
                onMapReady = { aMap ->
                    aMapState = aMap
                    isMapReady = true
                },
                onMapDisposed = {
                    runCatching {
                        realLocationMarker?.remove()
                        mockLocationMarker?.remove()
                    }
                    realLocationMarker = null
                    mockLocationMarker = null
                    aMapState = null
                    isMapReady = false
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        AnimatedVisibility(
            visible = !isMapReady,
            enter = EnterTransition.None,
            exit = fadeOut(animationSpec = tween(durationMillis = 260)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas)
            )
        }

        // Center ground dot + pin whose tip aligns precisely with the map center
        Box(modifier = Modifier.align(Alignment.Center)) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colors.brandBlue.copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(colors.brandBlue)
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_mock_location),
                contentDescription = "中心选点标记",
                tint = colors.brandBlue,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(42.dp)
                    .offset { IntOffset(0, ((-20).dp + pinLiftOffset).roundToPx()) }
            )
        }

        // Top floating search bar + quick-jump chips + dropdown results
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.borderSubtle),
                shadowElevation = 4.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back),
                            contentDescription = "返回",
                            tint = colors.textPrimary
                        )
                    }

                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "搜索地点、POI 或地标",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { newValue ->
                                searchQuery = newValue
                                suppressedSearchQuery = null
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(colors.brandBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { focusManager.clearFocus() }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (isSearching) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.brandBlue,
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .size(18.dp)
                        )
                    } else if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                suppressedSearchQuery = null
                                searchResults = emptyList()
                                searchError = null
                                showSearchResults = false
                            }
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_close),
                                contentDescription = "清除搜索",
                                tint = colors.textSecondary
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }
            }

            if (isMockRunning && !showSearchResults) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    activeMockGcj02?.let { mockPoint ->
                        Surface(
                            onClick = {
                                hasUserInteracted = true
                                moveToPoint(mockPoint, animate = true)
                            },
                            shape = CircleShape,
                            color = colors.cardSurface,
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            shadowElevation = 3.dp,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VortexStatusDot(
                                    color = androidx.compose.ui.graphics.Color(MOCK_LOCATION_COLOR),
                                    size = 8.dp
                                )
                                Text(
                                    text = "模拟位置",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            hasUserInteracted = true
                            val realPoint = realDeviceGcj02
                            if (realPoint != null) {
                                moveToPoint(realPoint, animate = true)
                            } else {
                                triggerLocateRealDevice()
                            }
                        },
                        shape = CircleShape,
                        color = colors.cardSurface,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        shadowElevation = 3.dp,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLocatingRealDevice) {
                                CircularProgressIndicator(
                                    strokeWidth = 1.5.dp,
                                    color = colors.brandBlue,
                                    modifier = Modifier.size(10.dp)
                                )
                            } else {
                                VortexStatusDot(
                                    color = androidx.compose.ui.graphics.Color(REAL_LOCATION_COLOR),
                                    size = 8.dp
                                )
                            }
                            Text(
                                text = when {
                                    isLocatingRealDevice -> "真实位置…"
                                    realDeviceGcj02 != null -> "真实位置"
                                    else -> "真实位置(重试)"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            if (!isMapReady) {
                Surface(
                    shape = CircleShape,
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    shadowElevation = 4.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.brandBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "正在加载地图…",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            locationStatusNotice?.let { notice ->
                Surface(
                    shape = CircleShape,
                    color = colors.darkPill,
                    shadowElevation = 4.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onDarkPill,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }

            if (showSearchResults && (isSearching || searchError != null || searchResults.isNotEmpty() || searchQuery.isNotBlank())) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    shadowElevation = 8.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    when {
                        searchError != null -> {
                            Text(
                                text = searchError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.statusRed,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        isSearching && searchResults.isEmpty() -> {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = colors.brandBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "正在搜索地点…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        searchResults.isEmpty() -> {
                            Text(
                                text = "未找到匹配地点，可换个关键词或直接拖动地图选点",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        else -> {
                            LazyColumn {
                                itemsIndexed(searchResults) { index, tip ->
                                    val subText = listOfNotNull(tip.district, tip.address)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val p = tip.point ?: return@clickable
                                                hasUserInteracted = true
                                                focusManager.clearFocus()
                                                showSearchResults = false
                                                val tipName = tip.name.orEmpty()
                                                suppressedSearchQuery = tipName.trim()
                                                searchQuery = tipName
                                                skipNextGeocode = true
                                                val target = LatLngPoint(p.latitude, p.longitude)
                                                selectedGcj02 = target
                                                resolvedTitle = tipName.takeIf { it.isNotBlank() }
                                                resolvedAddress = subText.takeIf { it.isNotBlank() }
                                                runCatching {
                                                    aMapState?.animateCamera(
                                                        CameraUpdateFactory.newLatLngZoom(
                                                            LatLng(p.latitude, p.longitude),
                                                            DEFAULT_MAP_ZOOM
                                                        )
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VortexIconTile(
                                            iconRes = R.drawable.ic_mock_location,
                                            contentDescription = null,
                                            containerColor = colors.pillSurface,
                                            iconTint = colors.textSecondary,
                                            size = 34.dp,
                                            iconSize = 17.dp,
                                            cornerRadius = 10.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tip.name.orEmpty(),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (subText.isNotBlank()) {
                                                Text(
                                                    text = subText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (index < searchResults.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 60.dp, end = 14.dp),
                                            thickness = 0.75.dp,
                                            color = colors.dividerHairline
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right-side map controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSatellite) colors.brandBlueSoft else colors.cardSurface,
                border = BorderStroke(
                    1.dp,
                    if (isSatellite) colors.brandBlue.copy(alpha = 0.3f) else colors.borderSubtle
                ),
                shadowElevation = 4.dp,
                tonalElevation = 0.dp
            ) {
                IconButton(
                    onClick = {
                        val nextSatellite = !isSatellite
                        isSatellite = nextSatellite
                        runCatching {
                            aMapState?.mapType = if (nextSatellite) {
                                AMap.MAP_TYPE_SATELLITE
                            } else {
                                AMap.MAP_TYPE_NORMAL
                            }
                        }
                    }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_layers),
                        contentDescription = if (isSatellite) "切换标准地图" else "切换卫星地图",
                        tint = if (isSatellite) colors.brandBlue else colors.textPrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.borderSubtle),
                shadowElevation = 4.dp,
                tonalElevation = 0.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = {
                            runCatching {
                                aMapState?.animateCamera(CameraUpdateFactory.zoomIn())
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_add),
                            contentDescription = "放大",
                            tint = colors.textPrimary
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.width(28.dp),
                        thickness = 0.75.dp,
                        color = colors.dividerHairline
                    )
                    IconButton(
                        onClick = {
                            runCatching {
                                aMapState?.animateCamera(CameraUpdateFactory.zoomOut())
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_remove),
                            contentDescription = "缩小",
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.borderSubtle),
                shadowElevation = 4.dp,
                tonalElevation = 0.dp
            ) {
                IconButton(
                    onClick = {
                        hasUserInteracted = true
                        triggerLocateRealDevice()
                    }
                ) {
                    if (isLocatingRealDevice) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = colors.brandBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_center_focus),
                            contentDescription = "定位到真实位置",
                            tint = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Bottom floating selection sheet card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.borderSubtle),
            shadowElevation = 8.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Subtle drag handle pill
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 32.dp, height = 3.5.dp)
                        .clip(CircleShape)
                        .background(colors.borderSubtle)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resolvedTitle ?: "拖动地图或点击位置选点",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isResolvingAddress) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = colors.brandBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (!resolvedAddress.isNullOrBlank()) {
                            Text(
                                text = resolvedAddress ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    VortexCircleIconButton(
                        iconRes = if (matchedFavorite != null) {
                            R.drawable.ic_star
                        } else {
                            R.drawable.ic_star_border
                        },
                        contentDescription = if (matchedFavorite != null) "取消收藏" else "收藏当前位置",
                        onClick = {
                            if (matchedFavorite != null) {
                                onRemoveFavorite(matchedFavorite.id)
                                locationStatusNotice = "已取消收藏：${matchedFavorite.name}"
                            } else {
                                favoriteNameInput = resolvedTitle?.takeIf { it.isNotBlank() }
                                    ?: resolvedAddress?.takeIf {
                                        it.isNotBlank() && !it.startsWith("未能解析")
                                    }
                                    ?: "收藏点 ${CoordinateParser.formatCoordinate(selectedWgs84.latitude)}, " +
                                        CoordinateParser.formatCoordinate(selectedWgs84.longitude)
                                showFavoriteDialog = true
                            }
                        },
                        size = 40.dp,
                        iconSize = 20.dp,
                        containerColor = if (matchedFavorite != null) {
                            colors.statusAmberSoft
                        } else {
                            colors.cardSurface
                        },
                        borderColor = if (matchedFavorite != null) {
                            androidx.compose.ui.graphics.Color(0xFFF59E0B).copy(alpha = 0.35f)
                        } else {
                            colors.borderSubtle
                        },
                        iconTint = if (matchedFavorite != null) {
                            androidx.compose.ui.graphics.Color(0xFFF59E0B)
                        } else {
                            colors.textSecondary
                        }
                    )
                }

                // Coordinate summary card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.pillSurface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.brandBlueSoft
                            ) {
                                Text(
                                    text = "WGS-84",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp
                                    ),
                                    color = colors.brandBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${CoordinateParser.formatCoordinate(selectedWgs84.latitude)}, " +
                                    CoordinateParser.formatCoordinate(selectedWgs84.longitude),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isInChina) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = colors.cardSurface
                                    ) {
                                        Text(
                                            text = "GCJ-02",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp
                                            ),
                                            color = colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${CoordinateParser.formatCoordinate(selectedGcj02.latitude)}, " +
                                            CoordinateParser.formatCoordinate(selectedGcj02.longitude),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "已纠偏",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp
                                    ),
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VortexSecondaryPillButton(
                        text = "仅填入坐标",
                        onClick = {
                            onConfirmPick(selectedWgs84.latitude, selectedWgs84.longitude, false)
                        },
                        height = 48.dp,
                        modifier = Modifier.weight(1f)
                    )
                    VortexPrimaryPillButton(
                        text = if (isMockRunning) "拾取并更新模拟" else "拾取并模拟",
                        onClick = {
                            onConfirmPick(selectedWgs84.latitude, selectedWgs84.longitude, true)
                        },
                        height = 48.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (showFavoriteDialog) {
            val validAddress = resolvedAddress
                ?.takeIf { it.isNotBlank() && !it.startsWith("未能解析") }
                .orEmpty()
            AlertDialog(
                onDismissRequest = { showFavoriteDialog = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = colors.cardSurface,
                tonalElevation = 0.dp,
                title = {
                    Text(
                        text = "收藏位置",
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
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (validAddress.isNotBlank()) {
                            Text(
                                text = validAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.pillSurface,
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "WGS-84：${CoordinateParser.formatCoordinate(selectedWgs84.latitude)}, " +
                                    CoordinateParser.formatCoordinate(selectedWgs84.longitude),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                },
                dismissButton = {
                    VortexSecondaryPillButton(
                        text = "取消",
                        onClick = { showFavoriteDialog = false },
                        height = 42.dp
                    )
                },
                confirmButton = {
                    VortexPrimaryPillButton(
                        text = "保存收藏",
                        enabled = favoriteNameInput.isNotBlank(),
                        height = 42.dp,
                        onClick = {
                            val trimmedName = favoriteNameInput.trim()
                            onAddFavorite(
                                trimmedName,
                                validAddress,
                                selectedWgs84.latitude,
                                selectedWgs84.longitude
                            )
                            showFavoriteDialog = false
                            locationStatusNotice = "已收藏：$trimmedName"
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun AmapCanvasHost(
    isMockRunning: Boolean,
    isSatellite: Boolean,
    initialCenterGcj02: LatLngPoint,
    realDeviceGcj02: LatLngPoint?,
    hasUserInteracted: Boolean,
    onMarkAutoCenteredToReal: () -> Unit,
    onMarkUserInteracted: () -> Unit,
    onCameraMovingChange: (Boolean) -> Unit,
    onSelectedGcj02Change: (LatLngPoint) -> Unit,
    onMapClickDismissUi: () -> Unit,
    onMapReady: (AMap) -> Unit,
    onMapDisposed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentIsMockRunning by rememberUpdatedState(isMockRunning)
    val currentIsSatellite by rememberUpdatedState(isSatellite)
    val currentInitialCenter by rememberUpdatedState(initialCenterGcj02)
    val currentRealDeviceGcj02 by rememberUpdatedState(realDeviceGcj02)
    val currentHasUserInteracted by rememberUpdatedState(hasUserInteracted)
    val currentOnMarkAutoCenteredToReal by rememberUpdatedState(onMarkAutoCenteredToReal)
    val currentOnMarkUserInteracted by rememberUpdatedState(onMarkUserInteracted)
    val currentOnCameraMovingChange by rememberUpdatedState(onCameraMovingChange)
    val currentOnSelectedGcj02Change by rememberUpdatedState(onSelectedGcj02Change)
    val currentOnMapClickDismissUi by rememberUpdatedState(onMapClickDismissUi)
    val currentOnMapReady by rememberUpdatedState(onMapReady)
    val currentOnMapDisposed by rememberUpdatedState(onMapDisposed)

    val mapView = remember(context) {
        MapView(context).apply {
            onCreate(null)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var disposed = false
        var localAMap: AMap? = null

        val observer = LifecycleEventObserver { _, event ->
            if (disposed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        mapView.getMapAsyn { aMap ->
            if (disposed || aMap == null) return@getMapAsyn
            localAMap = aMap

            runCatching {
                aMap.mapType = if (currentIsSatellite) {
                    AMap.MAP_TYPE_SATELLITE
                } else {
                    AMap.MAP_TYPE_NORMAL
                }
                aMap.uiSettings?.apply {
                    isScrollGesturesEnabled = true
                    isZoomGesturesEnabled = true
                }
                val realPoint = currentRealDeviceGcj02
                val startTarget = if (!currentIsMockRunning && realPoint != null && !currentHasUserInteracted) {
                    currentOnMarkAutoCenteredToReal()
                    realPoint
                } else {
                    currentInitialCenter
                }
                currentOnSelectedGcj02Change(startTarget)
                aMap.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(startTarget.latitude, startTarget.longitude),
                        DEFAULT_MAP_ZOOM
                    )
                )
            }.onFailure { e -> Log.e(MAP_PICKER_TAG, "Failed to initialize map camera", e) }

            aMap.setOnMapTouchListener {
                if (!disposed) {
                    currentOnMarkUserInteracted()
                }
            }

            aMap.setOnCameraChangeListener(object : AMap.OnCameraChangeListener {
                override fun onCameraChange(position: CameraPosition?) {
                    if (!disposed) {
                        currentOnCameraMovingChange(true)
                    }
                }

                override fun onCameraChangeFinish(position: CameraPosition?) {
                    if (disposed) return
                    currentOnCameraMovingChange(false)
                    val target = position?.target ?: return
                    currentOnSelectedGcj02Change(LatLngPoint(target.latitude, target.longitude))
                }
            })

            aMap.setOnMapClickListener { latLng ->
                if (disposed || latLng == null) return@setOnMapClickListener
                currentOnMarkUserInteracted()
                currentOnMapClickDismissUi()
                currentOnSelectedGcj02Change(LatLngPoint(latLng.latitude, latLng.longitude))
                runCatching {
                    aMap.animateCamera(CameraUpdateFactory.newLatLng(latLng))
                }
            }

            currentOnMapReady(aMap)
        }

        onDispose {
            disposed = true
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                localAMap?.setOnMapTouchListener(null)
                localAMap?.setOnMapClickListener(null)
                localAMap?.setOnCameraChangeListener(null)
            }
            currentOnMapDisposed()
            localAMap = null
            runCatching { mapView.onPause() }
            runCatching { mapView.onDestroy() }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}
