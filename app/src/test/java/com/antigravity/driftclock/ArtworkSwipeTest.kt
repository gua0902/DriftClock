package com.antigravity.driftclock

import com.antigravity.driftclock.ui.components.ArtworkSwipe
import com.antigravity.driftclock.ui.components.SwipeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtworkSwipeTest {
    private val diameter = 100f

    @Test
    fun `below forty percent does not trigger`() {
        assertNull(ArtworkSwipe.direction(39f, 4f, diameter))
    }

    @Test
    fun `left swipe over threshold goes next`() {
        assertEquals(
            SwipeDirection.NEXT,
            ArtworkSwipe.direction(-41f, 4f, diameter),
        )
    }

    @Test
    fun `right swipe over threshold goes previous`() {
        assertEquals(
            SwipeDirection.PREVIOUS,
            ArtworkSwipe.direction(41f, 4f, diameter),
        )
    }

    @Test
    fun `diagonal drag is rejected even past threshold`() {
        assertNull(ArtworkSwipe.direction(41f, 40f, diameter))
    }
}
