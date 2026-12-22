package com.ls.entertainment.puzzleidol.data.model

import androidx.annotation.Keep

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
) {
    val completedCount: Int get() = stars.size
    val hardUnlocked: Boolean get() = completedCount >= HARD_UNLOCK_PICTURES
}
