package com.bookcranezo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bookcranezo.ui.theme.appColors
import kotlin.math.roundToInt

/** The photo behind a hero screen, with where it sits, so a card can show the same piece of it blurred */
class Backdrop(val painter: Painter, val size: IntSize, val origin: Offset)

val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * A see-through "frosted glass" surface: the hero photo behind it, blurred, under a light tint.
 * Android 12 and up blur it; older phones show the photo through the tint without the blur.
 * [highlight] tints a selected or active surface.
 */
@Composable
fun FrostedBox(
    shape: Shape,
    modifier: Modifier = Modifier,
    highlight: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit
) {
    val backdrop = LocalBackdrop.current
    val dark = appColors.isDark
    var position by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .onGloballyPositioned { position = it.positionInRoot() }
            .clip(shape)
    ) {
        if (backdrop != null && backdrop.size != IntSize.Zero) {
            val (width, height) = with(LocalDensity.current) { backdrop.size.width.toDp() to backdrop.size.height.toDp() }
            Box(modifier = Modifier.matchParentSize()) {
                Image(
                    painter = backdrop.painter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        // the full screen photo, moved so this card shows exactly what is behind it
                        .offset { IntOffset((backdrop.origin.x - position.x).roundToInt(), (backdrop.origin.y - position.y).roundToInt()) }
                        .requiredSize(width, height)
                        .blur(22.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(if (dark) Color(0xFF0E172A).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.55f))
                .then(if (highlight.isSpecified) Modifier.background(highlight) else Modifier)
                .border(1.dp, Color.White.copy(alpha = if (dark) 0.16f else 0.6f), shape)
        )
        content()
    }
}
