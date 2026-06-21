package com.example.news.ui.presentation.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.news.ipc.ErrorCode
import com.example.news.ui.domain.model.ArticleResult
import com.example.news.ui.domain.repository.ArticleRepository
import com.example.news.ui.presentation.filters.FilterDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class NewsListViewModel @Inject constructor(
    private val repository: ArticleRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(UiState(isLoading = true))
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var inFlight: Job? = null

    init {
        apply(FilterDraft.EMPTY)
    }

    fun apply(draft: FilterDraft) {
        inFlight?.cancel()
        inFlight = viewModelScope.launch {
            _state.update {
                it.copy(isLoading = true, error = null, applied = draft)
            }
            val result = repository.getArticles(draft.toCriteria())
            _state.update { current ->
                when (result) {
                    is ArticleResult.Success -> current.copy(
                        isLoading = false,
                        articles = result.articles,
                        totalCount = result.totalCount,
                        error = null,
                    )
                    is ArticleResult.Error -> current.copy(
                        isLoading = false,
                        articles = emptyList(),
                        totalCount = 0,
                        error = toUiError(result.code),
                    )
                }
            }
        }
    }

    fun retry() {
        apply(_state.value.applied)
    }

    private fun toUiError(code: Int): UiError = when (code) {
        ErrorCode.PERMISSION_DENIED -> UiError.PermissionDenied
        ErrorCode.DATA_UNAVAILABLE -> UiError.DataUnavailable
        ErrorCode.INVALID_ARGUMENT -> UiError.Unknown
        ErrorCode.INTERNAL -> UiError.Unknown
        ArticleResult.CODE_SERVICE_UNAVAILABLE -> UiError.ServiceUnavailable
        else -> UiError.Unknown
    }
}
