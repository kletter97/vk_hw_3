package com.droids.vk_hw_3.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.*
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.data.*

@Composable
fun PetrHomeScreen(onOpen: (Int) -> Unit, onCreate: () -> Unit) {
    Loadable { data -> PetrHomeContent(data, onOpen, onCreate) }
}

@Composable
private fun PetrHomeContent(data: AppData, onOpen: (Int) -> Unit, onCreate: () -> Unit) {
    var menuId by rememberSaveable { mutableStateOf<Int?>(null) }
    var renameId by rememberSaveable { mutableStateOf<Int?>(null) }
    var exportId by rememberSaveable { mutableStateOf<Int?>(null) }
    val space = dimen(R.dimen.space_m)

    Column(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = space),
            horizontalArrangement = Arrangement.spacedBy(space),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    KitText(
                        stringResource(R.string.greeting, data.user.name),
                        MaterialTheme.typography.headlineLarge,
                        Modifier.padding(vertical = dimen(R.dimen.s38)),
                    )
                    KitText(
                        stringResource(R.string.recent),
                        MaterialTheme.typography.headlineSmall,
                        Modifier.padding(vertical = space),
                    )
                }
            }
            if (data.presentations.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Message(stringResource(R.string.empty_presentations), Modifier.fillMaxWidth())
                }
            }
            items(data.presentations, key = { it.id }) { item ->
                Box(Modifier.padding(bottom = dimen(R.dimen.space_l))) {
                    PreviewCard(
                        markdown = splitSlides(item.markdown).firstOrNull().orEmpty(),
                        theme = data.themes.find { it.id == item.themeId },
                        title = item.title,
                        subtitle = item.updated,
                        onClick = { onOpen(item.id) },
                        onMore = { menuId = item.id },
                    )
                }
            }
            item { NewCard(onCreate) }
        }
        AppButton(
            stringResource(R.string.create),
            Modifier.fillMaxWidth().padding(space),
            icon = Icons.Default.Add,
            onClick = onCreate,
        )
    }

    Repository.presentation(menuId ?: -1)?.let { item ->
        KitSheet(item.title, onDismiss = { menuId = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(dimen(R.dimen.s8))) {
                val button = Modifier.fillMaxWidth()
                AppButton(stringResource(R.string.export), button, icon = Icons.Default.IosShare) {
                    exportId = item.id
                    menuId = null
                }
                AppButton(
                    stringResource(R.string.rename), button,
                    primary = false, icon = Icons.Outlined.DriveFileRenameOutline,
                ) {
                    renameId = item.id
                    menuId = null
                }
                AppButton(stringResource(R.string.delete), button, primary = false, icon = Icons.Outlined.Delete) {
                    Repository.delete(item.id)
                    menuId = null
                }
            }
        }
    }
    Repository.presentation(renameId ?: -1)?.let { PetrRenameSheet(it, onDismiss = { renameId = null }) }
    Repository.presentation(exportId ?: -1)?.let { ExportSheet(it, onDismiss = { exportId = null }) }
}

@Composable
private fun NewCard(onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), Arrangement.spacedBy(dimen(R.dimen.s10))) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(dimen(R.dimen.corner_panel)))
                .background(colorResource(R.color.bg_tertiary)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Default.Add, null, Modifier.size(dimen(R.dimen.icon_add))) }
        KitText(stringResource(R.string.create_new), MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PetrRenameSheet(item: Presentation, onDismiss: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(item.title) }
    KitSheet(stringResource(R.string.rename), onDismiss) {
        KitField(title, { title = it }, error = title.isBlank())
        DialogButtons(
            confirm = stringResource(R.string.save),
            onConfirm = {
                if (title.isNotBlank()) {
                    Repository.update(item.id) { it.copy(title = title.trim()) }
                    onDismiss()
                }
            },
            onDismiss = onDismiss,
        )
    }
}