package io.github.azimamdan.lilytv

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DotClockTest {
    @Test
    fun `dots draw the digits and the colon from left to right`() {
        assertEquals(
            """
            .###...###.......#..#####
            #...#.#...#.....##......#
            ....#.#...#.#..#.#.....#.
            ..##..#...#...#..#....#..
            .#....#...#.#.#####...#..
            #.....#...#......#....#..
            #####..###.......#....#..
            """.trimIndent(),
            picture("20:47"),
        )
    }

    @Test
    fun `clock follows the 12-hour or 24-hour setting`() {
        assertEquals("08:05", clockText(LocalTime.of(8, 5), is24Hour = true))
        assertEquals("8:05", clockText(LocalTime.of(8, 5), is24Hour = false))
        assertEquals("20:47", clockText(LocalTime.of(20, 47), is24Hour = true))
        assertEquals("8:47", clockText(LocalTime.of(20, 47), is24Hour = false))
        assertEquals("12:00", clockText(LocalTime.MIDNIGHT, is24Hour = false))
    }

    private fun picture(text: String): String {
        val dots = dotsOf(text)
        return (0..dots.maxOf { it.row }).joinToString("\n") { row ->
            (0..dots.maxOf { it.column }).joinToString("") { column -> if (Dot(column, row) in dots) "#" else "." }
        }
    }
}
