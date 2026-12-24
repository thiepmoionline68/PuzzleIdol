package com.ls.entertainment.puzzleidol

import javax.inject.Inject
import com.ls.entertainment.puzzleidol.ads.AdsManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import com.ls.entertainment.puzzleidol.databinding.ActivityMainBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()
    @Inject lateinit var ads: AdsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // The screens are dark at the top whatever the system theme: keep light status icons.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(ActivityMainBinding.inflate(layoutInflater).root)
        splash.setKeepOnScreenCondition { viewModel.tutorialSeen.value == null }

        val host = supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
        ads.appOpenAllowed = { host.navController.currentDestination?.id.let { it != null && it !in NO_APP_OPEN } }
        ads.start(this)
        lifecycleScope.launch {
            val seen = viewModel.tutorialSeen.filterNotNull().first()
            val graph = host.navController.navInflater.inflate(R.navigation.nav_graph)
            graph.setStartDestination(if (seen) R.id.homeFragment else R.id.tutorialFragment)
            // Setting the graph also restores a saved back stack after recreation.
            host.navController.graph = graph
        }
    }

    private companion object {
        /** Mid-game, first run, and screens that may show the player's own web content. */
        val NO_APP_OPEN = setOf(
            R.id.tutorialFragment,
            R.id.gameFragment,
            R.id.importFormFragment,
            R.id.importWebFragment,
            R.id.importPickFragment,
            R.id.pictureFragment,
        )
    }
}
