package com.ls.entertainment.puzzleidol

import com.ls.entertainment.puzzleidol.ads.AdsManager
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
    /** Created with the process, so it sees the first activity start. */
    @Inject lateinit var ads: AdsManager

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch { catalog.refresh() }
    }
}
