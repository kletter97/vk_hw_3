package com.droids.vk_hw_3.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.data.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.TextRange

@Composable
fun PetrEditorScreen(id: Int, onBack: () -> Unit, onThemes: () -> Unit, onPreview: () -> Unit) {
    Loadable { data ->
        val item = Repository.presentation(id)
        if (item == null) {
            Message(stringResource(R.string.not_found), Modifier.fillMaxSize()) { BackButton(onBack) }
        } else {
            PetrEditorContent(data, item, onBack, onThemes, onPreview)
        }
    }
}

@Composable
private fun PetrEditorContent(
    data: AppData,
    item: Presentation,
    onBack: () -> Unit,
    onThemes: () -> Unit,
    onPreview: () -> Unit,
) {
    val editor = viewModel { EditorViewModel(item.markdown) }
    val editorState by editor.state.collectAsState()
    var export by rememberSaveable { mutableStateOf(false) }
    val justNow = stringResource(R.string.just_now)
    val space = dimen(R.dimen.space_m)

    fun save() {
        Repository.update(item.id) { it.copy(markdown = editor.state.value.value.text, updated = justNow) }
        editor.markSaved()
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(space), Arrangement.spacedBy(space)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Column(
                    Modifier.weight(1f).padding(horizontal = dimen(R.dimen.s8)),
                    Arrangement.spacedBy(dimen(R.dimen.s10)),
                ) {
                    KitText(item.title, MaterialTheme.typography.headlineSmall, maxLines = 1)
                    KitText(
                        stringResource(R.string.saved_at, editorState.savedAt),
                        MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s4))) {
                    AppButton(stringResource(R.string.theme), primary = false) {
                        save()
                        onThemes()
                    }
                    AppIconButton(Icons.Default.Save, stringResource(R.string.save)) {
                        save()
                        onBack()
                    }
                    AppIconButton(Icons.Default.IosShare, stringResource(R.string.export), primary = true) {
                        save()
                        export = true
                    }
                }
            }
            PetrSlidesPanel(
                theme = data.themes.find { it.id == item.themeId },
                slides = splitSlides(editorState.value.text),
                onSlideClick = {
                    save()
                    onPreview()
                },
                onAdd = { editor.append("---\n\n# ") },
            )
        }
        BasicTextField(
            value = editorState.value.toTextFieldValue(),
            onValueChange = { editor.change(it.toEditorText()) },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = space, end = space, top = dimen(R.dimen.s36)),
            textStyle = MaterialTheme.typography.bodyMedium,
            visualTransformation = markdownHighlight(),
            decorationBox = { field ->
                if (editorState.value.text.isEmpty()) {
                    Text(
                        stringResource(R.string.editor_hint),
                        color = colorResource(R.color.editor_header),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                field()
            },
        )
        PetrToolbar(editor, editorState)
    }

    if (export) Repository.presentation(item.id)?.let { ExportSheet(it, onDismiss = { export = false }) }
}

@Composable
private fun PetrSlidesPanel(theme: SlideTheme?, slides: List<String>, onSlideClick: () -> Unit, onAdd: () -> Unit) {
    val small = dimen(R.dimen.s4)
    val width = dimen(R.dimen.thumbnail_width)
    val labelGap = Arrangement.spacedBy(dimen(R.dimen.s8))
    val caption = MaterialTheme.typography.labelSmall

    LazyRow(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimen(R.dimen.corner_panel)))
            .background(colorResource(R.color.bg_tertiary)),
        contentPadding = PaddingValues(start = small, top = small, end = small, bottom = dimen(R.dimen.s10)),
        horizontalArrangement = Arrangement.spacedBy(small),
    ) {
        itemsIndexed(slides) { index, slide ->
            Column(Modifier.width(width), labelGap, Alignment.CenterHorizontally) {
                SlideView(slide, theme, Modifier.clickable(onClick = onSlideClick))
                KitText(stringResource(R.string.slide_number, index + 1), caption)
            }
        }
        item {
            Column(Modifier.width(width), labelGap, Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(dimen(R.dimen.corner_slide)))
                        .background(colorResource(R.color.bg_accent))
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Add, null, Modifier.size(dimen(R.dimen.icon_floating)),
                        tint = colorResource(R.color.fg_contrast),
                    )
                }
                KitText(stringResource(R.string.new_slide), caption)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PetrToolbar(editor: EditorViewModel, state: EditorVMState) {
    val small = dimen(R.dimen.s4)
    val linked = Arrangement.spacedBy(dimen(R.dimen.s2))
    val levels = listOf(
        Icons.Default.FormatAlignJustify,
        ImageVector.vectorResource(R.drawable.ic_h1),
        ImageVector.vectorResource(R.drawable.ic_h2),
        ImageVector.vectorResource(R.drawable.ic_h3),
    )

    Row(
        Modifier.fillMaxWidth().padding(dimen(R.dimen.space_m)),
        horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s10)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(dimen(R.dimen.corner_panel)))
                    .background(colorResource(R.color.bg_secondary))
                    .horizontalScroll(rememberScrollState())
                    .padding(small),
                horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s8)),
            ) {
                Row(horizontalArrangement = linked) {
                    ToolButton(
                        Icons.AutoMirrored.Filled.Undo, stringResource(R.string.undo), editor::undo,
                        shape = linkedShape(0, 2), enabled = state.canUndo,
                    )
                    ToolButton(
                        Icons.AutoMirrored.Filled.Redo, stringResource(R.string.redo), editor::redo,
                        shape = linkedShape(1, 2), enabled = state.canRedo,
                    )
                }
                ToolButton(
                    Icons.Default.FormatUnderlined, stringResource(R.string.underline),
                    { editor.toggle(Inline.Underline) }, selected = editor.isActive(Inline.Underline),
                )
                ToolButton(
                    Icons.Default.FormatItalic, stringResource(R.string.italic),
                    { editor.toggle(Inline.Italic) }, selected = editor.isActive(Inline.Italic),
                )
                Row(horizontalArrangement = linked) {
                    levels.forEachIndexed { level, icon ->
                        val description = if (level == 0) stringResource(R.string.body_text)
                        else stringResource(R.string.heading, level)
                        ToolButton(
                            icon, description, { editor.setLevel(level) },
                            shape = linkedShape(level, levels.size), selected = editor.level == level,
                        )
                    }
                }
            }
        }
        KitButton(
            onClick = { editor.append("![[assets/image.png]]") },
            modifier = Modifier.size(dimen(R.dimen.floating)),
            kind = Kind.Primary,
            shape = RoundedCornerShape(dimen(R.dimen.corner_panel)),
        ) {
            Icon(Icons.Outlined.Image, stringResource(R.string.photo), Modifier.size(dimen(R.dimen.icon_floating)))
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    shape: Shape = buttonShape(),
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    KitButton(
        onClick, Modifier.size(dimen(R.dimen.button)),
        kind = if (selected) Kind.Primary else Kind.Secondary,
        shape = shape, enabled = enabled,
    ) { Icon(icon, description, Modifier.size(dimen(R.dimen.icon))) }
}


@Composable
private fun markdownHighlight(): VisualTransformation {
    val rules = listOf(
        Regex("(?m)^#{1,6} .*$") to colorResource(R.color.editor_header),
        Regex("(?m)^(-|\\d+\\.) ") to colorResource(R.color.editor_marker),
        Regex("(?m)^---$") to colorResource(R.color.editor_delimiter),
        Regex("!\\[\\[.*?]]") to colorResource(R.color.link),
    )
    return VisualTransformation { source ->
        val styles = rules.flatMap { (regex, color) ->
            regex.findAll(source.text).map {
                AnnotatedString.Range(SpanStyle(color = color), it.range.first, it.range.last + 1)
            }.toList()
        }
        TransformedText(AnnotatedString(source.text, styles), OffsetMapping.Identity)
    }
}

private fun EditorText.toTextFieldValue() = TextFieldValue(
    text = text,
    selection = TextRange(selectionStart, selectionEnd),
    composition = compositionStart?.let { TextRange(selectionStart, selectionEnd) },
)

private fun TextFieldValue.toEditorText() = EditorText(
    text = text,
    selectionStart = selection.start,
    selectionEnd = selection.end,
    compositionStart = composition?.start,
    compositionEnd = composition?.end
)