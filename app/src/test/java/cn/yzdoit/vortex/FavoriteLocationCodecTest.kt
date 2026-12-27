package cn.yzdoit.vortex

import cn.yzdoit.vortex.mock.FavoriteLocation
import cn.yzdoit.vortex.mock.FavoriteLocationCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteLocationCodecTest {

    @Test
    fun encodeDecode_emptyList() {
        val encoded = FavoriteLocationCodec.encode(emptyList())
        assertEquals("[]", encoded)
        assertTrue(FavoriteLocationCodec.decode(encoded).isEmpty())
    }

    @Test
    fun encodeDecode_roundTripWithSpecialCharsAndNegativeCoords() {
        val items = listOf(
            FavoriteLocation(
                id = "id-1",
                name = "公司 \"A区\" \\ 总部",
                address = "北京市海淀区\n中关村南大街\t1号",
                latitude = 39.908722,
                longitude = 116.397499,
                createdAtMillis = 1700000001000L
            ),
            FavoriteLocation(
                id = "id-2",
                name = "Sydney Office",
                address = "George St, Sydney",
                latitude = -33.868820,
                longitude = -151.209290,
                createdAtMillis = 1700000002000L
            )
        )

        val encoded = FavoriteLocationCodec.encode(items)
        val decoded = FavoriteLocationCodec.decode(encoded)
        assertEquals(items.size, decoded.size)
        for (i in items.indices) {
            assertEquals(items[i].id, decoded[i].id)
            assertEquals(items[i].name, decoded[i].name)
            assertEquals(items[i].address, decoded[i].address)
            assertEquals(items[i].latitude, decoded[i].latitude, 1e-9)
            assertEquals(items[i].longitude, decoded[i].longitude, 1e-9)
            assertEquals(items[i].createdAtMillis, decoded[i].createdAtMillis)
        }
    }

    @Test
    fun decode_handlesNullBlankMalformedAndOutOfRangeSafely() {
        assertTrue(FavoriteLocationCodec.decode(null).isEmpty())
        assertTrue(FavoriteLocationCodec.decode("   ").isEmpty())
        assertTrue(FavoriteLocationCodec.decode("{not-an-array}").isEmpty())
        assertTrue(FavoriteLocationCodec.decode("[{\"id\":\"1\"").isEmpty())

        val withInvalidCoord =
            "[{\"id\":\"bad\",\"name\":\"Bad\",\"address\":\"\",\"latitude\":95.0,\"longitude\":116.0,\"createdAtMillis\":1}," +
                "{\"id\":\"good\",\"name\":\"Good\",\"address\":\"ok\",\"latitude\":31.2,\"longitude\":121.5,\"createdAtMillis\":2}]"
        val decoded = FavoriteLocationCodec.decode(withInvalidCoord)
        assertEquals(1, decoded.size)
        assertEquals("good", decoded[0].id)
    }

    @Test
    fun findNearby_matchesWithinToleranceAndRejectsFarPoints() {
        val favs = listOf(
            FavoriteLocation(
                id = "a",
                name = "天安门",
                latitude = 39.908722,
                longitude = 116.397499
            ),
            FavoriteLocation(
                id = "b",
                name = "东方明珠",
                latitude = 31.239666,
                longitude = 121.499809
            )
        )

        val nearby = FavoriteLocationCodec.findNearby(favs, 39.908800, 116.397550)
        assertNotNull(nearby)
        assertEquals("a", nearby?.id)

        val far = FavoriteLocationCodec.findNearby(favs, 39.910000, 116.399000)
        assertNull(far)
    }

    @Test
    fun encodePretty_roundTripsEmptyAndSpecialChars() {
        assertEquals("[]", FavoriteLocationCodec.encodePretty(emptyList()))

        val items = listOf(
            FavoriteLocation(
                id = "p-1",
                name = "总部 \"B座\" \\ 楼",
                address = "深圳市南山区\n科技园\t2栋",
                latitude = 22.543096,
                longitude = 114.057865,
                createdAtMillis = 1700000010000L
            ),
            FavoriteLocation(
                id = "p-2",
                name = "Tokyo Tower",
                address = "Minato City, Tokyo",
                latitude = 35.658581,
                longitude = 139.745433,
                createdAtMillis = 1700000020000L
            )
        )

        val pretty = FavoriteLocationCodec.encodePretty(items)
        assertTrue(pretty.contains("\n"))
        val decoded = FavoriteLocationCodec.decodeOrNull(pretty)
        assertNotNull(decoded)
        assertEquals(items, decoded)
    }

    @Test
    fun decodeOrNull_distinguishesEmptyFromMalformedAndTrailingGarbage() {
        assertEquals(emptyList<FavoriteLocation>(), FavoriteLocationCodec.decodeOrNull("[]"))
        assertEquals(emptyList<FavoriteLocation>(), FavoriteLocationCodec.decodeOrNull("  [ ]  "))
        assertNull(FavoriteLocationCodec.decodeOrNull(null))
        assertNull(FavoriteLocationCodec.decodeOrNull("   "))
        assertNull(FavoriteLocationCodec.decodeOrNull("{not-an-array}"))
        assertNull(FavoriteLocationCodec.decodeOrNull("[{\"id\":\"1\""))
        assertNull(FavoriteLocationCodec.decodeOrNull("[] extra"))
        assertNull(
            FavoriteLocationCodec.decodeOrNull(
                "[{\"id\":\"ok\",\"name\":\"A\",\"address\":\"\",\"latitude\":39.9,\"longitude\":116.4,\"createdAtMillis\":1}] trailing"
            )
        )
    }

    @Test
    fun merge_deduplicatesByIdAndPlaceAndSortsDescending() {
        val olderSameId = FavoriteLocation(
            id = "same-id",
            name = "旧名称",
            address = "旧地址",
            latitude = 39.908722,
            longitude = 116.397499,
            createdAtMillis = 100L
        )
        val newerSameId = FavoriteLocation(
            id = "same-id",
            name = "新名称",
            address = "新地址",
            latitude = 39.908722,
            longitude = 116.397499,
            createdAtMillis = 300L
        )
        val primaryPlace = FavoriteLocation(
            id = "place-1",
            name = "公司",
            address = "海淀",
            latitude = 39.980000,
            longitude = 116.310000,
            createdAtMillis = 200L
        )
        val dupPlaceFromSecondary = FavoriteLocation(
            id = "place-2",
            name = " 公司 ",
            address = "海淀区",
            latitude = 39.9800005,
            longitude = 116.3099995,
            createdAtMillis = 500L
        )
        val uniqueSecondary = FavoriteLocation(
            id = "unique-2",
            name = "家",
            address = "浦东",
            latitude = 31.239666,
            longitude = 121.499809,
            createdAtMillis = 400L
        )

        val merged = FavoriteLocationCodec.merge(
            primary = listOf(olderSameId, primaryPlace),
            secondary = listOf(newerSameId, dupPlaceFromSecondary, uniqueSecondary)
        )

        assertEquals(3, merged.size)
        assertEquals("unique-2", merged[0].id)
        assertEquals("same-id", merged[1].id)
        assertEquals("新名称", merged[1].name)
        assertEquals("place-1", merged[2].id)
    }
}
