package com.tifunction.xo.muxlauncher

import com.tifunction.xo.muxlauncher.search.searchFor
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTest {

    private val labels = listOf("Study / Kotlin course / Notes", "Kotlin", "Garden plan", "Notes on kotlin", "Calendar")

    private fun find(query: String) = searchFor(labels, query) { it }

    @Test
    fun aLabelThatStartsWithTheQueryComesFirst() {
        assertEquals(listOf("Kotlin", "Study / Kotlin course / Notes", "Notes on kotlin"), find("kot"))
    }

    @Test
    fun everyWordMustMatch() {
        assertEquals(listOf("Study / Kotlin course / Notes", "Notes on kotlin"), find("notes KOTLIN"))
        assertEquals(emptyList<String>(), find("kotlin garden"))
    }

    @Test
    fun matchesInsideWordsKeepTheirOrder() {
        assertEquals(listOf("Garden plan", "Calendar"), find("ar"))
    }

    @Test
    fun anEmptyQueryMatchesNothing() {
        assertEquals(emptyList<String>(), find("   "))
    }
}
