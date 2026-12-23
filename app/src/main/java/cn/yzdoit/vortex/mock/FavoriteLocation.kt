package cn.yzdoit.vortex.mock

import android.content.Context
import androidx.core.content.edit
import java.util.UUID
import kotlin.math.abs

data class FavoriteLocation(
    val id: String,
    val name: String,
    val address: String = "",
    val latitude: Double,
    val longitude: Double,
    val createdAtMillis: Long = System.currentTimeMillis()
)

object FavoriteLocationCodec {
    private const val DEFAULT_TOLERANCE_DEGREES = 0.00015

    fun encode(items: List<FavoriteLocation>): String {
        val sb = StringBuilder()
        sb.append('[')
        items.forEachIndexed { index, item ->
            if (index > 0) sb.append(',')
            sb.append('{')
            sb.append("\"id\":\"").append(escapeJson(item.id)).append("\",")
            sb.append("\"name\":\"").append(escapeJson(item.name)).append("\",")
            sb.append("\"address\":\"").append(escapeJson(item.address)).append("\",")
            sb.append("\"latitude\":").append(item.latitude).append(',')
            sb.append("\"longitude\":").append(item.longitude).append(',')
            sb.append("\"createdAtMillis\":").append(item.createdAtMillis)
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decode(raw: String?): List<FavoriteLocation> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val parser = JsonArrayParser(raw)
            parser.parseFavorites()
        }.getOrDefault(emptyList())
    }

    fun findNearby(
        favorites: List<FavoriteLocation>,
        wgs84Lat: Double,
        wgs84Lng: Double,
        toleranceDegrees: Double = DEFAULT_TOLERANCE_DEGREES
    ): FavoriteLocation? {
        var best: FavoriteLocation? = null
        var bestDistSq = Double.MAX_VALUE
        for (fav in favorites) {
            val dLat = abs(fav.latitude - wgs84Lat)
            val dLng = abs(fav.longitude - wgs84Lng)
            if (dLat <= toleranceDegrees && dLng <= toleranceDegrees) {
                val distSq = dLat * dLat + dLng * dLng
                if (distSq < bestDistSq) {
                    bestDistSq = distSq
                    best = fav
                }
            }
        }
        return best
    }

    private fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    private class JsonArrayParser(private val input: String) {
        private var pos = 0

        fun parseFavorites(): List<FavoriteLocation> {
            skipWhitespace()
            if (!consume('[')) return emptyList()
            val result = mutableListOf<FavoriteLocation>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return result
            }
            while (pos < input.length) {
                skipWhitespace()
                val obj = parseObject() ?: return emptyList()
                val id = obj["id"] as? String
                val name = obj["name"] as? String
                val address = obj["address"] as? String ?: ""
                val lat = (obj["latitude"] as? String)?.toDoubleOrNull()
                val lng = (obj["longitude"] as? String)?.toDoubleOrNull()
                val createdAt = (obj["createdAtMillis"] as? String)?.toLongOrNull() ?: 0L
                if (!id.isNullOrBlank() && !name.isNullOrBlank() &&
                    lat != null && lng != null &&
                    lat.isFinite() && lng.isFinite() &&
                    lat in -90.0..90.0 && lng in -180.0..180.0
                ) {
                    result.add(
                        FavoriteLocation(
                            id = id,
                            name = name,
                            address = address,
                            latitude = lat,
                            longitude = lng,
                            createdAtMillis = createdAt
                        )
                    )
                }
                skipWhitespace()
                when {
                    consume(',') -> continue
                    consume(']') -> return result
                    else -> return emptyList()
                }
            }
            return emptyList()
        }

        private fun parseObject(): Map<String, Any?>? {
            if (!consume('{')) return null
            val map = mutableMapOf<String, Any?>()
            skipWhitespace()
            if (consume('}')) return map
            while (pos < input.length) {
                skipWhitespace()
                val key = parseString() ?: return null
                skipWhitespace()
                if (!consume(':')) return null
                skipWhitespace()
                val value = parseValue() ?: return null
                map[key] = value
                skipWhitespace()
                when {
                    consume(',') -> continue
                    consume('}') -> return map
                    else -> return null
                }
            }
            return null
        }

        private fun parseValue(): String? {
            return when (peek()) {
                '"' -> parseString()
                null -> null
                else -> parseLiteralToken()
            }
        }

        private fun parseString(): String? {
            if (!consume('"')) return null
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) return null
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) return null
                                val hex = input.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16) ?: return null
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> return null
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return null
        }

        private fun parseLiteralToken(): String? {
            val start = pos
            while (pos < input.length) {
                val ch = input[pos]
                if (ch == ',' || ch == '}' || ch == ']' || ch.isWhitespace()) break
                pos++
            }
            if (pos == start) return null
            return input.substring(start, pos)
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun consume(expected: Char): Boolean {
            if (pos < input.length && input[pos] == expected) {
                pos++
                return true
            }
            return false
        }
    }
}

class FavoriteLocationStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<FavoriteLocation> {
        val raw = prefs.getString(KEY_FAVORITES_JSON, null)
        return FavoriteLocationCodec.decode(raw).sortedByDescending { it.createdAtMillis }
    }

    fun add(
        name: String,
        address: String,
        latitude: Double,
        longitude: Double
    ): List<FavoriteLocation> {
        val item = FavoriteLocation(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            address = address.trim(),
            latitude = latitude,
            longitude = longitude,
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = (listOf(item) + load()).sortedByDescending { it.createdAtMillis }
        save(updated)
        return updated
    }

    fun restore(item: FavoriteLocation): List<FavoriteLocation> {
        val current = load()
        if (current.any { it.id == item.id }) return current
        val updated = (current + item).sortedByDescending { it.createdAtMillis }
        save(updated)
        return updated
    }

    fun remove(id: String): List<FavoriteLocation> {
        val updated = load().filterNot { it.id == id }
        save(updated)
        return updated
    }

    private fun save(items: List<FavoriteLocation>) {
        prefs.edit { putString(KEY_FAVORITES_JSON, FavoriteLocationCodec.encode(items)) }
    }

    companion object {
        private const val PREFS_NAME = "vortex_favorite_locations"
        private const val KEY_FAVORITES_JSON = "favorites_json"
    }
}
