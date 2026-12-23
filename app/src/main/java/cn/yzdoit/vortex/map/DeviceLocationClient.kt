package cn.yzdoit.vortex.map

import android.content.Context
import android.util.Log
import cn.yzdoit.vortex.mock.CoordinateTransform
import cn.yzdoit.vortex.mock.LatLngPoint
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import java.util.concurrent.atomic.AtomicBoolean

sealed interface DeviceLocationResult {
    data class Success(val gcj02Point: LatLngPoint, val accuracyMeters: Float) : DeviceLocationResult
    data class Error(val errorCode: Int, val message: String) : DeviceLocationResult
}

class DeviceLocationClient(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var client: AMapLocationClient? = null

    @Volatile
    private var destroyed = false

    fun requestRealLocation(
        bypassMockProviders: Boolean,
        onResult: (DeviceLocationResult) -> Unit
    ) {
        if (destroyed) return
        AmapSdkInitializer.ensureInitialized(appContext)

        releaseCurrentClient()

        val locClient = try {
            AMapLocationClient(appContext)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create AMapLocationClient", e)
            onResult(DeviceLocationResult.Error(-3, e.localizedMessage ?: "定位初始化失败"))
            return
        }

        val option = AMapLocationClientOption().apply {
            isOnceLocation = true
            isNeedAddress = false
            isMockEnable = false
            isLocationCacheEnable = false
            httpTimeOut = HTTP_TIMEOUT_MS
            if (bypassMockProviders) {
                locationMode = AMapLocationClientOption.AMapLocationMode.Battery_Saving
                isSysNetworkLocEnable = false
                isLBSLocationEnable = true
            } else {
                locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                isGpsFirst = false
            }
        }

        val delivered = AtomicBoolean(false)
        locClient.setLocationOption(option)
        locClient.setLocationListener { location ->
            if (destroyed || client !== locClient) return@setLocationListener
            if (!delivered.compareAndSet(false, true)) return@setLocationListener
            runCatching { locClient.stopLocation() }

            val result = when {
                location == null -> {
                    DeviceLocationResult.Error(-1, "未获取到定位结果")
                }

                location.errorCode != AMapLocation.LOCATION_SUCCESS -> {
                    val info = location.errorInfo?.takeIf { it.isNotBlank() }
                        ?: "定位失败（错误码：${location.errorCode}）"
                    DeviceLocationResult.Error(location.errorCode, info)
                }

                location.isMock -> {
                    DeviceLocationResult.Error(
                        AMapLocation.ERROR_CODE_FAILURE_SIMULATION_LOCATION,
                        "系统返回了模拟位置，未能获取真实物理位置"
                    )
                }

                location.latitude == 0.0 && location.longitude == 0.0 -> {
                    DeviceLocationResult.Error(-2, "获取到无效的零坐标")
                }

                else -> {
                    val gcjPoint = if (location.coordType == AMapLocation.COORD_TYPE_WGS84) {
                        CoordinateTransform.wgs84ToGcj02(location.latitude, location.longitude)
                    } else {
                        LatLngPoint(location.latitude, location.longitude)
                    }
                    DeviceLocationResult.Success(gcjPoint, location.accuracy)
                }
            }
            onResult(result)
        }

        client = locClient
        runCatching {
            locClient.startLocation()
        }.onFailure { e ->
            Log.e(TAG, "Failed to start AMapLocationClient", e)
            if (delivered.compareAndSet(false, true)) {
                onResult(DeviceLocationResult.Error(-3, e.localizedMessage ?: "定位启动失败"))
            }
        }
    }

    fun destroy() {
        destroyed = true
        releaseCurrentClient()
    }

    private fun releaseCurrentClient() {
        val current = client
        client = null
        if (current != null) {
            runCatching { current.stopLocation() }
            runCatching { current.onDestroy() }
        }
    }

    companion object {
        private const val TAG = "DeviceLocationClient"
        private const val HTTP_TIMEOUT_MS = 10_000L
    }
}
