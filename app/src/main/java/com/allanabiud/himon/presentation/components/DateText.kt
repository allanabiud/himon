package com.allanabiud.himon.presentation.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.domain.issue.model.ReleaseDate
import com.allanabiud.himon.domain.ui.UiPreferences
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.util.lang.toRelativeString
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.time.Instant

@Composable
fun relativeDateText(
    date: Instant?,
): String {
    return relativeDateText(
        localDate = date?.toLocalDateTime(TimeZone.currentSystemDefault())?.date,
    )
}

@Composable
fun relativeDateText(
    localDate: LocalDate?,
): String {
    val context = LocalContext.current
    val locale = LocalLocale.current

    val preferences = remember { context.appGraph.uiPreferences }
    val relativeTime = remember { preferences.relativeTime.get() }
    val dateFormat = remember { UiPreferences.dateFormat(preferences.dateFormat.get(), locale.platformLocale) }

    return localDate?.toRelativeString(
        context = context,
        relative = relativeTime,
        dateFormat = dateFormat,
    )
        ?: stringResource(MR.strings.not_applicable)
}

/** Dates without a day only show what is known. */
@Composable
fun releaseDateText(date: ReleaseDate): String {
    val month = date.month ?: return date.year.toString()
    val day = date.day
    if (day != null) {
        // Sources can have dates that don't exist
        LocalDate.orNull(date.year, month, day)?.let { return relativeDateText(it) }
    }
    val locale = LocalLocale.current.platformLocale
    val format = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMy"), locale)
    }
    return format.format(YearMonth.of(date.year, month))
}
