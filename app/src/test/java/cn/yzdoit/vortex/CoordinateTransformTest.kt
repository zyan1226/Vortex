package cn.yzdoit.vortex

import cn.yzdoit.vortex.mock.CoordinateTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CoordinateTransformTest {

    private val chinaCities = listOf(
        "Beijing" to (39.908722 to 116.397499),
        "Shanghai" to (31.239666 to 121.499809),
        "Guangzhou" to (23.106470 to 113.324460),
        "Chengdu" to (30.658601 to 104.064856)
    )

    private val overseasCities = listOf(
        "Tokyo" to (35.676192 to 139.650311),
        "New York" to (40.712776 to -74.005974),
        "Sydney" to (-33.868820 to 151.209290)
    )

    @Test
    fun mainlandChinaCoordinatesAreShiftedByWgs84ToGcj02() {
        for ((city, coords) in chinaCities) {
            val (lat, lng) = coords
            assertFalse("$city should be inside China bounds", CoordinateTransform.isOutOfChina(lat, lng))
            val gcj = CoordinateTransform.wgs84ToGcj02(lat, lng)
            val dLat = abs(gcj.latitude - lat)
            val dLng = abs(gcj.longitude - lng)
            assertTrue(
                "$city should have non-zero GCJ-02 offset (dLat=$dLat, dLng=$dLng)",
                dLat > 0.0001 || dLng > 0.0001
            )
            assertTrue("$city latitude offset should stay within realistic range", dLat < 0.01)
            assertTrue("$city longitude offset should stay within realistic range", dLng < 0.01)
        }
    }

    @Test
    fun roundTripConversionIsAccurateWithinOneMicrometerDegree() {
        for ((city, coords) in chinaCities) {
            val (lat, lng) = coords

            val gcj = CoordinateTransform.wgs84ToGcj02(lat, lng)
            val backToWgs = CoordinateTransform.gcj02ToWgs84(gcj.latitude, gcj.longitude)
            assertEquals("$city WGS->GCJ->WGS latitude", lat, backToWgs.latitude, 1e-6)
            assertEquals("$city WGS->GCJ->WGS longitude", lng, backToWgs.longitude, 1e-6)

            val wgs = CoordinateTransform.gcj02ToWgs84(lat, lng)
            val backToGcj = CoordinateTransform.wgs84ToGcj02(wgs.latitude, wgs.longitude)
            assertEquals("$city GCJ->WGS->GCJ latitude", lat, backToGcj.latitude, 1e-6)
            assertEquals("$city GCJ->WGS->GCJ longitude", lng, backToGcj.longitude, 1e-6)
        }
    }

    @Test
    fun overseasCoordinatesPassThroughUnchanged() {
        for ((city, coords) in overseasCities) {
            val (lat, lng) = coords
            assertTrue("$city should be outside China bounds", CoordinateTransform.isOutOfChina(lat, lng))

            val gcj = CoordinateTransform.wgs84ToGcj02(lat, lng)
            assertEquals("$city wgs84ToGcj02 lat", lat, gcj.latitude, 0.0)
            assertEquals("$city wgs84ToGcj02 lng", lng, gcj.longitude, 0.0)

            val wgs = CoordinateTransform.gcj02ToWgs84(lat, lng)
            assertEquals("$city gcj02ToWgs84 lat", lat, wgs.latitude, 0.0)
            assertEquals("$city gcj02ToWgs84 lng", lng, wgs.longitude, 0.0)
        }
    }
}
