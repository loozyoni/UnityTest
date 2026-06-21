package com.example.news.ui.presentation.filters

import com.example.news.ipc.FilterCriteria

data class FilterDraft(
    val titleQuery: String = "",
    val ratings: Set<Int> = emptySet(),
) {

    val isEmpty: Boolean
        get() = titleQuery.isBlank() && ratings.isEmpty()

    fun toCriteria(): FilterCriteria = FilterCriteria(
        titleQuery = titleQuery.trim().takeIf { it.isNotEmpty() },
        ratings = if (ratings.isEmpty()) null else ratings.toIntArray().sortedArray(),
    )

    companion object {
        val EMPTY: FilterDraft = FilterDraft()
    }
}
