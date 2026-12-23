package cn.yzdoit.vortex.mock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import cn.yzdoit.vortex.MainActivity
import cn.yzdoit.vortex.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MockLocationService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var engine: MockLocationEngine
    private lateinit var notificationManager: NotificationManager

    @Volatile
    private var currentCoordinate: GeoCoordinate? = null
    private var activeProviders: List<String> = emptyList()
    private var injectionJob: Job? = null
    private var injectedCount: Long = 0L
    private var stopErrorMessage: String? = null

    override fun onCreate() {
        super.onCreate()
        engine = MockLocationEngine(applicationContext)
        notificationManager = getSystemService(NotificationManager::class.java)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopErrorMessage = null
            stopSelf()
            return START_NOT_STICKY
        }

        val coordinate = extractCoordinate(intent)
        if (coordinate == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notification = buildNotification(coordinate)
        try {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } catch (_: SecurityException) {
            stopErrorMessage = "缺少定位权限，无法启动后台模拟定位服务"
            stopSelf()
            return START_NOT_STICKY
        }

        currentCoordinate = coordinate
        stopErrorMessage = null

        if (activeProviders.isEmpty()) {
            try {
                activeProviders = engine.setupProviders()
            } catch (_: SecurityException) {
                stopErrorMessage = MOCK_PERMISSION_ERROR
                stopSelf()
                return START_NOT_STICKY
            } catch (e: Exception) {
                stopErrorMessage = "初始化模拟定位失败：${e.localizedMessage ?: e.javaClass.simpleName}"
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (!pushOnce(coordinate)) {
            stopSelf()
            return START_NOT_STICKY
        }
        notificationManager.notify(NOTIFICATION_ID, buildNotification(coordinate))

        if (injectionJob?.isActive != true) {
            injectionJob = serviceScope.launch {
                while (isActive) {
                    delay(INJECTION_INTERVAL_MS)
                    val latest = currentCoordinate ?: continue
                    if (!pushOnce(latest)) {
                        stopSelf()
                        break
                    }
                }
            }
        }

        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        injectionJob?.cancel()
        injectionJob = null
        serviceScope.cancel()

        if (activeProviders.isNotEmpty()) {
            engine.teardownProviders(activeProviders)
            activeProviders = emptyList()
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        MockLocationRepository.markStopped(stopErrorMessage)
        super.onDestroy()
    }

    private fun pushOnce(coordinate: GeoCoordinate): Boolean {
        return try {
            engine.pushLocation(coordinate, activeProviders)
            val now = System.currentTimeMillis()
            injectedCount += 1
            MockLocationRepository.markRunning(
                coordinate = coordinate,
                providers = activeProviders,
                injectedCount = injectedCount,
                timestampMillis = now
            )
            true
        } catch (_: SecurityException) {
            stopErrorMessage = MOCK_PERMISSION_ERROR
            false
        } catch (e: IllegalArgumentException) {
            stopErrorMessage = "模拟位置注入失败：${e.localizedMessage ?: "提供器异常"}"
            false
        }
    }

    private fun extractCoordinate(intent: Intent?): GeoCoordinate? {
        if (intent == null) return null
        if (!intent.hasExtra(EXTRA_LATITUDE) || !intent.hasExtra(EXTRA_LONGITUDE)) return null
        val lat = intent.getDoubleExtra(EXTRA_LATITUDE, Double.NaN)
        val lng = intent.getDoubleExtra(EXTRA_LONGITUDE, Double.NaN)
        val alt = intent.getDoubleExtra(EXTRA_ALTITUDE, 0.0)
        val acc = intent.getFloatExtra(EXTRA_ACCURACY, 3.0f)
        if (!lat.isFinite() || !lng.isFinite() || !alt.isFinite() || !acc.isFinite()) return null
        return GeoCoordinate(
            latitude = lat,
            longitude = lng,
            altitude = alt,
            accuracy = acc
        )
    }

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "位置模拟服务",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "用于持续向系统注入模拟 GPS 坐标"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(coordinate: GeoCoordinate): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, MockLocationService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val coordText = "${CoordinateParser.formatCoordinate(coordinate.latitude)}, " +
            CoordinateParser.formatCoordinate(coordinate.longitude)

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mock_location)
            .setContentTitle("正在模拟位置")
            .setContentText(coordText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "停止模拟", stopPendingIntent)
            .build()
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "cn.yzdoit.vortex.action.START_OR_UPDATE_MOCK"
        const val ACTION_STOP = "cn.yzdoit.vortex.action.STOP_MOCK"

        const val EXTRA_LATITUDE = "extra_latitude"
        const val EXTRA_LONGITUDE = "extra_longitude"
        const val EXTRA_ALTITUDE = "extra_altitude"
        const val EXTRA_ACCURACY = "extra_accuracy"

        const val NOTIFICATION_CHANNEL_ID = "vortex_mock_location"
        const val NOTIFICATION_ID = 1001

        private const val INJECTION_INTERVAL_MS = 1000L
        private const val MOCK_PERMISSION_ERROR =
            "未获得模拟位置权限：请在「开发者选项 -> 选择模拟位置信息应用」中选择 Vortex"

        fun startOrUpdate(context: Context, coordinate: GeoCoordinate) {
            val intent = Intent(context, MockLocationService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_LATITUDE, coordinate.latitude)
                putExtra(EXTRA_LONGITUDE, coordinate.longitude)
                putExtra(EXTRA_ALTITUDE, coordinate.altitude)
                putExtra(EXTRA_ACCURACY, coordinate.accuracy)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MockLocationService::class.java)
            context.stopService(intent)
        }
    }
}
