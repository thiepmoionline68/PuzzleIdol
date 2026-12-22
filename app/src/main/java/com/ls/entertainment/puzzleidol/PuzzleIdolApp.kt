package com.ls.entertainment.puzzleidol

import android.app.Application
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class PuzzleIdolApp : Application() {
    @Inject lateinit var catalog: CatalogRepository

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch { catalog.refresh() }
    }
}
