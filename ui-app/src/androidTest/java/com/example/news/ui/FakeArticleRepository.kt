package com.example.news.ui

import com.example.news.ipc.Article
import com.example.news.ipc.FilterCriteria
import com.example.news.ipc.RgbColor
import com.example.news.ui.domain.model.ArticleResult
import com.example.news.ui.domain.repository.ArticleRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeArticleRepository : ArticleRepository {
    val nextResponse: MutableStateFlow<ArticleResult> = MutableStateFlow(
        ArticleResult.Success(
            articles = listOf(
                Article(
                    title = "Hello world",
                    description = "Initial article seeded by FakeArticleRepository.",
                    imageUrl = "",
                    rating = 5,
                    placeholderColor = RgbColor(255, 0, 0),
                ),
            ),
            totalCount = 1,
        )
    )
    val criteriaSeen = mutableListOf<FilterCriteria>()

    override suspend fun getArticles(criteria: FilterCriteria): ArticleResult {
        criteriaSeen += criteria
        return nextResponse.value
    }
}
