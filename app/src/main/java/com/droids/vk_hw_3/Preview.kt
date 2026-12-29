package com.droids.vk_hw_3

import com.droids.vk_hw_3.ui.dimen
import com.droids.vk_hw_3.ui.KitText

import com.droids.vk_hw_3.data.AppData
import com.droids.vk_hw_3.data.Presentation
import com.droids.vk_hw_3.ui.splitSlides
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

@Composable
fun PreviewScreen(deck: Presentation?, start: Int, onBack: () -> Unit) {
    val slides = remember(deck) { splitSlides(deck?.markdown.orEmpty()) }
    var exporting by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal=screenPadding),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(vertical = screenPadding), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            KitText(stringResource(R.string.preview), MaterialTheme.typography.headlineSmall)
        }
        if (deck == null || slides.isEmpty()) {
            Text(stringResource(R.string.empty_slides))
            return@Column
        }
        if (exporting) Export(deck) { exporting = false }
        val scroll = rememberLazyListState(start.coerceIn(slides.indices))
        LazyColumn(Modifier.weight(1f).widthIn(max=dimen(R.dimen.preview_max_width)),state=scroll,verticalArrangement=Arrangement.spacedBy(sectionGap)) {
            items(slides.size) { i -> Slide(slides[i],deck.themeId,interactive=true) }
        }
        Box(Modifier.padding(vertical=screenPadding)) { Action(R.string.export) { exporting=true } }
    }
}

@Composable
fun ThemeScreen(lib: AppData, current: Int, applied: Map<Int, Long>, onBack: () -> Unit, applyChoice: (Int) -> Unit) {
    val now = screenTime()
    val context = androidx.compose.ui.platform.LocalContext.current
    val used = lib.presentations.sortedByDescending { it.updated.toLongOrNull() ?: 0L }
        .distinctBy { it.themeId }.associateBy { it.themeId }
    val order = lib.themes.sortedWith(
        compareByDescending<com.droids.vk_hw_3.data.SlideTheme> { applied[it.id] ?: 0L }
            .thenBy { used.keys.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }
    )
    var selected by rememberSaveable { mutableIntStateOf(order.find { it.id == current }?.id ?: order.firstOrNull()?.id ?: 0) }
    var details by rememberSaveable { mutableIntStateOf(-1) }
    lib.themes.find { it.id == details }?.let { theme ->
        Sheet(theme.name, { details = -1 }) {
            Slide("# " + stringResource(R.string.sample), theme.id)
            Spacer(Modifier.height(screenPadding))
            Action(R.string.apply) { applyChoice(theme.id) }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal=screenPadding)) {
        LazyVerticalGrid(GridCells.Adaptive(gridCellWidth),Modifier.weight(1f),
            horizontalArrangement=Arrangement.spacedBy(screenPadding),verticalArrangement=Arrangement.Top) {
            item(span={GridItemSpan(maxLineSpan)}) {
                LibraryHeading(stringResource(R.string.themes),stringResource(R.string.available))
            }
            if (order.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.empty_themes))
            }
            items(order,key={it.id}) { theme ->
                val i = theme.id

                Column(Modifier.padding(bottom=sectionGap).clickable { selected=i }) {
                    Box {
                        Slide("# "+stringResource(R.string.sample),i)
                        androidx.compose.animation.AnimatedVisibility(i==selected,Modifier.align(Alignment.BottomEnd)) { Row(
                            Modifier.padding(smallGap).background(gray,round)
                                .padding(horizontal=smallGap,vertical=dimen(R.dimen.s4)),verticalAlignment=Alignment.CenterVertically) {
                                KitIcon(R.drawable.kit_tick,size=dimen(R.dimen.icon_chip))
                                Spacer(Modifier.width(dimen(R.dimen.s2)))
                                KitText(stringResource(R.string.selected), MaterialTheme.typography.labelSmall)
                            } }
                    }
                    CardCaption(theme.name, applied[i]?.let { relativeTime(context, it, now) }
                        ?: used[i]?.let { updatedLabel(context, it.updated, now) }
                        ?: stringResource(R.string.unused_theme)) { details=i }
                }
            }
        }
        Spacer(Modifier.height(screenPadding))
        Action(R.string.cancel,true,onBack)
        if (order.any { it.id == selected }) {
            Spacer(Modifier.height(dimen(R.dimen.s10)))
            Action(R.string.apply) { applyChoice(selected) }
        }
        Spacer(Modifier.height(screenPadding))
    }
}
