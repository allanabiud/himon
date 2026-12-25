package com.allanabiud.himon.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allanabiud.himon.domain.history.model.UnfinishedIssue
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.library.model.ContinueReadingStyle
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.series.components.IssueCover
import com.allanabiud.himon.presentation.series.components.SeriesCover
import com.allanabiud.himon.presentation.series.issueTitle

/** The [issues] left partway in a row, to resume one of them. */
@Composable
internal fun ContinueReadingSection(
    issues: List<UnfinishedIssue>,
    style: ContinueReadingStyle,
    onClickIssue: (Issue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val firstId = issues.first().issue.id
    // The list would stay at the issue that was first before
    LaunchedEffect(firstId) { listState.scrollToItem(0) }

    Column(modifier = modifier) {
        Text(
            text = stringResource(MR.strings.continue_reading),
            // In line with the title of the app bar
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = GroupedRows.SidePadding),
            horizontalArrangement = Arrangement.spacedBy(CommonSeriesItemDefaults.GridHorizontalSpacer),
        ) {
            items(issues, key = { it.issue.id }) {
                val onClick = { onClickIssue(it.issue) }
                when {
                    // A single cover would leave most of the row empty
                    issues.size == 1 -> IssueCard(it, onClick, Modifier.fillParentMaxWidth())
                    style == ContinueReadingStyle.COVERS -> IssueCoverItem(it, onClick)
                    // The next card peeks in to show that there are more
                    else -> IssueCard(it, onClick, Modifier.width(CardWidth))
                }
            }
        }
    }
}

@Composable
private fun IssueCoverItem(
    unfinished: UnfinishedIssue,
    onClick: () -> Unit,
) {
    val (series, issue) = unfinished
    Column(
        modifier = Modifier
            .width(CoverWidth)
            .clip(CommonSeriesItemDefaults.CoverShape)
            .clickable(onClick = onClick),
    ) {
        Box {
            IssueCover(
                series = series,
                issue = issue,
                modifier = Modifier.fillMaxWidth(),
                shape = CommonSeriesItemDefaults.CoverShape,
            )
            CoverShade()
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 10.dp, end = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                ReadingProgress(
                    issue = issue,
                    modifier = Modifier.weight(1f),
                    isShort = true,
                    textColor = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                )
                ContinueReadingButton(
                    size = ContinueReadingButtonSizeSmall,
                    iconSize = ContinueReadingButtonIconSizeSmall,
                    onClick = onClick,
                )
            }
        }
        Column(modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp)) {
            Text(
                text = series.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = issueTitle(series, issue),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun IssueCard(
    unfinished: UnfinishedIssue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (series, issue) = unfinished
    Row(
        modifier = modifier
            .clip(CommonSeriesItemDefaults.CoverShape)
            .background(GroupedRows.rowColor)
            .clickable(onClick = onClick),
    ) {
        IssueCover(
            series = series,
            issue = issue,
            modifier = Modifier.width(CardCoverWidth),
            shape = RectangleShape,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = CardCoverWidth / SeriesCover.Book.ratio)
                .padding(start = 14.dp, top = 10.dp, end = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = series.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(lineHeight = 21.sp),
                )
                Text(
                    text = issueTitle(series, issue),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                ReadingProgress(issue = issue, modifier = Modifier.weight(1f))
                ContinueReadingButton(
                    size = ContinueReadingButtonSizeLarge,
                    iconSize = ContinueReadingButtonIconSizeLarge,
                    onClick = onClick,
                )
            }
        }
    }
}

@Composable
private fun ReadingProgress(
    issue: Issue,
    modifier: Modifier = Modifier,
    isShort: Boolean = false,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trackColor: Color = ProgressIndicatorDefaults.linearTrackColor,
) {
    val page = issue.lastPageRead + 1
    val pageCount = issue.pageCount?.takeIf { it >= page }
    Column(
        modifier = modifier.padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = when {
                pageCount == null -> stringResource(MR.strings.issue_progress, page)
                isShort -> stringResource(MR.strings.issue_progress_of_short, page, pageCount)
                else -> stringResource(MR.strings.issue_progress_of, page, pageCount)
            },
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
        )
        if (pageCount != null) {
            LinearProgressIndicator(
                progress = { page.toFloat() / pageCount },
                modifier = Modifier.fillMaxWidth(),
                trackColor = trackColor,
                drawStopIndicator = {},
            )
        }
    }
}

/** Between the section and the library below it. */
internal val ContinueReadingBottomGap = 20.dp

private val CoverWidth = 124.dp
private val CardWidth = 296.dp
private val CardCoverWidth = 84.dp
