package com.fintrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fintrack.presentation.state.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

/** Wraps a data flow into Loading / Error / Empty / Success; emitting [retry] restarts it. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> ViewModel.asUiState(
    retry: StateFlow<Int>,
    isEmpty: (T) -> Boolean = { false },
    source: () -> Flow<T>,
): StateFlow<UiState<T>> = retry
    .flatMapLatest {
        source()
            .map<T, UiState<T>> { if (isEmpty(it)) UiState.Empty else UiState.Success(it) }
            .onStart { emit(UiState.Loading) }
            .catch { emit(UiState.Error("Не удалось загрузить данные")) }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
