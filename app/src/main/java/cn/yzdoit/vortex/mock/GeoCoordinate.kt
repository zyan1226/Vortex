package cn.yzdoit.vortex.mock

import java.util.Locale

data class GeoCoordinate(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val accuracy: Float = 3.0f
)

sealed interface CoordinateParseResult {
    data class Success(val coordinate: GeoCoordinate) : CoordinateParseResult

    data class Error(
        val latitudeError: String? = null,
        val longitudeError: String? = null,
        val altitudeError: String? = null,
        val accuracyError: String? = null
    ) : CoordinateParseResult
}

object CoordinateParser {
    private val pairSplitRegex = Regex("[,，\\s]+")

    fun parse(
        latInput: String,
        lngInput: String,
        altitudeInput: String = "",
        accuracyInput: String = ""
    ): CoordinateParseResult {
        val latText = latInput.trim()
        val lngText = lngInput.trim()
        val altText = altitudeInput.trim()
        val accText = accuracyInput.trim()

        var latError: String? = null
        var lngError: String? = null
        var altError: String? = null
        var accError: String? = null

        val latitude = latText.toDoubleOrNull()
        when {
            latText.isEmpty() -> latError = "请输入纬度"
            latitude == null || !latitude.isFinite() -> latError = "纬度格式无效"
            latitude < -90.0 || latitude > 90.0 -> latError = "纬度范围需在 -90 到 90 之间"
        }

        val longitude = lngText.toDoubleOrNull()
        when {
            lngText.isEmpty() -> lngError = "请输入经度"
            longitude == null || !longitude.isFinite() -> lngError = "经度格式无效"
            longitude < -180.0 || longitude > 180.0 -> lngError = "经度范围需在 -180 到 180 之间"
        }

        val altitude = if (altText.isEmpty()) {
            0.0
        } else {
            val parsed = altText.toDoubleOrNull()
            when {
                parsed == null || !parsed.isFinite() -> {
                    altError = "海拔格式无效"
                    0.0
                }
                parsed < -1000.0 || parsed > 100000.0 -> {
                    altError = "海拔范围需在 -1000 到 100000 之间"
                    0.0
                }
                else -> parsed
            }
        }

        val accuracy = if (accText.isEmpty()) {
            3.0f
        } else {
            val parsed = accText.toFloatOrNull()
            when {
                parsed == null || !parsed.isFinite() -> {
                    accError = "精度格式无效"
                    3.0f
                }
                parsed < 0.1f || parsed > 10000.0f -> {
                    accError = "精度范围需在 0.1 到 10000 之间"
                    3.0f
                }
                else -> parsed
            }
        }

        return if (latError != null || lngError != null || altError != null || accError != null) {
            CoordinateParseResult.Error(
                latitudeError = latError,
                longitudeError = lngError,
                altitudeError = altError,
                accuracyError = accError
            )
        } else {
            CoordinateParseResult.Success(
                GeoCoordinate(
                    latitude = latitude!!,
                    longitude = longitude!!,
                    altitude = altitude,
                    accuracy = accuracy
                )
            )
        }
    }

    fun trySplitCoordinatePair(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (!trimmed.contains(pairSplitRegex)) return null
        val parts = trimmed.split(pairSplitRegex).filter { it.isNotEmpty() }
        if (parts.size != 2) return null

        val lat = parts[0].toDoubleOrNull() ?: return null
        val lng = parts[1].toDoubleOrNull() ?: return null
        if (!lat.isFinite() || !lng.isFinite()) return null
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) return null

        return parts[0] to parts[1]
    }

    fun formatCoordinate(value: Double): String = String.format(Locale.US, "%.6f", value)
}
