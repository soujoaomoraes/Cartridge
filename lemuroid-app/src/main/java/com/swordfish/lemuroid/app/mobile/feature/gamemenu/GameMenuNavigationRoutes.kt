package com.swordfish.lemuroid.app.mobile.feature.gamemenu

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.swordfish.lemuroid.R

fun NavGraphBuilder.composable(
    route: GameMenuRoute,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    this.composable(route = route.route) { entry ->
        GameMenuScreen { content(entry) }
    }
}

fun NavController.navigateToRoute(route: GameMenuRoute) {
    this.navigate(route.route)
}

enum class GameMenuRoute(
    val route: String,
    val titleId: Int,
    val parent: GameMenuRoute?,
) {
    HOME(
        route = "home",
        titleId = R.string.game_menu_title,
        parent = null,
    ),
    SAVE(
        route = "save",
        titleId = R.string.game_menu_save,
        parent = HOME,
    ),
    LOAD(
        route = "load",
        titleId = R.string.game_menu_load,
        parent = HOME,
    ),
    OPTIONS(
        route = "options",
        titleId = R.string.game_menu_settings,
        parent = HOME,
    ),
    // Cartridge: jogar com amigos (spec 0015).
    NETPLAY(
        route = "netplay",
        titleId = R.string.cartridge_netplay_title,
        parent = HOME,
    ),
    // Cartridge: cabo link do GBA (spec 0016).
    CABO_LINK(
        route = "cabo_link",
        titleId = R.string.cartridge_cabo_link_title,
        parent = HOME,
    ),
    ;

    fun canGoBack(): Boolean = parent != null

    companion object {
        fun findByRoute(route: String): GameMenuRoute = values().first { it.route == route }
    }
}
