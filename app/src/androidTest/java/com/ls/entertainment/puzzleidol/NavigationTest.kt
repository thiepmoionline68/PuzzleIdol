package com.ls.entertainment.puzzleidol

import android.content.pm.ActivityInfo
import android.view.View
import androidx.core.os.bundleOf
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withChild
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.hamcrest.Matcher
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.startsWith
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
    fun doubleTapCollection_opensOnce() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            val card = withChild(withText("Phong cảnh Việt Nam"))
            await(card)
            onView(card).perform(clickTwiceAtOnce)
            await(R.id.collectionRoot)
            pressBack()
            await(R.id.homeRoot)
        }
    }

    @Test
    fun difficulty_unknownPicture_showsErrorAndNoWayToPlay() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(R.id.startButton)
            await(R.id.homeRoot)
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager
                    .findFragmentById(R.id.navHost) as NavHostFragment
                host.navController.navigate(R.id.difficultyFragment, bundleOf("pictureId" to "gone"))
            }
            await(withText(R.string.load_error))
            onView(withId(R.id.easyButton)).check(matches(not(isEnabled())))
        }
    }

    @Test
    fun phoneLayouts_areLockedToPortrait() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val info = activity.packageManager.getActivityInfo(activity.componentName, 0)
                assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, info.screenOrientation)
            }
        }
    }

    @Test
    fun gameFlow_backFromComplete_returnsToDifficulty() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Phong cảnh Việt Nam"))
            tap(withContentDescription(startsWith("Thuyền trên sông chiều")))
            tap(R.id.easyButton)
            tap(R.id.finishButton)
            await(R.id.completeRoot)
            pressBack()
            await(R.id.difficultyRoot)
        }
    }
}

/** Both clicks land before the screen changes, like a very fast double tap. */
private val clickTwiceAtOnce = object : ViewAction {
    override fun getConstraints(): Matcher<View> = isDisplayed()
    override fun getDescription() = "performClick twice in one frame"
    override fun perform(uiController: UiController, view: View) {
        view.performClick()
        view.performClick()
        uiController.loopMainThreadUntilIdle()
    }
}

/** Screens appear after database reads that Espresso does not track. */
internal fun await(id: Int) = await(withId(id))

internal fun await(matcher: Matcher<View>, timeoutMillis: Long = 5_000) {
    val deadline = System.currentTimeMillis() + timeoutMillis
    while (true) {
        try {
            onView(matcher).check(matches(isDisplayed()))
            return
        } catch (e: Throwable) {
            if (System.currentTimeMillis() > deadline) throw e
            Thread.sleep(50)
        }
    }
}

internal fun tap(id: Int) = tap(withId(id))

internal fun tap(matcher: Matcher<View>) {
    await(matcher)
    onView(matcher).perform(click())
}
