package com.allanabiud.himon.presentation.series

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastMaxOfOrNull
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesStatus
import com.allanabiud.himon.domain.series.model.SeriesWithIssueCount
import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Add
import com.allanabiud.himon.icons.materialsymbols.rounded.AttachMoney
import com.allanabiud.himon.icons.materialsymbols.rounded.Block
import com.allanabiud.himon.icons.materialsymbols.rounded.Check
import com.allanabiud.himon.icons.materialsymbols.rounded.Close
import com.allanabiud.himon.icons.materialsymbols.rounded.DoneAll
import com.allanabiud.himon.icons.materialsymbols.rounded.Person
import com.allanabiud.himon.icons.materialsymbols.rounded.Schedule
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Brush
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Pause
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Warning
import com.allanabiud.himon.presentation.components.AdaptiveSheet
import com.allanabiud.himon.presentation.core.components.Badge
import com.allanabiud.himon.presentation.core.components.BadgeGroup
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.SettingsGroup
import com.allanabiud.himon.presentation.core.components.SettingsRow
import com.allanabiud.himon.presentation.core.components.material.padding
import com.allanabiud.himon.presentation.core.i18n.pluralStringResource
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.secondaryItemAlpha
import com.allanabiud.himon.presentation.series.components.SeriesCover
import com.allanabiud.himon.source.Source

@Composable
fun DuplicateSeriesDialog(
    duplicates: List<SeriesWithIssueCount>,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    onOpenSeries: (series: Series) -> Unit,
    onMigrate: (series: Series) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val sourceManager = remember { context.appGraph.sourceManager }
    val minHeight = GroupedRows.MinHeight
    val horizontalPadding = PaddingValues(horizontal = 24.dp)
    val horizontalPaddingModifier = Modifier.padding(horizontalPadding)

    AdaptiveSheet(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 16.dp)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            Text(
                text = stringResource(MR.strings.possible_duplicates_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .then(horizontalPaddingModifier)
                    .padding(top = MaterialTheme.padding.small),
            )

            Text(
                text = stringResource(MR.strings.possible_duplicates_summary),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.then(horizontalPaddingModifier),
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                modifier = Modifier.height(getMaximumSeriesCardHeight(duplicates)),
                contentPadding = horizontalPadding,
            ) {
                items(
                    items = duplicates,
                    key = { it.series.id },
                ) {
                    DuplicateSeriesListItem(
                        duplicate = it,
                        getSource = { sourceManager.getOrStub(it.series.source) },
                        onMigrate = { onMigrate(it.series) },
                        onDismissRequest = onDismissRequest,
                        onOpenSeries = { onOpenSeries(it.series) },
                    )
                }
            }

            SettingsGroup {
                SettingsRow(
                    label = stringResource(MR.strings.action_add_anyway),
                    icon = MaterialSymbols.Rounded.Add,
                    onClick = {
                        onDismissRequest()
                        onConfirm()
                    },
                )
            }

            OutlinedButton(
                onClick = onDismissRequest,
                modifier = Modifier
                    .then(horizontalPaddingModifier)
                    .padding(bottom = MaterialTheme.padding.medium)
                    .heightIn(min = minHeight)
                    .fillMaxWidth(),
            ) {
                Text(
                    modifier = Modifier.padding(vertical = MaterialTheme.padding.extraSmall),
                    text = stringResource(MR.strings.action_cancel),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun DuplicateSeriesListItem(
    duplicate: SeriesWithIssueCount,
    getSource: suspend () -> Source,
    onDismissRequest: () -> Unit,
    onOpenSeries: () -> Unit,
    onMigrate: () -> Unit,
) {
    val source by produceState<Source?>(initialValue = null) { value = getSource() }
    val series = duplicate.series
    Column(
        modifier = Modifier
            .width(SeriesCardWidth)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(
                onLongClick = { onOpenSeries() },
                onClick = {
                    onDismissRequest()
                    onMigrate()
                },
            )
            .padding(MaterialTheme.padding.small),
    ) {
        Box {
            SeriesCover.Book(
                data = ImageRequest.Builder(LocalContext.current)
                    .data(series)
                    .crossfade(true)
                    .build(),
                modifier = Modifier.fillMaxWidth(),
            )
            BadgeGroup(
                modifier = Modifier
                    .padding(4.dp)
                    .align(Alignment.TopStart),
            ) {
                Badge(
                    color = MaterialTheme.colorScheme.secondary,
                    textColor = MaterialTheme.colorScheme.onSecondary,
                    text = pluralStringResource(
                        MR.plurals.series_num_issues,
                        duplicate.issueCount.toInt(),
                        duplicate.issueCount,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(MaterialTheme.padding.extraSmall))

        Text(
            text = series.title,
            style = MaterialTheme.typography.titleSmall,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
        )

        if (!series.author.isNullOrBlank()) {
            SeriesDetailRow(
                text = series.author!!,
                iconImageVector = MaterialSymbols.Rounded.Person,
                maxLines = 2,
            )
        }

        if (!series.artist.isNullOrBlank() && series.author != series.artist) {
            SeriesDetailRow(
                text = series.artist!!,
                iconImageVector = MaterialSymbols.RoundedFilled.Brush,
                maxLines = 2,
            )
        }

        SeriesDetailRow(
            text = when (series.status) {
                SeriesStatus.ONGOING -> stringResource(MR.strings.ongoing)
                SeriesStatus.COMPLETED -> stringResource(MR.strings.completed)
                SeriesStatus.LICENSED -> stringResource(MR.strings.licensed)
                SeriesStatus.PUBLISHING_FINISHED -> stringResource(MR.strings.publishing_finished)
                SeriesStatus.CANCELLED -> stringResource(MR.strings.cancelled)
                SeriesStatus.ON_HIATUS -> stringResource(MR.strings.on_hiatus)
                else -> stringResource(MR.strings.unknown)
            },
            iconImageVector = when (series.status) {
                SeriesStatus.ONGOING -> MaterialSymbols.Rounded.Schedule
                SeriesStatus.COMPLETED -> MaterialSymbols.Rounded.DoneAll
                SeriesStatus.LICENSED -> MaterialSymbols.Rounded.AttachMoney
                SeriesStatus.PUBLISHING_FINISHED -> MaterialSymbols.Rounded.Check
                SeriesStatus.CANCELLED -> MaterialSymbols.Rounded.Close
                SeriesStatus.ON_HIATUS -> MaterialSymbols.RoundedFilled.Pause
                else -> MaterialSymbols.Rounded.Block
            },
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            if (source is StubSource) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = source?.name.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SeriesDetailRow(
    text: String,
    iconImageVector: ImageVector,
    maxLines: Int = 1,
) {
    Row(
        modifier = Modifier
            .secondaryItemAlpha()
            .padding(top = MaterialTheme.padding.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = iconImageVector,
            contentDescription = null,
            modifier = Modifier.size(SeriesDetailsIconWidth),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            overflow = TextOverflow.Ellipsis,
            maxLines = maxLines,
        )
    }
}

@Composable
private fun getMaximumSeriesCardHeight(duplicates: List<SeriesWithIssueCount>): Dp {
    val density = LocalDensity.current
    val typography = MaterialTheme.typography
    val textMeasurer = rememberTextMeasurer()

    val smallPadding = with(density) { MaterialTheme.padding.small.roundToPx() }
    val extraSmallPadding = with(density) { MaterialTheme.padding.extraSmall.roundToPx() }

    val width = with(density) { SeriesCardWidth.roundToPx() - (2 * smallPadding) }
    val iconWidth = with(density) { SeriesDetailsIconWidth.roundToPx() }

    val coverHeight = width / SeriesCover.Book.ratio
    val constraints = Constraints(maxWidth = width)
    val detailsConstraints = Constraints(maxWidth = width - iconWidth - extraSmallPadding)

    return remember(
        duplicates,
        density,
        typography,
        textMeasurer,
        smallPadding,
        extraSmallPadding,
        coverHeight,
        constraints,
        detailsConstraints,
    ) {
        duplicates.fastMaxOfOrNull {
            calculateSeriesCardHeight(
                series = it.series,
                density = density,
                typography = typography,
                textMeasurer = textMeasurer,
                smallPadding = smallPadding,
                extraSmallPadding = extraSmallPadding,
                coverHeight = coverHeight,
                constraints = constraints,
                detailsConstraints = detailsConstraints,
            )
        }
            ?: 0.dp
    }
}

private fun calculateSeriesCardHeight(
    series: Series,
    density: Density,
    typography: Typography,
    textMeasurer: TextMeasurer,
    smallPadding: Int,
    extraSmallPadding: Int,
    coverHeight: Float,
    constraints: Constraints,
    detailsConstraints: Constraints,
): Dp {
    val titleHeight = textMeasurer.measureHeight(series.title, typography.titleSmall, 2, constraints)
    val authorHeight = if (!series.author.isNullOrBlank()) {
        textMeasurer.measureHeight(series.author!!, typography.bodySmall, 2, detailsConstraints)
    } else {
        0
    }
    val artistHeight = if (!series.artist.isNullOrBlank() && series.author != series.artist) {
        textMeasurer.measureHeight(series.artist!!, typography.bodySmall, 2, detailsConstraints)
    } else {
        0
    }
    val statusHeight = textMeasurer.measureHeight("", typography.bodySmall, 2, detailsConstraints)
    val sourceHeight = textMeasurer.measureHeight("", typography.labelSmall, 1, constraints)

    val totalHeight = coverHeight + titleHeight + authorHeight + artistHeight + statusHeight + sourceHeight
    return with(density) { ((2 * smallPadding) + totalHeight + (5 * extraSmallPadding)).toDp() }
}

private fun TextMeasurer.measureHeight(
    text: String,
    style: TextStyle,
    maxLines: Int,
    constraints: Constraints,
): Int = measure(
    text = text,
    style = style,
    overflow = TextOverflow.Ellipsis,
    maxLines = maxLines,
    constraints = constraints,
)
    .size
    .height

private val SeriesCardWidth = 150.dp
private val SeriesDetailsIconWidth = 16.dp
