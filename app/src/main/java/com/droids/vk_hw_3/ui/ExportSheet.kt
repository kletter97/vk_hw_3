package com.droids.vk_hw_3.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.data.Presentation

private val formats = listOf("Markdown" to "md", "PDF" to "pdf", "PPTX" to "pptx")

@Composable
fun ExportSheet(item: Presentation, onDismiss: () -> Unit) {
    var name by rememberSaveable(item.id) { mutableStateOf("") }
    var triedEmpty by rememberSaveable { mutableStateOf(false) }
    var format by rememberSaveable { mutableStateOf(1) }
    val context = LocalContext.current
    val done = stringResource(R.string.export_done, "${name.trim()}.${formats[format].second}")
    val gap = Arrangement.spacedBy(dimen(R.dimen.space_m))

    KitSheet(stringResource(R.string.export), onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(dimen(R.dimen.space_l))) {
            Column(verticalArrangement = gap) {
                KitText(stringResource(R.string.title_label), MaterialTheme.typography.bodyLarge)
                KitField(name, { name = it }, error = triedEmpty && name.isBlank())
            }
            Column(verticalArrangement = gap) {
                KitText(stringResource(R.string.format_label), MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s2))) {
                    formats.forEachIndexed { index, (label, _) ->
                        KitButton(
                            onClick = { format = index },
                            modifier = Modifier.height(dimen(R.dimen.button)),
                            kind = if (format == index) Kind.Primary else Kind.Secondary,
                            shape = linkedShape(index, formats.size),
                        ) {
                            KitText(
                                label,
                                MaterialTheme.typography.labelLarge,
                                Modifier.padding(horizontal = dimen(R.dimen.s20)),
                            )
                        }
                    }
                }
            }
        }
        DialogButtons(
            confirm = stringResource(R.string.export),
            onConfirm = {
                if (name.isBlank()) {
                    triedEmpty = true
                } else {
                    Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            },
            onDismiss = onDismiss,
        )
    }
}