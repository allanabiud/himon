package com.allanabiud.himon.presentation.core.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/** Set on surfaces the usual row colour can't be told from. */
internal val LocalGroupedRowColor = compositionLocalOf<Color?> { null }

/** Dark themes barely tell surfaceContainer from the background. */
internal val ColorScheme.groupedRow: Color
    @Composable
    @ReadOnlyComposable
    get() = if (isSystemInDarkTheme()) surfaceContainerHigh else surfaceContainer

/**
 * Makes grouped rows in [content] stand out from a menu's surfaceContainerHigh.
 */
@Composable
fun MenuRowColors(content: @Composable () -> Unit) {
    val rowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
        .compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)
    CompositionLocalProvider(LocalGroupedRowColor provides rowColor, content = content)
}
