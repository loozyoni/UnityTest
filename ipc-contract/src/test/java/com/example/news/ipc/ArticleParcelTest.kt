package com.example.news.ipc

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArticleParcelTest {

    @Test
    fun roundTripPreservesAllFields() {
        val original = Article(
            title = "Title with unicode \u2603 snowman",
            description = "Multi-line\ndescription",
            imageUrl = "https://example.com/x?y=1&z=2",
            rating = 4,
            placeholderColor = RgbColor(10, 20, 30),
        )
        val restored = parcelRoundTrip(original)
        assertEquals(original, restored)
    }

    @Test
    fun roundTripPreservesEmptyStrings() {
        val original = Article(
            title = "",
            description = "",
            imageUrl = "",
            rating = 1,
            placeholderColor = RgbColor(0, 0, 0),
        )
        val restored = parcelRoundTrip(original)
        assertEquals(original, restored)
    }

    private fun parcelRoundTrip(value: Article): Article {
        val parcel = Parcel.obtain()
        try {
            value.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            return Article.CREATOR.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }
}
