package com.ls.entertainment.puzzleidol.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {
    private var time = 1_000_000L
    private var limits = AdLimits()
    private val policy = AdPolicy({ limits }, { time })

    private fun passSeconds(seconds: Long) {
        time += seconds * 1000
    }

    @Test
    fun interstitial_everyThirdBreak() {
        val due = (1..3).map { policy.interstitialDue() }
        assertEquals(listOf(false, false, true), due)
        policy.interstitialShown()
        passSeconds(600)
        assertEquals(listOf(false, false, true), (1..3).map { policy.interstitialDue() })
    }

    @Test
    fun interstitial_waitsForTheGap_thenTakesTheNextBreak() {
        policy.fullScreenShown()
        repeat(3) { assertFalse(policy.interstitialDue()) }
        passSeconds(90)
        assertTrue(policy.interstitialDue())
    }

    @Test
    fun appOpen_keepsItsDistanceFromOtherFullScreenAds() {
        assertTrue(policy.appOpenDue())
        policy.fullScreenShown()
        passSeconds(239)
        assertFalse(policy.appOpenDue())
        passSeconds(1)
        assertTrue(policy.appOpenDue())
    }

    @Test
    fun comingBack_greetsOnce_butNotAtLaunch() {
        val tracker = ReturnTracker()
        tracker.foreground()
        assertFalse(tracker.resumed(ownScreen = true))
        tracker.foreground()
        assertTrue(tracker.resumed(ownScreen = true))
        assertFalse(tracker.resumed(ownScreen = true))
    }

    @Test
    fun comingBackToAnAd_doesNotFollowItWithAnotherOne() {
        val tracker = ReturnTracker()
        tracker.foreground()
        tracker.foreground()
        assertFalse(tracker.resumed(ownScreen = false)) // the ad that was showing
        assertFalse(tracker.resumed(ownScreen = true)) // it closes
    }

    @Test
    fun comingBackFromSomethingWeOpened_isQuiet() {
        val tracker = ReturnTracker()
        tracker.foreground()
        tracker.skipNext()
        tracker.foreground()
        assertFalse(tracker.resumed(ownScreen = true))
        tracker.foreground()
        assertTrue(tracker.resumed(ownScreen = true))
    }

    @Test
    fun switchedOff_nothingIsDue() {
        limits = AdLimits(enabled = false)
        repeat(9) { assertFalse(policy.interstitialDue()) }
        assertFalse(policy.appOpenDue())
    }
}
