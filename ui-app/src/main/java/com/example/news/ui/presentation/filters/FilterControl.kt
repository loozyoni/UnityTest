package com.example.news.ui.presentation.filters

import androidx.compose.runtime.Composable

interface FilterControl {

    val id: String

    @Composable
    fun Render(draft: FilterDraft, onUpdate: (FilterDraft) -> Unit)
}
