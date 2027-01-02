package io.github.azimamdan.lilytv

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.text.Normalizer
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Dot(val column: Int, val row: Int)

private const val DOT_ROWS = 7
private val DOT_DISTANCE = 7.dp
private val DOT_DIAMETER = 5.5.dp

private val glyphs = mapOf(
    '0' to listOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    '1' to listOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    '2' to listOf(".###.", "#...#", "....#", "..##.", ".#...", "#....", "#####"),
    '3' to listOf(".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
    '4' to listOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    '5' to listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    '6' to listOf(".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."),
    '7' to listOf("#####", "....#", "...#.", "..#..", "..#..", "..#..", "..#.."),
    '8' to listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    '9' to listOf(".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."),
    ':' to listOf(".", ".", "#", ".", "#", ".", "."),
    'A' to listOf(".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'B' to listOf("####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."),
    'C' to listOf(".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."),
    'D' to listOf("####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."),
    'E' to listOf("#####", "#....", "#....", "####.", "#....", "#....", "#####"),
    'F' to listOf("#####", "#....", "#....", "####.", "#....", "#....", "#...."),
    'G' to listOf(".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."),
    'H' to listOf("#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'I' to listOf(".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."),
    'J' to listOf("..###", "...#.", "...#.", "...#.", "...#.", "#..#.", ".##.."),
    'K' to listOf("#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"),
    'L' to listOf("#....", "#....", "#....", "#....", "#....", "#....", "#####"),
    'M' to listOf("#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"),
    'N' to listOf("#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"),
    'O' to listOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'P' to listOf("####.", "#...#", "#...#", "####.", "#....", "#....", "#...."),
    'Q' to listOf(".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"),
    'R' to listOf("####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"),
    'S' to listOf(".####", "#....", "#....", ".###.", "....#", "....#", "####."),
    'T' to listOf("#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."),
    'U' to listOf("#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'V' to listOf("#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."),
    'W' to listOf("#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"),
    'X' to listOf("#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"),
    'Y' to listOf("#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."),
    'Z' to listOf("#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"),
)

fun dotsOf(text: String): Set<Dot> = buildSet {
    var left = 0
    for (character in text) {
        val glyph = glyphs.getValue(character)
        glyph.forEachIndexed { row, line ->
            line.forEachIndexed { column, mark -> if (mark == '#') add(Dot(left + column, row)) }
        }
        left += glyph.first().length + 1
    }
}

private val accents = Regex("\\p{Mn}+")

/** The first letter or digit of [name] in dots, or null if it has no dot pattern. */
fun firstLetterDots(name: String): Set<Dot>? = Normalizer.normalize(name, Normalizer.Form.NFD)
    .replace(accents, "")
    .firstOrNull(Char::isLetterOrDigit)
    ?.uppercase()
    ?.takeIf { it.length == 1 && it[0] in glyphs }
    ?.let(::dotsOf)

private val hours24 = DateTimeFormatter.ofPattern("HH:mm")
private val hours12 = DateTimeFormatter.ofPattern("h:mm")

fun clockText(time: LocalTime, is24Hour: Boolean): String = time.format(if (is24Hour) hours24 else hours12)

@Composable
fun DotClock(text: String, modifier: Modifier = Modifier) {
    val dots = remember(text) { dotsOf(text) }
    val columns = dots.maxOf { it.column }
    Spacer(
        modifier
            .semantics { contentDescription = text }
            .size(DOT_DISTANCE * columns + DOT_DIAMETER, DOT_DISTANCE * (DOT_ROWS - 1) + DOT_DIAMETER)
            .drawWithCache {
                val radius = DOT_DIAMETER.toPx() / 2
                val distance = DOT_DISTANCE.toPx()
                val centres = dots.map { Offset(radius + it.column * distance, radius + it.row * distance) }
                onDrawBehind {
                    drawPoints(centres, PointMode.Points, Palette.white, DOT_DIAMETER.toPx(), StrokeCap.Round)
                }
            },
    )
}
