package com.ls.entertainment.puzzleidol.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTest {
    private fun unclaimed(streak: Int, lastWin: Long, lastClaim: Long, today: Long = 100) =
        PlayerState(streakDays = streak, lastWinDay = lastWin, lastClaimDay = lastClaim)
            .unclaimedStreak(today).toList()

    @Test
    fun onlyTheNewDay_whenYesterdayWasClaimed() = assertEquals(listOf(5), unclaimed(5, 100, 99))

    @Test
    fun forgottenDays_areStillOwed() = assertEquals(listOf(3, 4, 5), unclaimed(5, 100, 97))

    @Test
    fun claimsFromAnOlderStreak_doNotCount() = assertEquals(listOf(1, 2), unclaimed(2, 100, 50))

    @Test
    fun yesterdaysWin_canStillBeClaimed() = assertEquals(listOf(5), unclaimed(5, 99, 98))

    @Test
    fun nothing_whenClaimedOrBroken() {
        assertEquals(emptyList<Int>(), unclaimed(5, 100, 100))
        assertEquals(emptyList<Int>(), unclaimed(5, 98, 90))
        assertEquals(emptyList<Int>(), unclaimed(0, 0, 0))
    }

    @Test
    fun rewards_followTheDesign_andRepeatEverySevenDays() {
        assertEquals(listOf(10, 15, 20, 25, 30, 40, 80, 10), (1..8).map(::streakReward))
    }
}
