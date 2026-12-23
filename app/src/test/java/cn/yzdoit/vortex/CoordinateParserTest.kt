package cn.yzdoit.vortex

import cn.yzdoit.vortex.mock.CoordinateParseResult
import cn.yzdoit.vortex.mock.CoordinateParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinateParserTest {

    @Test
    fun parse_validCoordinatesWithDefaults() {
        val result = CoordinateParser.parse(" 39.908722 ", " 116.397499 ", "", "")
        assertTrue(result is CoordinateParseResult.Success)
        val coord = (result as CoordinateParseResult.Success).coordinate
        assertEquals(39.908722, coord.latitude, 1e-6)
        assertEquals(116.397499, coord.longitude, 1e-6)
        assertEquals(0.0, coord.altitude, 1e-6)
        assertEquals(3.0f, coord.accuracy, 1e-4f)
    }

    @Test
    fun parse_validNegativeCoordinatesAndCustomOptionals() {
        val result = CoordinateParser.parse("-33.868820", "-74.005974", "50.5", "5.0")
        assertTrue(result is CoordinateParseResult.Success)
        val coord = (result as CoordinateParseResult.Success).coordinate
        assertEquals(-33.868820, coord.latitude, 1e-6)
        assertEquals(-74.005974, coord.longitude, 1e-6)
        assertEquals(50.5, coord.altitude, 1e-6)
        assertEquals(5.0f, coord.accuracy, 1e-4f)
    }

    @Test
    fun parse_boundaryValuesAreAccepted() {
        assertTrue(CoordinateParser.parse("-90", "-180") is CoordinateParseResult.Success)
        assertTrue(CoordinateParser.parse("90", "180") is CoordinateParseResult.Success)
    }

    @Test
    fun parse_outOfRangeLatLngReturnErrors() {
        val highLat = CoordinateParser.parse("90.0001", "116.0") as CoordinateParseResult.Error
        assertNotNull(highLat.latitudeError)
        assertNull(highLat.longitudeError)

        val lowLat = CoordinateParser.parse("-90.1", "116.0") as CoordinateParseResult.Error
        assertNotNull(lowLat.latitudeError)
        assertNull(lowLat.longitudeError)

        val highLng = CoordinateParser.parse("39.0", "180.0001") as CoordinateParseResult.Error
        assertNull(highLng.latitudeError)
        assertNotNull(highLng.longitudeError)

        val lowLng = CoordinateParser.parse("39.0", "-180.1") as CoordinateParseResult.Error
        assertNull(lowLng.latitudeError)
        assertNotNull(lowLng.longitudeError)
    }

    @Test
    fun parse_nonNumericEmptyNanInfinityReturnErrors() {
        val empty = CoordinateParser.parse("", "") as CoordinateParseResult.Error
        assertNotNull(empty.latitudeError)
        assertNotNull(empty.longitudeError)

        val nonNumeric = CoordinateParser.parse("abc", "xyz") as CoordinateParseResult.Error
        assertNotNull(nonNumeric.latitudeError)
        assertNotNull(nonNumeric.longitudeError)

        val nan = CoordinateParser.parse("NaN", "Infinity") as CoordinateParseResult.Error
        assertNotNull(nan.latitudeError)
        assertNotNull(nan.longitudeError)
    }

    @Test
    fun parse_invalidAccuracyReturnsError() {
        val zero = CoordinateParser.parse("39.9", "116.4", "", "0") as CoordinateParseResult.Error
        assertNotNull(zero.accuracyError)

        val negative = CoordinateParser.parse("39.9", "116.4", "", "-5") as CoordinateParseResult.Error
        assertNotNull(negative.accuracyError)
    }

    @Test
    fun trySplitCoordinatePair_supportedSeparators() {
        assertEquals("39.9042" to "116.4074", CoordinateParser.trySplitCoordinatePair("39.9042, 116.4074"))
        assertEquals("39.9042" to "116.4074", CoordinateParser.trySplitCoordinatePair("39.9042，116.4074"))
        assertEquals("-33.8688" to "151.2093", CoordinateParser.trySplitCoordinatePair("-33.8688 151.2093"))
    }

    @Test
    fun trySplitCoordinatePair_invalidInputsReturnNull() {
        assertNull(CoordinateParser.trySplitCoordinatePair("39.9042"))
        assertNull(CoordinateParser.trySplitCoordinatePair("39.9042, abc"))
        assertNull(CoordinateParser.trySplitCoordinatePair("95.0, 116.4"))
        assertNull(CoordinateParser.trySplitCoordinatePair("39.9, 190.0"))
        assertNull(CoordinateParser.trySplitCoordinatePair("39.9, 116.4, 10"))
    }
}
