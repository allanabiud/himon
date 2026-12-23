package app.himon.presentation.more.settings.widget

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import app.himon.domain.ui.model.AppTheme
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.CollectionsBookmark
import app.himon.icons.materialsymbols.rounded.Explore
import app.himon.icons.materialsymbols.rounded.MoreVert
import app.himon.icons.materialsymbols.rounded.Search
import app.himon.icons.materialsymbols.roundedfilled.CheckCircle
import app.himon.icons.materialsymbols.roundedfilled.PlayArrow
import app.himon.presentation.core.components.Badge
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.series.components.SeriesCover
import app.himon.presentation.theme.TachiyomiTheme
import app.himon.util.system.DeviceUtil
import app.himon.util.system.isDynamicColorAvailable

@Composable
internal fun AppThemePreferenceWidget(
    value: AppTheme,
    onItemClick: (AppTheme) -> Unit,
) {
    BasePreferenceWidget(
        subcomponent = {
            AppThemeList(
                value = value,
                onItemClick = onItemClick,
                previewHeight = 250.dp,
                horizontalPadding = PrefsHorizontalPadding,
            )
        },
    )
}

/** Shows every theme as a drawing of the app in its colors. */
@Composable
internal fun AppThemeList(
    value: AppTheme,
    onItemClick: (AppTheme) -> Unit,
    previewHeight: Dp,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appThemes = remember {
        AppTheme.entries
            .filterNot { it.titleRes == null || (it == AppTheme.MONET && !DeviceUtil.isDynamicColorAvailable) }
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (appThemes.indexOf(value) - 1).coerceAtLeast(0),
    )

    LazyRow(
        modifier = modifier.selectableGroup(),
        state = listState,
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(
            items = appThemes,
            key = { it.name },
        ) { appTheme ->
            AppThemeItem(
                appTheme = appTheme,
                selected = appTheme == value,
                previewHeight = previewHeight,
                onClick = {
                    onItemClick(appTheme)
                    (context as? Activity)?.let { ActivityCompat.recreate(it) }
                },
            )
        }
    }
}

@Composable
private fun AppThemeItem(
    appTheme: AppTheme,
    selected: Boolean,
    previewHeight: Dp,
    onClick: () -> Unit,
) {
    val scale = previewHeight / PreviewHeight
    Column(
        modifier = Modifier
            .width(PreviewWidth * scale)
            .clip(RoundedCornerShape(PreviewCornerSize * scale))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        TachiyomiTheme(appTheme = appTheme) {
            AppThemePreview(selected = selected, scale = scale)
        }
        Text(
            text = stringResource(appTheme.titleRes!!),
            modifier = Modifier.fillMaxWidth(),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun AppThemePreview(
    selected: Boolean,
    scale: Float,
) {
    Box(
        modifier = Modifier
            .size(width = PreviewWidth * scale, height = PreviewHeight * scale)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, fontScale = 1f),
        ) {
            Column(
                modifier = Modifier
                    .requiredSize(width = PreviewWidth, height = PreviewHeight)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(PreviewShape)
                    .background(MaterialTheme.colorScheme.background)
                    .border(
                        width = if (selected) 4.dp else 1.5.dp,
                        color = with(MaterialTheme.colorScheme) { if (selected) primary else outlineVariant },
                        shape = PreviewShape,
                    ),
            ) {
                PreviewAppBar(selected = selected)
                PreviewTabs()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreviewCover(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            titleColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            badgeColor = MaterialTheme.colorScheme.secondary,
                            badgeTextColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        PreviewCover(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            titleColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            badgeColor = MaterialTheme.colorScheme.tertiary,
                            badgeTextColor = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    PreviewResumeCard(modifier = Modifier.weight(1f))
                }
                PreviewNavigationBar()
            }
        }
    }
}

@Composable
private fun PreviewAppBar(selected: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(MR.strings.label_library),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onBackground,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleSmall,
        )
        if (selected) {
            PreviewIcon(
                imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                size = 22.dp,
                tint = MaterialTheme.colorScheme.primary,
            )
        } else {
            PreviewIcon(MaterialSymbols.Rounded.Search)
        }
    }
}

@Composable
private fun PreviewTabs() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxHeight()) {
            PreviewLine(color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(44.dp))
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 3.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
        repeat(2) {
            PreviewLine(color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(30.dp))
        }
    }
    HorizontalDivider()
}

@Composable
private fun PreviewCover(
    color: Color,
    titleColor: Color,
    badgeColor: Color,
    badgeTextColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(SeriesCover.Book.ratio)
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(6.dp),
    ) {
        Badge(
            text = "3",
            color = badgeColor,
            textColor = badgeTextColor,
            shape = RoundedCornerShape(4.dp),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PreviewLine(color = titleColor, modifier = Modifier.fillMaxWidth(0.8f))
            PreviewLine(color = titleColor, modifier = Modifier.fillMaxWidth(0.5f))
        }
    }
}

@Composable
private fun PreviewResumeCard(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            PreviewLine(color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(0.9f))
            PreviewLine(color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(0.6f))
        }
        PreviewIcon(
            imageVector = MaterialSymbols.RoundedFilled.PlayArrow,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .padding(6.dp),
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun PreviewNavigationBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PreviewIcon(
            imageVector = MaterialSymbols.Rounded.CollectionsBookmark,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                .padding(horizontal = 12.dp, vertical = 3.dp),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        PreviewIcon(MaterialSymbols.Rounded.Explore)
        PreviewIcon(MaterialSymbols.Rounded.MoreVert)
    }
}

@Composable
private fun PreviewIcon(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        modifier = modifier.size(size),
        tint = tint,
    )
}

/** Stands for a line of text. */
@Composable
private fun PreviewLine(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(5.dp)
            .background(color, CircleShape),
    )
}

private val PreviewWidth = 172.dp
private val PreviewHeight = 300.dp
private val PreviewCornerSize = 20.dp
private val PreviewShape = RoundedCornerShape(PreviewCornerSize)

@PreviewLightDark
@Composable
private fun AppThemePreferenceWidgetPreview() {
    var appTheme by remember { mutableStateOf(AppTheme.DEFAULT) }
    TachiyomiTheme(appTheme = appTheme) {
        Surface {
            AppThemePreferenceWidget(
                value = appTheme,
                onItemClick = { appTheme = it },
            )
        }
    }
}
