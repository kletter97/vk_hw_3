package com.droids.vk_hw_3.ui

import androidx.annotation.DimenRes
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.toColorInt
import kotlin.math.roundToInt
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.data.SlideTheme

@Composable
fun dimen(@DimenRes id: Int): Dp = dimensionResource(id)

// в фигме высота текста считается от верха заглавных букв до базовой линии
private fun Modifier.trimToCap(style: TextStyle) = layout { measurable, constraints ->
    val text = measurable.measure(constraints)
    val ratio = if (style.fontFamily == Charis) 0.67f else 0.73f
    val top = text[FirstBaseline] - (style.fontSize.toPx() * ratio).roundToInt()
    layout(text.width, text[LastBaseline] - top) { text.place(0, -top) }
}

@Composable
fun KitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text, modifier.trimToCap(style), color = color, style = style,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

enum class Kind { Primary, Secondary, Outline }

@Composable
fun buttonShape(): Shape = RoundedCornerShape(dimen(R.dimen.corner_button))

// скругления Linked Button
@Composable
fun linkedShape(index: Int, count: Int): Shape {
    val outer = dimen(R.dimen.corner_button)
    val inner = dimen(R.dimen.corner_slide)
    val start = if (index == 0) outer else inner
    val end = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

@Composable
fun KitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: Kind = Kind.Secondary,
    shape: Shape = buttonShape(),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val background = colorResource(
        when {
            !enabled -> if (kind == Kind.Primary) R.color.bg_secondary else R.color.bg_tertiary
            kind == Kind.Primary -> if (pressed) R.color.bg_pressed else R.color.bg_accent
            kind == Kind.Secondary -> if (pressed) R.color.bg_secondary else R.color.bg_tertiary
            else -> if (pressed) R.color.bg_tertiary else R.color.bg_main
        }
    )
    val foreground = colorResource(
        when {
            !enabled -> if (kind == Kind.Primary) R.color.fg_secondary else R.color.fg_tertiary
            kind == Kind.Primary -> R.color.fg_contrast
            else -> R.color.fg_main
        }
    )
    val border = if (kind == Kind.Outline) {
        Modifier.border(dimen(R.dimen.border), MaterialTheme.colorScheme.primary, shape)
    } else Modifier

    Row(
        modifier.clip(shape).background(background).then(border)
            .clickable(source, null, enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground) { content() }
    }
}

@Composable
fun AppButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = dimen(R.dimen.button),
    onClick: () -> Unit,
) {
    KitButton(onClick, modifier.height(height), if (primary) Kind.Primary else Kind.Secondary) {
        Spacer(Modifier.width(dimen(R.dimen.s20)))
        if (icon != null) {
            Icon(icon, null, Modifier.size(dimen(R.dimen.icon)))
            Spacer(Modifier.width(dimen(R.dimen.s4)))
        }
        KitText(text, MaterialTheme.typography.labelLarge, maxLines = 1)
        Spacer(Modifier.width(dimen(R.dimen.s20)))
    }
}

@Composable
fun AppIconButton(icon: ImageVector, description: String, primary: Boolean = false, onClick: () -> Unit) {
    KitButton(onClick, Modifier.size(dimen(R.dimen.button)), if (primary) Kind.Primary else Kind.Secondary) {
        Icon(icon, description, Modifier.size(dimen(R.dimen.icon)))
    }
}

@Composable
fun BackButton(onClick: () -> Unit) {
    KitButton(onClick, Modifier.size(dimen(R.dimen.button)), Kind.Outline) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), Modifier.size(dimen(R.dimen.icon)))
    }
}

// База для диалогового окна
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val corner = dimen(R.dimen.corner_panel)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = corner, topEnd = corner),
        containerColor = colorResource(R.color.bg_main),
        dragHandle = null,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(dimen(R.dimen.space_l)),
            verticalArrangement = Arrangement.spacedBy(dimen(R.dimen.s48)),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s8)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackButton(onDismiss)
                KitText(title, MaterialTheme.typography.headlineSmall, maxLines = 2)
            }
            content()
        }
    }
}

@Composable
fun DialogButtons(confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val height = dimen(R.dimen.button_dialog)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(dimen(R.dimen.s8), Alignment.End)) {
        AppButton(stringResource(R.string.cancel), primary = false, height = height, onClick = onDismiss)
        AppButton(confirm, height = height, onClick = onConfirm)
    }
}

@Composable
fun KitField(value: String, onValueChange: (String) -> Unit, error: Boolean = false) {
    val style = MaterialTheme.typography.bodySmall
    Column(verticalArrangement = Arrangement.spacedBy(dimen(R.dimen.s8))) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = style,
            decorationBox = { field ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(dimen(R.dimen.button))
                        .clip(buttonShape())
                        .background(colorResource(if (error) R.color.bg_negative else R.color.bg_main))
                        .border(
                            dimen(R.dimen.border),
                            colorResource(if (error) R.color.fg_negative else R.color.fg_secondary),
                            buttonShape(),
                        )
                        .padding(horizontal = dimen(R.dimen.s11)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        val hint = if (error) R.color.fg_negative_secondary else R.color.fg_secondary
                        Text(stringResource(R.string.title_hint), style = style, color = colorResource(hint))
                    }
                    field()
                }
            },
        )
        if (error) {
            KitText(
                stringResource(R.string.title_error),
                MaterialTheme.typography.labelSmall,
                color = colorResource(R.color.fg_negative),
            )
        }
    }
}

@Composable
fun PreviewCard(
    markdown: String,
    theme: SlideTheme?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    onMore: (() -> Unit)? = null,
) {
    Column(Modifier.clickable(onClick = onClick), Arrangement.spacedBy(dimen(R.dimen.s6))) {
        Box {
            SlideView(markdown, theme, radius = dimen(R.dimen.corner_panel))
            if (selected) SelectedChip(Modifier.align(Alignment.BottomEnd).padding(dimen(R.dimen.s8)))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s6)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(dimen(R.dimen.s6))) {
                KitText(title, MaterialTheme.typography.labelLarge, maxLines = 1)
                KitText(subtitle, MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            Icon(
                Icons.Default.MoreVert,
                stringResource(R.string.menu),
                Modifier.size(dimen(R.dimen.icon))
                    .then(if (onMore != null) Modifier.clickable(onClick = onMore) else Modifier),
            )
        }
    }
}

@Composable
private fun SelectedChip(modifier: Modifier) {
    val white = colorResource(R.color.bg_main) // ???
    Row(
        modifier
            .height(dimen(R.dimen.chip))
            .clip(CircleShape)
            .background(colorResource(R.color.bg_accent))
            .padding(horizontal = dimen(R.dimen.s8)),
        horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s2)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Check, null, Modifier.size(dimen(R.dimen.icon_chip)), tint = white)
        KitText(stringResource(R.string.selected), MaterialTheme.typography.labelSmall, color = white)
    }
}

fun splitSlides(markdown: String): List<String> =
    markdown.split(Regex("(?m)^---\\s*$")).map { it.trim() }.filter { it.isNotEmpty() }

@Composable
fun SlideView(
    markdown: String,
    theme: SlideTheme?,
    modifier: Modifier = Modifier,
    radius: Dp = dimen(R.dimen.corner_slide),
) {
    val background = theme?.let { Color(it.background.toColorInt()) } ?: colorResource(R.color.bg_tertiary)
    val color = theme?.let { Color(it.text.toColorInt()) } ?: colorResource(R.color.fg_main)

    BoxWithConstraints(
        modifier.aspectRatio(16f / 9f).clip(RoundedCornerShape(radius)).background(background)
    ) {
        val unit = maxWidth / 380
        val hasImage = "![[" in markdown
        val lines = markdown.lines().filter { it.isNotBlank() && !it.startsWith("![[") }
        val density = LocalDensity.current
        val titleSize = with(density) { (unit * if (hasImage) 20 else 22).toSp() }
        val textSize = with(density) { (unit * 12).toSp() }

        Row {
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(unit * 24),
                verticalArrangement = if (hasImage) Arrangement.Bottom else Arrangement.Top,
            ) {
                lines.forEach { line ->
                    val isTitle = line.startsWith("#")
                    val text = if (line.startsWith("- ")) "• " + line.drop(2) else line.trimStart('#', ' ')
                    Text(
                        inlineStyles(text),
                        Modifier.padding(bottom = if (isTitle && !hasImage) unit * 30 else unit * 0),
                        color = color,
                        fontFamily = if (isTitle) Charis else Inter,
                        fontWeight = if (isTitle) FontWeight.Bold else FontWeight.Normal,
                        fontSize = if (isTitle) titleSize else textSize,
                        lineHeight = (if (isTitle) titleSize else textSize) * 1.1f,
                    )
                }
            }
            if (hasImage) {
                /* Image(
                    painterResource(R.drawable.slide_photo), null,
                    Modifier.weight(1f).fillMaxHeight(),
                    contentScale = ContentScale.Crop,
                ) */
            }
        }
    }
}

private fun inlineStyles(text: String): AnnotatedString = buildAnnotatedString {
    var last = 0
    Regex("\\*\\*(.+?)\\*\\*|\\*(.+?)\\*|<u>(.+?)</u>").findAll(text).forEach { match ->
        append(text.substring(last, match.range.first))
        val (bold, italic, underline) = match.destructured
        val style = when {
            bold.isNotEmpty() -> SpanStyle(fontWeight = FontWeight.Bold)
            italic.isNotEmpty() -> SpanStyle(fontStyle = FontStyle.Italic)
            else -> SpanStyle(textDecoration = TextDecoration.Underline)
        }
        withStyle(style) { append(bold + italic + underline) }
        last = match.range.last + 1
    }
    append(text.substring(last))
}