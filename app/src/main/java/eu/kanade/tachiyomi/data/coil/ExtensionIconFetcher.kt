package eu.kanade.tachiyomi.data.coil

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.ColorInt
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.util.ExtensionLoader
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The icon of an installed extension, drawn at [density].
 */
data class InstalledExtensionIcon(
    val pkgName: String,
    val versionCode: Long,
    val density: Int,
)

/**
 * The icon of the installed extension that provides the source with [sourceId].
 */
data class InstalledSourceIcon(val sourceId: Long)

/**
 * The themed icon of the installed extension that provides the source with [sourceId], drawn in [color]. It's the normal
 * icon if the extension has no themed one, or on Android versions without them.
 *
 * @param fill the part of the image's height that the themed icon fills.
 */
data class InstalledSourceSymbol(
    val sourceId: Long,
    @ColorInt val color: Int,
    val fill: Float,
)

class ExtensionIconFetcher(
    private val context: Context,
    private val getPkgName: suspend () -> String?,
    private val density: Int?,
    private val symbol: InstalledSourceSymbol? = null,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val pkgName = getPkgName() ?: error("No installed extension")
        val appInfo = ExtensionLoader.getExtensionPackageInfoFromPkgName(context, pkgName)?.applicationInfo
            ?: error("Extension $pkgName isn't installed")
        val drawable: Drawable = if (density == null) {
            appInfo.loadIcon(context.packageManager)
        } else {
            context.packageManager.getResourcesForApplication(appInfo)
                .getDrawableForDensity(appInfo.icon, density, null)
                ?: error("Extension $pkgName has no icon")
        }
        val symbolBitmap = symbol?.let { drawable.toSymbolBitmap(it.color, it.fill) }
        // Adaptive icons aren't bitmaps, and only bitmaps are kept in the memory cache
        return ImageFetchResult(
            image = (symbolBitmap ?: drawable.toBitmap()).asImage(),
            isSampled = false,
            dataSource = DataSource.DISK,
        )
    }

    class ExtensionFactory(private val context: Context) : Fetcher.Factory<InstalledExtensionIcon> {
        override fun create(data: InstalledExtensionIcon, options: Options, imageLoader: ImageLoader): Fetcher {
            return ExtensionIconFetcher(context, { data.pkgName }, data.density)
        }
    }

    class SourceFactory(
        private val context: Context,
        private val extensionManager: Lazy<ExtensionManager>,
    ) : Fetcher.Factory<InstalledSourceIcon> {
        override fun create(data: InstalledSourceIcon, options: Options, imageLoader: ImageLoader): Fetcher {
            return ExtensionIconFetcher(
                context = context,
                getPkgName = { extensionManager.value.getExtensionPackage(data.sourceId) },
                density = null,
            )
        }
    }

    class SymbolFactory(
        private val context: Context,
        private val extensionManager: Lazy<ExtensionManager>,
    ) : Fetcher.Factory<InstalledSourceSymbol> {
        override fun create(data: InstalledSourceSymbol, options: Options, imageLoader: ImageLoader): Fetcher {
            return ExtensionIconFetcher(
                context = context,
                getPkgName = { extensionManager.value.getExtensionPackage(data.sourceId) },
                density = null,
                symbol = data,
            )
        }
    }
}

private const val SYMBOL_LAYER_SIZE = 256

/**
 * The themed layer of an adaptive icon without the wide margins launchers need, or null if there is none.
 */
private fun Drawable.toSymbolBitmap(@ColorInt color: Int, fill: Float): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    val layer = (this as? AdaptiveIconDrawable)?.monochrome?.mutate() ?: return null
    layer.setTint(color)
    val bitmap = layer.toBitmap(SYMBOL_LAYER_SIZE, SYMBOL_LAYER_SIZE)

    val pixels = IntArray(SYMBOL_LAYER_SIZE * SYMBOL_LAYER_SIZE)
    bitmap.getPixels(pixels, 0, SYMBOL_LAYER_SIZE, 0, 0, SYMBOL_LAYER_SIZE, SYMBOL_LAYER_SIZE)
    val drawn = pixels.indices.filter { pixels[it] ushr 24 != 0 }
    if (drawn.isEmpty()) return null
    val left = drawn.minOf { it % SYMBOL_LAYER_SIZE }
    val right = drawn.maxOf { it % SYMBOL_LAYER_SIZE } + 1
    val top = drawn.first() / SYMBOL_LAYER_SIZE
    val bottom = drawn.last() / SYMBOL_LAYER_SIZE + 1

    val size = (max(right - left, bottom - top) / fill).roundToInt()
    return createBitmap(size, size).applyCanvas {
        drawBitmap(bitmap, (size - left - right) / 2f, (size - top - bottom) / 2f, null)
    }
}

class InstalledExtensionIconKeyer : Keyer<InstalledExtensionIcon> {
    override fun key(data: InstalledExtensionIcon, options: Options): String {
        return "extension;${data.pkgName};${data.versionCode};${data.density}"
    }
}

class InstalledSourceIconKeyer : Keyer<InstalledSourceIcon> {
    override fun key(data: InstalledSourceIcon, options: Options): String {
        return "source;${data.sourceId}"
    }
}

class InstalledSourceSymbolKeyer : Keyer<InstalledSourceSymbol> {
    override fun key(data: InstalledSourceSymbol, options: Options): String {
        return "source-symbol;${data.sourceId};${data.color};${data.fill}"
    }
}
