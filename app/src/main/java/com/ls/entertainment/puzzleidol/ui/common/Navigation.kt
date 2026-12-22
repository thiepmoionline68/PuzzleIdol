package com.ls.entertainment.puzzleidol.ui.common

import androidx.fragment.app.Fragment
import androidx.navigation.NavDirections
import androidx.navigation.fragment.findNavController

/** A second tap arrives after the screen has already changed; ignore it instead of crashing. */
fun Fragment.navigateSafely(directions: NavDirections) {
    val navController = findNavController()
    if (navController.currentDestination?.getAction(directions.actionId) != null) {
        navController.navigate(directions)
    }
}
