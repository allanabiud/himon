package com.allanabiud.himon.ui.base.delegate

import android.app.Activity
import com.allanabiud.himon.R
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.domain.ui.model.AppTheme

interface ThemingDelegate {
    fun applyAppTheme(activity: Activity)

    companion object {
        fun getThemeResIds(appTheme: AppTheme, isAmoled: Boolean): List<Int> {
            return buildList(2) {
                add(themeResources.getOrDefault(appTheme, R.style.Theme_Himon))
                if (isAmoled) add(R.style.ThemeOverlay_Himon_Amoled)
            }
        }
    }
}

class ThemingDelegateImpl : ThemingDelegate {
    override fun applyAppTheme(activity: Activity) {
        val uiPreferences = activity.appGraph.uiPreferences
        ThemingDelegate.getThemeResIds(uiPreferences.appTheme.get(), uiPreferences.themeDarkAmoled.get())
            .forEach(activity::setTheme)
    }
}

private val themeResources: Map<AppTheme, Int> = mapOf(
    AppTheme.MONET to R.style.Theme_Himon_Monet,
    AppTheme.CATPPUCCIN to R.style.Theme_Himon_Catppuccin,
    AppTheme.TOKYONIGHT to R.style.Theme_Himon_TokyoNight,
    AppTheme.GREEN_APPLE to R.style.Theme_Himon_GreenApple,
    AppTheme.LAVENDER to R.style.Theme_Himon_Lavender,
    AppTheme.MIDNIGHT_DUSK to R.style.Theme_Himon_MidnightDusk,
    AppTheme.MONOCHROME to R.style.Theme_Himon_Monochrome,
    AppTheme.NORD to R.style.Theme_Himon_Nord,
    AppTheme.STRAWBERRY_DAIQUIRI to R.style.Theme_Himon_StrawberryDaiquiri,
    AppTheme.TAKO to R.style.Theme_Himon_Tako,
    AppTheme.TEALTURQUOISE to R.style.Theme_Himon_TealTurquoise,
    AppTheme.YINYANG to R.style.Theme_Himon_YinYang,
    AppTheme.YOTSUBA to R.style.Theme_Himon_Yotsuba,
    AppTheme.TIDAL_WAVE to R.style.Theme_Himon_TidalWave,
)
