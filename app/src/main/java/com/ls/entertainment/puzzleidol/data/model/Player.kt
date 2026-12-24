package com.ls.entertainment.puzzleidol.data.model

import androidx.annotation.Keep
import java.util.TimeZone

private const val HARD_UNLOCK_PICTURES = 5

@Keep
enum class Difficulty(val columns: Int, val rows: Int, val reward: Int) {
    EASY(3, 4, 10),
    MEDIUM(4, 5, 20),
    HARD(5, 7, 35),
}

data class PlayerState(
    val coins: Int = 0,
    val streakDays: Int = 0,
    val tutorialSeen: Boolean = false,
    /** Difficulties finished, per picture id. */
    val stars: Map<String, Set<Difficulty>> = emptyMap(),
    /** Day number of the last win; 0 when there is none. */
    val lastWinDay: Long = 0,
    val lastDailyDay: Long = 0,
    /** The win day up to which streak rewards were collected. */
    val lastClaimDay: Long = 0,
    /** Collections bought with coins. */
    val unlocked: Set<String> = emptySet(),
    /** Finished collections whose chest was opened. */
    val openedChests: Set<String> = emptySet(),
    /** Rewarded ads paid on [adRewardDay]. */
    val adRewardCount: Int = 0,
    val adRewardDay: Long = 0,
) {
    val completedCount: Int get() = stars.size
    /** Pictures still to finish before the hard level opens. */
    val picturesToHard: Int get() = (HARD_UNLOCK_PICTURES - completedCount).coerceAtLeast(0)
    val hardUnlocked: Boolean get() = picturesToHard == 0
    fun adRewardsOn(day: Long): Int = if (adRewardDay == day) adRewardCount else 0
}

const val HINT_PRICE = 30
const val DAILY_BONUS = 30
const val CHEST_REWARD = 100
const val AD_REWARD = 30

/** A game left unfinished. */
data class SavedGame(val tiles: String, val moves: Int, val seconds: Int = 0)

/** Days since 1970 in local time. java.time needs API 26; minSdk is 24. */
fun epochDay(now: Long = System.currentTimeMillis()): Long =
    (now + TimeZone.getDefault().getOffset(now)) / 86_400_000

/** The streak shown to the player: broken once a whole day passes without a win. */
fun PlayerState.streakOn(today: Long): Int = if (lastWinDay >= today - 1) streakDays else 0

private val STREAK_REWARDS = listOf(10, 15, 20, 25, 30, 40, 80)

/** Coins for the given day of a streak, counted from 1. The seven steps repeat every week. */
fun streakReward(day: Int): Int = STREAK_REWARDS[(day - 1) % STREAK_REWARDS.size]

/** Days of the current streak, counted from 1, whose reward has not been collected. */
fun PlayerState.unclaimedStreak(today: Long): IntRange {
    val streak = streakOn(today)
    val claimed = (lastClaimDay - (lastWinDay - streak)).coerceIn(0, streak.toLong()).toInt()
    return claimed + 1..streak
}
