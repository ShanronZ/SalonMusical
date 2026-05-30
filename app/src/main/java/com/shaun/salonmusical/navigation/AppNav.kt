package com.shaun.salonmusical.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shaun.salonmusical.ui.home.HomeScreen
import com.shaun.salonmusical.ui.room.RoomScreen

@Composable
fun AppNav() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onEnterRoom = { code, displayName ->
                    navController.navigate("room/$code/${Uri.encode(displayName)}")
                }
            )
        }
        composable(
            route = "room/{code}/{name}",
            arguments = listOf(
                navArgument("code") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val code = backStackEntry.arguments?.getString("code").orEmpty()
            val name = Uri.decode(backStackEntry.arguments?.getString("name").orEmpty())
            RoomScreen(
                code = code,
                displayName = name,
                onLeave = { navController.popBackStack() }
            )
        }
    }
}
