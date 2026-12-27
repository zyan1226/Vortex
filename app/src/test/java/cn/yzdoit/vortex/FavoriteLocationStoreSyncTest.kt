package cn.yzdoit.vortex

import cn.yzdoit.vortex.mock.ExternalFileMirror
import cn.yzdoit.vortex.mock.FavoriteLocation
import cn.yzdoit.vortex.mock.FavoriteLocationCodec
import cn.yzdoit.vortex.mock.FavoriteLocationStore
import cn.yzdoit.vortex.mock.LocalFavoriteCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FavoriteLocationStoreSyncTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class InMemoryFavoriteCache(
        var json: String? = null,
        override var hasSyncedExternal: Boolean = false,
        override var dirtyExternal: Boolean = false,
        override var lastExternalModifiedMillis: Long = 0L
    ) : LocalFavoriteCache {
        override fun readJson(): String? = json
        override fun writeJson(json: String) {
            this.json = json
        }
    }

    private fun newExternalFile(): File {
        val dir = File(tempFolder.root, "Documents/Vortex")
        return File(dir, "favorites.json")
    }

    private fun newStore(
        cache: InMemoryFavoriteCache,
        file: File,
        canAccess: () -> Boolean
    ): FavoriteLocationStore = FavoriteLocationStore(
        localCache = cache,
        externalMirror = ExternalFileMirror(file = file, canAccess = canAccess)
    )

    @Test
    fun firstSync_migratesExistingLocalFavoritesToExternal() {
        val existing = listOf(
            FavoriteLocation("id-1", "公司", "海淀", 39.98, 116.31, 1000L)
        )
        val cache = InMemoryFavoriteCache(json = FavoriteLocationCodec.encode(existing))
        val file = newExternalFile()
        val store = newStore(cache, file) { true }

        val result = store.sync()

        assertTrue(result.syncedWithExternal)
        assertEquals(0, result.restoredCount)
        assertEquals(existing, result.favorites)
        assertTrue(file.isFile)
        assertTrue(cache.hasSyncedExternal)
        assertFalse(cache.dirtyExternal)
        assertEquals(existing, FavoriteLocationCodec.decodeOrNull(file.readText(Charsets.UTF_8)))
    }

    @Test
    fun reinstall_emptyLocalAutoRestoresFromExternal() {
        val backup = listOf(
            FavoriteLocation("a", "天安门", "北京", 39.908722, 116.397499, 2000L),
            FavoriteLocation("b", "东方明珠", "上海", 31.239666, 121.499809, 1000L)
        )
        val file = newExternalFile().apply {
            parentFile?.mkdirs()
            writeText(FavoriteLocationCodec.encodePretty(backup), Charsets.UTF_8)
        }
        val freshCache = InMemoryFavoriteCache()
        val store = newStore(freshCache, file) { true }

        val result = store.sync()

        assertTrue(result.syncedWithExternal)
        assertEquals(2, result.restoredCount)
        assertEquals(backup, result.favorites)
        assertTrue(freshCache.hasSyncedExternal)
        assertEquals(backup, FavoriteLocationCodec.decodeOrNull(freshCache.json))
    }

    @Test
    fun reinstallWithLocalAdditionBeforePermission_mergesWithoutLoss() {
        val externalItems = listOf(
            FavoriteLocation("old-1", "家", "浦东", 31.23, 121.50, 1000L)
        )
        val file = newExternalFile().apply {
            parentFile?.mkdirs()
            writeText(FavoriteLocationCodec.encodePretty(externalItems), Charsets.UTF_8)
        }
        var granted = false
        val cache = InMemoryFavoriteCache()
        val store = newStore(cache, file) { granted }

        // User adds a new item while storage permission is not yet granted.
        val afterLocalAdd = store.add("新地点", "西湖", 30.25, 120.16)
        assertEquals(1, afterLocalAdd.size)
        assertTrue(cache.dirtyExternal)
        assertFalse(cache.hasSyncedExternal)

        // User later grants storage permission.
        granted = true
        val syncResult = store.sync()

        assertTrue(syncResult.syncedWithExternal)
        assertEquals(1, syncResult.restoredCount)
        assertEquals(2, syncResult.favorites.size)
        assertTrue(syncResult.favorites.any { it.id == "old-1" })
        assertTrue(syncResult.favorites.any { it.name == "新地点" })
        assertEquals(
            syncResult.favorites,
            FavoriteLocationCodec.decodeOrNull(file.readText(Charsets.UTF_8))
        )
    }

    @Test
    fun removeFavorite_updatesExternalAndDoesNotResurrectOnReinstall() {
        val cache = InMemoryFavoriteCache()
        val file = newExternalFile()
        val store = newStore(cache, file) { true }

        val afterAdd1 = store.add("公司", "海淀", 39.98, 116.31)
        val id1 = afterAdd1.first().id
        val afterAdd2 = store.add("家", "朝阳", 39.92, 116.45)
        assertEquals(2, afterAdd2.size)

        val afterRemove = store.remove(id1)
        assertEquals(1, afterRemove.size)

        // Simulate uninstall + reinstall.
        val reinstalledStore = newStore(InMemoryFavoriteCache(), file) { true }
        val restored = reinstalledStore.sync()

        assertEquals(1, restored.favorites.size)
        assertEquals("家", restored.favorites[0].name)
        assertTrue(restored.favorites.none { it.id == id1 })
    }

    @Test
    fun removeAllFavorites_writesEmptyArrayAndReinstallStaysEmpty() {
        val cache = InMemoryFavoriteCache()
        val file = newExternalFile()
        val store = newStore(cache, file) { true }

        val added = store.add("临时点", "", 39.9, 116.4)
        store.remove(added.first().id)

        assertEquals("[]", file.readText(Charsets.UTF_8))

        val reinstalledStore = newStore(InMemoryFavoriteCache(), file) { true }
        val restored = reinstalledStore.sync()
        assertTrue(restored.syncedWithExternal)
        assertTrue(restored.favorites.isEmpty())
        assertEquals(0, restored.restoredCount)
    }

    @Test
    fun permissionTemporarilyRevoked_localDeletionFlushesWhenRestored() {
        var granted = true
        val cache = InMemoryFavoriteCache()
        val file = newExternalFile()
        val store = newStore(cache, file) { granted }

        val idToDelete = store.add("公司", "", 39.98, 116.31).first().id
        store.add("家", "", 39.92, 116.45)
        assertEquals(2, FavoriteLocationCodec.decodeOrNull(file.readText(Charsets.UTF_8))?.size)

        // Revoke permission and delete one item locally.
        granted = false
        val afterDelete = store.remove(idToDelete)
        assertEquals(1, afterDelete.size)
        assertTrue(cache.dirtyExternal)

        // Restore permission and sync: local deletion must flush, not resurrect.
        granted = true
        val synced = store.sync()
        assertTrue(synced.syncedWithExternal)
        assertEquals(1, synced.favorites.size)
        assertTrue(synced.favorites.none { it.id == idToDelete })
        assertFalse(cache.dirtyExternal)
        assertEquals(1, FavoriteLocationCodec.decodeOrNull(file.readText(Charsets.UTF_8))?.size)
    }

    @Test
    fun externalFileModifiedOutsideApp_syncLoadsUpdatedFavorites() {
        val cache = InMemoryFavoriteCache()
        val file = newExternalFile()
        val store = newStore(cache, file) { true }

        store.add("旧位置", "", 39.9, 116.4)
        val prevMtime = file.lastModified()

        val externalUpdate = listOf(
            FavoriteLocation("ext-1", "新导入位置1", "深圳", 22.54, 114.06, 5000L),
            FavoriteLocation("ext-2", "新导入位置2", "广州", 23.13, 113.26, 4000L)
        )
        file.writeText(FavoriteLocationCodec.encodePretty(externalUpdate), Charsets.UTF_8)
        assertTrue(file.setLastModified(prevMtime + 5_000L))

        val synced = store.sync()
        assertTrue(synced.syncedWithExternal)
        assertEquals(2, synced.restoredCount)
        assertEquals(externalUpdate, synced.favorites)
    }

    @Test
    fun corruptedExternalJson_doesNotOverwriteValidLocalFavorites() {
        val localItems = listOf(
            FavoriteLocation("safe-1", "安全位置", "杭州", 30.25, 120.16, 1000L)
        )
        val file = newExternalFile().apply {
            parentFile?.mkdirs()
            writeText("{corrupted-json", Charsets.UTF_8)
        }
        val cache = InMemoryFavoriteCache(json = FavoriteLocationCodec.encode(localItems))
        val store = newStore(cache, file) { true }

        val firstSync = store.sync()
        assertFalse(firstSync.syncedWithExternal)
        assertEquals(localItems, firstSync.favorites)
        assertFalse(cache.hasSyncedExternal)

        // Also verify when already synced previously and external file gets corrupted.
        cache.hasSyncedExternal = true
        cache.lastExternalModifiedMillis = file.lastModified() - 5_000L
        val secondSync = store.sync()
        assertEquals(localItems, secondSync.favorites)
    }

    @Test
    fun atomicWrite_leavesNoTempFileBehind() {
        val cache = InMemoryFavoriteCache()
        val file = newExternalFile()
        val store = newStore(cache, file) { true }

        store.add("测试点", "测试地址", 39.9, 116.4)

        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        assertTrue(file.isFile)
        assertFalse(tmpFile.exists())
    }
}
