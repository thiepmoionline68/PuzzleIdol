package com.ls.entertainment.puzzleidol.data.player

import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

interface PlayerRepository {
    val player: Flow<PlayerState>
    suspend fun setTutorialSeen()
    suspend fun recordCompletion(pictureId: String, difficulty: Difficulty)
}

class RoomPlayerRepository @Inject constructor(private val dao: PlayerDao) : PlayerRepository {
    override val player: Flow<PlayerState> = combine(dao.player(), dao.stars()) { row, stars ->
        PlayerState(
            coins = row?.coins ?: 0,
            streakDays = row?.streakDays ?: 0,
            tutorialSeen = row?.tutorialSeen ?: false,
            stars = stars
                .mapNotNull { star ->
                    Difficulty.entries.find { it.name == star.difficulty }?.let { star.pictureId to it }
                }
                .groupBy({ it.first }, { it.second })
                .mapValues { it.value.toSet() },
        )
    }

    override suspend fun setTutorialSeen() {
        dao.createPlayer(PlayerEntity())
        dao.markTutorialSeen()
    }

    override suspend fun recordCompletion(pictureId: String, difficulty: Difficulty) {
        dao.addStar(StarEntity(pictureId, difficulty.name))
    }
}
