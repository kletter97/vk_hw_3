package com.droids.vk_hw_3.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.data.Repository

@Composable
fun ThemeScreen(id: Int, onBack: () -> Unit, onCreated: (Int) -> Unit) {
    Loadable { data ->
        val current = Repository.presentation(id)?.themeId ?: data.themes.firstOrNull()?.id ?: 0
        var selected by rememberSaveable { mutableStateOf(current) }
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
                if (data.themes.isEmpty()) {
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
                AppButton(stringResource(R.string.apply), Modifier.fillMaxWidth(), icon = Icons.Default.Check) {
                    if (Repository.presentation(id) == null) {
                        onCreated(Repository.create(newTitle, justNow, selected))
                    } else {
                        Repository.update(id) { it.copy(themeId = selected) }
                        onBack()
                    }
                }
            }
        }
    }
}