package com.example.reka

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.reka.ui.FavoriteScreen
import com.example.reka.ui.HomeScreen

/** Nama rute untuk tiap layar */
object Routes {
    const val HOME = "home"
    const val FAVORITES = "favorites"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RekaApp() }
    }
}

/** Peta navigasi: Beranda <-> Favorit */
@Composable
fun RekaApp() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(onOpenFavorites = { navController.navigate(Routes.FAVORITES) })
        }
        composable(Routes.FAVORITES) {
            FavoriteScreen(onBack = { navController.popBackStack() })
        }
    }
}
