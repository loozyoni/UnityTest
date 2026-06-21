package com.example.news.backend.domain

import com.example.news.ipc.Article
import com.example.news.ipc.FilterCriteria
import com.example.news.ipc.RgbColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterEngineTest {

    private val color = RgbColor(0, 0, 0)

    private val articles: List<Article> = listOf(
        article(title = "Billboard Music Awards 2022", rating = 1),
        article(title = "Russian war effort runs into hurdles", rating = 3),
        article(title = "Hong Kong's Q1 GDP shrinks", rating = 5),
        article(title = "Billboard chart climbers", rating = 4),
    )

    @Test
    fun emptyCriteria_returnsSameListReference() {
        val out = FilterEngine.apply(articles, FilterCriteria())
        assertSame(articles, out)
    }

    @Test
    fun titleQuery_isCaseInsensitiveSubstringMatch() {
        val out = FilterEngine.apply(articles, FilterCriteria(titleQuery = "BILLBOARD"))
        assertEquals(2, out.size)
        assertTrue(out.all { it.title.contains("Billboard", ignoreCase = true) })
    }

    @Test
    fun titleQuery_whitespaceOnlyIsIgnored() {
        val out = FilterEngine.apply(articles, FilterCriteria(titleQuery = "   "))
        assertSame(articles, out)
    }

    @Test
    fun ratings_filterToMatchingValuesOnly() {
        val out = FilterEngine.apply(articles, FilterCriteria(ratings = intArrayOf(3, 5)))
        assertEquals(listOf(3, 5), out.map { it.rating }.sorted())
    }

    @Test
    fun criteria_areAndCombined() {
        val out = FilterEngine.apply(
            articles,
            FilterCriteria(titleQuery = "Billboard", ratings = intArrayOf(1)),
        )
        assertEquals(1, out.size)
        assertEquals(1, out[0].rating)
    }

    @Test
    fun emptyResult_isPermitted() {
        val out = FilterEngine.apply(
            articles,
            FilterCriteria(titleQuery = "this string does not appear"),
        )
        assertTrue(out.isEmpty())
    }

    @Test
    fun emptyRatingsArray_isTreatedAsNoFilter() {
        val out = FilterEngine.apply(articles, FilterCriteria(ratings = intArrayOf()))
        assertSame(articles, out)
    }

    @Test
    fun nonEmptyCriteria_returnsAFreshList() {
        val out = FilterEngine.apply(articles, FilterCriteria(titleQuery = "Billboard"))
        assertNotSame(articles, out)
    }

    private fun article(title: String, rating: Int): Article = Article(
        title = title,
        description = "desc",
        imageUrl = "https://example.com/img.png",
        rating = rating,
        placeholderColor = color,
    )
}
