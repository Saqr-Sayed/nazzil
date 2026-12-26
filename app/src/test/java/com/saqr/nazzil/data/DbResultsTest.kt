package com.saqr.nazzil.data

import org.junit.Assert.assertThrows
import org.junit.Test

class DbResultsTest {
    @Test
    fun negativeInsertRowIdThrows() {
        assertThrows(IllegalStateException::class.java) { DbResults.inserted(-1L) }
    }

    @Test
    fun zeroUpdatedRowsThrows() {
        assertThrows(IllegalStateException::class.java) { DbResults.updated(0) }
    }

    @Test
    fun validResultsPass() {
        DbResults.inserted(1L)
        DbResults.updated(1)
    }
}
