package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationTest {
    @Test
    fun paginationDefaultsToPaginatedLists() {
        assertTrue(AppPreferences().pagination)
        assertFalse(AppPreferences(pagination = false).pagination)
    }

    @Test
    fun parsesValidJumpPages() {
        assertEquals(1, PageNavigation.parseJump("1", 5))
        assertEquals(3, PageNavigation.parseJump(" 3 ", 5))
        assertEquals(5, PageNavigation.parseJump("5", 5))
        assertEquals(42, PageNavigation.parseJump("042", 100))
    }

    @Test
    fun rejectsOutOfRangeOrMalformedJumpPages() {
        assertNull(PageNavigation.parseJump("0", 5))
        assertNull(PageNavigation.parseJump("-1", 5))
        assertNull(PageNavigation.parseJump("6", 5))
        assertNull(PageNavigation.parseJump("", 5))
        assertNull(PageNavigation.parseJump("   ", 5))
        assertNull(PageNavigation.parseJump("abc", 5))
        assertNull(PageNavigation.parseJump("2.5", 5))
        assertNull(PageNavigation.parseJump("3", 0))
        assertNull(PageNavigation.parseJump("1", -2))
    }

    @Test
    fun singlePageListAllowsOnlyPageOne() {
        assertEquals(1, PageNavigation.parseJump("1", 1))
        assertNull(PageNavigation.parseJump("2", 1))
    }
}
