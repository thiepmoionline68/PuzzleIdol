package com.ls.entertainment.puzzleidol.data.catalog

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemoteConfigCatalogSourceTest {
    @Test
    fun noFirebaseApp_currentNull_refreshNoop() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assumeTrue("Firebase is configured", FirebaseApp.getApps(context).isEmpty())
        val source = RemoteConfigCatalogSource(context)

        source.refresh()

        assertNull(source.current())
    }
}
