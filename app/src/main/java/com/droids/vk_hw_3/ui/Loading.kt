package com.droids.vk_hw_3.ui

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.*
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.droids.vk_hw_3.data.AppData
import com.droids.vk_hw_3.data.Repository
import com.droids.vk_hw_3.R
import com.droids.vk_hw_3.ui.AppButton

enum class LoadState { Loading, Ready, Error }

class LoadViewModel(application: Application) : AndroidViewModel(application) {
    var state by mutableStateOf(LoadState.Loading)
        private set

    init {
        load()
    }

    fun load() {
        state = LoadState.Loading
        viewModelScope.launch {
            state = runCatching { Repository.load(getApplication()) }
                .fold({ LoadState.Ready }, { LoadState.Error })
        }
    }
}

@Composable
fun Loadable(content: @Composable (AppData) -> Unit) {
    val viewModel: LoadViewModel = viewModel()
    val data = Repository.data

    when {
        viewModel.state == LoadState.Loading ->
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

        viewModel.state == LoadState.Error || data == null ->
            Message(stringResource(R.string.load_error), Modifier.fillMaxSize()) {
                AppButton(stringResource(R.string.retry), onClick = viewModel::load)
            }

        else -> content(data)
    }
}

@Composable
fun Message(text: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    Column(
        modifier = modifier.padding(dimensionResource(R.dimen.space_l)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_m), Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center)
        action()
    }
}