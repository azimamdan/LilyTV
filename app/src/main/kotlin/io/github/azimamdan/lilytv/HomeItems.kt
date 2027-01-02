package io.github.azimamdan.lilytv

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

val TILE_WIDTH = 144.dp
private val TILE_HEIGHT = 81.dp
val TILE_DISTANCE = 158.dp
private val TILE_RADIUS = 5.dp
val TILE_TOP = 393.dp
val APP_SIZE = 44.dp
val APP_DISTANCE = 66.dp
val APP_TOP = 398.dp
private val APP_NAME_WIDTH = 300.dp
private val RING_WIDTH = 2.5.dp
private val RING_DISTANCE = 2.dp
private val DOT_SIZE = 6.dp
private val DOT_SPACE = 11.dp

/** All tiles exist. There are 10 at most, and a tile that appears during a scroll costs a late frame. */
@Composable
fun TitleRow(control: HomeControl, pictures: Pictures) {
    val titles = control.titles
    val severalApps = titles.distinctBy { it.app }.size > 1
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val scroll = animateFloatAsState(control.titleScroll, tween(160, easing = EaseOut))
    Row(
        Modifier
            .offset(y = TILE_TOP)
            .wrapContentWidth(Alignment.Start, unbounded = true)
            .graphicsLayer { translationX = -scroll.value.dp.toPx() }
            .padding(start = SAFE_SIDE),
        horizontalArrangement = Arrangement.spacedBy(TILE_DISTANCE - TILE_WIDTH),
    ) {
        titles.forEachIndexed { index, title ->
            key(title.key) { TitleTile(title, detailOf(title, severalApps), index, control, pictures, measurer) }
        }
    }
}

@Composable
private fun detailOf(title: Title, severalApps: Boolean): String {
    val season = title.episode?.season
    val number = title.episode?.number
    return when {
        severalApps && number == null -> title.appName
        severalApps && season == null -> stringResource(R.string.episode_app, number!!, title.appName)
        severalApps -> stringResource(R.string.season_episode_app, season!!, number!!, title.appName)
        number == null -> if (title.film) stringResource(R.string.film) else ""
        season == null -> stringResource(R.string.episode, number)
        else -> stringResource(R.string.season_episode, season, number)
    }
}

@Composable
private fun TitleTile(
    title: Title,
    detail: String,
    index: Int,
    control: HomeControl,
    pictures: Pictures,
    measurer: TextMeasurer,
) {
    val lit by isLit(control, RowKind.Titles, index)
    val focus = focusProgress(lit)
    val picture = title.wide?.let { pictures[it].image }
    Column(
        Modifier
            .width(TILE_WIDTH)
            .item(control, lit, listOf(title.name, detail).filter { it.isNotEmpty() }.joinToString()),
    ) {
        Box(
            Modifier
                .size(TILE_WIDTH, TILE_HEIGHT)
                .focusRing(focus, growth = 0.03f, TILE_RADIUS)
                .drawBehind {
                    if (picture != null) {
                        drawPicture(picture, focus.value)
                    } else {
                        drawRoundRect(Palette.tile, cornerRadius = CornerRadius(TILE_RADIUS.toPx()))
                    }
                }
                .progressBar(title.progress),
        ) {
            if (picture == null) {
                BasicText(
                    title.name,
                    Modifier.clearAndSetSemantics {}.padding(start = 10.dp, end = 10.dp, top = 32.dp),
                    Type.tileFallback.copy(color = Palette.white),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val name = rememberName(title.name, Type.tileName, TILE_WIDTH, measurer)
        Spacer(Modifier.padding(top = 8.dp).size(TILE_WIDTH, 16.dp).drawBehind { name.draw(this, 0f, lit) })
        BasicText(
            detail,
            Modifier.clearAndSetSemantics {},
            Type.small.copy(color = Palette.dim),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AppRow(control: HomeControl, pictures: Pictures) {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    Row(
        Modifier.offset(SAFE_SIDE, APP_TOP),
        horizontalArrangement = Arrangement.spacedBy(APP_DISTANCE - APP_SIZE),
    ) {
        control.apps.forEachIndexed { index, app ->
            key(app.id) { AppCircle(app, index, control, pictures, measurer) }
        }
    }
}

@Composable
private fun AppCircle(app: App, index: Int, control: HomeControl, pictures: Pictures, measurer: TextMeasurer) {
    val lit by isLit(control, RowKind.Apps, index)
    val moving = lit && control.isMoving
    val focus = focusProgress(lit)
    val name = rememberName(app.name, Type.label, APP_NAME_WIDTH, measurer)
    Box(Modifier.size(APP_SIZE).item(control, lit, app.name)) {
        AppSymbol(app, pictures, measurer, Modifier.focusRing(focus, growth = 0.1f, APP_SIZE / 2, dashed = moving), focus)
        Spacer(
            Modifier.size(APP_SIZE).drawBehind {
                if (!lit) return@drawBehind
                // Below the middle of the circle, but inside the safe area.
                val circle = (APP_DISTANCE * index).toPx()
                val width = name.width()
                val last = (SCREEN_WIDTH - SAFE_SIDE * 2).toPx() - width
                val left = (circle + (size.width - width) / 2).coerceIn(0f, last) - circle
                translate(top = 54.dp.toPx()) { name.draw(this, left, lit = true) }
            },
        )
    }
}

@Composable
private fun AppSymbol(app: App, pictures: Pictures, measurer: TextMeasurer, modifier: Modifier, focus: State<Float>) {
    val place = pictures[app.icon]
    val icon = place.image
    val letter = remember(app.name, place.isAbsent) {
        if (!place.isAbsent) return@remember null
        val first = app.name.firstOrNull(Char::isLetterOrDigit)?.toString().orEmpty()
        val dots = firstLetterDots(app.name)
        Letter(dots, if (dots == null) measurer.measure(first, Type.title) else null)
    }
    Spacer(
        modifier.size(APP_SIZE).drawBehind {
            if (icon != null) drawPicture(icon, focus.value) else drawCircle(Palette.tile)
            letter?.let { drawLetter(it) }
            val edge = 1.dp.toPx()
            drawCircle(Palette.line, (size.width - edge) / 2, style = Stroke(edge))
        },
    )
}

/** In [dots], or as [text] for a script without dot patterns. */
private class Letter(val dots: Set<Dot>?, val text: TextLayoutResult?)

private fun DrawScope.drawLetter(letter: Letter) {
    val distance = 2.8.dp.toPx()
    letter.dots?.let { dots ->
        val start = center - Offset(2 * distance, 3 * distance)
        val points = dots.map { start + Offset(it.column * distance, it.row * distance) }
        drawPoints(points, PointMode.Points, Palette.white, 2.2.dp.toPx(), StrokeCap.Round)
    }
    letter.text?.let { drawText(it, Palette.white, center - Offset(it.size.width / 2f, it.size.height / 2f)) }
}

@Composable
private fun rememberName(text: String, style: TextStyle, space: Dp, measurer: TextMeasurer): ItemName {
    val density = LocalDensity.current
    return remember(text, density, measurer) { ItemName(text, style, space, measurer, density) }
}

/**
 * The name of an item, measured one time. In focus it is white, with the red dot before it. A change of the focus
 * only draws again, because a new text layout is slow on a TV.
 */
private class ItemName(
    private val text: String,
    private val style: TextStyle,
    private val space: Dp,
    private val measurer: TextMeasurer,
    private val density: Density,
) {
    private val plain = measure(space)
    private var withDot: TextLayoutResult? = null

    fun width(): Float = with(density) { layout(lit = true).size.width + DOT_SPACE.toPx() }

    fun draw(scope: DrawScope, left: Float, lit: Boolean) = with(scope) {
        val layout = layout(lit)
        if (!lit) return@with drawText(layout, Palette.dim, Offset(left, 0f))
        val radius = DOT_SIZE.toPx() / 2
        drawCircle(Palette.red, radius, Offset(left + radius, 8.dp.toPx()))
        drawText(layout, Palette.white, Offset(left + DOT_SPACE.toPx(), 0f))
    }

    private fun layout(lit: Boolean): TextLayoutResult {
        val fits = with(density) { plain.size.width <= (space - DOT_SPACE).toPx() }
        if (!lit || fits) return plain
        return withDot ?: measure(space - DOT_SPACE).also { withDot = it }
    }

    private fun measure(width: Dp) = measurer.measure(
        text,
        style,
        TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = Constraints(maxWidth = with(density) { width.roundToPx() }),
    )
}

/** Only the two items that change compose again after a press. */
@Composable
private fun isLit(control: HomeControl, kind: RowKind, index: Int): State<Boolean> =
    remember(control, index) { derivedStateOf { control.shown == kind && control.index(kind) == index } }

@Composable
private fun Modifier.item(control: HomeControl, lit: Boolean, description: String): Modifier {
    val requester = remember { FocusRequester() }
    val inFocus = lit && control.menu == null
    val more = stringResource(R.string.more_actions)
    LaunchedEffect(inFocus) { if (inFocus) requester.requestFocus() }
    return focusRequester(requester)
        .focusable()
        .semantics(mergeDescendants = true) {
            contentDescription = description
            onClick { lit.also { if (it) control.press(Press.Ok) } }
            onLongClick(more) { lit.also { if (it) control.press(Press.HoldOk) } }
        }
}

@Composable
private fun focusProgress(lit: Boolean): State<Float> = animateFloatAsState(if (lit) 1f else 0f, tween(120))

private fun Modifier.focusRing(focus: State<Float>, growth: Float, radius: Dp, dashed: Boolean = false) = this
    .graphicsLayer {
        scaleX = 1 + growth * focus.value
        scaleY = scaleX
    }
    .drawBehind {
        if (focus.value == 0f) return@drawBehind
        val outside = (RING_DISTANCE + RING_WIDTH / 2).toPx()
        val dash = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null
        drawRoundRect(
            Palette.white,
            Offset(-outside, -outside),
            Size(size.width + 2 * outside, size.height + 2 * outside),
            CornerRadius(radius.toPx() + outside),
            Stroke(RING_WIDTH.toPx(), pathEffect = dash),
            alpha = focus.value,
        )
    }

private fun DrawScope.drawPicture(picture: ImageBitmap, focus: Float) {
    val area = IntSize(size.width.roundToInt(), size.height.roundToInt())
    if (focus < 1f) drawImage(picture, dstSize = area, colorFilter = greyFilter)
    if (focus > 0f) drawImage(picture, dstSize = area, alpha = focus)
}

private fun Modifier.progressBar(progress: Float?) = if (progress == null) {
    this
} else {
    drawWithCache {
        val tile = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(TILE_RADIUS.toPx()))) }
        val top = size.height - 2.5.dp.toPx()
        fun part(from: Float, to: Float, right: Float) =
            Path.combine(PathOperation.Intersect, tile, Path().apply { addRect(Rect(0f, from, right, to)) })
        val edge = part(top - 2.dp.toPx(), top, size.width)
        val track = part(top, size.height, size.width)
        val done = part(top, size.height, size.width * progress)
        onDrawBehind {
            drawPath(edge, Palette.black)
            drawPath(track, Palette.track)
            drawPath(done, Palette.white)
        }
    }
}
