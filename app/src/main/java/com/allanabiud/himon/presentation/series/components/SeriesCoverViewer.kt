package com.allanabiud.himon.presentation.series.components

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.core.view.updatePadding
import coil3.asDrawable
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Close
import com.allanabiud.himon.icons.materialsymbols.rounded.Edit
import com.allanabiud.himon.icons.materialsymbols.rounded.Save
import com.allanabiud.himon.icons.materialsymbols.rounded.Share
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.presentation.components.AppBar
import com.allanabiud.himon.presentation.components.AppBarActions
import com.allanabiud.himon.presentation.components.DropdownMenu
import com.allanabiud.himon.presentation.core.components.material.Scaffold
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.clickableNoIndication
import com.allanabiud.himon.presentation.series.EditCoverAction
import com.allanabiud.himon.ui.reader.viewer.ReaderPageImageView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import coil3.size.Size as CoilSize

/**
 * The cover in the header of a series, which [SeriesCoverViewer] grows out of and shrinks back into.
 */
@Stable
class SeriesCoverState {
    internal var bounds by mutableStateOf<Rect?>(null)
    internal var painter by mutableStateOf<Painter?>(null)
    internal var isInViewer by mutableStateOf(false)
}

internal fun Modifier.seriesCover(state: SeriesCoverState): Modifier = this
    // Not boundsInRoot, which leaves out what is scrolled away
    .onGloballyPositioned { state.bounds = Rect(it.positionInRoot(), it.size.toSize()) }
    .graphicsLayer { alpha = if (state.isInViewer) 0f else 1f }

/**
 * Drawn over the series instead of in a dialog, whose own window the cover couldn't move into.
 */
@Composable
fun SeriesCoverViewer(
    series: Series,
    state: SeriesCoverState,
    isCustomCover: Boolean,
    snackbarHostState: SnackbarHostState,
    onShareClick: () -> Unit,
    onSaveClick: () -> Unit,
    onEditClick: (EditCoverAction) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isOpen by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }
    var isLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(OPEN_MILLIS, easing = FastOutSlowInEasing))
        isOpen = true
    }
    val close: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            scope.launch {
                progress.animateTo(0f, tween(CLOSE_MILLIS, easing = FastOutSlowInEasing))
                onDismissRequest()
            }
        }
    }
    BackHandler(onBack = close)

    DisposableEffect(state) {
        state.isInViewer = state.painter != null
        onDispose { state.isInViewer = false }
    }
    LightSystemBarIcons()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = SCRIM_ALPHA * progress.value) }
            .clickableNoIndication(onClick = close),
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = Color.Transparent,
            bottomBar = {
                CoverActions(
                    series = series,
                    isCustomCover = isCustomCover,
                    onShareClick = onShareClick,
                    onSaveClick = onSaveClick,
                    onEditClick = onEditClick,
                    onClose = close,
                    modifier = Modifier.graphicsLayer { alpha = progress.value },
                )
            },
        ) { contentPadding ->
            val density = LocalDensity.current
            val top = with(density) { contentPadding.calculateTopPadding().roundToPx() }
            val bottom = with(density) { contentPadding.calculateBottomPadding().roundToPx() }

            val painter = state.painter
            if (painter != null && (!isLoaded || isClosing)) {
                Image(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier
                        .movingCover(state, painter.intrinsicSize, top, bottom) { progress.value }
                        .graphicsLayer {
                            clip = true
                            shape = RoundedCornerShape(lerp(CoverCornerSize.toPx(), 0f, progress.value))
                        },
                    contentScale = ContentScale.Crop,
                )
            }
            if (isOpen) {
                ZoomableCover(
                    series = series,
                    top = top,
                    bottom = bottom,
                    onLoaded = {
                        scope.launch {
                            // The page view draws its first frame a moment after this
                            delay(100.milliseconds)
                            isLoaded = true
                        }
                    },
                    onClick = close,
                    // Gone early, as it stays in place while the cover moves away
                    modifier = Modifier.graphicsLayer {
                        alpha = if (isClosing) ((progress.value - 0.8f) / 0.2f).coerceIn(0f, 1f) else 1f
                    },
                )
            }
        }
    }
}

/**
 * Lays the cover out between its place in the header and the middle of the screen.
 */
private fun Modifier.movingCover(
    state: SeriesCoverState,
    imageSize: Size,
    top: Int,
    bottom: Int,
    progress: () -> Float,
): Modifier = layout { measurable, constraints ->
    val width = constraints.maxWidth.toFloat()
    val height = (constraints.maxHeight - top - bottom).toFloat()
    val ratio = if (imageSize.isSpecified) imageSize.width / imageSize.height else SeriesCover.Book.ratio
    val fitted = if (width / height > ratio) Size(height * ratio, height) else Size(width, width / ratio)
    val full = Rect(
        left = (width - fitted.width) / 2,
        top = top + (height - fitted.height) / 2,
        right = (width + fitted.width) / 2,
        bottom = top + (height + fitted.height) / 2,
    )
    val rect = lerp(state.bounds ?: full, full, progress())
    val placeable = measurable.measure(Constraints.fixed(rect.width.roundToInt(), rect.height.roundToInt()))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(rect.left.roundToInt(), rect.top.roundToInt())
    }
}

@Composable
private fun ZoomableCover(
    series: Series,
    top: Int,
    bottom: Int,
    onLoaded: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = remember {
        ReaderPageImageView(context).apply {
            clipToPadding = false
            clipChildren = false
        }
    }
    LaunchedEffect(view, series) {
        val request = ImageRequest.Builder(context)
            .data(series)
            .size(CoilSize.ORIGINAL)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val drawable =
            context.imageLoader.execute(request).image?.asDrawable(context.resources) ?: return@LaunchedEffect
        // Copied in case it came from the memory cache, as the page view reads the whole image
        val copy = (drawable as? BitmapDrawable)
            ?.bitmap
            ?.copy(Bitmap.Config.HARDWARE, false)
            ?.toDrawable(context.resources)
            ?: drawable
        view.setImage(copy, ReaderPageImageView.Config(zoomDuration = 500))
    }
    AndroidView(
        factory = { view },
        modifier = modifier.fillMaxSize(),
        update = {
            it.onViewClicked = onClick
            it.onImageLoaded = onLoaded
            it.updatePadding(top = top, bottom = bottom)
        },
        onRelease = { it.recycle() },
    )
}

@Composable
private fun LightSystemBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val wasLight = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = wasLight }
    }
}

@Composable
private fun CoverActions(
    series: Series,
    isCustomCover: Boolean,
    onShareClick: () -> Unit,
    onSaveClick: () -> Unit,
    onEditClick: (EditCoverAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        ActionsPill {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Close,
                    contentDescription = stringResource(MR.strings.action_close),
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        ActionsPill {
            AppBarActions(
                actions = listOf(
                    AppBar.Action(
                        title = stringResource(MR.strings.action_share),
                        icon = MaterialSymbols.Rounded.Share,
                        onClick = onShareClick,
                    ),
                    AppBar.Action(
                        title = stringResource(MR.strings.action_save),
                        icon = MaterialSymbols.Rounded.Save,
                        onClick = onSaveClick,
                    ),
                ),
            )
            Box {
                var expanded by remember { mutableStateOf(false) }
                IconButton(
                    onClick = {
                        when {
                            !series.favorite && !series.isLocal() -> onEditClick(EditCoverAction.ADD_TO_LIBRARY)
                            isCustomCover -> expanded = true
                            else -> onEditClick(EditCoverAction.EDIT)
                        }
                    },
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Edit,
                        contentDescription = stringResource(MR.strings.action_edit_cover),
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    offset = DpOffset(8.dp, 0.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_edit)) },
                        onClick = {
                            onEditClick(EditCoverAction.EDIT)
                            expanded = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_delete)) },
                        onClick = {
                            onEditClick(EditCoverAction.DELETE)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionsPill(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp),
    ) {
        content()
    }
}

private val CoverCornerSize = 16.dp
private const val SCRIM_ALPHA = 0.85f
private const val OPEN_MILLIS = 350
private const val CLOSE_MILLIS = 280
