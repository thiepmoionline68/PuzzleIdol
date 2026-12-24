package com.ls.entertainment.puzzleidol.data.di

import com.ls.entertainment.puzzleidol.ads.AdMobAdsManager
import com.ls.entertainment.puzzleidol.ads.AdsManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface AdsModule {
    @Binds fun ads(impl: AdMobAdsManager): AdsManager
}
