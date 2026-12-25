package com.allanabiud.himon.presentation.reader.appbars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.presentation.reader.components.IssueNavigatorType

private val readerBarsSlideAnimationSpec = tween<IntOffset>(200)
private val readerBarsFadeAnimationSpec = tween<Float>(150)

/**
 * The bars that float over the page, with [options] or else [filmstrip] and [navigator] between them.
 *
 * @param onFreeAreaChange called with the part of the screen that all of them leave free.
 */
@Composable
fun ReaderAppBars(
    visible: Boolean,
    areOptionsShown: Boolean,
    navigatorType: IssueNavigatorType,
    onFreeAreaChange: (Rect) -> Unit,
    topBar: @Composable () -> Unit,
    navigator: @Composable (Modifier) -> Unit,
    filmstrip: @Composable () -> Unit,
    options: @Composable (Modifier) -> Unit,
    bottomBar: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val isLandscapePhone = windowHeight < 480.dp

    Row(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(readerBarsSlideAnimationSpec) { -it } + fadeIn(readerBarsFadeAnimationSpec),
                exit = slideOutVertically(readerBarsSlideAnimationSpec) { -it } + fadeOut(readerBarsFadeAnimationSpec),
            ) {
                topBar()
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .onGloballyPositioned { onFreeAreaChange(it.boundsInRoot()) },
            ) {
                SideNavigator(
                    visible = visible && !areOptionsShown && !navigatorType.isHorizontal(),
                    isOnLeft = navigatorType == IssueNavigatorType.VERTICAL_LEFT,
                    navigator = navigator,
                )
            }

            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(readerBarsSlideAnimationSpec) { it } + fadeIn(readerBarsFadeAnimationSpec),
                exit = slideOutVertically(readerBarsSlideAnimationSpec) { it } + fadeOut(readerBarsFadeAnimationSpec),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Gone at once, as the page moves to the room it leaves
                    AnimatedVisibility(
                        visible = areOptionsShown && !isLandscapePhone,
                        enter = slideInVertically(readerBarsSlideAnimationSpec) { it / 4 } +
                            fadeIn(readerBarsFadeAnimationSpec),
                        exit = ExitTransition.None,
                    ) {
                        options(
                            Modifier
                                .widthIn(max = MaxBarWidth)
                                .heightIn(max = minOf(windowHeight * MAX_OPTIONS_SHARE, MaxOptionsHeight))
                                .fillMaxHeight(),
                        )
                    }
                    val isNavigatorShown = navigatorType.isHorizontal() && !areOptionsShown
                    if (!areOptionsShown) filmstrip()
                    if (isLandscapePhone) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isNavigatorShown) navigator(Modifier.weight(1f))
                            bottomBar(Modifier.width(LandscapeBarWidth))
                        }
                    } else {
                        if (isNavigatorShown) navigator(Modifier)
                        bottomBar(
                            Modifier
                                .widthIn(max = MaxBarWidth)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = visible && areOptionsShown && isLandscapePhone,
            enter = slideInHorizontally(readerBarsSlideAnimationSpec) { it / 4 } + fadeIn(readerBarsFadeAnimationSpec),
            exit = ExitTransition.None,
        ) {
            options(
                Modifier
                    .width(360.dp)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun SideNavigator(
    visible: Boolean,
    isOnLeft: Boolean,
    navigator: @Composable (Modifier) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (isOnLeft) Alignment.BottomStart else Alignment.BottomEnd,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(readerBarsSlideAnimationSpec) { if (isOnLeft) -it else it } +
                fadeIn(readerBarsFadeAnimationSpec),
            exit = slideOutHorizontally(readerBarsSlideAnimationSpec) { if (isOnLeft) -it else it } +
                fadeOut(readerBarsFadeAnimationSpec),
        ) {
            navigator(Modifier)
        }
    }
}

internal val ReaderBarColor: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceContainerHigh

internal val ReaderBarHeight = 60.dp
private val MaxBarWidth = 640.dp
private val LandscapeBarWidth = 328.dp
private val MaxOptionsHeight = 420.dp
private const val MAX_OPTIONS_SHARE = 0.52f
