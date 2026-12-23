package app.himon.presentation.more.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.util.secondaryItemAlpha
import java.text.NumberFormat

@Composable
internal fun StatsTile(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    valueStyle: TextStyle = MaterialTheme.typography.titleLarge,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColorFor(containerColor),
    ) {
        Row(
            modifier = Modifier.padding(MaterialTheme.padding.medium),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Column {
                Text(
                    text = value,
                    fontWeight = FontWeight.Bold,
                    style = valueStyle,
                )
                Text(
                    text = label,
                    modifier = Modifier.secondaryItemAlpha(),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Shows how much of [total] is covered by [count]. */
@Composable
internal fun StatsProgress(
    label: String,
    count: Int,
    total: Int,
) {
    Column(modifier = Modifier.padding(bottom = MaterialTheme.padding.small)) {
        StatsRow(label = label, value = "${formatCount(count)} / ${formatCount(total)}")
        LinearProgressIndicator(
            progress = { if (total > 0) count / total.toFloat() else 0f },
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            drawStopIndicator = {},
        )
    }
}

@Composable
internal fun StatsRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = MaterialTheme.padding.small),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

internal fun formatCount(count: Int): String = NumberFormat.getIntegerInstance().format(count)
