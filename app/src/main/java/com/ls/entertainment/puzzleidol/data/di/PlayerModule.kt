package com.ls.entertainment.puzzleidol.data.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.ls.entertainment.puzzleidol.data.player.PlayerDao
import com.ls.entertainment.puzzleidol.data.player.PlayerDatabase
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.data.player.RoomPlayerRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlayerModule {
    @Binds
    abstract fun repository(impl: RoomPlayerRepository): PlayerRepository

    companion object {
        @Provides
        @Singleton
        fun database(@ApplicationContext context: Context): PlayerDatabase = Room
            .databaseBuilder(context, PlayerDatabase::class.java, "player.db")
            .setDriver(BundledSQLiteDriver())
            .build()

        @Provides
        fun dao(database: PlayerDatabase): PlayerDao = database.playerDao()
    }
}
