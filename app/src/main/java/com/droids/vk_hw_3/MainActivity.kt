package com.droids.vk_hw_3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.droids.vk_hw_3.ui.AppTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.droids.vk_hw_3.data.Presentation
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import com.droids.vk_hw_3.data.Repository
import com.droids.vk_hw_3.ui.Loadable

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
    val applied = rememberSaveable { mutableStateOf(hashMapOf<Int, Long>()) }
    var selectedTheme by rememberSaveable { mutableIntStateOf(0) }
    var preview by rememberSaveable { mutableStateOf<String?>(null) }
    var startSlide by rememberSaveable { mutableIntStateOf(0) }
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
            HomeScreen(
                onOpen = {
                    selectedTheme = Repository.presentation(it)?.themeId ?: 0
                    nav.navigate("editor/$it")
                },
                onCreate = {
                    selectedTheme = 0
                    nav.navigate("themes/$NEW_ID")
                },
            )
        }
        composable("editor/{id}", idArgument) { entry ->
            val id = entry.arguments!!.getInt("id")
            Loadable {
                EditorScreen(id, selectedTheme,
                    onBack = { nav.popBackStack() },
                    onThemes = { nav.navigate("themes/$id") },
                    onPreview = { draft, index ->
                        preview = Json.encodeToString(draft)
                        startSlide = index
                        nav.navigate("preview/$id")
                    },
                )
            }
        }
        composable("preview/{id}", idArgument) { entry ->
            Loadable {
                val draft = remember(preview) { preview?.let { Json.decodeFromString<Presentation>(it) } }
                PreviewScreen(draft ?: Repository.presentation(entry.arguments!!.getInt("id")), startSlide) {
                    nav.popBackStack()
                }
            }
        }
        composable("themes/{id}", idArgument) { entry ->
            val id = entry.arguments!!.getInt("id")
            Loadable { data ->
                ThemeScreen(data, selectedTheme, applied.value, onBack = { nav.popBackStack() }) { theme ->
                    applied.value = HashMap(applied.value).apply { put(theme, System.currentTimeMillis()) }
                    selectedTheme = theme
                    if (id == NEW_ID) {
                        nav.navigate("editor/$NEW_ID") { popUpTo("home") }
                    } else nav.popBackStack()
                }
            }
        }
    }
}
