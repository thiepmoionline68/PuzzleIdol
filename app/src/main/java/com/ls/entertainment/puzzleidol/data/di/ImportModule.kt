package com.ls.entertainment.puzzleidol.data.di

import android.content.Context
import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionDao
import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionRepository
import com.ls.entertainment.puzzleidol.data.custom.HttpImageFetcher
import com.ls.entertainment.puzzleidol.data.custom.ImageFetcher
import com.ls.entertainment.puzzleidol.data.custom.ImageImporter
import com.ls.entertainment.puzzleidol.data.custom.ImageProbe
import com.ls.entertainment.puzzleidol.data.custom.RoomCustomCollectionRepository
import com.ls.entertainment.puzzleidol.data.player.PlayerDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File

@Module
@InstallIn(SingletonComponent::class)
interface ImportModule {
    @Binds fun collections(impl: RoomCustomCollectionRepository): CustomCollectionRepository

    companion object {
        @Provides
        fun dao(database: PlayerDatabase): CustomCollectionDao = database.customDao()

        // Not in the backup: downloaded pictures would push it over Google's size limit.
        @Provides
        fun importer(@ApplicationContext context: Context, fetcher: ImageFetcher): ImageImporter =
            ImageImporter(fetcher, File(context.noBackupFilesDir, "imports"))
    }
}

/** Apart from [ImportModule] so UI tests can replace the network alone. */
@Module
@InstallIn(SingletonComponent::class)
interface FetcherModule {
    @Binds fun fetcher(impl: HttpImageFetcher): ImageFetcher
    @Binds fun probe(impl: HttpImageFetcher): ImageProbe
}
