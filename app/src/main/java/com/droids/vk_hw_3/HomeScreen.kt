package com.droids.vk_hw_3

import com.droids.vk_hw_3.ui.dimen
import com.droids.vk_hw_3.ui.KitText

import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

@Composable fun KitIcon(id:Int,label:Int?=null,size:Dp=dimen(R.dimen.icon),modifier:Modifier=Modifier) {
    Icon(painterResource(id),label?.let { stringResource(it) },modifier.size(size))
}
@Composable fun BackButton(click:()->Unit) {
    com.droids.vk_hw_3.ui.BackButton(click)
    Spacer(Modifier.width(smallGap))
}

@Composable fun LibraryHeading(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(top = dimen(R.dimen.s38))) {
        KitText(title, MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(dimen(R.dimen.s38)))
        KitText(subtitle, MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(screenPadding))
    }
}

@Composable fun CardCaption(title:String,detail:String?=null,more:(()->Unit)?=null) {
    Row(Modifier.fillMaxWidth().padding(top=dimen(R.dimen.s6)),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth()) {
                KitText(title, MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            if(detail!=null) {
                Spacer(Modifier.height(dimen(R.dimen.s6)))
                KitText(detail, MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        if(more!=null) Box(Modifier.padding(start=dimen(R.dimen.s6)).size(dimen(R.dimen.icon)).clickable(onClick=more)) {
            KitIcon(R.drawable.kit_more,R.string.more)
        }
    }
}

@Composable fun Action(label:Int,light:Boolean=false,click:()->Unit) {
    val icon=when(label) {
        R.string.create -> R.drawable.kit_add
        R.string.export -> R.drawable.kit_share
        R.string.rename -> R.drawable.kit_rename
        R.string.delete -> R.drawable.kit_delete
        R.string.apply -> R.drawable.kit_apply
        R.string.cancel -> R.drawable.kit_back
        else -> null
    }
    com.droids.vk_hw_3.ui.KitButton(
        onClick = click,
        modifier = Modifier.fillMaxWidth().height(controlSize),
        kind = if (light) com.droids.vk_hw_3.ui.Kind.Secondary else com.droids.vk_hw_3.ui.Kind.Primary,
        shape = kitButton
    ) {
        icon?.let { KitIcon(it); Spacer(Modifier.width(dimen(R.dimen.s4))) }
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Modifier.slidePress(radius: Dp, highlightPadding: Dp = 0.dp, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val opacity by animateFloatAsState(
        targetValue = when {
            pressed -> 0.14f
            hovered -> 0.08f
            else -> 0f
        },
        animationSpec = tween(if (pressed) 60 else 120),
        label = "slideHighlight"
    )
    val highlight = ink
    return clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .drawWithContent {
            drawContent()
            if (opacity > 0f) {
                val extra = highlightPadding.toPx()
                drawRoundRect(
                    color = highlight.copy(alpha = opacity),
                    topLeft = Offset(-extra, -extra),
                    size = Size(size.width + 2 * extra, size.height + 2 * extra),
                    cornerRadius = CornerRadius(radius.toPx() + extra)
                )
            }
        }
}

@Composable
fun HomeScreen(onOpen: (Int) -> Unit, onCreate: () -> Unit) {
    com.droids.vk_hw_3.ui.Loadable { lib ->
        val now = screenTime()
        val context = androidx.compose.ui.platform.LocalContext.current
        var menu by rememberSaveable { mutableStateOf<Int?>(null) }
        lib.presentations.find { it.id == menu }?.let { Actions(it) { menu = null } }
        Column(Modifier.fillMaxSize()) {
            val area=Modifier.weight(1f).fillMaxWidth().padding(horizontal=screenPadding)
            val decks = remember(lib.presentations) { lib.presentations.sortedByDescending { it.updated.toLongOrNull() ?: 0L } }
            LazyVerticalGrid(GridCells.Adaptive(gridCellWidth),area,
                    horizontalArrangement=Arrangement.spacedBy(screenPadding),verticalArrangement=Arrangement.Top) {
                    item(span={GridItemSpan(maxLineSpan)}) {
                        Column {
                            LibraryHeading(stringResource(greeting(now),lib.user.name),stringResource(R.string.recent))
                            if(decks.isEmpty()) Text(stringResource(R.string.empty))
                        }
                    }
                    items(decks,key={it.id}) { deck ->
                        val captionPadding = dimen(R.dimen.s4)
                        Column(Modifier.padding(bottom = sectionGap - captionPadding).slidePress(cardRadius, dimen(R.dimen.s4)) {
                            onOpen(deck.id)
                        }.padding(bottom = captionPadding)) {
                            Slide(com.droids.vk_hw_3.ui.splitSlides(deck.markdown).firstOrNull().orEmpty(), deck.themeId)
                            Box(Modifier.padding(horizontal = smallGap)) {
                                CardCaption(deck.title, updatedLabel(context, deck.updated, now)) { menu=deck.id }
                            }
                        }
                    }
                    item {
                        Box(Modifier.aspectRatio(182f/102).clip(round).background(gray).clickable { onCreate() },
                            contentAlignment=Alignment.Center) { KitIcon(R.drawable.kit_add,R.string.create,dimen(R.dimen.icon_add)) }
                    }
                }
            Box(Modifier.padding(horizontal=screenPadding,vertical=screenPadding)) { Action(R.string.create) { onCreate() } }
        }
    }
}
