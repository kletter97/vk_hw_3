package com.droids.vk_hw_3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.droids.vk_hw_3.ui.AppTheme
import com.droids.vk_hw_3.ui.PetrEditorScreen
import com.droids.vk_hw_3.ui.PetrHomeScreen
import com.droids.vk_hw_3.ui.PreviewScreen
import com.droids.vk_hw_3.ui.ThemeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize()) { AppNavigation() }
            }
        }
    }
}

private const val NEW_ID = -1

@Composable
private fun AppNavigation() {
    val nav = rememberNavController()
    // Аргумент экранов - id презентации, передаётся через Bundle
    val idArgument = listOf(navArgument("id") { type = NavType.IntType })

    NavHost(
        navController = nav,
        startDestination = "home",
        modifier = Modifier.safeDrawingPadding(),
        enterTransition = { slideInHorizontally { it } },
        exitTransition = { slideOutHorizontally { -it } },
        popEnterTransition = { slideInHorizontally { -it } },
        popExitTransition = { slideOutHorizontally { it } },
    ) {
        composable("home") {
            PetrHomeScreen(
                onOpen = { nav.navigate("editor/$it") },
                onCreate = { nav.navigate("themes/$NEW_ID") },
            )
        }
        composable("editor/{id}", idArgument) { entry ->
            val id = entry.arguments!!.getInt("id")
            PetrEditorScreen(
                id = id,
                onBack = { nav.popBackStack() },
                onThemes = { nav.navigate("themes/$id") },
                onPreview = { nav.navigate("preview/$id") },
            )
        }
        composable("preview/{id}", idArgument) { entry ->
            PreviewScreen(id = entry.arguments!!.getInt("id"), onBack = { nav.popBackStack() })
        }
        composable("themes/{id}", idArgument) { entry ->
            ThemeScreen(
                id = entry.arguments!!.getInt("id"),
                onBack = { nav.popBackStack() },
                onCreated = { nav.navigate("editor/$it") { popUpTo("home") } },
            )
        }
    }
}