package com.ls.entertainment.puzzleidol

import kotlinx.coroutines.CompletableDeferred
import androidx.test.espresso.matcher.ViewMatchers.hasFocus
import androidx.test.espresso.action.ViewActions.pressImeActionButton
import org.junit.Assert.assertTrue
import com.ls.entertainment.puzzleidol.data.wallpaper.WallpaperTarget
import androidx.test.espresso.action.ViewActions.swipeLeft
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.swipeUp
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import android.content.pm.ActivityInfo
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.core.os.bundleOf
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.CoordinatesProvider
import androidx.test.espresso.action.GeneralClickAction
import androidx.test.espresso.action.GeneralSwipeAction
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.Swipe
import androidx.test.espresso.action.Tap
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withChild
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.SavedGame
import com.ls.entertainment.puzzleidol.data.model.epochDay
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.startsWith
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var player: PlayerRepository

    @Before
    fun inject() {
        hilt.inject()
        FakeWallpapers.reset()
        FakeAds.reset()
    }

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
            val card = withChild(withText("Áo dài"))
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
    fun draggingAPiece_swapsIt_andTheBoardIsThereAfterLeaving() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Áo dài"))
            tap(withContentDescription(startsWith("Nắng chiều")))
            runBlocking {
                player.saveGame("aodai_01", Difficulty.EASY, SavedGame("11,10,9,8,7,6,5,4,3,2,1,0", 0))
            }
            tap(R.id.easyButton)
            await(withText("Lượt: 0"))
            onView(withId(R.id.puzzle)).perform(
                GeneralSwipeAction(Swipe.SLOW, cell(0), cell(2), Press.FINGER)
            )
            await(withText("Lượt: 1"))
            pressBack()
            tap(R.id.easyButton)
            await(withText("Lượt: 1"))
            val saved = runBlocking { player.savedGame("aodai_01", Difficulty.EASY) }
            assertEquals("9,10,11,8,7,6,5,4,3,2,1,0", saved?.tiles)
        }
    }

    @Test
    fun winning_fillsTheAlbum_andPaysTheStreak() {
        runBlocking { player.recordWin("aodai_01", Difficulty.EASY, false, epochDay()) }
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(R.id.streakChip)
            await(withText("Chuỗi 1 ngày!"))
            tap(withText("NHẬN 10 XU"))
            await(withText("20")) // 10 for the win, 10 for the streak
            tap(R.id.albumButton)
            await(withText("1 ảnh đã ghép · chưa có huy hiệu"))
            tap(withContentDescription(startsWith("Nắng chiều")))
            await(R.id.pictureRoot)
            tap(R.id.replayButton)
            await(R.id.difficultyRoot)
        }
    }

    @Test
    fun picture_dragTheFrame_thenSetTheWallpaper() {
        runBlocking { player.recordWin("aodai_01", Difficulty.EASY, false, epochDay()) }
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(R.id.albumButton)
            tap(withContentDescription(startsWith("Nắng chiều")))
            await(allOf(withId(R.id.setButton), isEnabled()))
            tap(R.id.setButton)
            tap(withText("Màn hình khoá"))
            await(withText("Đã đặt hình nền"))
            onView(withId(R.id.crop)).perform(swipeLeft())
            tap(R.id.setButton)
            tap(withText("Cả hai"))
            val (centred, moved) = FakeWallpapers.calls
            assertEquals(WallpaperTarget.LOCK, centred.second)
            assertEquals(WallpaperTarget.BOTH, moved.second)
            assertTrue("dragging left shows more of the right side", moved.first.x > centred.first.x)
        }
    }

    @Test
    fun picture_whenTheLockScreenIsCovered_saysHowToUncoverIt() {
        FakeWallpapers.lockScreenCovered = true
        runBlocking { player.recordWin("aodai_01", Difficulty.EASY, false, epochDay()) }
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(R.id.albumButton)
            tap(withContentDescription(startsWith("Nắng chiều")))
            await(allOf(withId(R.id.setButton), isEnabled()))
            // the home screen is not covered
            tap(R.id.setButton)
            tap(withText("Màn hình chính"))
            await(withText("Đã đặt hình nền"))
            tap(R.id.setButton)
            tap(withText("Màn hình khoá"))
            await(withText("Màn hình khoá đang bị che"))
            await(withText("Mở cài đặt"))
        }
    }

    @Test
    fun picture_onADeviceThatForbidsWallpapers_offersOnlyReplay() {
        FakeWallpapers.allowed = false
        runBlocking { player.recordWin("aodai_01", Difficulty.EASY, false, epochDay()) }
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(R.id.albumButton)
            tap(withContentDescription(startsWith("Nắng chiều")))
            await(withText("Máy này không cho đổi hình nền."))
            onView(withId(R.id.setButton)).check(matches(not(isDisplayed())))
        }
    }

    @Test
    fun emptyAlbum_andNoStreak_explainWhatToDo() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(R.id.streakChip)
            tap(withText("ĐÓNG"))
            tap(R.id.albumButton)
            await(R.id.emptyText)
        }
    }

    @Test
    fun lockedHardLevel_saysWhatIsMissing_andDoesNotStart() {
        runBlocking { player.recordWin("cafe_01", Difficulty.EASY, false, epochDay()) }
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Áo dài"))
            tap(withContentDescription(startsWith("Nắng chiều")))
            tap(R.id.hardButton)
            await(withText("Ghép xong thêm 4 ảnh nữa để mở mức Khó."))
            await(R.id.difficultyRoot)
        }
    }

    @Test
    fun hintWithoutEnoughCoins_saysHowManyAreMissing() {
        // 10 of the 30 coins
        runBlocking { player.recordWin("cafe_01", Difficulty.EASY, false, epochDay()) }
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Áo dài"))
            tap(withContentDescription(startsWith("Nắng chiều")))
            tap(R.id.easyButton)
            await(R.id.gameRoot)
            await(allOf(withId(R.id.hintButton), isEnabled()))
            await(allOf(withId(R.id.coinText), withText("10")))
            tap(R.id.hintButton)
            await(withText("Bạn còn thiếu 20 xu"))
        }
    }

    @Test
    fun ownCollection_isImported_playableWithoutCoins_andDeletable() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(R.id.startButton)
            await(R.id.homeRoot)
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager
                    .findFragmentById(R.id.navHost) as NavHostFragment
                host.navController.navigate(
                    R.id.importPickFragment,
                    bundleOf(
                        "name" to "Của tôi",
                        "pageUrl" to "https://x/",
                        "urls" to arrayOf("https://x/1", "https://x/2"),
                    ),
                )
            }
            tap(withText("THÊM 2 ẢNH"))
            await(withText("Của tôi"))
            await(withText("0/2 ảnh"))
            tap(withContentDescription(startsWith("Của tôi 1")))
            await(withText("DỄ 3×4"))
            tap(R.id.backButton)
            tap(R.id.deleteButton)
            tap(withText("Xoá"))
            await(R.id.homeRoot)
            onView(withText("Của tôi")).check(doesNotExist())
        }
    }

    @Test
    fun pickScreen_filtersBySize() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(R.id.startButton)
            await(R.id.homeRoot)
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager
                    .findFragmentById(R.id.navHost) as NavHostFragment
                host.navController.navigate(
                    R.id.importPickFragment,
                    bundleOf(
                        "name" to "Của tôi",
                        "pageUrl" to "https://x/",
                        "urls" to arrayOf("https://x/1", "https://x/2", "https://x/small"),
                    ),
                )
            }
            await(withText("Đã chọn 2 trong 2 ảnh"))
            await(withContentDescription("Ảnh 1, 600×800"))
            tap(R.id.filterLarge)
            await(withText("Không có ảnh cỡ này"))
            tap(R.id.filterAll)
            await(withText("Đã chọn 2 trong 3 ảnh"))
            await(withContentDescription("Ảnh 3, 100×100"))
        }
    }

    @Test
    fun newCollectionForm_withoutAnAddress_searchesForTheName() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            await(R.id.homeRoot)
            onView(withId(R.id.collectionList)).perform(swipeUp())
            tap(withText("Tạo bộ mới"))
            await(R.id.nameInput)
            onView(withId(R.id.nameInput)).perform(replaceText("meo con"), closeSoftKeyboard())
            tap(R.id.openButton)
            // only the domain until the bar is tapped
            await(withText("www.google.com"))
            onView(withId(R.id.address)).perform(click())
            await(withText("https://www.google.com/search?safe=active&q=meo+con"))
        }
    }

    @Test
    fun browser_takesANewAddress_andGoesBackAndForward() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(R.id.startButton)
            await(R.id.homeRoot)
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager
                    .findFragmentById(R.id.navHost) as NavHostFragment
                host.navController.navigate(
                    R.id.importWebFragment,
                    bundleOf("name" to "a", "url" to "https://one.invalid/"),
                )
            }
            await(withText("one.invalid"))
            onView(withId(R.id.pageBackButton)).check(matches(not(isEnabled())))
            onView(withId(R.id.pageForwardButton)).check(matches(not(isEnabled())))
            onView(withId(R.id.address)).perform(click(), replaceText("http://two.invalid"), pressImeActionButton())
            await(withText("two.invalid"))
            onView(withId(R.id.address)).check(matches(not(hasFocus())))
            await(allOf(withId(R.id.pageBackButton), isEnabled()))
            // a half typed address must not stay after moving in the history
            onView(withId(R.id.address)).perform(click(), replaceText("half"), closeSoftKeyboard())
            tap(R.id.pageBackButton)
            await(withText("one.invalid"))
            await(allOf(withId(R.id.pageForwardButton), isEnabled()))
            tap(R.id.backButton)
            await(R.id.homeRoot)
        }
    }

    @Test
    fun lockedCollection_adStillLoading_showsProgress_thenPays() {
        val load = CompletableDeferred<Boolean>()
        FakeAds.rewardedLoad = load
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Giữa thiên nhiên"))
            tap(withText("Xem quảng cáo +30 xu"))
            await(withText("Đang tải quảng cáo…"))
            assertEquals(0, runBlocking { player.player.first().coins })
            load.complete(true)
            await(allOf(withId(R.id.coinText), withText("30")))
            assertEquals(30, runBlocking { player.player.first().coins })
        }
    }

    @Test
    fun lockedCollection_adThatNeverLoads_saysSo_andPaysNothing() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Giữa thiên nhiên"))
            tap(withText("Xem quảng cáo +30 xu"))
            await(withText("Chưa tải được quảng cáo. Thử lại sau."))
            assertEquals(0, runBlocking { player.player.first().coins })
        }
    }

    @Test
    fun finishedCollection_opensItsChest() {
        runBlocking {
            for (i in 1..10) {
                player.recordWin("aodai_%02d".format(i), Difficulty.EASY, false, epochDay())
            }
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Áo dài"))
            await(withText("Đủ bộ! Chạm rương để nhận 100 xu"))
            tap(R.id.chest)
            await(withText("Bạn nhận được 100 xu!"))
            await(withText("10/10 ảnh · đã mở rương"))
            assertEquals(200, runBlocking { player.player.first().coins })
        }
    }

    @Test
    fun hintWithoutCoins_canBeEarnedByWatchingAnAd() {
        FakeAds.rewardedReady = true
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Áo dài"))
            tap(withContentDescription(startsWith("Nắng chiều")))
            tap(R.id.easyButton)
            await(allOf(withId(R.id.hintButton), isEnabled()))
            tap(R.id.hintButton)
            tap(withText("Xem quảng cáo +30 xu"))
            await(allOf(withId(R.id.coinText), withText("30")))
            assertEquals(30, runBlocking { player.player.first().coins })
        }
    }

    @Test
    fun winScreen_doublesTheCoinsOnce_andLeavingIsAnAdBreak() {
        FakeAds.rewardedReady = true
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Áo dài"))
            tap(withContentDescription(startsWith("Nắng chiều")))
            runBlocking {
                player.saveGame("aodai_01", Difficulty.EASY, SavedGame("1,0,2,3,4,5,6,7,8,9,10,11", 3))
            }
            tap(R.id.easyButton)
            await(withText("Lượt: 3"))
            onView(withId(R.id.puzzle)).perform(tapCell(0))
            onView(withId(R.id.puzzle)).perform(tapCell(1))
            await(R.id.completeRoot)
            await(withText(startsWith("00:0")))
            await(withText("4 lượt"))
            val before = runBlocking { player.player.first().coins }
            onView(withId(R.id.doubleButton)).perform(scrollTo(), click())
            tap(withText("Xem quảng cáo"))
            await(withText("+20 xu"))
            onView(withId(R.id.doubleButton)).check(matches(not(isDisplayed())))
            assertEquals(before + 10, runBlocking { player.player.first().coins })
            onView(withId(R.id.nextButton)).perform(scrollTo(), click())
            await(R.id.difficultyRoot)
            assertEquals(1, FakeAds.interstitialBreaks)
        }
    }

    @Test
    fun lockedCollection_withoutCoins_saysHowManyAreMissing() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Giữa thiên nhiên"))
            await(withText("Bạn còn thiếu 300 xu."))
        }
    }

    @Test
    fun gameFlow_backFromComplete_returnsToDifficulty() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(R.id.startButton)
            tap(withText("Áo dài"))
            tap(withContentDescription(startsWith("Nắng chiều")))
            runBlocking {
                player.saveGame("aodai_01", Difficulty.EASY, SavedGame("1,0,2,3,4,5,6,7,8,9,10,11", 3))
            }
            tap(R.id.easyButton)
            await(withText("Lượt: 3"))
            await(withText(startsWith("00:0")))
            // tap the two swapped pieces
            onView(withId(R.id.puzzle)).perform(tapCell(0))
            onView(withId(R.id.puzzle)).perform(tapCell(1))
            await(R.id.completeRoot)
            onView(withId(R.id.wallpaperButton)).perform(scrollTo(), click())
            await(R.id.pictureRoot)
            pressBack()
            await(R.id.completeRoot)
            pressBack()
            await(R.id.difficultyRoot)
        }
    }
}

/** The middle of a cell on a 3x4 board. */
private fun cell(position: Int) = CoordinatesProvider { view ->
    val origin = IntArray(2).also(view::getLocationOnScreen)
    floatArrayOf(
        origin[0] + view.width * (position % 3 + 0.5f) / 3,
        origin[1] + view.height * (position / 3 + 0.5f) / 4,
    )
}

private fun tapCell(position: Int): ViewAction = GeneralClickAction(
    Tap.SINGLE,
    cell(position),
    Press.FINGER,
    InputDevice.SOURCE_UNKNOWN,
    MotionEvent.BUTTON_PRIMARY,
)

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
