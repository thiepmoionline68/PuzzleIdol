package com.ls.entertainment.puzzleidol

import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Test
    fun firstRun_tutorialThenHome_nothingBehindHome() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(R.id.startButton)
            await(R.id.homeRoot)
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager
                    .findFragmentById(R.id.navHost) as NavHostFragment
                assertEquals(R.id.homeFragment, host.navController.currentDestination?.id)
                assertNull(host.navController.previousBackStackEntry)
            }
        }
    }

    @Test
    fun gameFlow_backFromComplete_returnsToDifficulty() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(R.id.collectionButton)
            tap(R.id.pictureButton)
            tap(R.id.easyButton)
            tap(R.id.finishButton)
            await(R.id.completeRoot)
            pressBack()
            await(R.id.difficultyRoot)
        }
    }
}

/** Screens appear after database reads that Espresso does not track. */
internal fun await(id: Int, timeoutMillis: Long = 5_000) {
    val deadline = System.currentTimeMillis() + timeoutMillis
    while (true) {
        try {
            onView(withId(id)).check(matches(isDisplayed()))
            return
        } catch (e: Throwable) {
            if (System.currentTimeMillis() > deadline) throw e
            Thread.sleep(50)
        }
    }
}

internal fun tap(id: Int) {
    await(id)
    onView(withId(id)).perform(click())
}
