package com.droids.vk_hw_3

import android.graphics.Canvas
import android.content.res.Resources
import android.graphics.Paint
import android.graphics.Typeface
import android.text.*
import android.text.style.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

internal val picture = Regex("""!\[\[([^\]]+)]]|!\[[^]]*]\(([^)]+)\)""")
val webLink=Regex("""(?i)(?<!!)\[([^]\n]+)]\((https?://[^\s)]+)\)""")
private val emphasis = Regex("""(\*\*|__|\*|_|\x60|<u>)(.+?)(?:\1|</u>)""")

internal fun markdown(text:String, linkColor: Int):SpannableStringBuilder {
    val result=SpannableStringBuilder()
    text.lines().forEachIndexed { index,line ->
        if(index>0) result.append("\n")
        val offset=result.length
        val level=line.takeWhile { it=='#' }.length
        val clean=line.drop(level).trimStart().replaceFirst(Regex("^[-*+] "), "• ")
        val links=mutableListOf<Triple<Int,Int,String>>()
        val plain=buildString {
            var pos=0
            webLink.findAll(clean).forEach { link ->
                append(clean.substring(pos,link.range.first))
                val from=length
                append(link.groupValues[1])
                links.add(Triple(from,length,link.groupValues[2]))
                pos=link.range.last+1
            }
            append(clean.substring(pos))
        }
        val marks=inlineMarks(plain)
        val hidden=BooleanArray(plain.length)
        for(mark in marks) {
            hidden.fill(true,mark.from,mark.start)
            hidden.fill(true,mark.end,mark.until)
        }
        val offsets=IntArray(plain.length+1)
        for(i in plain.indices) {
            offsets[i]=result.length
            if(!hidden[i]) result.append(plain[i])
        }
        offsets[plain.length]=result.length
        fun span(style:Any,left:Int,right:Int) {
            if(offsets[left]<offsets[right])
                result.setSpan(style,offsets[left],offsets[right],Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        for(mark in marks) {
            val face=mark.style and (BOLD or ITALIC)
            if(face!=0) span(StyleSpan(face),mark.start,mark.end)
            if(mark.style==UNDERLINE) span(UnderlineSpan(),mark.start,mark.end)
            if(mark.style==CODE) span(TypefaceSpan("monospace"),mark.start,mark.end)
        }
        for((from,to,url) in links) {
            span(URLSpan(url),from,to)
            span(ForegroundColorSpan(linkColor),from,to)
            span(UnderlineSpan(),from,to)
        }
        if(level>0 && result.length>offset) {
            result.setSpan(StyleSpan(Typeface.BOLD),offset,result.length,33)
            result.setSpan(RelativeSizeSpan(when(level){1->1.55f;2->1.35f;else->1.15f}),offset,result.length,33)
        }
    }
    return result
}

private const val WIDTH = 1280
private const val HEIGHT = 720
private const val SIDE = 80
private const val TOP = 54
private const val INDENT = 47
private const val HEADING_GAP = 16
private const val LIST_GAP = 12

internal class Paragraph(val top: Int, val layout: StaticLayout)

internal fun slideParagraphs(source: String, resources: Resources): List<Paragraph> {
    val lines = picture.replace(source, "").lines().map { it.trim() }.toMutableList()
    val title = lines.indexOfFirst { it.startsWith("# ") }
    if (title > 0) lines.add(0, lines.removeAt(title))

    val result = mutableListOf<Paragraph>()
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    paint.textSize = 44f
    paint.color = resources.getColor(R.color.fg_main, null)
    paint.linkColor = resources.getColor(R.color.link, null)
    paint.typeface = resources.getFont(R.font.inter_regular)
    val headingPaint = TextPaint(paint).apply { typeface = resources.getFont(R.font.charis_bold) }
    var y = TOP
    var inList = false
    val numbering = ListNumbering()
    for (line in lines) {
        val marker = listMarker(line)
        val prefix = numbering.prefix(marker)
        if (line.isBlank()) {
            if (inList) y += LIST_GAP
            inList = false
            continue
        }
        val heading = line.startsWith("#")
        val item = marker.isNotEmpty()
        if (item != inList) y += LIST_GAP
        inList = item
        if (heading) y += HEADING_GAP

        val text = markdown(prefix + line.removePrefix(marker), paint.linkColor)
        if (!heading && !item) {
            text.setSpan(LeadingMarginSpan.Standard(INDENT, 0), 0, text.length, Spanned.SPAN_PARAGRAPH)
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, if (heading) headingPaint else paint, WIDTH - 2 * SIDE)
            .setIncludePad(false)
            .setTextDirection(TextDirectionHeuristics.LTR)
            .build()
        result.add(Paragraph(y, layout))
        y += layout.height
        if (heading) y += HEADING_GAP
    }
    return result
}

internal fun drawSlide(canvas: Canvas, paragraphs: List<Paragraph>, background: Int) {
    canvas.drawColor(background)
    canvas.save()
    canvas.clipRect(SIDE, TOP, WIDTH - SIDE, HEIGHT - TOP)
    for (paragraph in paragraphs) {
        canvas.save()
        canvas.translate(SIDE.toFloat(), paragraph.top.toFloat())
        paragraph.layout.draw(canvas)
        canvas.restore()
    }
    canvas.restore()
}

internal fun slideBackground(context: android.content.Context, theme: Int): Int {
    val style = com.droids.vk_hw_3.data.Repository.data?.themes?.find { it.id == theme }
    return style?.background?.let(android.graphics.Color::parseColor)
        ?: context.getColor(R.color.bg_tertiary)
}

internal fun writePdf(resources: Resources, slides: List<String>, background: Int, output: java.io.OutputStream) {
    val document = android.graphics.pdf.PdfDocument()
    try {
        for ((index, source) in slides.withIndex()) {
            val paragraphs = slideParagraphs(source, resources)
            val info = android.graphics.pdf.PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, index + 1).create()
            val page = document.startPage(info)
            try {
                drawSlide(page.canvas, paragraphs, background)
            } finally {
                document.finishPage(page)
            }
        }
        document.writeTo(output)
    } finally {
        document.close()
    }
}

@Composable
fun Slide(source: String, theme: Int, thumbnail: Boolean = false, interactive: Boolean = false) {
    val context = LocalContext.current
    val background = slideBackground(context, theme)
    val paragraphs = remember(source, context) { slideParagraphs(source, context.resources) }
    val ratio = if (thumbnail) 16f/9 else if (interactive) 380f/213 else 182f/102
    val shape = if (thumbnail) RoundedCornerShape(innerRadius) else round
    var modifier = Modifier.fillMaxWidth().aspectRatio(ratio).clip(shape)
    if (thumbnail || interactive) {
        modifier = modifier.semantics {
            contentDescription = source.substringBefore('\n').trimStart('#', ' ')
        }
    }
    if (interactive) {
        modifier = modifier.pointerInput(paragraphs) {
            detectTapGestures { point ->
                val x = point.x * WIDTH / size.width - SIDE
                val y = (point.y * HEIGHT / size.height).toInt()
                if (y in TOP until HEIGHT - TOP) {
                    val url = linkAt(paragraphs, x, y)
                    if (url != null) openLink(context, url)
                }
            }
        }
    }
    androidx.compose.foundation.Canvas(modifier) {
        val canvas = drawContext.canvas.nativeCanvas
        canvas.save()
        canvas.scale(size.width / WIDTH, size.height / HEIGHT)
        drawSlide(canvas, paragraphs, background)
        canvas.restore()
    }
}
