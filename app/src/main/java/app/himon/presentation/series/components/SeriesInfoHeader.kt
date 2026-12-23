package app.himon.presentation.series.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.himon.R
import app.himon.di.appGraph
import app.himon.domain.series.model.Creator
import app.himon.domain.series.model.Series
import app.himon.domain.series.model.SeriesStatus
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.AttachMoney
import app.himon.icons.materialsymbols.rounded.Check
import app.himon.icons.materialsymbols.rounded.Close
import app.himon.icons.materialsymbols.rounded.DoneAll
import app.himon.icons.materialsymbols.rounded.EditNote
import app.himon.icons.materialsymbols.rounded.Favorite
import app.himon.icons.materialsymbols.rounded.Folder
import app.himon.icons.materialsymbols.rounded.Public
import app.himon.icons.materialsymbols.rounded.Schedule
import app.himon.icons.materialsymbols.roundedfilled.Favorite
import app.himon.icons.materialsymbols.roundedfilled.Pause
import app.himon.icons.materialsymbols.roundedfilled.Warning
import app.himon.local.isLocal
import app.himon.presentation.components.DropdownMenu
import app.himon.presentation.components.SourceSymbol
import app.himon.presentation.core.components.material.DISABLED_ALPHA
import app.himon.presentation.core.components.material.TextButton
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.i18n.pluralStringResource
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.clickableNoIndication
import app.himon.presentation.core.util.secondaryItemAlpha
import app.himon.source.Source
import app.himon.util.system.copyToClipboard
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.findChildOfType
import kotlin.math.roundToInt

@Composable
fun SeriesInfoBox(
    isTabletUi: Boolean,
    appBarPadding: Dp,
    series: Series,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    issueCount: Int,
    unreadCount: Int,
    averageRating: Double?,
    onRatingClick: () -> Unit,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // Backdrop
        val backdropGradientColors = listOf(
            Color.Transparent,
            MaterialTheme.colorScheme.background,
        )
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(series)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(colors = backdropGradientColors),
                    )
                }
                .blur(4.dp)
                .alpha(0.2f),
        )

        // Series & source info
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            if (!isTabletUi) {
                SeriesAndSourceTitlesSmall(
                    appBarPadding = appBarPadding,
                    series = series,
                    source = source,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    issueCount = issueCount,
                    unreadCount = unreadCount,
                    averageRating = averageRating,
                    onRatingClick = onRatingClick,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            } else {
                SeriesAndSourceTitlesLarge(
                    appBarPadding = appBarPadding,
                    series = series,
                    source = source,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    issueCount = issueCount,
                    unreadCount = unreadCount,
                    averageRating = averageRating,
                    onRatingClick = onRatingClick,
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                )
            }
        }
    }
}

@Composable
fun SeriesActionRow(
    favorite: Boolean,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    onEditNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaultActionButtonColor = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)

    Row(modifier = modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp)) {
        SeriesActionButton(
            title = if (favorite) {
                stringResource(MR.strings.in_library)
            } else {
                stringResource(MR.strings.add_to_library)
            },
            icon = if (favorite) MaterialSymbols.RoundedFilled.Favorite else MaterialSymbols.Rounded.Favorite,
            color = if (favorite) MaterialTheme.colorScheme.primary else defaultActionButtonColor,
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
        )
        SeriesActionButton(
            title = stringResource(MR.strings.action_notes),
            icon = MaterialSymbols.Rounded.EditNote,
            color = defaultActionButtonColor,
            onClick = onEditNotes,
        )
        if (onWebViewClicked != null) {
            SeriesActionButton(
                title = stringResource(MR.strings.action_web_view),
                icon = MaterialSymbols.Rounded.Public,
                color = defaultActionButtonColor,
                onClick = onWebViewClicked,
                onLongClick = onWebViewLongClicked,
            )
        }
    }
}

@Composable
fun ExpandableSeriesDescription(
    defaultExpandState: Boolean,
    description: String?,
    creators: List<Creator>,
    characters: List<String>,
    teams: List<String>,
    tagsProvider: () -> List<String>?,
    notes: String,
    onNameSearch: (String) -> Unit,
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,
    onEditNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        val (expanded, onExpanded) = rememberSaveable {
            mutableStateOf(defaultExpandState)
        }
        val desc =
            description.takeIf { !it.isNullOrBlank() } ?: stringResource(MR.strings.description_placeholder)

        SeriesSummary(
            description = desc,
            expanded = expanded,
            notes = notes,
            onEditNotesClicked = onEditNotes,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickableNoIndication { onExpanded(!expanded) },
        ) {
            SeriesPeople(
                creators = creators,
                characters = characters,
                teams = teams,
                onClick = onNameSearch,
            )
        }
        val tags = tagsProvider()
        if (!tags.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .padding(vertical = 12.dp)
                    .animateContentSize(animationSpec = spring())
                    .fillMaxWidth(),
            ) {
                var showMenu by remember { mutableStateOf(false) }
                var tagSelected by remember { mutableStateOf("") }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_search)) },
                        onClick = {
                            onTagSearch(tagSelected)
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(MR.strings.action_copy_to_clipboard)) },
                        onClick = {
                            onCopyTagToClipboard(tagSelected)
                            showMenu = false
                        },
                    )
                }
                if (expanded) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                    ) {
                        tags.forEach {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.medium),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                    ) {
                        items(items = tags) {
                            TagsChip(
                                modifier = DefaultTagChipModifier,
                                text = it,
                                onClick = {
                                    tagSelected = it
                                    showMenu = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesAndSourceTitlesLarge(
    appBarPadding: Dp,
    series: Series,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    issueCount: Int,
    unreadCount: Int,
    averageRating: Double?,
    onRatingClick: () -> Unit,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SeriesCover.Book(
            modifier = Modifier.fillMaxWidth(0.65f),
            data = ImageRequest.Builder(LocalContext.current)
                .data(series)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(MR.strings.series_cover),
            onClick = onCoverClick,
        )
        Spacer(modifier = Modifier.height(16.dp))
        SeriesContentInfo(
            series = series,
            source = source,
            sourceName = sourceName,
            isStubSource = isStubSource,
            issueCount = issueCount,
            unreadCount = unreadCount,
            averageRating = averageRating,
            onRatingClick = onRatingClick,
            doSearch = doSearch,
            horizontalAlignment = Alignment.CenterHorizontally,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SeriesAndSourceTitlesSmall(
    appBarPadding: Dp,
    series: Series,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    issueCount: Int,
    unreadCount: Int,
    averageRating: Double?,
    onRatingClick: () -> Unit,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeriesCover.Book(
            modifier = Modifier
                .sizeIn(maxWidth = 112.dp)
                .align(Alignment.Top),
            data = ImageRequest.Builder(LocalContext.current)
                .data(series)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(MR.strings.series_cover),
            onClick = onCoverClick,
        )
        SeriesContentInfo(
            series = series,
            source = source,
            sourceName = sourceName,
            isStubSource = isStubSource,
            issueCount = issueCount,
            unreadCount = unreadCount,
            averageRating = averageRating,
            onRatingClick = onRatingClick,
            doSearch = doSearch,
        )
    }
}

@Composable
private fun SeriesContentInfo(
    series: Series,
    source: Source,
    sourceName: String,
    isStubSource: Boolean,
    issueCount: Int,
    unreadCount: Int,
    averageRating: Double?,
    onRatingClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    textAlign: TextAlign? = LocalTextStyle.current.textAlign,
) {
    val context = LocalContext.current
    val title = series.title
    // A long title takes the place of the issue count, so the text stays as high as the cover
    var titleLines by remember(title) { mutableIntStateOf(LONG_TITLE_LINES) }
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        horizontalAlignment = horizontalAlignment,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            horizontalAlignment = horizontalAlignment,
        ) {
            Text(
                text = title.ifBlank { stringResource(MR.strings.unknown_title) },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.clickableNoIndication(
                    onLongClick = {
                        if (title.isNotBlank()) {
                            context.copyToClipboard(
                                title,
                                title,
                            )
                        }
                    },
                    onClick = { if (title.isNotBlank()) doSearch(title, true) },
                ),
                textAlign = textAlign,
                onTextLayout = { titleLines = it.lineCount },
            )

            val published = listOfNotNull(series.publisher, series.startYear?.toString()).joinToString(" • ")
            if (published.isNotEmpty()) {
                Text(
                    text = published,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.secondaryItemAlpha(),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    textAlign = textAlign,
                )
            }
        }

        if (issueCount > 0 && titleLines < LONG_TITLE_LINES) {
            Text(
                text = listOfNotNull(
                    pluralStringResource(MR.plurals.series_num_issues, count = issueCount, issueCount),
                    pluralStringResource(MR.plurals.series_num_unread, count = unreadCount, unreadCount)
                        .takeIf { unreadCount > 0 },
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.secondaryItemAlpha(),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                textAlign = textAlign,
            )
        }

        if (averageRating != null) {
            AverageRating(rating = averageRating, onClick = onRatingClick)
        }

        Row(
            modifier = Modifier.secondaryItemAlpha(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val statusIcon = when (series.status) {
                SeriesStatus.ONGOING -> MaterialSymbols.Rounded.Schedule
                SeriesStatus.COMPLETED -> MaterialSymbols.Rounded.DoneAll
                SeriesStatus.LICENSED -> MaterialSymbols.Rounded.AttachMoney
                SeriesStatus.PUBLISHING_FINISHED -> MaterialSymbols.Rounded.Check
                SeriesStatus.CANCELLED -> MaterialSymbols.Rounded.Close
                SeriesStatus.ON_HIATUS -> MaterialSymbols.RoundedFilled.Pause
                else -> null
            }
            if (statusIcon != null) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = MaterialTheme.padding.small)
                        .size(16.dp),
                )
            }
            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                val statusText = when (series.status) {
                    SeriesStatus.ONGOING -> stringResource(MR.strings.ongoing)
                    SeriesStatus.COMPLETED -> stringResource(MR.strings.completed)
                    SeriesStatus.LICENSED -> stringResource(MR.strings.licensed)
                    SeriesStatus.PUBLISHING_FINISHED -> stringResource(MR.strings.publishing_finished)
                    SeriesStatus.CANCELLED -> stringResource(MR.strings.cancelled)
                    SeriesStatus.ON_HIATUS -> stringResource(MR.strings.on_hiatus)
                    else -> null
                }
                if (statusText != null) {
                    Text(
                        text = statusText,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                    )
                    DotSeparatorText()
                }
                if (isStubSource) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Warning,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = MaterialTheme.padding.small)
                            .size(16.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                } else {
                    SourceIcon(source)
                }
                Text(
                    text = sourceName,
                    modifier = Modifier.clickableNoIndication {
                        doSearch(source.query(), false)
                    },
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            }
        }
    }
}

private const val LONG_TITLE_LINES = 3

@Composable
private fun SourceIcon(source: Source) {
    val modifier = Modifier
        .padding(end = MaterialTheme.padding.small)
        .size(16.dp)
    if (source.isLocal()) {
        Icon(imageVector = MaterialSymbols.Rounded.Folder, contentDescription = null, modifier = modifier)
    } else {
        SourceSymbol(
            sourceId = source.id,
            color = LocalContentColor.current,
            fill = SOURCE_ICON_FILL,
            modifier = modifier,
        )
    }
}

/** As much as Material symbols fill of their own size. */
private const val SOURCE_ICON_FILL = 20 / 24f

private fun Source.query(): String = """src:"$name" lang:$language""".takeIf { name.isNotBlank() } ?: "srcid:$id"

@Composable
private fun descriptionAnnotator(loadImages: Boolean, linkStyle: SpanStyle) = remember(loadImages, linkStyle) {
    markdownAnnotator(
        annotate = { content, child ->
            if (!loadImages && child.type == MarkdownElementTypes.IMAGE) {
                val inlineLink = child.findChildOfType(MarkdownElementTypes.INLINE_LINK)

                val url = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_DESTINATION)
                    ?.getUnescapedTextInNode(content)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.AUTOLINK)
                        ?.findChildOfType(MarkdownTokenTypes.AUTOLINK)
                        ?.getUnescapedTextInNode(content)
                    ?: return@markdownAnnotator false

                val textNode = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TITLE)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TEXT)
                val altText = textNode?.findChildOfType(MarkdownTokenTypes.TEXT)
                    ?.getUnescapedTextInNode(content).orEmpty()

                withLink(LinkAnnotation.Url(url = url)) {
                    pushStyle(linkStyle)
                    appendInlineContent(MARKDOWN_INLINE_IMAGE_TAG)
                    append(altText)
                    pop()
                }

                return@markdownAnnotator true
            }

            if (child.type in DISALLOWED_MARKDOWN_TYPES) {
                append(content.substring(child.startOffset, child.endOffset))
                return@markdownAnnotator true
            }

            false
        },
        config = markdownAnnotatorConfig(
            eolAsNewLine = true,
        ),
    )
}

@Composable
private fun SeriesSummary(
    description: String,
    notes: String,
    expanded: Boolean,
    onEditNotesClicked: () -> Unit,
    modifier: Modifier = Modifier,
    expandedContent: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember { context.appGraph.uiPreferences }
    val loadImages = remember { preferences.imagesInDescription.get() }
    val animProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        label = "summary",
    )
    // Left out when collapsed, as it would show below a short description
    val showExpandedContent by remember { derivedStateOf { animProgress > 0f } }
    var infoHeight by remember { mutableIntStateOf(0) }
    Layout(
        modifier = modifier.clipToBounds(),
        contents = listOf(
            {
                Text(
                    // Shows at least 4 lines if no notes, the last of them faded
                    // when there are notes show 6
                    text = if (notes.isBlank()) "\n\n\n" else "\n\n\n\n\n",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            {
                Column(
                    modifier = Modifier.onSizeChanged { size ->
                        infoHeight = size.height
                    },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SeriesNotesSection(
                            content = notes,
                            expanded = expanded,
                            onEditNotes = onEditNotesClicked,
                        )
                        SelectionContainer {
                            MarkdownRender(
                                content = description,
                                modifier = Modifier.secondaryItemAlpha(),
                                annotator = descriptionAnnotator(
                                    loadImages = loadImages,
                                    linkStyle = getMarkdownLinkStyle().toSpanStyle(),
                                ),
                                loadImages = loadImages,
                            )
                        }
                    }
                    if (showExpandedContent) expandedContent()
                }
            },
            {
                val colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                Box(
                    modifier = Modifier.background(Brush.verticalGradient(colors = colors)),
                    contentAlignment = Alignment.Center,
                ) {
                    val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_caret_flip)
                    Icon(
                        painter = rememberAnimatedVectorPainter(image, !expanded),
                        contentDescription = stringResource(
                            if (expanded) MR.strings.series_info_collapse else MR.strings.series_info_expand,
                        ),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.background(Brush.radialGradient(colors = colors.asReversed())),
                    )
                }
            },
        ),
    ) { (shrunk, actual, scrim), constraints ->
        val shrunkHeight = shrunk.single()
            .measure(constraints)
            .height
        val heightDelta = infoHeight - shrunkHeight
        val scrimHeight = 24.dp.roundToPx()

        val actualPlaceable = actual.single()
            .measure(constraints)
        val scrimPlaceable = scrim.single()
            .measure(Constraints.fixed(width = constraints.maxWidth, height = scrimHeight))

        val currentHeight = shrunkHeight + ((heightDelta + scrimHeight) * animProgress).roundToInt()
        layout(constraints.maxWidth, currentHeight) {
            actualPlaceable.place(0, 0)

            val scrimY = currentHeight - scrimHeight
            scrimPlaceable.place(0, scrimY)
        }
    }
}

private val DefaultTagChipModifier = Modifier.padding(vertical = 4.dp)

@Composable
internal fun TagsChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        SuggestionChip(
            modifier = modifier,
            onClick = onClick,
            label = { Text(text = text, style = MaterialTheme.typography.bodySmall) },
        )
    }
}

@Composable
private fun RowScope.SeriesActionButton(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        onLongClick = onLongClick,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = color,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
