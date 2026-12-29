package com.droids.vk_hw_3

import com.droids.vk_hw_3.ui.dimen
import com.droids.vk_hw_3.ui.KitText

import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.droids.vk_hw_3.data.Presentation
import com.droids.vk_hw_3.data.Repository
import com.droids.vk_hw_3.ui.splitSlides
import androidx.compose.ui.platform.LocalContext


import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.scale
import android.widget.Toast
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.*
import kotlinx.coroutines.*


@Composable
private fun syntax(): VisualTransformation {
    val markdownHeading = colorResource(R.color.editor_header)
    val markdownLink = colorResource(R.color.link)
    val markdownSeparator = colorResource(R.color.editor_delimiter)
    val markdownAccent = colorResource(R.color.editor_marker)
    return VisualTransformation { source ->
        val result=buildAnnotatedString {
            append(source)
            Regex("""(?m)^#{1,6} .*|^---\s*$|$LIST_PREFIX|!\[\[.*?]]""").findAll(source.text).forEach {
                val token=it.value
                val style=when {
                    token.startsWith("#") -> SpanStyle(markdownHeading,fontWeight=FontWeight.Bold)
                    token.startsWith("!") -> SpanStyle(markdownLink)
                    token.startsWith("---") -> SpanStyle(markdownSeparator)
                    token.startsWith("**") -> SpanStyle(fontWeight=FontWeight.Bold)
                    token.startsWith("*") -> SpanStyle(fontStyle=FontStyle.Italic)
                    else -> SpanStyle(markdownAccent)
                }
                if(token.startsWith("![[")) addStyle(style,it.range.first+3,it.range.last-1)
                else addStyle(style,it.range.first,it.range.last+1)
            }
            inlineMarks(source.text).forEach { mark ->
                addStyle(SpanStyle(
                    fontWeight=if(mark.style and BOLD!=0) FontWeight.Bold else null,
                    fontStyle=if(mark.style and ITALIC!=0) FontStyle.Italic else null,
                    textDecoration=if(mark.style and UNDERLINE!=0) TextDecoration.Underline else null
                ),mark.from,mark.until)
            }
            webLink.findAll(source.text).forEach {
                addStyle(SpanStyle(markdownLink,textDecoration=TextDecoration.Underline),
                    it.range.first,it.range.last+1)
            }
        }
        TransformedText(result,OffsetMapping.Identity)
    }
}

private class EditHistory : androidx.lifecycle.ViewModel() {
    val undo = mutableStateListOf<TextFieldValue>()
    val redo = mutableStateListOf<TextFieldValue>()
}

@Composable
fun EditorScreen(
    initialId: Int, theme: Int, onBack: () -> Unit, onThemes: () -> Unit,
    onPreview: (Presentation, Int) -> Unit,
) {
    val context = LocalContext.current
    var id by rememberSaveable { mutableIntStateOf(initialId) }
    val original = Repository.presentation(id)
    val nameDefault = stringResource(R.string.new_title)
    val hint = stringResource(R.string.hint)
    var name by rememberSaveable { mutableStateOf(original?.title ?: nameDefault) }
    var value by rememberSaveable(stateSaver=TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(original?.markdown ?: hint))
    }
    var dirty by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var rename by rememberSaveable { mutableStateOf(false) }
    var export by rememberSaveable { mutableStateOf(false) }
    var time by rememberSaveable { mutableStateOf(original?.updated ?: "") }
    val history = androidx.lifecycle.viewmodel.compose.viewModel { EditHistory() }
    val undo = history.undo
    val redo = history.redo
    val deck = Presentation(id, name.trim(), time, theme, original?.favorite ?: false, value.text)
    val slides=remember(value.text) { splitSlides(value.text) }
    val scope=rememberCoroutineScope()
    val strip=rememberLazyListState()
    val focus=remember { FocusRequester() }
    var linking by rememberSaveable { mutableStateOf(false) }
    fun valid():Boolean {
        if(slides.isNotEmpty() && name.isNotBlank()) return true
        Toast.makeText(context,R.string.invalid,Toast.LENGTH_SHORT).show()
        return false
    }
    fun save() {
        if(!valid()) return
        time = System.currentTimeMillis().toString()
        if (Repository.presentation(id) == null) {
            id = Repository.create(deck.title, time, theme)
        }
        Repository.update(id) { deck.copy(id = it.id, updated = time) }
        dirty=false
        Toast.makeText(context,R.string.saved,Toast.LENGTH_SHORT).show()
    }
    fun change(next:TextFieldValue) {
        if(next.text!=value.text) {
            if(undo.size>=60) undo.removeAt(0)
            undo.add(value)
            redo.clear()
            dirty=true
        }
        value=next
    }
    fun insert(left: String, right: String = "", line: Boolean = false) {
        val text = value.text
        val start = value.selection.min
        val end = value.selection.max

        if (line) {
            val lineStart = text.take(start).lastIndexOf('\n') + 1
            val current = text.substring(lineStart).substringBefore('\n')
            val heading = Regex("^#{1,6} ").find(current)
            val oldLength = heading?.value?.length ?: listMarker(current).length
            val updated = text.replaceRange(lineStart, lineStart + oldLength, left)
            val cursor = maxOf(lineStart, end - oldLength) + left.length
            change(TextFieldValue(updated, TextRange(cursor)))
        } else {
            val selected = text.substring(start, end)
            val updated = text.replaceRange(start, end, left + selected + right)
            change(TextFieldValue(updated, TextRange(end + left.length)))
        }
    }

    fun preview(i: Int) {
        if (valid()) onPreview(deck, i)
    }
    val changed = dirty || (original != null && theme != original.themeId)
    BackHandler(changed) { confirm=true }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text(stringResource(R.string.unsaved))},
        confirmButton={TextButton(onClick={ if(valid()) { save();onBack() } }) { Text(stringResource(R.string.save)) }},
        dismissButton={TextButton(onClick={onBack()}) { Text(stringResource(R.string.discard)) }})
    if (rename) {
        Rename(name, { rename = false }) { newName ->
            name = newName
            dirty = true
        }
    }
    if(linking) LinkSheet(value.getSelectedText().text,{linking=false}) { link ->
        val start=value.selection.min
        val updated=value.text.replaceRange(start,value.selection.max,link)
        change(TextFieldValue(updated,TextRange(start+link.length)))
        linking=false
    }
    if(export) Export(deck) { export=false }
    Column(Modifier.fillMaxSize().padding(horizontal=screenPadding)) {
        Row(Modifier.fillMaxWidth().padding(vertical=smallGap),verticalAlignment=Alignment.CenterVertically) {
            BackButton { if (changed) confirm = true else onBack() }
            Column(Modifier.weight(1f).padding(end=dimen(R.dimen.s4)).slidePress(buttonRadius) { rename=true }
                .padding(start=dimen(R.dimen.s6), end=dimen(R.dimen.s6), top=dimen(R.dimen.s6), bottom=dimen(R.dimen.s6)),
                verticalArrangement=Arrangement.spacedBy(smallGap)) {
                KitText(name, MaterialTheme.typography.headlineSmall, maxLines = 1)
                val status = if (changed || time.isBlank()) stringResource(R.string.not_saved)
                    else stringResource(R.string.last_save, time.toLongOrNull()?.let {
                        android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(it))
                    } ?: time)
                Text(status, style = MaterialTheme.typography.labelSmall)
            }
            com.droids.vk_hw_3.ui.AppButton(stringResource(R.string.theme), primary = false) {
                onThemes()
            }
            Spacer(Modifier.width(dimen(R.dimen.s4)))
            SquareAction(R.drawable.kit_save,R.string.save,gray) { save() }
            Spacer(Modifier.width(dimen(R.dimen.s4)))
            SquareAction(R.drawable.kit_share,R.string.export,ink) { if(valid()) export=true }
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            Column {
                LazyRow(Modifier.fillMaxWidth().clip(round).background(gray).padding(dimen(R.dimen.s4)),state=strip,
                    horizontalArrangement=Arrangement.spacedBy(dimen(R.dimen.s4))) {
                    itemsIndexed(slides) { i,slide ->
                        Column(
                            Modifier.width(dimen(R.dimen.thumbnail_width)).slidePress(innerRadius, dimen(R.dimen.s2)) { preview(i) }.padding(bottom = dimen(R.dimen.s4)),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Slide(slide,theme,thumbnail=true)
                            Spacer(Modifier.height(dimen(R.dimen.s8)))
                            Text(stringResource(R.string.slide,i+1),fontSize=captionSize,lineHeight=captionLineHeight)
                        }
                    }
                    item {
                        Column(Modifier.width(dimen(R.dimen.thumbnail_width)),horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.width(dimen(R.dimen.thumbnail_width)).aspectRatio(16f / 9f).clip(RoundedCornerShape(innerRadius))
                            .background(ink).clickable {
                                val next=if(slides.isEmpty()) "# " else value.text.trimEnd()+"\n\n---\n\n# "
                                change(TextFieldValue(next,TextRange(next.length)))
                                focus.requestFocus()
                                scope.launch { strip.animateScrollToItem(slides.size) }
                            },contentAlignment=Alignment.Center) {
                            CompositionLocalProvider(LocalContentColor provides paper) {
                                KitIcon(R.drawable.kit_add,R.string.add,dimen(R.dimen.icon_floating))
                            }
                        }
                        Spacer(Modifier.height(dimen(R.dimen.s8)))
                        Text(stringResource(R.string.add),Modifier.clearAndSetSemantics { }.padding(bottom=dimen(R.dimen.s4)),fontSize=captionSize,lineHeight=captionLineHeight)
                        }
                    }
                }
                BasicTextField(value,{ change(continueList(value, it)) },Modifier.fillMaxSize().padding(top=dimen(R.dimen.s36),bottom=screenPadding).focusRequester(focus),
                    textStyle=MaterialTheme.typography.bodyMedium.copy(color=ink),
                    visualTransformation=syntax())
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical=screenPadding).height(barHeight),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(dimen(R.dimen.s10))) {
            Row(Modifier.weight(1f).fillMaxHeight().testTag("formatBar").clip(round).background(toolbarBackground)
                .padding(dimen(R.dimen.s4)).horizontalScroll(rememberScrollState()),
                horizontalArrangement=Arrangement.spacedBy(smallGap)) {
                ToolGroup {
                    Tool(R.drawable.kit_undo,R.string.undo,first=true,enabled=undo.isNotEmpty()) {
                        if(undo.isNotEmpty()) { redo.add(value);value=undo.removeAt(undo.lastIndex);dirty=true }
                    }
                    Tool(R.drawable.kit_undo,R.string.deck_redo,last=true,enabled=redo.isNotEmpty(),reverse=true) {
                        if(redo.isNotEmpty()) { undo.add(value);value=redo.removeAt(redo.lastIndex);dirty=true }
                    }
                }
                ToolGroup {
                    val styles=formatting(value).styles
                    Tool(R.drawable.kit_bold,R.string.bold,first=true,
                        active=styles and BOLD!=0) { change(toggleFormat(value,BOLD)) }
                    Tool(R.drawable.kit_italic,R.string.italic,middle=true,
                        active=styles and ITALIC!=0) { change(toggleFormat(value,ITALIC)) }
                    Tool(R.drawable.kit_underline,R.string.deck_underline,last=true,
                        active=styles and UNDERLINE!=0) { change(toggleFormat(value,UNDERLINE)) }
                }
                Tool(R.drawable.kit_link,R.string.link) { linking=true }
                ToolGroup {
                    val line=value.text.take(value.selection.min).substringAfterLast('\n')
                    val headers=listOf("","# ","## ","### ")
                    val icons=listOf(R.drawable.kit_plain,R.drawable.kit_h1,R.drawable.kit_h2,R.drawable.kit_h3)
                    val labels=listOf(R.string.plain,R.string.h1,R.string.h2,R.string.h3)
                    headers.forEachIndexed { index,mark ->
                        val active=index>0 && line.startsWith(mark)
                        Tool(icons[index],labels[index],first=index==0,last=index==3,
                            middle=index in 1..2,active=active) {
                            insert(if(active) "" else mark,line=true)
                        }
                    }
                }
            }
            SquareAction(R.drawable.kit_photo,R.string.pic,ink,barHeight) {
                insert("\n"+context.getString(R.string.picture_template)+"\n")
            }
        }
    }
}

@Composable private fun SquareAction(icon:Int,label:Int,bg:Color,size:Dp=controlSize,click:()->Unit) {
    Box(Modifier.size(size).clip(if(size==barHeight) round else kitButton).background(bg).clickable(onClick=click),
        contentAlignment=Alignment.Center) {
        CompositionLocalProvider(LocalContentColor provides if(bg==ink) paper else ink) {
            KitIcon(icon,label,dimen(if(size==barHeight) R.dimen.icon_floating else R.dimen.icon))
        }
    }
}



@Composable private fun ToolGroup(content:@Composable RowScope.()->Unit) {
    Row(horizontalArrangement=Arrangement.spacedBy(dimen(R.dimen.s2)),content=content)
}

@Composable private fun Tool(icon:Int,label:Int,first:Boolean=false,last:Boolean=false,
    middle:Boolean=false,enabled:Boolean=true,active:Boolean=false,reverse:Boolean=false,click:()->Unit) {
    val left=if(last || middle) innerRadius else buttonRadius
    val right=if(first || middle) innerRadius else buttonRadius
    Box(Modifier.size(controlSize).clip(RoundedCornerShape(left,right,right,left))
        .background(if(active) ink else gray).clickable(enabled=enabled,onClick=click),contentAlignment=Alignment.Center) {
        CompositionLocalProvider(LocalContentColor provides if(active) paper else ink) {
            KitIcon(icon,label,dimen(R.dimen.icon),Modifier.offset(x=when { first -> dimen(R.dimen.border); last -> -dimen(R.dimen.border); else -> 0.dp }).scale(if(reverse) -1f else 1f,1f))
        }
    }
}


@Composable private fun LinkSheet(selection:String,close:()->Unit,insert:(String)->Unit) {
    var label by rememberSaveable { mutableStateOf(selection) }
    var address by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    Sheet(stringResource(R.string.link),close) {
        OutlinedTextField(label,{label=it},Modifier.fillMaxWidth(),singleLine=true,shape=kitButton,
            label={Text(stringResource(R.string.link_text))})
        Spacer(Modifier.height(smallGap))
        OutlinedTextField(address,{address=it;error=false},Modifier.fillMaxWidth(),singleLine=true,
            shape=kitButton,isError=error,label={Text(stringResource(R.string.link_address))},
            keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=KeyboardType.Uri))
        if(error) Text(stringResource(R.string.link_error),color=MaterialTheme.colorScheme.error,fontSize=captionLineHeight)
        Spacer(Modifier.height(dimen(R.dimen.corner_button)))
        Action(R.string.insert) {
            val raw=address.trim()
            val url=if("://" in raw) raw else "https://"+raw
            val uri=android.net.Uri.parse(url)
            error=uri.scheme?.lowercase() !in listOf("https","http") || uri.host.isNullOrBlank() ||
                !android.util.Patterns.WEB_URL.matcher(url).matches()
            if(!error) {
                val caption=label.trim().ifBlank { raw }.replace("[","(").replace("]",")").replace("\n"," ")
                val target=url.replace("(","%28").replace(")","%29")
                insert("["+caption+"]("+target+")")
            }
        }
        Spacer(Modifier.height(smallGap))
        Action(R.string.cancel,true,close)
    }
}
