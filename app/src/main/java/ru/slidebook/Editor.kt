package ru.slidebook

import android.content.Intent
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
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
import java.util.UUID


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
import java.io.File


private val syntax=VisualTransformation { source ->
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

class Editor:Screen() {
    @Composable override fun Content(lib:Library) {
        val original=lib.decks.find { it.id==intent.getStringExtra("id") }
        val id=rememberSaveable { original?.id ?: UUID.randomUUID().toString() }
        var name by rememberSaveable { mutableStateOf(original?.title ?: getString(R.string.new_title)) }
        var theme by rememberSaveable { mutableIntStateOf(original?.theme ?: intent.getIntExtra("theme",0)) }
        var value by rememberSaveable(stateSaver=TextFieldValue.Saver) {
            mutableStateOf(TextFieldValue(original?.body ?: getString(R.string.hint)))
        }
        var dirty by rememberSaveable { mutableStateOf(false) }
        var confirm by rememberSaveable { mutableStateOf(false) }
        var rename by rememberSaveable { mutableStateOf(false) }
        var export by rememberSaveable { mutableStateOf(false) }
        var time by rememberSaveable { mutableStateOf(original?.date ?: "") }
        val undo=remember { mutableStateListOf<TextFieldValue>() }
        val redo=remember { mutableStateListOf<TextFieldValue>() }
        val deck=Deck(id,name.trim(),time,theme,value.text)
        val slides=remember(value.text) { deck.slides }
        val scope=rememberCoroutineScope()
        val strip=rememberLazyListState()
        val focus=remember { FocusRequester() }
        var linking by rememberSaveable { mutableStateOf(false) }
        fun valid():Boolean {
            if(slides.isNotEmpty() && name.isNotBlank()) return true
            Toast.makeText(this,R.string.invalid,Toast.LENGTH_SHORT).show()
            return false
        }
        fun save() {
            if(!valid()) return
            time=android.text.format.DateFormat.getTimeFormat(this).format(java.util.Date())
            model.save(deck.copy(date=time))
            dirty=false
            setResult(RESULT_OK)
            Toast.makeText(this,R.string.saved,Toast.LENGTH_SHORT).show()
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
            if (!valid()) return
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val draft = File(cacheDir, "draft.json")
                        draft.writeText(deck.json())
                    }
                    val intent = Intent(this@Editor, Preview::class.java)
                    intent.putExtra("index", i)
                    startActivity(intent)
                } catch (error: java.io.IOException) {
                    Toast.makeText(this@Editor, R.string.error, Toast.LENGTH_SHORT).show()
                }
            }
        }
        val themes=rememberLauncherForActivityResult(StartActivityForResult()) {
            if(it.resultCode==RESULT_OK) {
                theme=it.data?.getIntExtra("theme",theme) ?: theme
                dirty=true
            }
        }
        BackHandler(dirty) { confirm=true }
        if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text(stringResource(R.string.unsaved))},
            confirmButton={TextButton(onClick={ if(valid()) { save();finish() } }) { Text(stringResource(R.string.save)) }},
            dismissButton={TextButton(onClick={finish()}) { Text(stringResource(R.string.discard)) }})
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
                BackButton { onBackPressedDispatcher.onBackPressed() }
                Column(Modifier.weight(1f).padding(end=4.dp).slidePress(buttonRadius) { rename=true }
                    .padding(start=6.dp, end=6.dp, top=7.dp, bottom=5.dp),
                    verticalArrangement=Arrangement.spacedBy(smallGap)) {
                    Text(name,Modifier.capHeight(19),fontSize=titleSize,lineHeight=titleLineHeight,fontFamily=charis,fontWeight=FontWeight.Bold,
                        maxLines=1,overflow=TextOverflow.Ellipsis)
                    val status = if (dirty || time.isBlank()) stringResource(R.string.not_saved)
                        else stringResource(R.string.last_save, time)
                    Text(status,fontSize=captionSize,lineHeight=captionLineHeight)
                }
                Button(onClick={themes.launch(Intent(this@Editor,Themes::class.java).putExtra("theme",theme))},
                    colors=ButtonDefaults.buttonColors(containerColor=gray,contentColor=ink),
                    modifier=Modifier.height(controlSize).width(75.dp),contentPadding=PaddingValues(0.dp),shape=kitButton) { Text(stringResource(R.string.theme)) }
                Spacer(Modifier.width(4.dp))
                SquareAction(R.drawable.kit_save,R.string.save,gray) { save() }
                Spacer(Modifier.width(4.dp))
                SquareAction(R.drawable.kit_share,R.string.export,ink) { if(valid()) export=true }
            }
            BoxWithConstraints(Modifier.weight(1f)) {
                Column {
                    LazyRow(Modifier.fillMaxWidth().heightIn(min=83.dp).clip(round).background(gray).padding(4.dp),state=strip,
                        horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(slides) { i,slide ->
                            Column(
                                Modifier.width(96.dp).slidePress(innerRadius, 2.dp) { preview(i) }.padding(bottom = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Slide(slide,theme,thumbnail=true)
                                Spacer(Modifier.height(5.dp))
                                Text(stringResource(R.string.slide,i+1),fontSize=captionSize,lineHeight=captionLineHeight)
                            }
                        }
                        item {
                            Column(Modifier.width(96.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            Box(Modifier.size(96.dp,54.dp).clip(RoundedCornerShape(innerRadius))
                                .background(ink).clickable {
                                    val next=if(slides.isEmpty()) "# " else value.text.trimEnd()+"\n\n---\n\n# "
                                    change(TextFieldValue(next,TextRange(next.length)))
                                    focus.requestFocus()
                                    scope.launch { strip.animateScrollToItem(slides.size) }
                                },contentAlignment=Alignment.Center) {
                                CompositionLocalProvider(LocalContentColor provides paper) {
                                    KitIcon(R.drawable.kit_add,R.string.add,24)
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(stringResource(R.string.add),Modifier.clearAndSetSemantics { }.padding(bottom=4.dp),fontSize=captionSize,lineHeight=captionLineHeight)
                            }
                        }
                    }
                    BasicTextField(value,{ change(continueList(value, it)) },Modifier.fillMaxSize().padding(top=51.dp,bottom=screenPadding).focusRequester(focus),
                        textStyle=TextStyle(fontFamily=mono,fontSize=labelSize,lineHeight=17.sp,color=ink),
                        visualTransformation=syntax)
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical=screenPadding).height(barHeight),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f).fillMaxHeight().testTag("formatBar").clip(round).background(toolbarBackground)
                    .padding(4.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement=Arrangement.spacedBy(smallGap)) {
                    ToolGroup {
                        Tool(R.drawable.kit_undo,R.string.undo,first=true,enabled=undo.isNotEmpty()) {
                            if(undo.isNotEmpty()) { redo.add(value);value=undo.removeAt(undo.lastIndex);dirty=true }
                        }
                        Tool(R.drawable.kit_undo,R.string.redo,last=true,enabled=redo.isNotEmpty(),reverse=true) {
                            if(redo.isNotEmpty()) { undo.add(value);value=redo.removeAt(redo.lastIndex);dirty=true }
                        }
                    }
                    ToolGroup {
                        val styles=formatting(value).styles
                        Tool(R.drawable.kit_bold,R.string.bold,first=true,
                            active=styles and BOLD!=0) { change(toggleFormat(value,BOLD)) }
                        Tool(R.drawable.kit_italic,R.string.italic,middle=true,
                            active=styles and ITALIC!=0) { change(toggleFormat(value,ITALIC)) }
                        Tool(R.drawable.kit_underline,R.string.underline,last=true,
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
                    insert("\n"+getString(R.string.picture_template)+"\n")
                }
            }
        }
    }
}

@Composable private fun SquareAction(icon:Int,label:Int,bg:Color,size:Dp=controlSize,click:()->Unit) {
    Box(Modifier.size(size).clip(if(size==barHeight) round else kitButton).background(bg).clickable(onClick=click),
        contentAlignment=Alignment.Center) {
        CompositionLocalProvider(LocalContentColor provides if(bg==ink) paper else ink) {
            KitIcon(icon,label,if(size==barHeight) 18 else 16)
        }
    }
}



@Composable private fun ToolGroup(content:@Composable RowScope.()->Unit) {
    Row(horizontalArrangement=Arrangement.spacedBy(2.dp),content=content)
}

@Composable private fun Tool(icon:Int,label:Int,first:Boolean=false,last:Boolean=false,
    middle:Boolean=false,enabled:Boolean=true,active:Boolean=false,reverse:Boolean=false,click:()->Unit) {
    val left=if(last || middle) innerRadius else buttonRadius
    val right=if(first || middle) innerRadius else buttonRadius
    Box(Modifier.size(controlSize).clip(RoundedCornerShape(left,right,right,left))
        .background(if(active) ink else gray).clickable(enabled=enabled,onClick=click),contentAlignment=Alignment.Center) {
        CompositionLocalProvider(LocalContentColor provides if(active) paper else ink) {
            KitIcon(icon,label,16,Modifier.offset(x=when { first -> 1.dp; last -> (-1).dp; else -> 0.dp }).scale(if(reverse) -1f else 1f,1f))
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
        Spacer(Modifier.height(14.dp))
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
        Action(R.string.cancel,true,close)
    }
}
