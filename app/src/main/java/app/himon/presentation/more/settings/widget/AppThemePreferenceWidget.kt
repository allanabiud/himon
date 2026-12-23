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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import app.himon.domain.ui.model.AppTheme
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.Check
import app.himon.icons.materialsymbols.rounded.CollectionsBookmark
import app.himon.icons.materialsymbols.rounded.Explore
import app.himon.icons.materialsymbols.rounded.FilterList
import app.himon.icons.materialsymbols.rounded.MoreVert
import app.himon.icons.materialsymbols.rounded.Search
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
            AppThemePreview(
                height = 260.dp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = MaterialTheme.padding.medium),
            )
            AppThemeSwatches(
                value = value,
                onItemClick = onItemClick,
                horizontalPadding = PrefsHorizontalPadding,
            )
        },
    )
}

/** Shows every theme as a circle of its main colors, below the name of the selected one. */
@Composable
internal fun AppThemeSwatches(
    value: AppTheme,
    onItemClick: (AppTheme) -> Unit,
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

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Text(
            text = value.titleRes?.let { stringResource(it) }.orEmpty(),
            modifier = Modifier.padding(horizontal = horizontalPadding),
            style = MaterialTheme.typography.titleSmall,
        )
        LazyRow(
            modifier = Modifier.selectableGroup(),
            state = listState,
            // The selection ring is wider than the circle it surrounds
            contentPadding = PaddingValues(horizontal = horizontalPadding - SwatchRingGap),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            items(
                items = appThemes,
                key = { it.name },
            ) { appTheme ->
                AppThemeSwatch(
                    appTheme = appTheme,
                    selected = appTheme == value,
                    onClick = {
                        onItemClick(appTheme)
                        (context as? Activity)?.let { ActivityCompat.recreate(it) }
                    },
                )
            }
        }
    }
}

@Composable
private fun AppThemeSwatch(
    appTheme: AppTheme,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val name = stringResource(appTheme.titleRes!!)
    TachiyomiTheme(appTheme = appTheme) {
        val start = MaterialTheme.colorScheme.primary
        val end = MaterialTheme.colorScheme.tertiary
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = name }
                .then(if (selected) Modifier.border(2.5.dp, start, CircleShape) else Modifier)
                .padding(SwatchRingGap)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(start)
                    drawRect(end, topLeft = Offset(size.width / 2, 0f))
                },
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .padding(2.dp)
                        .size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** A drawing of the library in the current theme. */
@Composable
internal fun AppThemePreview(
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val scale = height / PreviewHeight
    Box(
        modifier = modifier
            .size(width = PreviewWidth * scale, height = height)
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
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, PreviewShape),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(MR.strings.label_library),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    PreviewIcon(MaterialSymbols.Rounded.Search)
                    PreviewIcon(MaterialSymbols.Rounded.FilterList)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PreviewCovers.chunked(2).forEach { covers ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            covers.forEach { (color, unread) ->
                                PreviewCover(color = color, unread = unread, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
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
        }
    }
}

@Composable
private fun PreviewIcon(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        modifier = modifier.size(16.dp),
        tint = tint,
    )
}

@Composable
private fun PreviewCover(
    color: Color,
    unread: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(SeriesCover.Book.ratio)
            .clip(RoundedCornerShape(6.dp))
            .background(color),
    ) {
        if (unread > 0) {
            Badge(
                text = unread.toString(),
                modifier = Modifier.padding(4.dp),
                shape = RoundedCornerShape(4.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.3f))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(5.dp)
                    .background(Color.White, CircleShape),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(5.dp)
                    .background(Color.White.copy(alpha = 0.7f), CircleShape),
            )
        }
    }
}

private val SwatchRingGap = 6.dp
private val PreviewWidth = 172.dp
private val PreviewHeight = 300.dp
private val PreviewShape = RoundedCornerShape(20.dp)

private val PreviewCovers = listOf(
    Color(0xFFC8453B) to 2,
    Color(0xFFE0A030) to 3,
    Color(0xFF3E8E7E) to 4,
    Color(0xFF5B6FC0) to 0,
)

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
