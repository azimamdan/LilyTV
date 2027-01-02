package io.github.azimamdan.lilytv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val SAFE_SIDE = 48.dp
private val TILE_WIDTH = 144.dp
private val TILE_HEIGHT = 81.dp
private val TILE_GAP = 14.dp
private val TILE_RADIUS = 5.dp
private val APP_SIZE = 44.dp
private val APP_DISTANCE = 66.dp
private val RING_WIDTH = 2.5.dp
private val RING_DISTANCE = 2.dp

private val dateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/** The position in one row. The row keeps it while the other row is on the screen. */
@Stable
private class RowFocus(count: Int) {
    val requesters = List(count) { FocusRequester() }
    var position by mutableIntStateOf(0)

    fun request() {
        requesters[position].requestFocus()
    }
}

private fun Modifier.focusItem(row: RowFocus, index: Int) = this
    .focusRequester(row.requesters[index])
    .onFocusChanged { if (it.isFocused) row.position = index }
    .focusProperties {
        if (index == 0) left = FocusRequester.Cancel
        if (index == row.requesters.lastIndex) right = FocusRequester.Cancel
    }

@Composable
fun HomeScreen(
    now: LocalDateTime,
    is24Hour: Boolean,
    titles: List<Title>,
    apps: List<App>,
    pictures: Pictures,
    grey: Boolean = true,
    onReady: () -> Unit = {},
) {
    val titleFocus = remember(titles.size) { RowFocus(titles.size) }
    val appFocus = remember(apps.size) { RowFocus(apps.size) }
    val rows = remember(titleFocus, appFocus) { listOf(titleFocus, appFocus).filter { it.requesters.isNotEmpty() } }
    var shown by remember(rows) { mutableIntStateOf(0) }
    val titleList = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(rows) {
        rows.first().request()
        onReady()
    }
    BackHandler {
        scope.launch {
            titleList.scrollToItem(0)
            rows.forEach { it.position = 0 }
            shown = 0
            rows.first().request()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.black)
            .onPreviewKeyEvent { event ->
                val step = when (event.key) {
                    Key.DirectionUp -> -1
                    Key.DirectionDown -> 1
                    else -> return@onPreviewKeyEvent false
                }
                val next = (shown + step).coerceIn(rows.indices)
                if (event.type == KeyEventType.KeyDown && next != shown) {
                    shown = next
                    rows[next].request()
                }
                true
            },
    ) {
        DotClock(clockText(now.toLocalTime(), is24Hour), Modifier.offset(SAFE_SIDE, 27.dp))
        BasicText(now.format(dateFormat), Modifier.offset(48.5.dp, 84.dp), Type.body.copy(color = Palette.dim))

        if (titles.isNotEmpty()) {
            HomeRow(stringResource(R.string.continue_watching), rows.indexOf(titleFocus), shown, rows.size) {
                TitleRow(titles, titleFocus, titleList, pictures, grey)
            }
        }
        if (apps.isNotEmpty()) {
            HomeRow(stringResource(R.string.apps), rows.indexOf(appFocus), shown, rows.size) {
                AppRow(apps, appFocus, pictures, grey)
            }
        }
    }
}

/** All rows share one place. A hidden row stays composed, so that it can take the focus immediately. */
@Composable
private fun HomeRow(name: String, index: Int, shown: Int, count: Int, content: @Composable () -> Unit) {
    val visible = index == shown
    val appearance = animateFloatAsState(if (visible) 1f else 0f, tween(if (visible) 160 else 100))
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = appearance.value
                // The default fades through full-screen buffers, which cost 16 MB on the TV.
                compositingStrategy = CompositingStrategy.ModulateAlpha
                val from = if (index == 0) -24.dp else 24.dp
                translationY = if (visible) (1 - appearance.value) * from.toPx() else 0f
            },
    ) {
        Row(Modifier.offset(SAFE_SIDE, 364.dp)) {
            BasicText(name, style = Type.rowName.copy(color = Palette.white))
            if (count > 1) {
                Canvas(Modifier.padding(start = 13.dp).size(11.dp * count, 18.dp)) {
                    repeat(count) { dot ->
                        val centre = Offset((2.5.dp + 11.dp * dot).toPx(), center.y)
                        drawCircle(if (dot == index) Palette.white else Palette.track, 2.5.dp.toPx(), centre)
                    }
                }
            }
        }
        content()
    }
}

/** The row scrolls by itself, because Compose no longer lets us set the time of a focus scroll. */
private val noFocusScroll = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = 0f
}

@Composable
private fun TitleRow(titles: List<Title>, focus: RowFocus, list: LazyListState, pictures: Pictures, grey: Boolean) {
    LaunchedEffect(focus, list) {
        snapshotFlow { focus.position }.collectLatest { list.scrollTo(it) }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides noFocusScroll) {
        LazyRow(
            Modifier.offset(y = 393.dp).fillMaxWidth(),
            list,
            contentPadding = PaddingValues(horizontal = SAFE_SIDE),
            horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
        ) {
            itemsIndexed(titles, key = { _, title -> title.name }) { index, title ->
                TitleTile(title, focus, index, pictures, grey)
            }
        }
    }
}

private suspend fun LazyListState.scrollTo(index: Int) {
    val gap = layoutInfo.mainAxisItemSpacing.toFloat()
    val itemSize = layoutInfo.visibleItemsInfo.first().size.toFloat()
    val stride = itemSize + gap
    val viewport = with(layoutInfo) { viewportSize.width - beforeContentPadding - afterContentPadding }
    val current = firstVisibleItemIndex * stride + firstVisibleItemScrollOffset
    val target = scrollToShow(index, current, itemSize, stride, viewport.toFloat())
    if (target != current) animateScrollBy(target - current, tween(160, easing = EaseOut))
}

@Composable
private fun TitleTile(title: Title, row: RowFocus, index: Int, pictures: Pictures, grey: Boolean) {
    var focused by remember { mutableStateOf(false) }
    val focus = focusProgress(focused)
    LaunchedEffect(title.picture) { title.picture?.let { pictures.load(it) } }
    val picture = pictures[title.picture]

    Column(
        Modifier
            .focusItem(row, index)
            .width(TILE_WIDTH)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .semantics(mergeDescendants = true) {},
    ) {
        Box(
            Modifier
                .size(TILE_WIDTH, TILE_HEIGHT)
                .focusRing(focus, growth = 0.03f, TILE_RADIUS)
                .clip(RoundedCornerShape(TILE_RADIUS))
                .background(Palette.tile)
                .drawBehind {
                    picture?.let { drawPicture(it, grey, focus.value) }
                    title.progress?.let { drawProgress(it) }
                },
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
        FocusName(title.name, Type.tileName, focused, Modifier.padding(top = 8.dp))
        val detail = title.episode?.let { stringResource(R.string.episode, it.season, it.number) }
        BasicText(detail ?: stringResource(R.string.film), style = Type.small.copy(color = Palette.dim), maxLines = 1)
    }
}

@Composable
private fun AppRow(apps: List<App>, focus: RowFocus, pictures: Pictures, grey: Boolean) {
    Row(
        Modifier.offset(SAFE_SIDE, 398.dp),
        horizontalArrangement = Arrangement.spacedBy(APP_DISTANCE - APP_SIZE),
    ) {
        apps.forEachIndexed { index, app -> AppCircle(app, focus, index, pictures, grey) }
    }
    AppName(apps, focus)
}

@Composable
private fun AppName(apps: List<App>, focus: RowFocus) {
    FocusName(
        apps[focus.position].name,
        Type.label,
        focused = true,
        Modifier
            .clearAndSetSemantics {}
            .layout { measurable, constraints ->
                val name = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val centre = SAFE_SIDE + APP_DISTANCE * focus.position + APP_SIZE / 2
                val lastStart = constraints.maxWidth - SAFE_SIDE.roundToPx() - name.width
                val start = (centre.toPx() - name.width / 2f).roundToInt().coerceIn(SAFE_SIDE.roundToPx(), lastStart)
                layout(constraints.maxWidth, name.height) { name.place(start, 452.dp.roundToPx()) }
            },
    )
}

@Composable
private fun AppCircle(app: App, row: RowFocus, index: Int, pictures: Pictures, grey: Boolean) {
    var focused by remember { mutableStateOf(false) }
    val focus = focusProgress(focused)
    LaunchedEffect(app.icon) { pictures.load(app.icon) }
    val icon = pictures[app.icon]

    Spacer(
        Modifier
            .focusItem(row, index)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .semantics { contentDescription = app.name }
            .size(APP_SIZE)
            .focusRing(focus, growth = 0.1f, APP_SIZE / 2)
            .clip(CircleShape)
            .background(Palette.tile)
            .drawBehind {
                icon?.let { drawPicture(it, grey, focus.value) }
                val edge = 1.dp.toPx()
                drawCircle(Palette.line, (size.width - edge) / 2, style = Stroke(edge))
            },
    )
}

/** The name of an item. In focus it is white, with the red dot before it. */
@Composable
private fun FocusName(name: String, style: TextStyle, focused: Boolean, modifier: Modifier = Modifier) {
    Row(modifier) {
        if (focused) {
            Canvas(Modifier.padding(end = 5.dp).size(6.dp, 16.dp)) { drawCircle(Palette.red, 3.dp.toPx()) }
        }
        BasicText(
            name,
            style = style.copy(color = if (focused) Palette.white else Palette.dim),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun focusProgress(focused: Boolean): State<Float> = animateFloatAsState(if (focused) 1f else 0f, tween(120))

private fun Modifier.focusRing(focus: State<Float>, growth: Float, radius: Dp) = this
    .graphicsLayer {
        scaleX = 1 + growth * focus.value
        scaleY = scaleX
    }
    .drawBehind {
        if (focus.value == 0f) return@drawBehind
        val outside = (RING_DISTANCE + RING_WIDTH / 2).toPx()
        drawRoundRect(
            Palette.white,
            Offset(-outside, -outside),
            Size(size.width + 2 * outside, size.height + 2 * outside),
            CornerRadius(radius.toPx() + outside),
            Stroke(RING_WIDTH.toPx()),
            alpha = focus.value,
        )
    }

private fun DrawScope.drawPicture(picture: ImageBitmap, grey: Boolean, focus: Float) {
    val area = IntSize(size.width.roundToInt(), size.height.roundToInt())
    if (grey && focus < 1f) drawImage(picture, dstSize = area, colorFilter = greyFilter)
    if (!grey || focus > 0f) drawImage(picture, dstSize = area, alpha = if (grey) focus else 1f)
}

private fun DrawScope.drawProgress(progress: Float) {
    val bar = 2.5.dp.toPx()
    val top = size.height - bar
    drawRect(Palette.black, Offset(0f, top - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
    drawRect(Palette.track, Offset(0f, top), Size(size.width, bar))
    drawRect(Palette.white, Offset(0f, top), Size(size.width * progress, bar))
}
