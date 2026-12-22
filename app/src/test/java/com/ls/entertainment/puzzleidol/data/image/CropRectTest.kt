package com.ls.entertainment.puzzleidol.data.image

import org.junit.Assert.assertEquals
import org.junit.Test

class CropRectTest {
    @Test
    fun wideImage_cropsSides() = assertEquals(CropRect(125, 0, 750, 1000), centerCrop(1000, 1000))

    @Test
    fun tallImage_cropsTopAndBottom() = assertEquals(CropRect(0, 200, 300, 400), centerCrop(300, 800))

    @Test
    fun matchingImage_untouched() = assertEquals(CropRect(0, 0, 300, 400), centerCrop(300, 400))

    @Test
    fun tinyImage_neverZeroSize() = assertEquals(CropRect(0, 0, 1, 1), centerCrop(1, 1))
}
