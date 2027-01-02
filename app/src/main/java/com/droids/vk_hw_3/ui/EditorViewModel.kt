package com.droids.vk_hw_3.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.DateFormat
import java.util.Date

data class EditorText(
    val text: String,
    val selectionStart: Int = 0,
    val selectionEnd: Int = 0,
    val compositionStart: Int? = null,
    val compositionEnd: Int? = null
)
data class EditorVMState(
    val value: EditorText,
    val savedAt: String,
    val past: List<EditorText> = emptyList(),
    val future: List<EditorText> = emptyList(),
) {
    val canRedo get() = future.isNotEmpty()
    val canUndo get() = past.isNotEmpty()
}
enum class Inline(val open: String, val close: String, val regex: Regex) {
    Underline("<u>", "</u>", Regex("<u>(.*?)</u>")),
    Italic("*", "*", Regex("(?<!\\*)\\*(?!\\*)(.*?)(?<!\\*)\\*(?!\\*)")),
}


class EditorViewModel(markdown: String) : ViewModel() {
    private val privateState = MutableStateFlow(EditorVMState(value = EditorText(markdown), savedAt = now()))
    val state = privateState.asStateFlow()

    private val lineStart get() = privateState.value.value.text.lastIndexOf('\n', privateState.value.value.selectionStart - 1) + 1
    private val line get() = privateState.value.value.text.substring(lineStart).substringBefore('\n')

    val level get() = line.takeWhile { it == '#' }.length

    fun markSaved() {
        privateState.update { it.copy(savedAt = now()) }
    }

    fun change(new: EditorText) {
        privateState.update {
            if (new.text != it.value.text) {
                it.copy(
                    value = new,
                    past = it.past + it.value,
                    future = emptyList(),
                )
            } else {
                it.copy(value = new)
            }
        }
    }

    fun undo() {
        privateState.update {
            if (it.past.isEmpty()) it
            else it.copy(
                future = it.future + it.value,
                value = it.past.last(),
                past = it.past.dropLast(1),
            )
        }
    }

    fun redo() {
        privateState.update {
            if (it.future.isEmpty()) it
            else it.copy(
                past = it.past + it.value,
                value = it.future.last(),
                future = it.future.dropLast(1)
            )
        }
    }

    fun setLevel(level: Int) {
        val prefix = if (level > 0) "#".repeat(level) + " " else ""
        val newLine = prefix + line.trimStart('#').trimStart()
        val cursor = privateState.value.value.selectionStart + newLine.length - line.length
        replace(lineStart, lineStart + line.length, newLine, cursor.coerceAtLeast(lineStart))
    }

    fun isActive(style: Inline) = find(style) != null

    fun toggle(style: Inline) {
        val match = find(style)
        val start = privateState.value.value.selectionStart
        val end = privateState.value.value.selectionEnd
        if (match != null) {
            val from = lineStart + match.range.first
            val inner = match.groupValues[1]
            val cursor = (start - style.open.length).coerceIn(from, from + inner.length)
            replace(from, lineStart + match.range.last + 1, inner, cursor)
        } else {
            val text = style.open + privateState.value.value.text.substring(start, end) + style.close
            replace(start, end, text, start + style.open.length)
        }
    }

    // Добавляет блок в конец маркдауна (фото или новый слайд)
    fun append(block: String) {
        val text = (privateState.value.value.text.trimEnd() + "\n\n" + block).trimStart()
        change(EditorText(text, text.length, text.length))
    }

    private fun find(style: Inline): MatchResult? {
        val position = privateState.value.value.selectionStart - lineStart
        return style.regex.findAll(line).firstOrNull { position > it.range.first && position <= it.range.last }
    }

    private fun replace(from: Int, to: Int, text: String, cursor: Int) {
        change(EditorText(privateState.value.value.text.replaceRange(from, to, text), cursor, cursor))
    }

    private fun now() = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
}