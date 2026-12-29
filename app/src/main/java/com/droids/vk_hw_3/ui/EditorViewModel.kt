package com.droids.vk_hw_3.ui

import androidx.compose.runtime.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import java.text.DateFormat
import java.util.Date

enum class Inline(val open: String, val close: String, val regex: Regex) {
    Underline("<u>", "</u>", Regex("<u>(.*?)</u>")),
    Italic("*", "*", Regex("(?<!\\*)\\*(?!\\*)(.*?)(?<!\\*)\\*(?!\\*)")),
}


class EditorViewModel(markdown: String) : ViewModel() {
    var value by mutableStateOf(TextFieldValue(markdown))
        private set
    var savedAt by mutableStateOf(now())
        private set

    private val past = mutableStateListOf<TextFieldValue>()
    private val future = mutableStateListOf<TextFieldValue>()

    val canUndo get() = past.isNotEmpty()
    val canRedo get() = future.isNotEmpty()

    private val lineStart get() = value.text.lastIndexOf('\n', value.selection.min - 1) + 1
    private val line get() = value.text.substring(lineStart).substringBefore('\n')

    val level get() = line.takeWhile { it == '#' }.length

    fun markSaved() {
        savedAt = now()
    }

    fun change(new: TextFieldValue) {
        if (new.text != value.text) {
            past.add(value)
            future.clear()
        }
        value = new
    }

    fun undo() {
        future.add(value)
        value = past.removeAt(past.lastIndex)
    }

    fun redo() {
        past.add(value)
        value = future.removeAt(future.lastIndex)
    }

    fun setLevel(level: Int) {
        val prefix = if (level > 0) "#".repeat(level) + " " else ""
        val newLine = prefix + line.trimStart('#').trimStart()
        val cursor = value.selection.min + newLine.length - line.length
        replace(lineStart, lineStart + line.length, newLine, cursor.coerceAtLeast(lineStart))
    }

    fun isActive(style: Inline) = find(style) != null

    fun toggle(style: Inline) {
        val match = find(style)
        val start = value.selection.min
        val end = value.selection.max
        if (match != null) {
            val from = lineStart + match.range.first
            val inner = match.groupValues[1]
            val cursor = (start - style.open.length).coerceIn(from, from + inner.length)
            replace(from, lineStart + match.range.last + 1, inner, cursor)
        } else {
            val text = style.open + value.text.substring(start, end) + style.close
            replace(start, end, text, start + style.open.length)
        }
    }

    // Добавляет блок в конец маркдауна (фото или новый слайд)
    fun append(block: String) {
        val text = (value.text.trimEnd() + "\n\n" + block).trimStart()
        change(TextFieldValue(text, TextRange(text.length)))
    }

    private fun find(style: Inline): MatchResult? {
        val position = value.selection.min - lineStart
        return style.regex.findAll(line).firstOrNull { position > it.range.first && position <= it.range.last }
    }

    private fun replace(from: Int, to: Int, text: String, cursor: Int) {
        change(TextFieldValue(value.text.replaceRange(from, to, text), TextRange(cursor)))
    }

    private fun now() = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
}