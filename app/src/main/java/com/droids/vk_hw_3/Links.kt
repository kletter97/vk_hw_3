package com.droids.vk_hw_3

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.Spanned
import android.text.style.URLSpan
import android.widget.Toast

internal fun linkAt(paragraphs: List<Paragraph>, x: Float, y: Int): String? {
    for (paragraph in paragraphs) {
        val layout = paragraph.layout
        val localY = y - paragraph.top
        if (localY !in 0 until layout.height) continue
        val line = layout.getLineForVertical(localY)
        if (x < layout.getLineLeft(line) || x >= layout.getLineRight(line)) return null
        val offset = layout.getOffsetForHorizontal(line, x)
        val text = layout.text as Spanned
        return text.getSpans(offset, offset, URLSpan::class.java).firstOrNull()?.url
    }
    return null
}

internal fun openLink(context: Context, url: String) {
    val address = Uri.parse(url).normalizeScheme()
    if (address.scheme !in listOf("https", "http") || address.host.isNullOrBlank()) return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, address).addCategory(Intent.CATEGORY_BROWSABLE))
    } catch (error: android.content.ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show()
    }
}
