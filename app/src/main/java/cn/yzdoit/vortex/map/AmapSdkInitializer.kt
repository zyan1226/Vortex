package cn.yzdoit.vortex.map

import android.content.Context
import android.util.Log
import cn.yzdoit.vortex.BuildConfig
import com.amap.api.location.AMapLocationClient
import com.amap.api.maps.ExceptionLogger
import com.amap.api.maps.MapsInitializer
import com.amap.api.services.core.ServiceSettings

object AmapSdkInitializer {
    private const val TAG = "AmapSdk"

    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appContext = context.applicationContext
            val amapApiKey = BuildConfig.AMAP_API_KEY
            if (amapApiKey.isBlank()) {
                Log.w(TAG, "AMAP_API_KEY is empty. Configure AMAP_API_KEY in secrets.properties.")
            }

            runCatching {
                ServiceSettings.updatePrivacyShow(appContext, true, true)
                ServiceSettings.updatePrivacyAgree(appContext, true)
            }.onFailure { e -> Log.e(TAG, "Failed to update ServiceSettings privacy", e) }

            runCatching {
                AMapLocationClient.updatePrivacyShow(appContext, true, true)
                AMapLocationClient.updatePrivacyAgree(appContext, true)
            }.onFailure { e -> Log.e(TAG, "Failed to update AMapLocationClient privacy", e) }

            runCatching {
                if (amapApiKey.isNotBlank()) {
                    MapsInitializer.setApiKey(amapApiKey)
                }
                MapsInitializer.setProtocol(MapsInitializer.HTTPS)
                MapsInitializer.setExceptionLogger(object : ExceptionLogger {
                    override fun onException(throwable: Throwable?) {
                        Log.e(TAG, "AMap exception", throwable)
                    }

                    override fun onDownloaderException(errorCode: Int, statusCode: Int) {
                        Log.e(TAG, "AMap downloader exception: errorCode=$errorCode, statusCode=$statusCode")
                    }
                })
            }.onFailure { e -> Log.e(TAG, "Failed to configure MapsInitializer", e) }

            runCatching {
                ServiceSettings.getInstance().apply {
                    if (amapApiKey.isNotBlank()) {
                        setApiKey(amapApiKey)
                    }
                    setProtocol(ServiceSettings.HTTPS)
                }
            }.onFailure { e -> Log.e(TAG, "Failed to configure ServiceSettings", e) }

            if (amapApiKey.isNotBlank()) {
                runCatching {
                    AMapLocationClient.setApiKey(amapApiKey)
                }.onFailure { e -> Log.e(TAG, "Failed to set AMapLocationClient API key", e) }
            }

            initialized = true
        }
    }
}
