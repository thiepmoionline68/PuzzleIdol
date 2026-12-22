package com.ls.entertainment.puzzleidol.data.di

import com.ls.entertainment.puzzleidol.data.player.PlayerDao
import com.ls.entertainment.puzzleidol.data.player.PlayerDatabase
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.data.player.RoomPlayerRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PlayerModule {
    @Binds
    abstract fun repository(impl: RoomPlayerRepository): PlayerRepository

    companion object {
        @Provides
        fun dao(database: PlayerDatabase): PlayerDao = database.playerDao()
    }
}
