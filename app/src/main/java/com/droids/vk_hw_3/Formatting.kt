package com.droids.vk_hw_3

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal const val BOLD=1
internal const val ITALIC=2
internal const val UNDERLINE=4
internal const val CODE=8

private fun stars(count:Int)=when(count) {
    3 -> BOLD or ITALIC
    2 -> BOLD
    else -> ITALIC
}

internal data class Mark(val from:Int,val until:Int,val start:Int,val end:Int,val style:Int)

private val inlinePattern=Regex("""<u>(.+?)</u>|([*]{1,3}|_{1,3})(?=\S)(.+?)(?<!\s)\2(?![*_])|\x60([^\x60]+)\x60""")

internal fun inlineMarks(text:String):List<Mark> {
    val result=mutableListOf<Mark>()
    fun scan(part:String,offset:Int,depth:Int) {
        if(depth>8) return
        inlinePattern.findAll(part).forEach { match ->
            val group=when {
                match.groups[1]!=null -> 1
                match.groups[3]!=null -> 3
                else -> 4
            }
            val style=when(group) {
                1 -> UNDERLINE
                3 -> stars(match.groupValues[2].length)
                else -> CODE
            }
            val content=match.groups[group]!!
            val start=offset+content.range.first
            result.add(Mark(offset+match.range.first,offset+match.range.last+1,start,
                offset+content.range.last+1,style))
            if(style!=CODE) scan(content.value,start,depth+1)
        }
    }
    scan(text,0,0)
    return result
}

internal data class FormatRange(val left:Int,val right:Int,val styles:Int,val start:Int,val end:Int)

internal fun formatting(value:TextFieldValue):FormatRange {
    val s=value.text
    var a=value.selection.min
    var b=value.selection.max
    var styles=0
    val emptyMarkers=(a>0 && s.startsWith("*",a-1) && s.startsWith("*",b)) ||
        (a>=3 && s.startsWith("<u>",a-3) && s.startsWith("</u>",b))
    if(value.selection.collapsed && !emptyMarkers) {
        val lineStart=s.take(a).lastIndexOf('\n')+1
        val line=s.substring(lineStart).substringBefore('\n')
        val mark=inlineMarks(line).lastOrNull {
            it.style!=CODE && a-lineStart in it.start..it.end
        }
        if(mark!=null && line.substring(mark.start,mark.end).any { it !in "*_" }) {
            a=lineStart+mark.start
            b=lineStart+mark.end
        }
    }
    val start=a
    val end=b
    while(true) {
        if(a>=3 && s.startsWith("<u>",a-3) && s.startsWith("</u>",b)) {
            a-=3
            b+=4
            styles=styles or UNDERLINE
            continue
        }
        val count=(3 downTo 1).firstOrNull { n ->
            a>=n && s.startsWith("*".repeat(n),a-n) && s.startsWith("*".repeat(n),b)
        } ?: break
        a-=count
        b+=count
        styles=styles or stars(count)
    }
    return FormatRange(a,b,styles,start,end)
}

internal fun toggleFormat(value: TextFieldValue, flag: Int): TextFieldValue {
    val range = formatting(value)
    val styles = range.styles xor flag
    var stars = ""
    if (styles and BOLD != 0) stars += "**"
    if (styles and ITALIC != 0) stars += "*"

    var opening = stars
    var closing = stars
    if (styles and UNDERLINE != 0) {
        opening = stars + "<u>"
        closing = "</u>" + stars
    }

    val content = value.text.substring(range.start, range.end)
    val formatted = opening + content + closing
    val text = value.text.replaceRange(range.left, range.right, formatted)

    val shift = range.left + opening.length - range.start
    val selection = TextRange(value.selection.start + shift, value.selection.end + shift)
    return TextFieldValue(text, selection)
}
