package com.droids.vk_hw_3.data

import android.content.Context
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class User(val name: String)

@Serializable
data class SlideTheme(val id: Int, val name: String, val background: String, val text: String)

@Serializable
data class Presentation(
    val id: Int,
    val title: String,
    val updated: String,
    val themeId: Int,
    val favorite: Boolean,
    val markdown: String,
)

@Serializable
data class AppData(val user: User, val themes: List<SlideTheme>, val presentations: List<Presentation>)

// Имитация сервера
object Repository {
    private const val FILE = "data.json"
    private const val DELAY_MS = 2000L

    var data by mutableStateOf<AppData?>(null)
        private set

    suspend fun load(context: Context) {
        delay(DELAY_MS)
        if (data == null) {
            data = withContext(Dispatchers.IO) {
                val json = context.assets.open(FILE).bufferedReader().use { it.readText() }
                Json.decodeFromString<AppData>(json)
            }
        }
    }

    fun presentation(id: Int) = data?.presentations?.find { it.id == id }

    fun update(id: Int, change: (Presentation) -> Presentation) =
        edit { list -> list.map { if (it.id == id) change(it) else it } }
    fun theme(id: Int) = data?.themes?.find { it.id == id }

    fun updateTheme(id: Int, change: (SlideTheme) -> SlideTheme) {
        data = data?.let { current ->
            current.copy(themes = current.themes.map { if (it.id == id) change(it) else it })
        }
    }
    fun delete(id: Int) = edit { list -> list.filterNot { it.id == id } }

    fun create(title: String, updated: String, themeId: Int): Int {
        val id = (data?.presentations?.maxOfOrNull { it.id } ?: 0) + 1
        val new = Presentation(id, title, updated, themeId, favorite = false, markdown = "")
        edit { list -> listOf(new) + list }
        return id
    }

    private fun edit(change: (List<Presentation>) -> List<Presentation>) {
        data = data?.let { it.copy(presentations = change(it.presentations)) }
    }
}