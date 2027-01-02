package io.github.azimamdan.lilytv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

val SCREEN_WIDTH = 960.dp
val SAFE_SIDE = 48.dp
private const val MESSAGE_TIME = 4_000L

private val dateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/** [now] is null while the time of the TV is wrong. */
@Composable
fun HomeScreen(
    now: LocalDateTime?,
    is24Hour: Boolean,
    control: HomeControl,
    pictures: Pictures,
    onReady: () -> Unit = {},
) {
    val buttons = remember(control) { Buttons(control) }
    BackHandler(onBack = control::back)

    Box(Modifier.fillMaxSize().background(Palette.black).onPreviewKeyEvent(buttons::handle)) {
        if (now != null) TimeArea(now, is24Hour)
        val rows = control.rows
        for (kind in rows) {
            HomeRow(
                stringResource(if (kind == RowKind.Titles) R.string.continue_watching else R.string.apps),
                rows.indexOf(kind),
                rows.indexOf(control.shown),
                rows.size,
            ) {
                when (kind) {
                    RowKind.Titles -> TitleRow(control, pictures)
                    RowKind.Apps -> AppRow(control, pictures)
                }
            }
        }
        HomeMenu(control)
        MessageLine(control, Modifier.align(Alignment.BottomStart))
    }
    if (control.isReady) LaunchedEffect(Unit) { onReady() }
}

/** Changes the buttons of the remote into presses. OK counts when it goes up, because it can become a hold. */
private class Buttons(private val control: HomeControl) {
    private var okIsDown = false

    fun handle(event: KeyEvent): Boolean {
        val direction = when (event.key) {
            Key.DirectionLeft -> Press.Left
            Key.DirectionRight -> Press.Right
            Key.DirectionUp -> Press.Up
            Key.DirectionDown -> Press.Down
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.ButtonA -> null
            else -> return false
        }
        if (direction != null) {
            if (event.type == KeyEventType.KeyDown) control.press(direction)
        } else if (event.type == KeyEventType.KeyUp) {
            if (okIsDown) control.press(Press.Ok)
            okIsDown = false
        } else if (event.nativeKeyEvent.repeatCount == 0) {
            okIsDown = true
        } else if (okIsDown) {
            okIsDown = false
            control.press(Press.HoldOk)
        }
        return true
    }
}

@Composable
private fun TimeArea(now: LocalDateTime, is24Hour: Boolean) {
    BasicText(
        stringResource(greetingAt(now.toLocalTime())),
        Modifier.offset(SAFE_SIDE, 27.dp),
        Type.title.copy(color = Palette.white),
    )
    DotClock(clockText(now.toLocalTime(), is24Hour), Modifier.offset(SAFE_SIDE, 63.dp))
    BasicText(now.format(dateFormat), Modifier.offset(48.5.dp, 120.dp), Type.body.copy(color = Palette.dim))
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

@Composable
private fun MessageLine(control: HomeControl, modifier: Modifier) {
    val message = control.message ?: return
    LaunchedEffect(message) {
        delay(MESSAGE_TIME)
        control.message = null
    }
    BasicText(
        stringResource(message.text, message.argument),
        modifier
            .padding(horizontal = SAFE_SIDE, vertical = 27.dp)
            .background(Palette.tile)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        Type.body.copy(color = Palette.white),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
