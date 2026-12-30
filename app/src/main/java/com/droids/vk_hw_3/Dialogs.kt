package com.droids.vk_hw_3

import com.droids.vk_hw_3.ui.dimen
import com.droids.vk_hw_3.data.Presentation
import com.droids.vk_hw_3.data.Repository
import com.droids.vk_hw_3.ui.KitText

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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import com.droids.vk_hw_3.ui.splitSlides
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Sheet(title:String,close:()->Unit,body:@Composable ColumnScope.()->Unit) {
    ModalBottomSheet(onDismissRequest=close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=paper,dragHandle=null,shape=RoundedCornerShape(topStart=cardRadius,topEnd=cardRadius)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(sectionGap)) {
            Row(Modifier.height(controlSize),verticalAlignment=Alignment.CenterVertically) {
                BackButton(close)
                KitText(title, MaterialTheme.typography.headlineSmall, maxLines = 1)
            }
            Spacer(Modifier.height(sheetGap))
            body()
        }
    }
}

@Composable fun Actions(deck:Presentation,close:()->Unit) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    when(mode) {
        1 -> Export(deck,close=close)
        2 -> Rename(deck.title, close) { newName ->
            Repository.update(deck.id) { it.copy(title = newName, updated = System.currentTimeMillis().toString()) }
        }
        3 -> AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.confirm,deck.title))},
            confirmButton={ TextButton(onClick={Repository.delete(deck.id);close()}) { Text(stringResource(R.string.delete)) } },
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
fun Export(deck: Presentation, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingName by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val slides = remember(deck.markdown) { splitSlides(deck.markdown) }
    val background = slideBackground(context, deck.themeId)
    val createPdf = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        saving = true
        scope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    val stream = context.contentResolver.openOutputStream(uri, "wt")
                        ?: return@withContext false
                    stream.use { writePdf(context.resources, slides, background, it) }
                    true
                } catch (_: java.io.IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                }
            }
            saving = false
            val message = if (success) context.getString(R.string.file_saved, pendingName)
                else context.getString(R.string.pdf_error)
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            if (success) close()
        }
    }
    if (saving) {
        AlertDialog(onDismissRequest = {}, confirmButton = {},
            text = { LinearProgressIndicator(Modifier.fillMaxWidth()) })
        return
    }
    NameDialog(deck.title, true, close) { filename ->
        if (!filename.endsWith(".pdf", ignoreCase = true)) {
            Toast.makeText(context, context.getString(R.string.file_saved, filename), Toast.LENGTH_SHORT).show()
            close()
        } else if (slides.isEmpty()) {
            Toast.makeText(context, R.string.empty_slides, Toast.LENGTH_SHORT).show()
        } else {
            pendingName = filename
            createPdf.launch(filename)
        }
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
        com.droids.vk_hw_3.ui.DialogButtons(
            confirm = stringResource(button),
            onConfirm = {
                error = invalidName(name)
                if (!error) {
                    var filename = name.trim()
                    if (exporting && !filename.endsWith(extension, ignoreCase = true)) {
                        filename += extension
                    }
                    save(filename)
                    if (!exporting) close()
                }
            },
            onDismiss = close,
        )
    }
}

@Composable
private fun NameField(name: String, error: Boolean, onChange: (String) -> Unit) {
    KitText(stringResource(R.string.title), MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(screenPadding))
    val message=stringResource(if(name.isBlank()) R.string.required else R.string.bad_filename)
    BasicTextField(name,onChange,singleLine=true,
        textStyle=MaterialTheme.typography.bodySmall.copy(color=ink),
        modifier=Modifier.fillMaxWidth().height(controlSize).clip(kitButton)
            .background(if(error) errorBackground else paper)
            .border(dimen(R.dimen.border),if(error) negative else fieldOutline,kitButton)
            .semantics { if(error) this.error(message) }.padding(horizontal=dimen(R.dimen.s11)),
        decorationBox={ input ->
            Box(contentAlignment=Alignment.CenterStart) {
                if(name.isBlank()) Text(stringResource(R.string.enter),fontFamily=inter,
                    style=MaterialTheme.typography.bodySmall,
                    color=if(error) errorHint else fieldOutline)
                input()
            }
        })
    if(error) KitText(message, MaterialTheme.typography.labelSmall, Modifier.padding(top = smallGap), color = negative)
}

@Composable
private fun FormatPicker(extension: String, select: (String) -> Unit) {
    KitText(stringResource(R.string.format), MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(screenPadding))
    Row(horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s2))) {
        FormatButton(R.string.md, extension == ".md", RoundedCornerShape(buttonRadius,innerRadius,innerRadius,buttonRadius)) {
            select(".md")
        }
        FormatButton(R.string.pdf, extension == ".pdf", RoundedCornerShape(innerRadius)) {
            select(".pdf")
        }
        FormatButton(R.string.pptx, extension == ".pptx", RoundedCornerShape(innerRadius,buttonRadius,buttonRadius,innerRadius)) {
            select(".pptx")
        }
    }
}

@Composable
private fun FormatButton(label: Int, selected: Boolean, shape: RoundedCornerShape, click: () -> Unit) {
    Button(
        onClick = click,
        modifier = Modifier.height(controlSize),
        contentPadding = PaddingValues(0.dp),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) ink else gray,
            contentColor = if (selected) paper else ink
        )
    ) {
        KitText(stringResource(label), MaterialTheme.typography.labelLarge, Modifier.padding(horizontal = dimen(R.dimen.s20)))
    }
}
