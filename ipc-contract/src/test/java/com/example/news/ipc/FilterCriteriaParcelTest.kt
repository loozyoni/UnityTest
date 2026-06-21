package com.example.news.ipc

import android.os.Bundle
import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FilterCriteriaParcelTest {

    @Test
    fun roundTripPreservesAllFields() {
        val extras = Bundle().apply { putString("future_filter", "value") }
        val original = FilterCriteria(
            titleQuery = "Billboard",
            ratings = intArrayOf(1, 3, 5),
            extras = extras,
        )

        val restored = parcelRoundTrip(original)

        assertEquals(original, restored)
        assertEquals("value", restored.extras?.getString("future_filter"))
    }

    @Test
    fun roundTripPreservesEmptyCriteria() {
        val original = FilterCriteria()
        val restored = parcelRoundTrip(original)

        assertEquals(original, restored)
        assertNull(restored.titleQuery)
        assertNull(restored.ratings)
        assertTrue(restored.isEmpty)
    }

    @Test
    fun isEmpty_isTrueForDefaultConstruction() {
        assertTrue(FilterCriteria().isEmpty)
        assertTrue(FilterCriteria.ALL.isEmpty)
    }

    @Test
    fun isEmpty_isFalseWhenAnyFieldSet() {
        assertFalse(FilterCriteria(titleQuery = "x").isEmpty)
        assertFalse(FilterCriteria(ratings = intArrayOf(1)).isEmpty)
        assertFalse(
            FilterCriteria(extras = Bundle().apply { putInt("k", 1) }).isEmpty
        )
    }

    @Test
    fun equals_handlesIntArrayContent() {
        val a = FilterCriteria(ratings = intArrayOf(1, 2, 3))
        val b = FilterCriteria(ratings = intArrayOf(1, 2, 3))
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    private fun parcelRoundTrip(value: FilterCriteria): FilterCriteria {
        val parcel = Parcel.obtain()
        try {
            value.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            return FilterCriteria.CREATOR.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }
}
