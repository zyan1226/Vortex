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
}
