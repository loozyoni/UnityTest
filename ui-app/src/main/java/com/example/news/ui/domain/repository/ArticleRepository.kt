package com.example.news.ui.domain.repository

import com.example.news.ipc.FilterCriteria
import com.example.news.ui.domain.model.ArticleResult

/**
 * Domain contract for fetching filtered articles from the backend.
 *
 * The presentation layer depends on this interface only; the data
 * layer supplies [com.example.news.ui.data.repository.ArticleClientRepository].
 */
interface ArticleRepository {

    /**
     * Requests articles matching [criteria]. Returns either
     * [ArticleResult.Success] or [ArticleResult.Error]; never throws
     * across the IPC boundary.
     */
    suspend fun getArticles(criteria: FilterCriteria): ArticleResult
}
