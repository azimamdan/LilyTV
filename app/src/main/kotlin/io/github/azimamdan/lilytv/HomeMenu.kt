package io.github.azimamdan.lilytv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val MENU_WIDTH = 200.dp
private val MENU_DISTANCE = 18.dp
private val darker = Color.Black.copy(alpha = 0.72f)

/** The menu beside the item in focus. The rest of the screen becomes darker. */
@Composable
fun HomeMenu(control: HomeControl) {
    val options = control.menu ?: return
    val isTitle = control.shown == RowKind.Titles
    val left = if (isTitle) {
        SAFE_SIDE + TILE_DISTANCE * control.index(RowKind.Titles) - control.titleScroll.dp
    } else {
        SAFE_SIDE + APP_DISTANCE * control.index(RowKind.Apps)
    }
    val right = left + (if (isTitle) TILE_WIDTH else APP_SIZE) + MENU_DISTANCE
    val fitsAtRight = right + MENU_WIDTH <= SCREEN_WIDTH - SAFE_SIDE

    Box(Modifier.fillMaxSize().background(darker)) {
        Column(
            Modifier
                .offset(if (fitsAtRight) right else left - MENU_DISTANCE - MENU_WIDTH, if (isTitle) TILE_TOP else APP_TOP)
                .width(MENU_WIDTH)
                .background(Palette.black, RoundedCornerShape(10.dp))
                .border(1.dp, Palette.white, RoundedCornerShape(10.dp))
                .padding(5.dp),
        ) {
            options.forEachIndexed { index, option ->
                MenuOption(stringResource(option.text, option.argument), index == control.option) { control.press(Press.Ok) }
            }
        }
    }
}

@Composable
private fun MenuOption(text: String, inFocus: Boolean, choose: () -> Unit) {
    val requester = remember { FocusRequester() }
    LaunchedEffect(inFocus) { if (inFocus) requester.requestFocus() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(if (inFocus) Palette.white else Palette.black, RoundedCornerShape(6.dp))
            .focusRequester(requester)
            .focusable()
            .semantics(mergeDescendants = true) { onClick { inFocus.also { if (it) choose() } } }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (inFocus) Spacer(Modifier.padding(end = 7.dp).size(6.dp).background(Palette.red, CircleShape))
        BasicText(
            text,
            style = Type.body.copy(color = if (inFocus) Palette.black else Palette.white),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
