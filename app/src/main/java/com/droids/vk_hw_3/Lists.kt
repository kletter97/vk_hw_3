package com.droids.vk_hw_3

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal const val LIST_PREFIX = """^[ \t]*(?:[-+*][ \t]+|\d{1,9}[.)](?:[ \t]+|(?=\p{L}|$)))"""
private val listPattern = Regex(LIST_PREFIX)

internal fun listMarker(line: String): String {
    return listPattern.find(line)?.value ?: ""
}

internal class ListNumbering {
    private var number = 0
    private var separator = ""

    fun prefix(marker: String): String {
        val token = marker.trim()
        if (token.firstOrNull()?.isDigit() != true) {
            separator = ""
            return marker
        }
        val ending = token.takeLast(1)
        number = if (ending == separator) number + 1 else token.dropLast(1).toInt()
        separator = ending
        return "$number$ending "
    }
}

internal fun continueList(old: TextFieldValue, input: TextFieldValue): TextFieldValue {
    val start = old.selection.min
    val end = old.selection.max
    if (input.text.length != old.text.length - (end - start) + 1) return input
    if (input.text.getOrNull(start) != '\n' || input.selection != TextRange(start + 1)) return input
    if (input.text != old.text.replaceRange(start, end, "\n")) return input

    val before = old.text.take(start)
    val line = before.substringAfterLast('\n')
    val marker = listMarker(line)
    if (marker.isEmpty()) return input
    val rest = old.text.substring(end).substringBefore('\n')
    if (line == marker && rest.isBlank()) {
        val lineStart = start - line.length
        val text = old.text.removeRange(lineStart, end + rest.length)
        return TextFieldValue(text, TextRange(lineStart))
    }
    var next = marker
    if (marker.trimStart().first().isDigit()) {
        val numbering = ListNumbering()
        for (row in before.lineSequence()) numbering.prefix(listMarker(row))
        val indent = marker.takeWhile { it.isWhitespace() }
        next = indent + numbering.prefix(marker)
    }
    val text = old.text.replaceRange(start, end, "\n" + next)
    return TextFieldValue(text, TextRange(start + 1 + next.length))
}
