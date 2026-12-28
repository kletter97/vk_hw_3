package ru.slidebook

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject

data class Deck(val id:String, val title:String, val date:String, val theme:Int, val body:String, val savedAt:Long=0) {
    val slides get() = body.split(Regex("(?m)^---[ \\t]*\\r?$")).map { it.trim() }.filter { it.isNotEmpty() }
    fun json() = JSONObject().put("id",id).put("title",title).put("date",date)
        .put("theme",theme).put("body",body).toString()
}

data class Library(val name:String, val email:String, val team:String, val themes:List<String>,
                   val decks:List<Deck>, val appliedAt:Map<Int,Long>) {
    val recentThemes get()=themes.indices.sortedByDescending { appliedAt[it] ?: 0L }
}

sealed interface State {
    data object Loading:State
    data object Failed:State
    data class Ready(val library:Library):State
}

class SlidebookApp:Application() {
    val library=MutableStateFlow<State>(State.Loading)
    var started=false
}

class LibraryModel(app:Application):AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("library", Context.MODE_PRIVATE)
    private val session=app as SlidebookApp
    val state=session.library

    init { if(!session.started) load() }

    fun load(json: String? = null) = CoroutineScope(Dispatchers.Main.immediate).launch {
        session.started=true
        state.value = State.Loading
        delay(2000)
        state.value = try {
            withContext(Dispatchers.IO) {
                val source = json ?: session.assets.open("library.json").bufferedReader().use { it.readText() }
                val root = JSONObject(source)
                val names = root.getJSONArray("themes")
                val themes = List(names.length()) { names.getString(it) }
                val items = root.getJSONArray("decks")
                val firstRun=prefs.getLong("sampleEpoch",0L).takeIf { it>0 } ?: System.currentTimeMillis().also {
                    prefs.edit().putLong("sampleEpoch",it).apply()
                }
                val decks = linkedMapOf<String,Deck>()
                fun decode(obj:JSONObject):Deck {
                    val id=obj.getString("id")
                    val saved=if(obj.has("minutesAgo")) firstRun-obj.getLong("minutesAgo")*60000L
                        else prefs.getLong("time:"+id,firstRun)
                    val deck=Deck(id,obj.getString("title"),android.text.format.DateFormat.getTimeFormat(session).format(java.util.Date(saved)),
                        obj.getInt("theme"),obj.getString("body"),saved)
                    require(deck.theme in themes.indices && deck.slides.isNotEmpty() && deck.title.isNotBlank())
                    return deck
                }
                repeat(items.length()) {
                    val deck = decode(items.getJSONObject(it))
                    require(decks.put(deck.id,deck) == null)
                }
                val edited = prefs.all.filterKeys { it.startsWith("deck:") }
                    .map { decode(JSONObject(it.value as String)) }.sortedByDescending { prefs.getLong("time:"+it.id,0L) }
                val ids = edited.map { it.id }.toSet()
                val all=(edited + decks.values.filter { it.id !in ids })
                    .filterNot { prefs.getBoolean("deleted:"+it.id,false) }
                val migration=prefs.edit()
                val applied=themes.indices.associateWith { id ->
                    val key="applied:$id"
                    if(prefs.contains(key)) prefs.getLong(key,0L)
                    else (all.filter { it.theme==id }.maxOfOrNull { it.savedAt } ?: 0L)
                        .also { migration.putLong(key,it) }
                }
                migration.apply()
                State.Ready(Library(root.getString("name"),root.getString("email"),root.getString("team"),
                    themes,all,applied))
            }
        } catch (e:CancellationException) { throw e }
          catch (_:Exception) { State.Failed }
    }

    fun applyTheme(id:Int) {
        val lib=(state.value as? State.Ready)?.library ?: return
        require(id in lib.themes.indices)
        val now=System.currentTimeMillis()
        prefs.edit().putLong("applied:$id",now).apply()
        state.value=State.Ready(lib.copy(appliedAt=lib.appliedAt+(id to now)))
    }

    fun remove(lib:Library,deck:Deck) {
        prefs.edit().remove("deck:"+deck.id).putBoolean("deleted:"+deck.id,true).apply()
        state.value=State.Ready(lib.copy(decks=lib.decks-deck))
    }

    fun save(input:Deck) {
        val now=System.currentTimeMillis()
        val deck=input.copy(savedAt=now,date=android.text.format.DateFormat.getTimeFormat(session).format(java.util.Date(now)))
        val lib=(state.value as? State.Ready)?.library
        if(lib!=null) state.value=State.Ready(lib.copy(decks=listOf(deck)+lib.decks.filterNot { it.id==deck.id }))
        prefs.edit().putString("deck:"+deck.id,deck.json())
            .putLong("time:"+deck.id,now).apply()
    }
}
