package cn.yzdoit.vortex.mock

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double
)

object CoordinateTransform {
    private const val AXIS = 6378245.0
    private const val ECCENTRICITY_SQ = 0.00669342162296594323

    fun isOutOfChina(latitude: Double, longitude: Double): Boolean {
        return longitude < 72.004 ||
            longitude > 137.8347 ||
            latitude < 0.8293 ||
            latitude > 55.8271
    }

    fun wgs84ToGcj02(latitude: Double, longitude: Double): LatLngPoint {
        if (isOutOfChina(latitude, longitude)) {
            return LatLngPoint(latitude, longitude)
        }
        val (dLat, dLng) = delta(latitude, longitude)
        return LatLngPoint(latitude + dLat, longitude + dLng)
    }

    fun gcj02ToWgs84(latitude: Double, longitude: Double): LatLngPoint {
        if (isOutOfChina(latitude, longitude)) {
            return LatLngPoint(latitude, longitude)
        }
        var wgsLat = latitude
        var wgsLng = longitude
        repeat(10) {
            val mapped = wgs84ToGcj02(wgsLat, wgsLng)
            val dLat = mapped.latitude - latitude
            val dLng = mapped.longitude - longitude
            wgsLat -= dLat
            wgsLng -= dLng
            if (abs(dLat) < 1e-9 && abs(dLng) < 1e-9) {
                return LatLngPoint(wgsLat, wgsLng)
            }
        }
        return LatLngPoint(wgsLat, wgsLng)
    }

    private fun delta(latitude: Double, longitude: Double): Pair<Double, Double> {
        var dLat = transformLat(longitude - 105.0, latitude - 35.0)
        var dLng = transformLng(longitude - 105.0, latitude - 35.0)
        val radLat = latitude / 180.0 * PI
        var magic = sin(radLat)
        magic = 1.0 - ECCENTRICITY_SQ * magic * magic
        val sqrtMagic = sqrt(magic)
        dLat = (dLat * 180.0) / ((AXIS * (1.0 - ECCENTRICITY_SQ)) / (magic * sqrtMagic) * PI)
        dLng = (dLng * 180.0) / (AXIS / sqrtMagic * cos(radLat) * PI)
        return dLat to dLng
    }

    private fun transformLat(x: Double, y: Double): Double {
        var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(y * PI) + 40.0 * sin(y / 3.0 * PI)) * 2.0 / 3.0
        ret += (160.0 * sin(y / 12.0 * PI) + 320.0 * sin(y * PI / 30.0)) * 2.0 / 3.0
        return ret
    }

    private fun transformLng(x: Double, y: Double): Double {
        var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
        ret += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        ret += (20.0 * sin(x * PI) + 40.0 * sin(x / 3.0 * PI)) * 2.0 / 3.0
        ret += (150.0 * sin(x / 12.0 * PI) + 300.0 * sin(x / 30.0 * PI)) * 2.0 / 3.0
        return ret
    }
}
