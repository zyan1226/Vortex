package cn.yzdoit.vortex

import cn.yzdoit.vortex.ui.resolveAmapType
import com.amap.api.maps.AMap
import org.junit.Assert.assertEquals
import org.junit.Test

class MapTypeResolutionTest {

    @Test
    fun standardLightUsesNormalMap() {
        assertEquals(
            AMap.MAP_TYPE_NORMAL,
            resolveAmapType(isSatellite = false, isDarkTheme = false)
        )
    }

    @Test
    fun standardDarkUsesNightMap() {
        assertEquals(
            AMap.MAP_TYPE_NIGHT,
            resolveAmapType(isSatellite = false, isDarkTheme = true)
        )
    }

    @Test
    fun satelliteLightUsesSatelliteMap() {
        assertEquals(
            AMap.MAP_TYPE_SATELLITE,
            resolveAmapType(isSatellite = true, isDarkTheme = false)
        )
    }

    @Test
    fun satelliteDarkKeepsSatelliteMap() {
        assertEquals(
            AMap.MAP_TYPE_SATELLITE,
            resolveAmapType(isSatellite = true, isDarkTheme = true)
        )
    }
}
