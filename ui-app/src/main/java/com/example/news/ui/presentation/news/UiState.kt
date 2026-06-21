package com.example.news.ui.presentation.news

import com.example.news.ipc.Article
import com.example.news.ui.presentation.filters.FilterDraft

data class UiState(
    val isLoading: Boolean = false,
    val applied: FilterDraft = FilterDraft.EMPTY,
    val articles: List<Article> = emptyList(),
    val totalCount: Int = 0,
    val error: UiError? = null,
)

enum class UiError {
    PermissionDenied,
    DataUnavailable,
    ServiceUnavailable,
    Unknown,
}
