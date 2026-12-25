package com.allanabiud.himon.presentation.browse.components

import android.util.DisplayMetrics
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.allanabiud.himon.R
import com.allanabiud.himon.data.coil.InstalledExtensionIcon
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.extension.model.Extension
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Dangerous
import com.allanabiud.himon.icons.materialsymbols.roundedfilled.Warning
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.presentation.components.SourceSymbol
import com.allanabiud.himon.presentation.components.imageVector
import com.allanabiud.himon.presentation.util.rememberResourceBitmapPainter

private val defaultModifier = Modifier
    .height(40.dp)
    .aspectRatio(1f)

/** The source's icon in a single color, or as it is if its extension has no themed one. */
@Composable
fun SourceIcon(
    source: Source,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    Box(
        modifier = modifier
            .then(defaultModifier)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            source.isStub -> Icon(
                imageVector = MaterialSymbols.RoundedFilled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            source.isLocal() -> Icon(
                imageVector = source.localIcon.imageVector,
                contentDescription = null,
                tint = color,
            )
            else -> SourceSymbol(
                sourceId = source.id,
                color = color,
                fill = SYMBOL_FILL,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** As much as Material symbols fill of their own size. */
private const val SYMBOL_FILL = 20 / 24f

@Composable
fun ExtensionIcon(
    extension: Extension,
    modifier: Modifier = Modifier,
    density: Int = DisplayMetrics.DENSITY_DEFAULT,
) {
    when (extension) {
        is Extension.Available -> {
            AsyncImage(
                model = extension.iconUrl,
                contentDescription = null,
                placeholder = ColorPainter(Color(0x1F888888)),
                error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
                modifier = modifier
                    .clip(MaterialTheme.shapes.extraSmall),
            )
        }
        is Extension.Loaded -> {
            val defaultIcon = painterResource(R.mipmap.ic_default_source)
            AsyncImage(
                model = InstalledExtensionIcon(extension.pkgName, extension.versionCode, density),
                contentDescription = null,
                placeholder = defaultIcon,
                error = defaultIcon,
                modifier = modifier,
            )
        }
        is Extension.NotLoaded -> Image(
            imageVector = MaterialSymbols.RoundedFilled.Dangerous,
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.error),
            modifier = modifier.then(defaultModifier),
        )
    }
}
