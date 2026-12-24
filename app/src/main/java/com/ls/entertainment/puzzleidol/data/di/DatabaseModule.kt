package com.ls.entertainment.puzzleidol.data.di

import com.ls.entertainment.puzzleidol.data.player.MIGRATION_6_7
import com.ls.entertainment.puzzleidol.data.player.MIGRATION_5_6
import com.ls.entertainment.puzzleidol.data.player.MIGRATION_4_5
import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.ls.entertainment.puzzleidol.data.player.MIGRATION_1_2
import com.ls.entertainment.puzzleidol.data.player.MIGRATION_2_3
import com.ls.entertainment.puzzleidol.data.player.MIGRATION_3_4
import com.ls.entertainment.puzzleidol.data.player.PlayerDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): PlayerDatabase = Room
        .databaseBuilder(context, PlayerDatabase::class.java, "player.db")
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
        .build()
}
