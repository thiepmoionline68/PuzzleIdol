package com.ls.entertainment.puzzleidol.ui.home

import com.ls.entertainment.puzzleidol.catalogOf
import com.ls.entertainment.puzzleidol.collection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyPictureTest {
    private val catalog = catalogOf(
        collection("open", 0, "a", "b"),
        collection("locked", 300, "x"),
        collection("open2", 0, "c"),
    )

    @Test
    fun sameDaySame_nextDayNext_wraps() {
        assertEquals("a", dailyPicture(catalog, 0)?.id)
        assertEquals("a", dailyPicture(catalog, 0)?.id)
        assertEquals("b", dailyPicture(catalog, 1)?.id)
        assertEquals("a", dailyPicture(catalog, 3)?.id)
    }

    @Test
    fun skipsLockedCollections() {
        assertEquals("c", dailyPicture(catalog, 2)?.id)
    }

    @Test
    fun noUnlocked_null() {
        assertNull(dailyPicture(catalogOf(collection("locked", 300, "x")), 5))
    }

    @Test
    fun skipsOwnCollections() {
        val own = collection("user_1", 0, "user_p").copy(custom = true)
        assertNull(dailyPicture(catalogOf(own), 0))
    }
}
