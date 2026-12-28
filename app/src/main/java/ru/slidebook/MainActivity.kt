package ru.slidebook

import android.content.Intent
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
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
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable fun KitIcon(id:Int,label:Int?=null,size:Int=16,modifier:Modifier=Modifier) {
    Icon(painterResource(id),label?.let { stringResource(it) },modifier.size(size.dp))
}
@Composable fun BackButton(click:()->Unit) {
    Box(Modifier.size(controlSize).clip(kitButton).border(1.dp,ink,kitButton).clickable(onClick=click),
        contentAlignment=Alignment.Center) { KitIcon(R.drawable.kit_back,R.string.back) }
    Spacer(Modifier.width(smallGap))
}

abstract class Screen:ComponentActivity() {
    val model by viewModels<LibraryModel>()
    val child = registerForActivityResult(StartActivityForResult()) {
        if(it.resultCode == RESULT_OK) {
            setResult(RESULT_OK)

        }
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SlidebookTheme {
                Box(Modifier.fillMaxSize().background(paper).safeDrawingPadding().imePadding(),
                    contentAlignment=Alignment.Center) {
                    val state=model.state.collectAsStateWithLifecycle().value
                    Crossfade(state::class,animationSpec=tween(170),label="load") { kind ->
                        val snapshot=remember(kind) { state }
                        val s=if(state::class==kind) state else snapshot
                        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                        when(s) {
                        State.Loading -> CircularProgressIndicator()
                        State.Failed -> Column(horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.error))
                            Button(onClick={model.load()}) { Text(stringResource(R.string.retry)) }
                        }
                        is State.Ready -> Content(s.library)
                        }
                        }
                    }
                }
            }
        }
    }

    @Composable fun clockTime():Long {
        val now by produceState(System.currentTimeMillis()) {
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while(true) {
                    value=System.currentTimeMillis()
                    kotlinx.coroutines.delay(10000L-value%10000L)
                }
            }
        }
        return now
    }

    @Composable abstract fun Content(lib:Library)

    @Composable fun Header(label:String,actions:@Composable RowScope.()->Unit={}) {
        Row(Modifier.fillMaxWidth().padding(vertical=screenPadding),verticalAlignment=Alignment.CenterVertically) {
            BackButton { onBackPressedDispatcher.onBackPressed() }
            Text(label,Modifier.weight(1f).capHeight(19),fontFamily=charis,fontWeight=FontWeight.Bold,
                fontSize=titleSize,lineHeight=titleLineHeight,maxLines=1,overflow=TextOverflow.Ellipsis)
            actions()
        }
    }
}

fun Modifier.capHeight(height:Int)=layout { measurable,constraints ->
    val child=measurable.measure(constraints.copy(minHeight=0))
    val first=child[FirstBaseline]
    val last=child[LastBaseline]
    val cap=height.sp.roundToPx()
    layout(child.width,(last-first+cap).coerceIn(constraints.minHeight,constraints.maxHeight)) {
        child.placeRelative(0,cap-first)
    }
}

@Composable fun Heading(text:String,size:Int=28) {
    Text(text,Modifier.capHeight(if(size==48) 32 else 19),fontFamily=charis,fontWeight=FontWeight.Bold,
        fontSize=size.sp,lineHeight=if(size==48) 54.sp else titleLineHeight)
}

@Composable fun LibraryHeading(title:String,subtitle:String) {
    Column(Modifier.fillMaxWidth().padding(top=38.dp)) {
        Heading(title,48)
        Spacer(Modifier.height(54.dp))
        Heading(subtitle)
        Spacer(Modifier.height(screenPadding))
    }
}

@Composable fun CardCaption(title:String,detail:String?=null,more:(()->Unit)?=null) {
    Row(Modifier.fillMaxWidth().padding(top=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().heightIn(min=13.dp)) {
                Text(title,Modifier.capHeight(9),fontFamily=charis,fontWeight=FontWeight.Bold,
                    fontSize=labelSize,lineHeight=18.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            if(detail!=null) {
                Spacer(Modifier.height(6.dp))
                Text(detail,Modifier.capHeight(7),fontSize=captionSize,lineHeight=captionLineHeight,maxLines=1)
            }
        }
        if(more!=null) Box(Modifier.padding(start=6.dp).size(16.dp).clickable(onClick=more)) {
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
    Row(Modifier.fillMaxWidth().height(controlSize).clip(kitButton)
        .background(if(light) gray else ink).clickable(onClick=click),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
        CompositionLocalProvider(LocalContentColor provides if(light) ink else paper) {
            icon?.let { KitIcon(it); Spacer(Modifier.width(4.dp)) }
            Text(stringResource(label),fontFamily=charis,fontWeight=FontWeight.Bold,fontSize=labelSize,lineHeight=18.sp)
        }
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
    return clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .drawWithContent {
            drawContent()
            if (opacity > 0f) {
                val extra = highlightPadding.toPx()
                drawRoundRect(
                    color = ink.copy(alpha = opacity),
                    topLeft = Offset(-extra, -extra),
                    size = Size(size.width + 2 * extra, size.height + 2 * extra),
                    cornerRadius = CornerRadius(radius.toPx() + extra)
                )
            }
        }
}

class MainActivity:Screen() {
    @Composable override fun Content(lib:Library) {
        val now=clockTime()
        var menu by rememberSaveable { mutableStateOf<String?>(null) }
        lib.decks.find { it.id==menu }?.let { Actions(it,lib,model) { menu=null } }
        val choose=rememberLauncherForActivityResult(StartActivityForResult()) { result ->
            if(result.resultCode==RESULT_OK) child.launch(Intent(this,Editor::class.java)
                .putExtra("theme",result.data?.getIntExtra("theme",0) ?: 0))
        }
        fun create() = choose.launch(Intent(this,Themes::class.java))
        Column(Modifier.fillMaxSize()) {
            val area=Modifier.weight(1f).fillMaxWidth().padding(horizontal=screenPadding)
            val decks=lib.decks
            LazyVerticalGrid(GridCells.Adaptive(gridCellWidth),area,
                    horizontalArrangement=Arrangement.spacedBy(screenPadding),verticalArrangement=Arrangement.Top) {
                    item(span={GridItemSpan(maxLineSpan)}) {
                        Column {
                            LibraryHeading(stringResource(greeting(now),lib.name),stringResource(R.string.recent))
                            if(decks.isEmpty()) Text(stringResource(R.string.empty))
                        }
                    }
                    items(decks,key={it.id}) { deck ->
                        val captionPadding = 4.dp
                        Column(Modifier.padding(bottom = sectionGap - captionPadding).slidePress(cardRadius, 4.dp) {
                            child.launch(Intent(this@MainActivity,Editor::class.java).putExtra("id",deck.id))
                        }.padding(bottom = captionPadding)) {
                            Slide(deck.slides.first(),deck.theme)
                            Box(Modifier.padding(horizontal = smallGap)) {
                                CardCaption(deck.title,relativeTime(this@MainActivity,deck.savedAt,now)) { menu=deck.id }
                            }
                        }
                    }
                    item {
                        Box(Modifier.aspectRatio(182f/102).clip(round).background(gray).clickable { create() },
                            contentAlignment=Alignment.Center) { KitIcon(R.drawable.kit_add,R.string.create,48) }
                    }
                }
            Box(Modifier.padding(horizontal=screenPadding,vertical=screenPadding)) { Action(R.string.create) { create() } }
        }
    }
}




