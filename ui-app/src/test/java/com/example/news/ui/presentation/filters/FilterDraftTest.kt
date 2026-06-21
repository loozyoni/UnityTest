package com.example.news.ui.presentation.filters

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterDraftTest {

    @Test
    fun `empty draft maps to a fully-empty FilterCriteria`() {
        val criteria = FilterDraft.EMPTY.toCriteria()
        assertNull(criteria.titleQuery)
        assertNull(criteria.ratings)
        assertTrue(criteria.isEmpty)
    }

    @Test
    fun `whitespace-only title is treated as no filter`() {
        val criteria = FilterDraft(titleQuery = "   ").toCriteria()
        assertNull(criteria.titleQuery)
    }

    @Test
    fun `non-empty title is trimmed before being sent`() {
        val criteria = FilterDraft(titleQuery = "  Climate  ").toCriteria()
        assertEquals("Climate", criteria.titleQuery)
    }

    @Test
    fun `ratings set is converted to a sorted IntArray`() {
        val criteria = FilterDraft(ratings = setOf(5, 1, 3)).toCriteria()
        assertArrayEquals(intArrayOf(1, 3, 5), criteria.ratings)
    }

    @Test
    fun `empty ratings produces null on the wire`() {
        val criteria = FilterDraft(ratings = emptySet()).toCriteria()
        assertNull(criteria.ratings)
    }

    @Test
    fun `isEmpty mirrors both fields`() {
        assertTrue(FilterDraft.EMPTY.isEmpty)
        assertFalse(FilterDraft(titleQuery = "x").isEmpty)
        assertFalse(FilterDraft(ratings = setOf(1)).isEmpty)
        assertTrue(FilterDraft(titleQuery = "  ", ratings = emptySet()).isEmpty)
    }
}
