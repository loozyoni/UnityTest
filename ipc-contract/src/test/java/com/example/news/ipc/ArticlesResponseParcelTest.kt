package com.example.news.ipc

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArticlesResponseParcelTest {

    @Test
    fun roundTripPreservesArticlesAndCount() {
        val articles = listOf(
            Article("a", "b", "c", 1, RgbColor(0, 0, 0)),
            Article("d", "e", "f", 5, RgbColor(255, 255, 255)),
        )
        val original = ArticlesResponse(articles = articles, totalCount = 42)

        val restored = roundTrip(original)

        assertEquals(original, restored)
        assertEquals(42, restored.totalCount)
        assertEquals(articles, restored.articles)
    }

    @Test
    fun roundTripWithEmptyArticles() {
        val original = ArticlesResponse(articles = emptyList(), totalCount = 0)
        val restored = roundTrip(original)
        assertEquals(original, restored)
    }

    private fun roundTrip(value: ArticlesResponse): ArticlesResponse {
        val parcel = Parcel.obtain()
        try {
            value.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            return ArticlesResponse.CREATOR.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }
}
