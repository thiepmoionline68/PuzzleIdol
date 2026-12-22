package com.ls.entertainment.puzzleidol

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.ls.entertainment.puzzleidol.data.di.DatabaseModule
import com.ls.entertainment.puzzleidol.data.player.PlayerDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** UI tests start from a brand new player every time. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): PlayerDatabase = Room
        .inMemoryDatabaseBuilder(context, PlayerDatabase::class.java)
        .setDriver(BundledSQLiteDriver())
        .build()
}
