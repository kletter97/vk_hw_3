package com.droids.vk_hw_3.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.data.Repository

@Composable
fun PreviewScreen(id: Int, onBack: () -> Unit) {
    Loadable { data ->
        var export by rememberSaveable { mutableStateOf(false) }
        val item = Repository.presentation(id)
        val theme = data.themes.find { it.id == item?.themeId }
        val slides = splitSlides(item?.markdown.orEmpty())
        val space = dimen(R.dimen.space_m)
        val radius = dimen(R.dimen.corner_panel)
        val maxWidth = dimen(R.dimen.preview_max_width)

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.padding(space),
                horizontalArrangement = Arrangement.spacedBy(dimen(R.dimen.s8)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackButton(onBack)
                KitText(stringResource(R.string.preview), MaterialTheme.typography.headlineSmall)
            }
            if (slides.isEmpty()) {
                Message(stringResource(R.string.empty_slides), Modifier.weight(1f).fillMaxWidth())
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = space),
                    verticalArrangement = Arrangement.spacedBy(dimen(R.dimen.space_l)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items(slides) {
                        SlideView(it, theme, Modifier.widthIn(max = maxWidth).fillMaxWidth(), radius)
                    }
                }
            }
            AppButton(
                stringResource(R.string.export),
                Modifier.fillMaxWidth().padding(space),
                icon = Icons.Default.IosShare,
            ) { export = true }
        }
        if (export && item != null) ExportSheet(item, onDismiss = { export = false })
    }
}