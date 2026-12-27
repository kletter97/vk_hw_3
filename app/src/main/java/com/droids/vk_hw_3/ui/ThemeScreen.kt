package com.droids.vk_hw_3.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.data.Repository
import com.droids.vk_hw_3.data.SlideTheme

@Composable
fun ThemeScreen(id: Int, onBack: () -> Unit, onCreated: (Int) -> Unit) {
    Loadable { data ->
        val current = Repository.presentation(id)?.themeId ?: data.themes.firstOrNull()?.id ?: 0
        var selected by rememberSaveable(id) { mutableStateOf(current) }
        var renameId by rememberSaveable { mutableStateOf<Int?>(null) }
        val hasThemes = data.themes.isNotEmpty()
        val newTitle = stringResource(R.string.new_presentation)
        val justNow = stringResource(R.string.just_now)
        val sample = stringResource(R.string.theme_sample)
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
                            stringResource(R.string.choose_theme),
                            MaterialTheme.typography.headlineLarge,
                            Modifier.padding(vertical = dimen(R.dimen.s38)),
                        )
                        KitText(
                            stringResource(R.string.recent_themes),
                            MaterialTheme.typography.headlineSmall,
                            Modifier.padding(vertical = space),
                        )
                    }
                }
                if (!hasThemes) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Message(stringResource(R.string.empty_themes), Modifier.fillMaxWidth())
                    }
                }
                items(data.themes, key = { it.id }) { theme ->
                    Box(Modifier.padding(bottom = dimen(R.dimen.space_l))) {
                        PreviewCard(
                            markdown = sample,
                            theme = theme,
                            title = theme.name,
                            subtitle = justNow,
                            onClick = { selected = theme.id },
                            selected = theme.id == selected,
                            onMore = { renameId = theme.id },
                        )
                    }
                }
            }
            Column(Modifier.padding(space), Arrangement.spacedBy(dimen(R.dimen.s10))) {
                AppButton(
                    stringResource(R.string.cancel),
                    Modifier.fillMaxWidth(),
                    primary = false,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = onBack,
                )
                KitButton(
                    onClick = {
                        if (Repository.presentation(id) == null) {
                            onCreated(Repository.create(newTitle, justNow, selected))
                        } else {
                            Repository.update(id) { it.copy(themeId = selected) }
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(dimen(R.dimen.button)),
                    kind = Kind.Primary,
                    enabled = hasThemes,
                ) {
                    Spacer(Modifier.width(dimen(R.dimen.s20)))
                    Icon(Icons.Default.Check, null, Modifier.size(dimen(R.dimen.icon)))
                    Spacer(Modifier.width(dimen(R.dimen.s4)))
                    KitText(stringResource(R.string.apply), MaterialTheme.typography.labelLarge, maxLines = 1)
                    Spacer(Modifier.width(dimen(R.dimen.s20)))
                }
            }
        }

        Repository.theme(renameId ?: -1)?.let { theme ->
            ThemeRenameSheet(theme, onDismiss = { renameId = null })
        }
    }
}

@Composable
private fun ThemeRenameSheet(theme: SlideTheme, onDismiss: () -> Unit) {
    var name by rememberSaveable(theme.id) { mutableStateOf(theme.name) }
    KitSheet(stringResource(R.string.rename), onDismiss) {
        KitField(name, { name = it }, error = name.isBlank())
        DialogButtons(
            confirm = stringResource(R.string.save),
            onConfirm = {
                if (name.isNotBlank()) {
                    Repository.updateTheme(theme.id) { it.copy(name = name.trim()) }
                    onDismiss()
                }
            },
            onDismiss = onDismiss,
        )
    }
}