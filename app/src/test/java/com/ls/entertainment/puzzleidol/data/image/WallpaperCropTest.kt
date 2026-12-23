package com.ls.entertainment.puzzleidol.data.image

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperCropTest {
    // A 3:4 picture on a 9:20 phone: the full height, part of the width.
    @Test
    fun tallScreen_slidesSideways() {
        assertEquals(CropRect(216, 0, 648, 1440), wallpaperCrop(1080, 1440, 1080, 2400, 0.5f))
        assertEquals(0, wallpaperCrop(1080, 1440, 1080, 2400, 0f).x)
        assertEquals(432, wallpaperCrop(1080, 1440, 1080, 2400, 1f).x)
    }

    @Test
    fun widerScreen_slidesUpAndDown() {
        assertEquals(CropRect(0, 75, 900, 1125), wallpaperCrop(900, 1200, 1600, 2000, 1f))
    }

    @Test
    fun positionOutsideTheRange_staysInside() {
        assertEquals(0, wallpaperCrop(1080, 1440, 1080, 2400, -3f).x)
        assertEquals(432, wallpaperCrop(1080, 1440, 1080, 2400, 7f).x)
    }
}
