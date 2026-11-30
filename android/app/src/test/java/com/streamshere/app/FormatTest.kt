package com.streamshere.app

import com.streamshere.app.ui.compactCount
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun formatsSmallCounts() {
        assertEquals("0", compactCount(0))
        assertEquals("980", compactCount(980))
    }

    @Test
    fun formatsThousandsWithFrenchComma() {
        assertEquals("1,2 k", compactCount(1200))
        assertEquals("12,8 k", compactCount(12800))
    }

    @Test
    fun formatsMillions() {
        assertEquals("1,2 M", compactCount(1_200_000))
    }
}
