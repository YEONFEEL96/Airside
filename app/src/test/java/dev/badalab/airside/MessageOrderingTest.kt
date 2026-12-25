package dev.badalab.airside

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageOrderingTest {
    @Test
    fun insertionIndex_appendsWhenNewerOrEqual() {
        assertEquals(0, MessageOrdering.insertionIndex(emptyList(), 100L))
        assertEquals(3, MessageOrdering.insertionIndex(listOf(100L, 200L, 300L), 400L))
        assertEquals(3, MessageOrdering.insertionIndex(listOf(100L, 200L, 300L), 300L))
    }

    @Test
    fun insertionIndex_placesBackfilledOlderImagesInExactChronologicalSlot() {
        // Texts arrived first at 100, 300, 500; images from 200 and 400 arrive later
        val timeline = mutableListOf(100L, 300L, 500L)

        val idx400 = MessageOrdering.insertionIndex(timeline, 400L)
        assertEquals(2, idx400)
        timeline.add(idx400, 400L)

        val idx200 = MessageOrdering.insertionIndex(timeline, 200L)
        assertEquals(1, idx200)
        timeline.add(idx200, 200L)

        assertEquals(listOf(100L, 200L, 300L, 400L, 500L), timeline)
    }

    @Test
    fun insertionIndex_placesOldestBeforeAllExisting() {
        val idx = MessageOrdering.insertionIndex(listOf(200L, 300L), 100L)
        assertEquals(0, idx)
    }
}
