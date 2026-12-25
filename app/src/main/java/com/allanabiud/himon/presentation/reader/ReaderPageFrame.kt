package com.allanabiud.himon.presentation.reader

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Shows the reader's page in the [freeArea] that menus leave, where [shownArea] is the part of [content] that has to
 * fit, as fractions. A null [freeArea] gives it the whole space of [modifier].
 *
 * @param onTap called with where the page was tapped, as fractions of [content].
 * @param onSwipe called with how far the page was swiped.
 */
@Composable
fun ReaderPageFrame(
    freeArea: Rect?,
    shownArea: () -> Rect,
    onTap: (Offset) -> Unit,
    onSwipe: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    // A page smaller than that is of less use than one partly covered
    val minHeight = with(LocalDensity.current) { MinFramedHeight.toPx() }
    val area = freeArea?.takeIf { !bounds.isEmpty && it.height > minHeight }
    val placement = if (area == null) {
        Placement.Whole
    } else {
        Placement.inside(area.translate(-bounds.topLeft), shownArea(), bounds.size)
    }
    val scale by animateFloatAsState(placement.scale, PlacementSpec, label = "pageScale")
    val x by animateFloatAsState(placement.x, PlacementSpec, label = "pageX")
    val y by animateFloatAsState(placement.y, PlacementSpec, label = "pageY")

    Box(
        modifier = modifier
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
                translationX = x
                translationY = y
            },
    ) {
        content()
        // Views inside the page would get touches where they were before it was moved
        if (area != null) PageGestures(onTap = onTap, onSwipe = onSwipe)
    }
}

@Composable
private fun PageGestures(
    onTap: (Offset) -> Unit,
    onSwipe: (Offset) -> Unit,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { currentOnTap(Offset(it.x / size.width, it.y / size.height)) }
            }
            .pointerInput(Unit) {
                var distance = Offset.Zero
                detectDragGestures(
                    onDragStart = { distance = Offset.Zero },
                    onDragEnd = { if (distance.getDistance() > MinSwipe.toPx()) currentOnSwipe(distance) },
                    onDrag = { change, amount ->
                        change.consume()
                        distance += amount
                    },
                )
            },
    )
}

private data class Placement(val scale: Float, val x: Float, val y: Float) {
    companion object {
        val Whole = Placement(scale = 1f, x = 0f, y = 0f)

        fun inside(freeArea: Rect, shownArea: Rect, size: Size): Placement {
            val scale = minOf(
                freeArea.width / (shownArea.width * size.width),
                freeArea.height / (shownArea.height * size.height),
                1f,
            )
                .coerceAtLeast(0.1f)
            return Placement(
                scale = scale,
                x = freeArea.center.x - shownArea.center.x * size.width * scale,
                y = freeArea.center.y - shownArea.center.y * size.height * scale,
            )
        }
    }
}

private val PlacementSpec = tween<Float>(durationMillis = 250)
private val MinFramedHeight = 120.dp
private val MinSwipe = 48.dp
