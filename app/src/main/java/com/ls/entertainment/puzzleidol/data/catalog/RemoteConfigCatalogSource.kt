package com.ls.entertainment.puzzleidol.data.catalog

import android.content.Context
import android.content.pm.ApplicationInfo
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

private const val KEY = "catalog"

/** Does nothing until the app is built with a google-services.json. */
@Singleton
class RemoteConfigCatalogSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : RemoteCatalogSource {
    private val config: FirebaseRemoteConfig? by lazy {
        if (FirebaseApp.getApps(context).isEmpty()) return@lazy null
        FirebaseRemoteConfig.getInstance().apply {
            // Debug builds always fetch; release keeps the 12 hour default.
            if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
                setConfigSettingsAsync(
                    FirebaseRemoteConfigSettings.Builder().setMinimumFetchIntervalInSeconds(0).build()
                )
            }
        }
    }

    override fun current(): String? = config?.getString(KEY)?.takeIf { it.isNotBlank() }

    override suspend fun refresh() {
        config?.fetchAndActivate()?.await()
    }
}
