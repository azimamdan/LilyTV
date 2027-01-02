package io.github.azimamdan.lilytv

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tiles of 144 dp with a gap of 14 dp, in the 864 dp between the safe edges. */
class RowScrollTest {
    private fun scroll(current: Float, index: Int) =
        scrollToShow(index, current, itemSize = 144f, stride = 158f, viewport = 864f)

    @Test
    fun `row does not scroll while the item in focus is fully inside`() {
        assertEquals(0f, scroll(current = 0f, index = 0))
        assertEquals(0f, scroll(current = 0f, index = 4))
        assertEquals(100f, scroll(current = 100f, index = 2))
    }

    @Test
    fun `row scrolls only until the item in focus touches the nearest safe edge`() {
        assertEquals(70f, scroll(current = 0f, index = 5))
        assertEquals(158f, scroll(current = 400f, index = 1))
    }
}
