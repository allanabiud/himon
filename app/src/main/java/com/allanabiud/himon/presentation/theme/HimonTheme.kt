package com.allanabiud.himon.presentation.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.domain.ui.model.AppTheme
import com.allanabiud.himon.presentation.theme.colorscheme.BaseColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.CatppuccinColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.GreenAppleColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.HimonColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.LavenderColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.MidnightDuskColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.MonetColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.MonochromeColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.NordColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.StrawberryColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.TakoColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.TealTurqoiseColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.TidalWaveColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.TokyoNightColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.YinYangColorScheme
import com.allanabiud.himon.presentation.theme.colorscheme.YotsubaColorScheme

@Composable
fun HimonTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    BaseHimonTheme(
        appTheme = appTheme ?: uiPreferences.appTheme.get(),
        isAmoled = amoled ?: uiPreferences.themeDarkAmoled.get(),
        isDark = isSystemInDarkTheme(),
        content = content,
    )
}

@Composable
fun HimonPreviewTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    isAmoled: Boolean = false,
    content: @Composable () -> Unit,
) = BaseHimonTheme(appTheme, isAmoled, isSystemInDarkTheme(), content)

@Composable
internal fun BaseHimonTheme(
    appTheme: AppTheme,
    isAmoled: Boolean,
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    MaterialExpressiveTheme(
        colorScheme = remember(appTheme, isDark, isAmoled) {
            getThemeColorScheme(
                context = context,
                appTheme = appTheme,
                isDark = isDark,
                isAmoled = isAmoled,
            )
        },
        content = content,
    )
}

private fun getThemeColorScheme(
    context: Context,
    appTheme: AppTheme,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val colorScheme = if (appTheme == AppTheme.MONET) {
        MonetColorScheme(context)
    } else {
        colorSchemes.getOrDefault(appTheme, HimonColorScheme)
    }
    return colorScheme.getColorScheme(
        isDark = isDark,
        isAmoled = isAmoled,
        overrideDarkSurfaceContainers = appTheme != AppTheme.MONET,
    )
}

private val colorSchemes: Map<AppTheme, BaseColorScheme> = mapOf(
    AppTheme.DEFAULT to HimonColorScheme,
    AppTheme.CATPPUCCIN to CatppuccinColorScheme,
    AppTheme.TOKYONIGHT to TokyoNightColorScheme,
    AppTheme.GREEN_APPLE to GreenAppleColorScheme,
    AppTheme.LAVENDER to LavenderColorScheme,
    AppTheme.MIDNIGHT_DUSK to MidnightDuskColorScheme,
    AppTheme.MONOCHROME to MonochromeColorScheme,
    AppTheme.NORD to NordColorScheme,
    AppTheme.STRAWBERRY_DAIQUIRI to StrawberryColorScheme,
    AppTheme.TAKO to TakoColorScheme,
    AppTheme.TEALTURQUOISE to TealTurqoiseColorScheme,
    AppTheme.TIDAL_WAVE to TidalWaveColorScheme,
    AppTheme.YINYANG to YinYangColorScheme,
    AppTheme.YOTSUBA to YotsubaColorScheme,
)
