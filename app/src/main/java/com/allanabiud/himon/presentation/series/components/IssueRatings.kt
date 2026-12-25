package com.allanabiud.himon.presentation.series.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.Star
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Star
import com.allanabiud.himon.presentation.components.AdaptiveSheet
import com.allanabiud.himon.presentation.core.components.GroupTitle
import com.allanabiud.himon.presentation.core.components.GroupedRows
import com.allanabiud.himon.presentation.core.components.groupedRow
import com.allanabiud.himon.presentation.core.components.material.padding
import com.allanabiud.himon.presentation.core.i18n.stringResource
import com.allanabiud.himon.presentation.core.util.clickableNoIndication
import com.allanabiud.himon.presentation.util.formatIssueNumber
import kotlin.math.roundToInt

private const val MAX_RATING = 5

/** The average of the issues that have a rating, or 0 if none do. */
internal fun List<Issue>.averageRating(): Double =
    map { it.rating }.filter { it > 0 }.average().takeUnless { it.isNaN() } ?: 0.0

@Composable
internal fun AverageRating(
    rating: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = if (rating > 0) {
        stringResource(MR.strings.rating_description, formatIssueNumber((rating * 10).roundToInt() / 10.0))
    } else {
        stringResource(MR.strings.rating_none)
    }
    Row(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .clickableNoIndication(onClick = onClick),
    ) {
        repeat(MAX_RATING) { StarIcon(isFilled = it < rating.roundToInt(), size = 20.dp) }
    }
}

/**
 * Rates issues one by one. Choosing the rating an issue already has removes it.
 */
@Composable
internal fun IssueRatingsSheet(
    issues: List<Issue>,
    onRate: (Issue, rating: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
            item {
                GroupTitle(
                    text = stringResource(MR.strings.rating_title),
                    modifier = Modifier.padding(horizontal = GroupedRows.SidePadding),
                )
            }
            itemsIndexed(issues, key = { _, issue -> issue.id }) { index, issue ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .groupedRow(index, issues.size)
                        .heightIn(min = GroupedRows.MinHeight)
                        .padding(start = MaterialTheme.padding.medium, end = MaterialTheme.padding.extraSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = issue.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                    )
                    StarButtons(rating = issue.rating, onRate = { onRate(issue, it) })
                }
            }
        }
    }
}

@Composable
private fun StarButtons(rating: Int, onRate: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.End) {
        (1..MAX_RATING).forEach { value ->
            val label = if (value == rating) {
                stringResource(MR.strings.action_remove_rating)
            } else {
                stringResource(MR.strings.action_rate, value)
            }
            IconButton(
                onClick = { onRate(if (value == rating) 0 else value) },
                modifier = Modifier.size(40.dp),
            ) {
                StarIcon(isFilled = value <= rating, size = 24.dp, contentDescription = label)
            }
        }
    }
}

@Composable
private fun StarIcon(isFilled: Boolean, size: Dp, contentDescription: String? = null) {
    Icon(
        imageVector = if (isFilled) MaterialSymbols.RoundedFilled.Star else MaterialSymbols.Rounded.Star,
        contentDescription = contentDescription,
        modifier = Modifier.size(size),
        tint = if (isFilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
