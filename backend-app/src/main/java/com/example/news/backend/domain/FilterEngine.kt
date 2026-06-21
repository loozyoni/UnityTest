package com.example.news.backend.domain

import com.example.news.ipc.Article
import com.example.news.ipc.FilterCriteria

/** Injectable seam over the pure filter logic in [FilterEngine]. */
fun interface ArticleFilterEngine {
    fun apply(articles: List<Article>, criteria: FilterCriteria): List<Article>
}

/**
 * Pure-function article filter. Given a [FilterCriteria] from an untrusted
 * caller, returns the subset of articles that satisfies every predicate
 * present on the criteria.
 *
 * The engine is the AND-fold of one predicate per non-null criterion. To
 * add a new filter type:
 *  1. Add a field to [FilterCriteria] in `:ipc-contract`.
 *  2. Add a new [ArticleFilter] below and append it to [filtersFor].
 *
 * No call site in [com.example.news.backend.ipc.ArticleService] or the
 * downstream UI app needs to change to support a new filter, which is the
 * extensibility property the brief calls out.
 *
 * The engine itself is stateless and thread-safe; predicates it builds are
 * single-use and not retained.
 */
internal object FilterEngine : ArticleFilterEngine {

    /**
     * Returns the articles that satisfy every predicate in [criteria]. If
     * [criteria] is empty, [articles] is returned unmodified - no copy.
     */
    override fun apply(articles: List<Article>, criteria: FilterCriteria): List<Article> {
        val filters = filtersFor(criteria)
        if (filters.isEmpty()) return articles
        return articles.filter { article -> filters.all { it.matches(article) } }
    }

    private fun filtersFor(criteria: FilterCriteria): List<ArticleFilter> {
        val filters = ArrayList<ArticleFilter>(2)
        criteria.titleQuery
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { filters += TitleContainsFilter(it) }
        criteria.ratings
            ?.takeIf { it.isNotEmpty() }
            ?.let { filters += RatingInSetFilter(it) }
        return filters
    }
}

/** A single predicate over an [Article]. Pure, no side effects. */
internal fun interface ArticleFilter {
    fun matches(article: Article): Boolean
}

/** Case-insensitive substring match against [Article.title]. */
internal class TitleContainsFilter(private val query: String) : ArticleFilter {
    override fun matches(article: Article): Boolean =
        article.title.contains(query, ignoreCase = true)
}

/** Keeps articles whose [Article.rating] is in the supplied set. */
internal class RatingInSetFilter(ratings: IntArray) : ArticleFilter {
    private val allowed: Set<Int> = ratings.toHashSet()
    override fun matches(article: Article): Boolean = article.rating in allowed
}
