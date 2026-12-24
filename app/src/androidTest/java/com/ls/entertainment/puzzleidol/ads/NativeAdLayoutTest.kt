package com.ls.entertainment.puzzleidol.ads

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.ViewNativeAdBinding
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** A test ad does not always fill, so the card itself is checked without one. */
@RunWith(AndroidJUnit4::class)
class NativeAdLayoutTest {
    @Test
    fun cardInflates_withRoomForVideo() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_PuzzleIdol)
            val card = ViewNativeAdBinding.inflate(LayoutInflater.from(context))
            // Video creatives are refused below 120dp.
            assertTrue(card.media.layoutParams.height >= 120 * context.resources.displayMetrics.density)
        }
    }
}
