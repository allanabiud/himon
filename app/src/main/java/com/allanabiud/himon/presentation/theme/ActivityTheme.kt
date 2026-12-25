package com.allanabiud.himon.presentation.theme

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.presentation.core.util.collectAsState
import com.allanabiud.himon.ui.base.delegate.ThemingDelegate
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Runs a change to the theme so that the old colors fade out.
 */
val LocalThemeChanger = staticCompositionLocalOf<(change: () -> Unit) -> Unit> { { change -> change() } }

/**
 * The app's theme, which follows the settings and can fade over to another one through [LocalThemeChanger].
 *
 * The fade is of a picture of the old colors, as animating the colors themselves would recompose everything on screen
 * on every frame.
 */
@Composable
fun ActivityTheme(activity: ComponentActivity, content: @Composable () -> Unit) {
    val uiPreferences = remember { activity.appGraph.uiPreferences }
    val appTheme by uiPreferences.appTheme.collectAsState()
    val isAmoled by uiPreferences.themeDarkAmoled.collectAsState()

    val scope = rememberCoroutineScope()
    var before by remember { mutableStateOf<ImageBitmap?>(null) }
    val beforeAlpha = remember { Animatable(0f) }
    val changer = remember(activity) {
        var job: Job? = null
        { change: () -> Unit ->
            job?.cancel()
            job = scope.launch {
                // Another change right after this one only takes over the fade
                withContext(NonCancellable) {
                    before = activity.window.copyPixels()?.asImageBitmap()
                    beforeAlpha.snapTo(1f)
                    withFrameNanos {}
                    change()
                    // For the views and dialogs that aren't made with Compose
                    (activity as? ThemingDelegate)?.applyAppTheme(activity)
                }
                // Drawing everything in the new colors takes longer than a frame of the fade
                repeat(3) { withFrameNanos {} }
                beforeAlpha.animateTo(0f, tween(FADE_MILLIS))
                before = null
            }
        }
    }

    Box(
        modifier = Modifier.drawWithContent {
            drawContent()
            before?.let { drawImage(it, alpha = beforeAlpha.value) }
        },
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(LocalThemeChanger provides changer) {
            BaseHimonTheme(appTheme, isAmoled, isSystemInDarkTheme(), content)
        }
    }
}

private suspend fun Window.copyPixels(): Bitmap? = suspendCancellableCoroutine { continuation ->
    val bitmap = createBitmap(decorView.width.coerceAtLeast(1), decorView.height.coerceAtLeast(1))
    try {
        PixelCopy.request(
            this,
            bitmap,
            { result -> continuation.resume(bitmap.takeIf { result == PixelCopy.SUCCESS }) },
            Handler(Looper.getMainLooper()),
        )
    } catch (_: IllegalArgumentException) {
        // The window has nothing drawn yet
        continuation.resume(null)
    }
}

private const val FADE_MILLIS = 350
