package io.github.azimamdan.lilytv

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

object Palette {
    const val TILE = 0xFF1E1E1E.toInt()

    val white = Color(0xFFFFFFFF)
    val black = Color(0xFF000000)
    val dim = Color(0xFFB8B8B8)
    val tile = Color(TILE)
    val line = Color(0xFF4A4A4A)
    val track = Color(0xFF6A6A6A)
    val red = Color(0xFFFF3B30)
}

object Type {
    private val family = FontFamily(font(FontWeight.Normal), font(FontWeight.Medium))

    val title = style(20.sp, 24.sp, FontWeight.Medium)
    val rowName = style(14.sp, 18.sp, FontWeight.Medium)
    val body = style(14.sp, 18.sp, FontWeight.Normal)
    val tileFallback = style(14.sp, 17.sp, FontWeight.Medium)
    val tileName = style(13.sp, 16.sp, FontWeight.Medium)
    val label = style(13.sp, 16.sp, FontWeight.Normal)
    val small = style(12.sp, 15.sp, FontWeight.Normal)

    private fun font(weight: FontWeight) = Font(
        R.font.atkinson_hyperlegible_next,
        weight,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    )

    private fun style(size: TextUnit, line: TextUnit, weight: FontWeight) =
        TextStyle(fontFamily = family, fontSize = size, lineHeight = line, fontWeight = weight)
}

/** No saturation and 85% brightness, for pictures and app icons without focus. */
val greyFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0f)
        for (row in 0..2) for (column in 0..2) this[row, column] *= 0.85f
    },
)
