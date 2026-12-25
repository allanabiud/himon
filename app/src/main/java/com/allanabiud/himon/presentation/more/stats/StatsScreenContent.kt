package com.allanabiud.himon.presentation.more.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.CollectionsBookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.LocalLibrary
import com.allanabiud.himon.icons.materialsymbols.rounded.Schedule
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.material.padding
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.plus
import com.allanabiud.himon.presentation.more.stats.components.StatsProgress
import com.allanabiud.himon.presentation.more.stats.components.StatsRow
import com.allanabiud.himon.presentation.more.stats.components.StatsTile
import com.allanabiud.himon.presentation.more.stats.components.formatCount
import com.allanabiud.himon.presentation.more.stats.data.StatsData
import com.allanabiud.himon.presentation.util.toDurationString
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun StatsScreenContent(
    state: StatsScreenState.Success,
    paddingValues: PaddingValues,
) {
    LazyColumn(
        contentPadding = paddingValues + PaddingValues(bottom = 16.dp),
    ) {
        item {
            OverviewSection(state.overview, state.issues)
        }
        item {
            TitlesStats(state.titles, state.overview)
        }
        item {
            IssueStats(state.issues)
        }
    }
}

@Composable
private fun OverviewSection(
    overview: StatsData.Overview,
    issues: StatsData.Issues,
) {
    val none = stringResource(MR.strings.none)
    val context = LocalContext.current
    val readDurationString = remember(overview.totalReadDuration) {
        overview.totalReadDuration
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }
    Column(
        modifier = Modifier.padding(horizontal = GroupedRows.SidePadding, vertical = GroupedRows.GroupGap),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        StatsTile(
            value = readDurationString,
            label = stringResource(MR.strings.label_read_duration),
            icon = MaterialSymbols.Rounded.Schedule,
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            valueStyle = MaterialTheme.typography.headlineMedium,
        )
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            StatsTile(
                value = formatCount(overview.librarySeriesCount),
                label = stringResource(MR.strings.in_library),
                icon = MaterialSymbols.Rounded.CollectionsBookmark,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            StatsTile(
                value = formatCount(issues.totalIssueCount),
                label = stringResource(MR.strings.issues),
                icon = MaterialSymbols.Rounded.LocalLibrary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun TitlesStats(
    titles: StatsData.Titles,
    overview: StatsData.Overview,
) {
    SettingsGroup(title = stringResource(MR.strings.label_titles_section)) {
        StatsProgress(
            label = stringResource(MR.strings.label_started),
            count = titles.startedSeriesCount,
            total = overview.librarySeriesCount,
        )
        StatsProgress(
            label = stringResource(MR.strings.label_completed_titles),
            count = overview.completedSeriesCount,
            total = overview.librarySeriesCount,
        )
        StatsRow(
            label = stringResource(MR.strings.label_titles_in_global_update),
            value = formatCount(titles.globalUpdateItemCount),
        )
        StatsRow(
            label = stringResource(MR.strings.label_local),
            value = formatCount(titles.localSeriesCount),
        )
    }
}

@Composable
private fun IssueStats(
    data: StatsData.Issues,
) {
    SettingsGroup(title = stringResource(MR.strings.issues)) {
        StatsProgress(
            label = stringResource(MR.strings.label_read_issues),
            count = data.readIssueCount,
            total = data.totalIssueCount,
        )
        StatsRow(
            label = stringResource(MR.strings.label_downloaded),
            value = formatCount(data.downloadCount),
        )
    }
}
