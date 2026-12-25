package com.allanabiud.himon.data.download

import android.content.Context
import android.util.AtomicFile
import androidx.core.net.toUri
import androidx.core.util.writeBytes
import com.allanabiud.himon.core.common.storage.extension
import com.allanabiud.himon.core.common.storage.nameWithoutExtension
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.storage.service.StorageManager
import com.allanabiud.himon.source.Source
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Contextual
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.protobuf.ProtoBuf
import logcat.LogPriority
import java.io.File
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/**
 * Cache where we dump the downloads directory from the filesystem. This class is needed because
 * directory checking is expensive and it slows down the app. The cache is invalidated by the time
 * defined in [renewInterval] as we don't have any control over the filesystem and the user can
 * delete the folders at any time without the app noticing.
 */
@Inject
@SingleIn(AppScope::class)
class DownloadCache(
    @AppCoroutineScope private val scope: CoroutineScope,
    private val context: Context,
    private val provider: DownloadProvider,
    private val sourceManager: SourceManager,
    private val storageManager: StorageManager,
) {

    private val _changes: Channel<Unit> = Channel(Channel.UNLIMITED)
    val changes = _changes.receiveAsFlow()
        .onStart { emit(Unit) }
        .shareIn(scope, SharingStarted.Lazily, 1)

    /**
     * The interval after which this cache should be invalidated. 1 hour shouldn't cause major
     * issues, as the cache is only used for UI feedback.
     */
    private val renewInterval = 1.hours.inWholeMilliseconds

    /**
     * The last time the cache was refreshed.
     */
    private var lastRenew = 0L
    private var renewalJob: Job? = null
    private val initJob: Job

    private val _isInitializing = MutableStateFlow(false)
    val isInitializing = _isInitializing
        .debounce(1.seconds) // Don't notify if it finishes quickly enough
        .stateIn(scope, SharingStarted.WhileSubscribed(), false)

    private val diskCacheFile: AtomicFile
        get() = AtomicFile(File(context.cacheDir, "dl_index_cache_v3"))

    private val protoBuf = ProtoBuf {
        serializersModule = SerializersModule {
            // Registered as non-null, but decodes an unresolvable uri to null so only that dir is dropped
            @Suppress("UNCHECKED_CAST")
            contextual(UniFile::class, UniFileAsStringSerializer(context) as KSerializer<UniFile>)
        }
    }

    private val rootDownloadsDirMutex = Mutex()

    @Volatile
    private var rootDownloadsDir = RootDirectory(null)

    init {
        // Attempt to read cache file
        initJob = scope.launch(Dispatchers.IO) {
            rootDownloadsDirMutex.withLock {
                try {
                    if (diskCacheFile.baseFile.exists()) {
                        val diskCache = diskCacheFile.openRead().use {
                            protoBuf.decodeFromByteArray<RootDirectory>(it.readBytes())
                        }
                        rootDownloadsDir = diskCache
                        lastRenew = System.currentTimeMillis()
                    }
                } catch (e: Throwable) {
                    logcat(LogPriority.ERROR, e) { "Failed to initialize from disk cache" }
                    diskCacheFile.delete()
                }
            }
        }

        storageManager.changes
            .onEach { invalidateCache() }
            .launchIn(scope)
    }

    /**
     * Returns the ids of the downloaded issues among the given issues of one series.
     *
     * @param issues the issues to query, all of the same series.
     * @param seriesTitle the title of the series to query.
     * @param sourceId the id of the source of the issues.
     */
    fun getDownloadedIssueIds(issues: List<Issue>, seriesTitle: String, sourceId: Long): Set<Long> {
        renewCache()

        val seriesDir = rootDownloadsDir.sourceDirs[sourceId]?.seriesDirs?.get(provider.getSeriesDirName(seriesTitle))
        if (seriesDir == null || seriesDir.issueDirs.isEmpty()) return emptySet()

        return issues
            .filter { issue ->
                provider.getValidIssueDirNames(issue.name, issue.scanlator, issue.url)
                    .any { it in seriesDir.issueDirs }
            }
            .mapTo(HashSet()) { it.id }
    }

    /**
     * Returns true if the issue is downloaded.
     *
     * @param issueName the name of the issue to query.
     * @param issueScanlator scanlator of the issue to query
     * @param issueUrl the url of the issue to query
     * @param seriesTitle the title of the series to query.
     * @param sourceId the id of the source of the issue.
     */
    fun isIssueDownloaded(
        issueName: String,
        issueScanlator: String?,
        issueUrl: String,
        seriesTitle: String,
        sourceId: Long,
    ): Boolean {
        renewCache()

        val sourceDir = rootDownloadsDir.sourceDirs[sourceId]
        if (sourceDir != null) {
            val seriesDir = sourceDir.seriesDirs[provider.getSeriesDirName(seriesTitle)]
            if (seriesDir != null) {
                return provider.getValidIssueDirNames(
                    issueName,
                    issueScanlator,
                    issueUrl,
                ).any { it in seriesDir.issueDirs }
            }
        }
        return false
    }

    /**
     * Returns the amount of downloaded issues.
     */
    fun getTotalDownloadCount(): Int {
        renewCache()

        // The disk index stores a folder shared by several ids once per id
        return rootDownloadsDir.sourceDirs.values.distinctBy { it.dir?.uri }.sumOf { sourceDir ->
            sourceDir.seriesDirs.values.sumOf { seriesDir ->
                seriesDir.issueDirs.size
            }
        }
    }

    /**
     * Returns the amount of downloaded issues for a series.
     *
     * @param series the series to check.
     */
    fun getDownloadCount(series: Series): Int {
        renewCache()

        val sourceDir = rootDownloadsDir.sourceDirs[series.source]
        if (sourceDir != null) {
            val seriesDir = sourceDir.seriesDirs[provider.getSeriesDirName(series.title)]
            if (seriesDir != null) {
                return seriesDir.issueDirs.size
            }
        }
        return 0
    }

    /**
     * Returns the amount of downloaded issues for each of the given series, keyed by series id.
     *
     * @param series the series to check.
     */
    fun getDownloadCounts(series: List<Series>): Map<Long, Int> {
        renewCache()

        val sourceDirs = rootDownloadsDir.sourceDirs
        return series.associate {
            val seriesDirs = sourceDirs[it.source]?.seriesDirs
            // Building the directory name is the costly part, so it's skipped for sources without downloads
            val seriesDir = if (seriesDirs.isNullOrEmpty()) {
                null
            } else {
                seriesDirs[provider.getSeriesDirName(it.title)]
            }
            it.id to (seriesDir?.issueDirs?.size ?: 0)
        }
    }

    /**
     * Adds an issue that has just been download to this cache.
     *
     * @param issueDirName the downloaded issue's directory name.
     * @param seriesUniFile the directory of the series.
     * @param series the series of the issue.
     */
    suspend fun addIssue(issueDirName: String, seriesUniFile: UniFile, series: Series) {
        rootDownloadsDirMutex.withLock {
            // Retrieve the cached source directory or cache a new one
            var sourceDir = rootDownloadsDir.sourceDirs[series.source]
            if (sourceDir == null) {
                val source = sourceManager.get(series.source) ?: return
                val sourceUniFile = provider.findSourceDir(source) ?: return
                sourceDir = SourceDirectory(sourceUniFile)
                rootDownloadsDir.sourceDirs += series.source to sourceDir
            }

            // Retrieve the cached series directory or cache a new one
            val seriesDirName = provider.getSeriesDirName(series.title)
            var seriesDir = sourceDir.seriesDirs[seriesDirName]
            if (seriesDir == null) {
                seriesDir = SeriesDirectory(seriesUniFile)
                sourceDir.seriesDirs += seriesDirName to seriesDir
            }

            // Save the issue directory
            seriesDir.issueDirs += issueDirName
        }

        notifyChanges()
    }

    /**
     * Removes an issue that has been deleted from this cache.
     *
     * @param issue the issue to remove.
     * @param series the series of the issue.
     */
    suspend fun removeIssue(issue: Issue, series: Series) {
        rootDownloadsDirMutex.withLock {
            val sourceDir = rootDownloadsDir.sourceDirs[series.source] ?: return
            val seriesDir = sourceDir.seriesDirs[provider.getSeriesDirName(series.title)] ?: return
            seriesDir.issueDirs -=
                provider.getValidIssueDirNames(issue.name, issue.scanlator, issue.url).toSet()
        }

        notifyChanges()
    }

    /**
     * Removes a list of issues that have been deleted from this cache.
     *
     * @param issues the list of issue to remove.
     * @param series the series of the issue.
     */
    suspend fun removeIssues(issues: List<Issue>, series: Series) {
        rootDownloadsDirMutex.withLock {
            val sourceDir = rootDownloadsDir.sourceDirs[series.source] ?: return
            val seriesDir = sourceDir.seriesDirs[provider.getSeriesDirName(series.title)] ?: return
            seriesDir.issueDirs -= issues
                .flatMap { provider.getValidIssueDirNames(it.name, it.scanlator, it.url) }
                .toSet()
        }

        notifyChanges()
    }

    /**
     * Removes a series that has been deleted from this cache.
     *
     * @param series the series to remove.
     */
    suspend fun removeSeries(series: Series) {
        rootDownloadsDirMutex.withLock {
            val sourceDir = rootDownloadsDir.sourceDirs[series.source] ?: return
            val seriesDirName = provider.getSeriesDirName(series.title)
            if (sourceDir.seriesDirs.containsKey(seriesDirName)) {
                sourceDir.seriesDirs -= seriesDirName
            }
        }

        notifyChanges()
    }

    /**
     * Renames a series in this cache.
     *
     * @param series the series being renamed.
     * @param seriesUniFile the series' new directory.
     * @param newTitle the series' new title.
     */
    suspend fun renameSeries(series: Series, seriesUniFile: UniFile, newTitle: String) {
        rootDownloadsDirMutex.withLock {
            val sourceDir = rootDownloadsDir.sourceDirs[series.source] ?: return
            val oldSeriesDirName = provider.getSeriesDirName(series.title)
            var oldIssueDirs: Set<String>? = null
            // Save the old name's cached issue dirs
            if (sourceDir.seriesDirs.containsKey(oldSeriesDirName)) {
                oldIssueDirs = sourceDir.seriesDirs[oldSeriesDirName]?.issueDirs
                sourceDir.seriesDirs -= oldSeriesDirName
            }

            // Retrieve/create the cached series directory for new name
            val newSeriesDirName = provider.getSeriesDirName(newTitle)
            var seriesDir = sourceDir.seriesDirs[newSeriesDirName]
            if (seriesDir == null) {
                seriesDir = SeriesDirectory(seriesUniFile)
                sourceDir.seriesDirs += newSeriesDirName to seriesDir
            }

            // Add the old issues to new name's cache
            if (!oldIssueDirs.isNullOrEmpty()) {
                seriesDir.issueDirs += oldIssueDirs
            }
        }

        notifyChanges()
    }

    suspend fun removeSource(source: Source) {
        rootDownloadsDirMutex.withLock {
            rootDownloadsDir.sourceDirs -= source.id
        }

        notifyChanges()
    }

    fun invalidateCache() {
        lastRenew = 0L
        renewalJob?.cancel()
        renewCache(deleteDiskCache = true)
    }

    /**
     * Renews the downloads cache.
     */
    private fun renewCache(deleteDiskCache: Boolean = false) {
        // Avoid renewing cache if in the process nor too often
        if (lastRenew + renewInterval >= System.currentTimeMillis() || renewalJob?.isActive == true) {
            return
        }

        renewalJob = scope.launch(Dispatchers.IO) {
            // The disk index is older than this scan and would replace it if read afterwards
            initJob.join()
            if (deleteDiskCache) diskCacheFile.delete()

            if (lastRenew == 0L) {
                _isInitializing.emit(true)
            }

            // Try to wait until extensions and sources have loaded
            var sources = emptyList<Source>()
            withTimeoutOrNull(30.seconds) {
                sources = getSources()
            }

            // A stored stub can share its name with an installed source, so a folder can belong to several ids
            val sourceIdsByDirName = sources.groupBy({ provider.getSourceDirName(it).lowercase() }, { it.id })

            rootDownloadsDirMutex.withLock {
                val updatedRootDir = RootDirectory(storageManager.getDownloadsDirectory())

                updatedRootDir.sourceDirs = updatedRootDir.dir?.listFiles().orEmpty()
                    .filter { it.isDirectory && !it.name.isNullOrBlank() }
                    .flatMap { dir ->
                        val sourceDir = SourceDirectory(dir)
                        sourceIdsByDirName[dir.name!!.lowercase()].orEmpty().map { it to sourceDir }
                    }
                    .toMap()

                updatedRootDir.sourceDirs.values.distinct().map { sourceDir ->
                    async {
                        sourceDir.seriesDirs = sourceDir.dir?.listFiles().orEmpty()
                            .filter { it.isDirectory && !it.name.isNullOrBlank() }
                            .associate { it.name!! to SeriesDirectory(it) }

                        sourceDir.seriesDirs.values.forEach { seriesDir ->
                            val issueDirs = seriesDir.dir?.listFiles().orEmpty()
                                .mapNotNull {
                                    when {
                                        // Ignore incomplete downloads
                                        it.name?.endsWith(Downloader.TMP_DIR_SUFFIX) == true -> null
                                        // Folder of images
                                        it.isDirectory -> it.name
                                        // CBZ files
                                        it.isFile && it.extension == "cbz" -> it.nameWithoutExtension
                                        // Anything else is irrelevant
                                        else -> null
                                    }
                                }
                                .toSet()

                            seriesDir.issueDirs = issueDirs
                        }
                    }
                }
                    .awaitAll()

                rootDownloadsDir = updatedRootDir
            }

            _isInitializing.emit(false)
        }.also {
            it.invokeOnCompletion(onCancelling = true) { exception ->
                if (exception != null && exception !is CancellationException) {
                    logcat(LogPriority.ERROR, exception) { "DownloadCache: failed to create cache" }
                }
                // A cancelled renewal (e.g. from invalidateCache) must not hold off the one replacing it
                if (exception !is CancellationException) lastRenew = System.currentTimeMillis()
                notifyChanges()
            }
        }

        // Mainly to notify the indexing notifier UI
        notifyChanges()
    }

    private suspend fun getSources(): List<Source> {
        return sourceManager.getOnlineSources() + sourceManager.getStubSources()
    }

    private fun notifyChanges() {
        _changes.trySend(Unit)
        updateDiskCache()
    }

    private var updateDiskCacheJob: Job? = null
    private fun updateDiskCache() {
        updateDiskCacheJob?.cancel()
        updateDiskCacheJob = scope.launch(Dispatchers.IO) {
            delay(1.seconds)
            val bytes = rootDownloadsDirMutex.withLock {
                protoBuf.encodeToByteArray(rootDownloadsDir)
            }
            ensureActive()
            try {
                diskCacheFile.writeBytes(bytes)
            } catch (e: Throwable) {
                logcat(
                    priority = LogPriority.ERROR,
                    throwable = e,
                    message = { "Failed to write disk cache file" },
                )
            }
        }
    }
}

/**
 * Class to store the files under the root downloads directory.
 */
@Serializable
private class RootDirectory(
    @Contextual
    val dir: UniFile?,
    @Volatile
    var sourceDirs: Map<Long, SourceDirectory> = mapOf(),
)

/**
 * Class to store the files under a source directory.
 */
@Serializable
private class SourceDirectory(
    @Contextual
    val dir: UniFile?,
    @Volatile
    var seriesDirs: Map<String, SeriesDirectory> = mapOf(),
)

/**
 * Class to store the files under a series directory.
 */
@Serializable
private class SeriesDirectory(
    @Contextual
    val dir: UniFile?,
    // Replaced rather than changed in place, so the lock-free lookups always read a consistent set
    @Volatile
    var issueDirs: Set<String> = emptySet(),
)

private class UniFileAsStringSerializer(private val context: Context) : KSerializer<UniFile?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("UniFile", PrimitiveKind.STRING)

    // Null fields are skipped by ProtoBuf before reaching this serializer
    override fun serialize(encoder: Encoder, value: UniFile?) {
        encoder.encodeString(value!!.uri.toString())
    }

    override fun deserialize(decoder: Decoder): UniFile? {
        return UniFile.fromUri(context, decoder.decodeString().toUri())
    }
}
