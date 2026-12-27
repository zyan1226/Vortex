package cn.yzdoit.vortex.mock

import android.content.Context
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
    private const val MERGE_COORD_TOLERANCE = 1e-6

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

    fun encodePretty(items: List<FavoriteLocation>): String {
        if (items.isEmpty()) return "[]"
        val sb = StringBuilder()
        sb.append("[\n")
        items.forEachIndexed { index, item ->
            sb.append("  {\n")
            sb.append("    \"id\": \"").append(escapeJson(item.id)).append("\",\n")
            sb.append("    \"name\": \"").append(escapeJson(item.name)).append("\",\n")
            sb.append("    \"address\": \"").append(escapeJson(item.address)).append("\",\n")
            sb.append("    \"latitude\": ").append(item.latitude).append(",\n")
            sb.append("    \"longitude\": ").append(item.longitude).append(",\n")
            sb.append("    \"createdAtMillis\": ").append(item.createdAtMillis).append('\n')
            sb.append("  }")
            if (index < items.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("]\n")
        return sb.toString()
    }

    fun decodeOrNull(raw: String?): List<FavoriteLocation>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val parser = JsonArrayParser(raw)
            parser.parseFavoritesOrNull()
        }.getOrNull()
    }

    fun decode(raw: String?): List<FavoriteLocation> {
        return decodeOrNull(raw).orEmpty()
    }

    fun merge(
        primary: List<FavoriteLocation>,
        secondary: List<FavoriteLocation>
    ): List<FavoriteLocation> {
        val byId = LinkedHashMap<String, FavoriteLocation>()
        for (item in primary) {
            val existing = byId[item.id]
            if (existing == null || item.createdAtMillis > existing.createdAtMillis) {
                byId[item.id] = item
            }
        }
        val kept = byId.values.toMutableList()
        for (item in secondary) {
            val existing = byId[item.id]
            if (existing != null) {
                if (item.createdAtMillis > existing.createdAtMillis) {
                    val idx = kept.indexOfFirst { it.id == item.id }
                    if (idx >= 0) kept[idx] = item
                    byId[item.id] = item
                }
                continue
            }
            val trimmedName = item.name.trim()
            val isDuplicatePlace = kept.any { existingItem ->
                existingItem.name.trim() == trimmedName &&
                    abs(existingItem.latitude - item.latitude) <= MERGE_COORD_TOLERANCE &&
                    abs(existingItem.longitude - item.longitude) <= MERGE_COORD_TOLERANCE
            }
            if (!isDuplicatePlace) {
                byId[item.id] = item
                kept.add(item)
            }
        }
        return kept.sortedByDescending { it.createdAtMillis }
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

        fun parseFavoritesOrNull(): List<FavoriteLocation>? {
            skipWhitespace()
            if (!consume('[')) return null
            val result = mutableListOf<FavoriteLocation>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                skipWhitespace()
                return if (pos == input.length) result else null
            }
            while (pos < input.length) {
                skipWhitespace()
                val obj = parseObject() ?: return null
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
                    consume(']') -> {
                        skipWhitespace()
                        return if (pos == input.length) result else null
                    }
                    else -> return null
                }
            }
            return null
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

data class FavoriteSyncResult(
    val favorites: List<FavoriteLocation>,
    val restoredCount: Int = 0,
    val syncedWithExternal: Boolean = false
)

class FavoriteLocationStore internal constructor(
    private val localCache: LocalFavoriteCache,
    private val externalMirror: ExternalFileMirror
) {
    constructor(context: Context) : this(
        localCache = SharedPrefsFavoriteCache(
            context.applicationContext.getSharedPreferences(
                SharedPrefsFavoriteCache.PREFS_NAME,
                Context.MODE_PRIVATE
            )
        ),
        externalMirror = ExternalFileMirror(
            file = defaultFavoriteExternalFile(),
            canAccess = { hasFavoriteExternalStoragePermission(context.applicationContext) }
        )
    )

    fun sync(): FavoriteSyncResult {
        val local = readLocal()
        if (!externalMirror.isAccessible()) {
            return FavoriteSyncResult(
                favorites = local,
                restoredCount = 0,
                syncedWithExternal = false
            )
        }

        val externalExists = externalMirror.exists()
        val externalItems = if (externalExists) {
            FavoriteLocationCodec.decodeOrNull(externalMirror.readTextOrNull())
        } else {
            null
        }
        val currentMtime = if (externalExists) externalMirror.lastModified() else 0L

        if (!localCache.hasSyncedExternal) {
            return when {
                externalItems != null -> {
                    val merged = FavoriteLocationCodec.merge(local, externalItems)
                    val localIds = local.map { it.id }.toSet()
                    val restoredCount = merged.count { it.id !in localIds }
                    writeLocal(merged)
                    val writeOk = if (merged != externalItems || localCache.dirtyExternal) {
                        writeExternalAndTrack(merged)
                    } else {
                        localCache.lastExternalModifiedMillis = currentMtime
                        localCache.dirtyExternal = false
                        true
                    }
                    if (writeOk) {
                        localCache.hasSyncedExternal = true
                    }
                    FavoriteSyncResult(
                        favorites = merged,
                        restoredCount = restoredCount,
                        syncedWithExternal = writeOk
                    )
                }

                !externalExists -> {
                    val writeOk = if (local.isNotEmpty()) {
                        writeExternalAndTrack(local)
                    } else {
                        localCache.dirtyExternal = false
                        localCache.lastExternalModifiedMillis = 0L
                        true
                    }
                    if (writeOk) {
                        localCache.hasSyncedExternal = true
                    }
                    FavoriteSyncResult(
                        favorites = local,
                        restoredCount = 0,
                        syncedWithExternal = writeOk
                    )
                }

                else -> {
                    // External file exists but contains malformed JSON; keep local data untouched.
                    FavoriteSyncResult(
                        favorites = local,
                        restoredCount = 0,
                        syncedWithExternal = false
                    )
                }
            }
        }

        if (localCache.dirtyExternal) {
            val writeOk = writeExternalAndTrack(local)
            return FavoriteSyncResult(
                favorites = local,
                restoredCount = 0,
                syncedWithExternal = writeOk
            )
        }

        if (!externalExists) {
            val writeOk = if (local.isNotEmpty()) {
                writeExternalAndTrack(local)
            } else {
                localCache.lastExternalModifiedMillis = 0L
                true
            }
            return FavoriteSyncResult(
                favorites = local,
                restoredCount = 0,
                syncedWithExternal = writeOk
            )
        }

        if (currentMtime != localCache.lastExternalModifiedMillis && externalItems != null) {
            val sortedExternal = externalItems.sortedByDescending { it.createdAtMillis }
            val localIds = local.map { it.id }.toSet()
            val restoredCount = sortedExternal.count { it.id !in localIds }
            writeLocal(sortedExternal)
            localCache.lastExternalModifiedMillis = currentMtime
            return FavoriteSyncResult(
                favorites = sortedExternal,
                restoredCount = restoredCount,
                syncedWithExternal = true
            )
        }

        return FavoriteSyncResult(
            favorites = local,
            restoredCount = 0,
            syncedWithExternal = true
        )
    }

    fun load(): List<FavoriteLocation> = sync().favorites

    fun add(
        name: String,
        address: String,
        latitude: Double,
        longitude: Double
    ): List<FavoriteLocation> {
        val current = sync().favorites
        val item = FavoriteLocation(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            address = address.trim(),
            latitude = latitude,
            longitude = longitude,
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = (listOf(item) + current).sortedByDescending { it.createdAtMillis }
        save(updated)
        return updated
    }

    fun restore(item: FavoriteLocation): List<FavoriteLocation> {
        val current = sync().favorites
        if (current.any { it.id == item.id }) return current
        val updated = (current + item).sortedByDescending { it.createdAtMillis }
        save(updated)
        return updated
    }

    fun remove(id: String): List<FavoriteLocation> {
        val current = sync().favorites
        val updated = current.filterNot { it.id == id }
        save(updated)
        return updated
    }

    private fun readLocal(): List<FavoriteLocation> {
        val raw = localCache.readJson()
        return FavoriteLocationCodec.decode(raw).sortedByDescending { it.createdAtMillis }
    }

    private fun writeLocal(items: List<FavoriteLocation>) {
        localCache.writeJson(FavoriteLocationCodec.encode(items))
    }

    private fun save(items: List<FavoriteLocation>) {
        writeLocal(items)
        if (externalMirror.isAccessible()) {
            if (writeExternalAndTrack(items)) {
                localCache.hasSyncedExternal = true
            } else {
                localCache.dirtyExternal = true
            }
        } else {
            localCache.dirtyExternal = true
        }
    }

    private fun writeExternalAndTrack(items: List<FavoriteLocation>): Boolean {
        val ok = externalMirror.writeTextAtomically(FavoriteLocationCodec.encodePretty(items))
        if (ok) {
            localCache.lastExternalModifiedMillis = externalMirror.lastModified()
            localCache.dirtyExternal = false
        }
        return ok
    }
}
