package ru.slidebook

import android.content.Intent
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.scale

class Preview:Screen() {
    @Composable override fun Content(lib:Library) {
        val deck=remember { runCatching {
            val obj=org.json.JSONObject(java.io.File(cacheDir,"draft.json").readText())
            Deck(obj.getString("id"),obj.getString("title"),obj.getString("date"),obj.getInt("theme"),obj.getString("body"))
        }.getOrNull() }
        if(deck==null) { Text(stringResource(R.string.empty)); return }
        var exporting by rememberSaveable { mutableStateOf(false) }
        if(exporting) Export(deck) { exporting=false }
        Column(Modifier.fillMaxSize().padding(horizontal=screenPadding),horizontalAlignment=Alignment.CenterHorizontally) {
            Header(stringResource(R.string.preview))
            val scroll=rememberLazyListState(intent.getIntExtra("index",0))
            LazyColumn(Modifier.weight(1f).widthIn(max=620.dp),state=scroll,verticalArrangement=Arrangement.spacedBy(sectionGap)) {
                items(deck.slides.size) { i -> Slide(deck.slides[i],deck.theme,interactive=true) }
            }
            Box(Modifier.padding(vertical=screenPadding)) { Action(R.string.export) { exporting=true } }
        }
    }
}

class Themes:Screen() {
    @Composable override fun Content(lib:Library) {
        val now=clockTime()
        val order=remember(lib.appliedAt) { lib.recentThemes }
        var selected by rememberSaveable { mutableIntStateOf(intent.getIntExtra("theme",order.firstOrNull() ?: 0)) }
        var details by rememberSaveable { mutableIntStateOf(-1) }
        fun applyChoice(id:Int) {
            model.applyTheme(id)
            setResult(RESULT_OK,Intent().putExtra("theme",id))
            finish()
        }
        if(details in lib.themes.indices) Sheet(lib.themes[details],{details=-1}) {
            Slide("# "+stringResource(R.string.sample),details)
            Spacer(Modifier.height(screenPadding))
            Action(R.string.apply) { applyChoice(details) }
        }
        Column(Modifier.fillMaxSize().padding(horizontal=screenPadding)) {
            LazyVerticalGrid(GridCells.Adaptive(gridCellWidth),Modifier.weight(1f),
                horizontalArrangement=Arrangement.spacedBy(screenPadding),verticalArrangement=Arrangement.Top) {
                item(span={GridItemSpan(maxLineSpan)}) {
                    LibraryHeading(stringResource(R.string.themes),stringResource(R.string.available))
                }
                items(order,key={it}) { i ->

                    Column(Modifier.padding(bottom=sectionGap).clickable { selected=i }) {
                        Box {
                            Slide("# "+stringResource(R.string.sample),i)
                            androidx.compose.animation.AnimatedVisibility(i==selected,Modifier.align(Alignment.BottomEnd)) { Row(
                                Modifier.padding(smallGap).background(gray,round)
                                    .padding(horizontal=smallGap,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
                                    KitIcon(R.drawable.kit_tick,size=12)
                                    Spacer(Modifier.width(2.dp))
                                    Text(stringResource(R.string.selected),Modifier.capHeight(7),fontSize=captionSize)
                                } }
                        }
                        val used=lib.appliedAt[i] ?: 0L
                        CardCaption(lib.themes[i],if(used>0) relativeTime(this@Themes,used,now)
                            else stringResource(R.string.unused_theme)) { details=i }
                    }
                }
            }
            Spacer(Modifier.height(screenPadding))
            Action(R.string.cancel,true) { finish() }
            Spacer(Modifier.height(10.dp))
            Action(R.string.apply) {
                if(selected in lib.themes.indices) applyChoice(selected)
            }
            Spacer(Modifier.height(screenPadding))
        }
    }
}
