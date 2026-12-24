package com.ls.entertainment.puzzleidol.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class CoinCounterTest {
    private var shown = -1
    private val counter = CoinCounter { shown = it }

    @Test
    fun whileFrozen_theNewTotalWaitsForTheCoinsToArrive() {
        counter.set(10)
        counter.freeze()
        counter.set(40) // the database already has the reward
        assertEquals(10, shown)
        repeat(10) { counter.add(3) }
        assertEquals(40, shown)
        counter.thaw()
        assertEquals(40, shown)
    }

    @Test
    fun thawBeforeTheDatabaseAnswers_thenFollowsIt() {
        counter.set(10)
        counter.freeze()
        counter.thaw()
        counter.set(40)
        assertEquals(40, shown)
    }

    @Test
    fun clock_minutesThenHours() {
        assertEquals("00:00", clock(0))
        assertEquals("02:15", clock(135))
        assertEquals("59:59", clock(3599))
        assertEquals("1:00:05", clock(3605))
    }
}
