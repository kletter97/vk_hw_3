package ru.slidebook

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

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.error
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Sheet(title:String,close:()->Unit,body:@Composable ColumnScope.()->Unit) {
    ModalBottomSheet(onDismissRequest=close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=paper,dragHandle=null,shape=RoundedCornerShape(topStart=cardRadius,topEnd=cardRadius)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(sectionGap)) {
            Row(Modifier.height(controlSize),verticalAlignment=Alignment.CenterVertically) {
                BackButton(close)
                Text(title,Modifier.capHeight(19),fontFamily=charis,fontSize=titleSize,lineHeight=titleLineHeight,fontWeight=FontWeight.Bold,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(sheetGap))
            body()
        }
    }
}

@Composable fun Actions(deck:Deck,lib:Library,model:LibraryModel,close:()->Unit) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    when(mode) {
        1 -> Export(deck,close=close)
        2 -> Rename(deck.title, close) { newName ->
            model.save(deck.copy(title = newName))
        }
        3 -> AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.confirm,deck.title))},
            confirmButton={ TextButton(onClick={model.remove(lib,deck);close()}) { Text(stringResource(R.string.delete)) } },
            dismissButton={TextButton(onClick=close) { Text(stringResource(R.string.cancel)) }})
        else -> Sheet(deck.title,close) {
            Action(R.string.export) { mode=1 }
            Spacer(Modifier.height(smallGap))
            Action(R.string.rename,true) { mode=2 }
            Spacer(Modifier.height(smallGap))
            Action(R.string.delete,true) { mode=3 }

        }
    }
}

@Composable
fun Export(deck: Deck, close: () -> Unit) {
    val context = LocalContext.current
    NameDialog(deck.title, true, close) { filename ->
        val message = context.getString(R.string.file_saved, filename)
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun Rename(initialName: String, close: () -> Unit, save: (String) -> Unit) {
    NameDialog(initialName, false, close, save)
}

private fun invalidName(name: String): Boolean {
    if (name.isBlank()) return true
    for (letter in name) {
        if (letter in "/\\:*?\"<>|") return true
    }
    return false
}

@Composable
private fun NameDialog(
    initialName: String,
    exporting: Boolean,
    close: () -> Unit,
    save: (String) -> Unit
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var extension by rememberSaveable { mutableStateOf(".pdf") }
    var error by rememberSaveable { mutableStateOf(false) }
    val title = if (exporting) R.string.export else R.string.rename
    val button = if (exporting) R.string.export else R.string.save

    Sheet(stringResource(title), close) {
        NameField(name, error) { newText ->
            name = newText
            error = false
        }
        if (exporting) {
            Spacer(Modifier.height(sectionGap))
            FormatPicker(extension) { extension = it }
        }
        Spacer(Modifier.height(sheetGap))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = close,
                modifier = Modifier.size(93.dp, 33.dp),
                contentPadding = PaddingValues(0.dp),
                shape = kitButton,
                colors = ButtonDefaults.buttonColors(containerColor = gray, contentColor = ink)
            ) {
                Text(stringResource(R.string.cancel))
            }
            Spacer(Modifier.width(smallGap))
            Button(
                onClick = {
                    error = invalidName(name)
                    if (!error) {
                        var filename = name.trim()
                        if (exporting && !filename.endsWith(extension, ignoreCase = true)) {
                            filename += extension
                        }
                        save(filename)
                        close()
                    }
                },
                modifier = Modifier.size(97.dp, 33.dp),
                contentPadding = PaddingValues(0.dp),
                shape = kitButton
            ) {
                Text(stringResource(button))
            }
        }
    }
}

@Composable
private fun NameField(name: String, error: Boolean, onChange: (String) -> Unit) {
    Text(stringResource(R.string.title),Modifier.capHeight(12))
    Spacer(Modifier.height(screenPadding))
    val message=stringResource(if(name.isBlank()) R.string.required else R.string.bad_filename)
    BasicTextField(name,onChange,singleLine=true,
        textStyle=TextStyle(fontFamily=inter,fontWeight=FontWeight.Medium,fontSize=labelSize,lineHeight=15.sp,color=ink),
        modifier=Modifier.fillMaxWidth().height(controlSize).clip(kitButton)
            .background(if(error) errorBackground else paper)
            .border(1.dp,if(error) negative else fieldOutline,kitButton)
            .semantics { if(error) this.error(message) }.padding(horizontal=12.dp),
        decorationBox={ input ->
            Box(contentAlignment=Alignment.CenterStart) {
                if(name.isBlank()) Text(stringResource(R.string.enter),fontFamily=inter,
                    fontSize=labelSize,lineHeight=15.sp,fontWeight=FontWeight.Medium,
                    color=if(error) errorHint else fieldOutline)
                input()
            }
        })
    if(error) Text(message,Modifier.padding(top=smallGap).capHeight(7),color=negative,fontFamily=inter,fontSize=captionSize,lineHeight=captionLineHeight)
}

@Composable
private fun FormatPicker(extension: String, select: (String) -> Unit) {
    Text(stringResource(R.string.format), Modifier.capHeight(12))
    Spacer(Modifier.height(screenPadding))
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        FormatButton(R.string.md, extension == ".md", 112, RoundedCornerShape(buttonRadius,innerRadius,innerRadius,buttonRadius)) {
            select(".md")
        }
        FormatButton(R.string.pdf, extension == ".pdf", 67, RoundedCornerShape(innerRadius)) {
            select(".pdf")
        }
        FormatButton(R.string.pptx, extension == ".pptx", 76, RoundedCornerShape(innerRadius,buttonRadius,buttonRadius,innerRadius)) {
            select(".pptx")
        }
    }
}

@Composable
private fun FormatButton(label: Int, selected: Boolean, width: Int, shape: RoundedCornerShape, click: () -> Unit) {
    Button(
        onClick = click,
        modifier = Modifier.size(width.dp, controlSize),
        contentPadding = PaddingValues(0.dp),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) ink else gray,
            contentColor = if (selected) paper else ink
        )
    ) {
        Text(stringResource(label))
    }
}
