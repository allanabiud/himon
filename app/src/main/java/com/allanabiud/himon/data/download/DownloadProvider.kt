package com.allanabiud.himon.data.download

import android.content.ContentResolver
import android.content.Context
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.storage.displayablePath
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.visualName
import com.allanabiud.himon.domain.storage.service.StorageManager
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.util.lang.Hash.md5
import com.allanabiud.himon.util.storage.DiskUtil
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import logcat.LogPriority
import java.io.IOException

/**
 * This class is used to provide the directories where the downloads should be saved.
 * It uses the following path scheme: /<root downloads dir>/<source name>/<series>/<issue>
 *
 * @param context the application context.
 */
@Inject
@SingleIn(AppScope::class)
class DownloadProvider(
    private val context: Context,
    private val storageManager: StorageManager,
    private val libraryPreferences: LibraryPreferences,
) {

    private val downloadsDir: UniFile?
        get() = storageManager.getDownloadsDirectory()

    /**
     * Returns the download directory for a series. For internal use only.
     *
     * @param seriesTitle the title of the series to query.
     * @param source the source of the series.
     */
    internal suspend fun getSeriesDir(seriesTitle: String, source: Source): Result<UniFile> =
        withContext(Dispatchers.IO) { createSeriesDir(seriesTitle, source) }

    private fun createSeriesDir(seriesTitle: String, source: Source): Result<UniFile> {
        val downloadsDir = downloadsDir
        if (downloadsDir == null) {
            logcat(LogPriority.ERROR) { "Failed to create download directory" }
            return Result.failure(
                IOException(context.stringResource(MR.strings.storage_failed_to_create_download_directory)),
            )
        }

        val sourceDirName = getSourceDirName(source)
        val sourceDir = downloadsDir.createDirectory(sourceDirName)
        if (sourceDir == null) {
            val displayablePath = downloadsDir.displayablePath + "/$sourceDirName"
            logcat(LogPriority.ERROR) { "Failed to create source download directory: $displayablePath" }
            return Result.failure(
                IOException(context.stringResource(MR.strings.storage_failed_to_create_directory, displayablePath)),
            )
        }

        val seriesDirName = getSeriesDirName(seriesTitle)
        val seriesDir = sourceDir.createDirectory(seriesDirName)
        if (seriesDir == null) {
            val displayablePath = sourceDir.displayablePath + "/$seriesDirName"
            logcat(LogPriority.ERROR) { "Failed to create series download directory: $displayablePath" }
            return Result.failure(
                IOException(context.stringResource(MR.strings.storage_failed_to_create_directory, displayablePath)),
            )
        }

        return Result.success(seriesDir)
    }

    /**
     * Returns the download directory for a source if it exists.
     *
     * @param source the source to query.
     */
    suspend fun findSourceDir(source: Source): UniFile? = withContext(Dispatchers.IO) {
        downloadsDir?.findFile(getSourceDirName(source))
    }

    /**
     * Returns the download directory for a series if it exists.
     *
     * @param seriesTitle the title of the series to query.
     * @param source the source of the series.
     */
    suspend fun findSeriesDir(seriesTitle: String, source: Source): UniFile? = withContext(Dispatchers.IO) {
        findSourceDir(source)?.findFile(getSeriesDirName(seriesTitle))
    }

    /**
     * Returns the download directory for an issue if it exists.
     *
     * @param issueName the name of the issue to query.
     * @param issueScanlator scanlator of the issue to query
     * @param seriesTitle the title of the series to query.
     * @param source the source of the issue.
     */
    suspend fun findIssueDir(
        issueName: String,
        issueScanlator: String?,
        issueUrl: String,
        seriesTitle: String,
        source: Source,
    ): UniFile? = withContext(Dispatchers.IO) {
        val seriesDir = findSeriesDir(seriesTitle, source)
        getValidIssueDirNames(issueName, issueScanlator, issueUrl).asSequence()
            .mapNotNull { seriesDir?.findFile(it) }
            .firstOrNull()
    }

    /**
     * Returns a list of downloaded directories for the issues that exist.
     *
     * @param issues the issues to query.
     * @param series the series of the issue.
     * @param source the source of the issue.
     */
    suspend fun findIssueDirs(
        issues: List<Issue>,
        series: Series,
        source: Source,
    ): Pair<UniFile?, List<UniFile>> = withContext(Dispatchers.IO) {
        val seriesDir = findSeriesDir(series.title, source) ?: return@withContext null to emptyList()
        seriesDir to findIssueDirs(issues, seriesDir).values.toList()
    }

    /**
     * Returns the ids of the issues whose download directory exists.
     *
     * @param issues the issues to query.
     * @param series the series of the issues.
     * @param source the source of the issues.
     */
    suspend fun findDownloadedIssueIds(
        issues: List<Issue>,
        series: Series,
        source: Source,
    ): Set<Long> = withContext(Dispatchers.IO) {
        val seriesDir = findSeriesDir(series.title, source) ?: return@withContext emptySet()
        findIssueDirs(issues, seriesDir).keys
    }

    /**
     * Returns the download directory of each issue that has one, keyed by issue id.
     *
     * An issue is looked for under every name it may have been downloaded with, with the issues looked up in
     * parallel. On a storage access framework directory each lookup is a content resolver query, so from
     * [LIST_ISSUE_DIRS_MIN_ISSUES] issues on the directory is listed once instead and the names are matched
     * against the listing, ignoring case as the lookups do. Plain file directories are always looked up by name, as
     * their listing can leave out files another app created.
     *
     * @param issues the issues to query.
     * @param seriesDir the download directory of the issues' series.
     */
    private suspend fun findIssueDirs(issues: List<Issue>, seriesDir: UniFile): Map<Long, UniFile> {
        val isDocumentTree = seriesDir.uri.scheme == ContentResolver.SCHEME_CONTENT
        if (isDocumentTree && issues.size >= LIST_ISSUE_DIRS_MIN_ISSUES) {
            val issueDirs = seriesDir.listFiles().orEmpty()
                .filter { it.name != null }
                .associateByTo(sortedMapOf(String.CASE_INSENSITIVE_ORDER)) { it.name!! }
            return issues
                .mapNotNull { issue -> issue.findDir { issueDirs[it] }?.let { issue.id to it } }
                .toMap()
        }
        return coroutineScope {
            issues
                .map { issue ->
                    async(issueDirLookupDispatcher) { issue.findDir(seriesDir::findFile)?.let { issue.id to it } }
                }
                .awaitAll()
                .filterNotNull()
                .toMap()
        }
    }

    private fun Issue.findDir(find: (String) -> UniFile?): UniFile? {
        return getValidIssueDirNames(name, scanlator, url).firstNotNullOfOrNull(find)
    }

    /**
     * Returns the download directory name for a source.
     *
     * @param source the source to query.
     */
    fun getSourceDirName(source: Source): String {
        return DiskUtil.buildValidFilename(
            source.visualName,
            disallowNonAscii = libraryPreferences.disallowNonAsciiFilenames.get(),
        )
    }

    /**
     * Returns the download directory name for a series.
     *
     * @param seriesTitle the title of the series to query.
     */
    fun getSeriesDirName(seriesTitle: String): String {
        return DiskUtil.buildValidFilename(
            seriesTitle,
            disallowNonAscii = libraryPreferences.disallowNonAsciiFilenames.get(),
        )
    }

    /**
     * Returns the issue directory name for an issue.
     *
     * @param issueName the name of the issue to query.
     * @param issueScanlator scanlator of the issue to query.
     * @param issueUrl url of the issue to query.
     */
    fun getIssueDirName(
        issueName: String,
        issueScanlator: String?,
        issueUrl: String,
        disallowNonAsciiFilenames: Boolean = libraryPreferences.disallowNonAsciiFilenames.get(),
        enableIssueNameHash: Boolean = libraryPreferences.enableIssueNameHash.get(),
    ): String {
        return IssueDirNameParts(issueName, issueScanlator, issueUrl)
            .dirName(disallowNonAsciiFilenames, enableIssueNameHash)
    }

    /**
     * Returns list of names that might have been previously used as
     * the directory name for an issue.
     * Add to this list if naming pattern ever changes.
     */
    private fun getLegacyIssueDirNames(parts: IssueDirNameParts): Set<String> {
        val issueNameV1 = DiskUtil.buildValidFilename(
            when {
                !parts.issueScanlator.isNullOrBlank() -> "${parts.issueScanlator}_${parts.issueName}"
                else -> parts.issueName
            },
        )

        // Generate all possible legacy directory name variations by combining
        // different states of non-ASCII filenames and issue name hash settings.
        // This ensures that issues downloaded under any past configuration
        // combination can still be successfully found.
        val booleanPairPermutation = listOf(false to false, false to true, true to false, true to true)
        val othersIssueDirNames = booleanPairPermutation
            .map { (disallowNonAsciiFilenames, enableIssueNameHash) ->
                parts.dirName(disallowNonAsciiFilenames, enableIssueNameHash)
            }
        val splitIssueDirNames = booleanPairPermutation
            .map { (disallowNonAsciiFilenames, enableIssueNameHash) ->
                parts.splitDirName(disallowNonAsciiFilenames, enableIssueNameHash, sanitizeScanlator = true)
            }

        // Scanlators weren't sanitized for a while. One with a "/" nested its folder, so it was never found anyway.
        val scanlator = parts.issueScanlator
        val unsanitizedScanlatorIssueDirNames = if (scanlator != null && '/' !in scanlator) {
            booleanPairPermutation.map { (disallowNonAsciiFilenames, enableIssueNameHash) ->
                parts.splitDirName(disallowNonAsciiFilenames, enableIssueNameHash, sanitizeScanlator = false)
            }
        } else {
            emptyList()
        }

        return buildSet {
            // Issue name without hash (unable to handle duplicate
            // issue names)
            add(issueNameV1)
            addAll(othersIssueDirNames)
            addAll(splitIssueDirNames)
            addAll(unsanitizedScanlatorIssueDirNames)
        }
    }

    fun isIssueDirNameChanged(oldIssue: Issue, newIssue: Issue): Boolean {
        return getIssueDirName(oldIssue.name, oldIssue.scanlator, oldIssue.url) !=
            getIssueDirName(newIssue.name, newIssue.scanlator, newIssue.url)
    }

    /**
     * Returns valid downloaded issue directory names.
     *
     * @param issue the domain issue object.
     */
    fun getValidIssueDirNames(issueName: String, issueScanlator: String?, issueUrl: String): List<String> {
        val parts = IssueDirNameParts(issueName, issueScanlator, issueUrl)
        val issueDirName = parts.dirName(
            disallowNonAscii = libraryPreferences.disallowNonAsciiFilenames.get(),
            enableHash = libraryPreferences.enableIssueNameHash.get(),
        )
        val legacyIssueDirNames = getLegacyIssueDirNames(parts)

        return buildList {
            // Folder of images
            add(issueDirName)
            // Archived issues
            add("$issueDirName.cbz")

            // any legacy names
            legacyIssueDirNames.forEach {
                add(it)
                add("$it.cbz")
            }
        }
    }
}

private const val LIST_ISSUE_DIRS_MIN_ISSUES = 50

private const val ISSUE_DIR_LOOKUP_PARALLELISM = 8

private val issueDirLookupDispatcher = Dispatchers.IO.limitedParallelism(ISSUE_DIR_LOOKUP_PARALLELISM)

/**
 * The parts of an issue's directory name, each computed once however many name variations are built from them.
 */
private class IssueDirNameParts(issueName: String, val issueScanlator: String?, private val issueUrl: String) {

    /** The issue name, or a placeholder when it's blank. */
    val issueName = issueName.ifBlank { "Issue" }

    private val hashSuffix by lazy(LazyThreadSafetyMode.NONE) { "_${md5(issueUrl).take(6)}" }

    private val sanitizedScanlator by lazy(LazyThreadSafetyMode.NONE) {
        issueScanlator?.let { DiskUtil.buildValidFilename(it) }
    }

    private val validDirNames = arrayOfNulls<String>(2)

    private val validIssueNames = arrayOfNulls<String>(2)

    fun dirName(disallowNonAscii: Boolean, enableHash: Boolean): String {
        val index = if (disallowNonAscii) 1 else 0
        val dirName = validDirNames[index]
            // The scanlator and the name are made valid together, as every version before 0.21.0 did
            ?: DiskUtil.buildValidFilename(
                if (issueScanlator.isNullOrBlank()) issueName else "${issueScanlator}_$issueName",
                // Subtract 7 bytes for hash and underscore, 4 bytes for .cbz
                DiskUtil.MAX_FILE_NAME_BYTES - 11,
                disallowNonAscii,
            )
                .also { validDirNames[index] = it }
        return if (enableHash) dirName + hashSuffix else dirName
    }

    /**
     * The name 0.21.0 and 0.21.1 gave an issue, which made only the issue name valid and so differs for names
     * starting with a space or dot, long names, and non-ASCII scanlators.
     */
    fun splitDirName(disallowNonAscii: Boolean, enableHash: Boolean, sanitizeScanlator: Boolean): String {
        return buildString {
            if (!issueScanlator.isNullOrBlank()) {
                // A "/" in the scanlator would otherwise nest the issue in a folder of its own
                append(if (sanitizeScanlator) sanitizedScanlator else issueScanlator)
                append("_")
            }
            append(validIssueName(disallowNonAscii))
            if (enableHash) append(hashSuffix)
        }
    }

    private fun validIssueName(disallowNonAscii: Boolean): String {
        val index = if (disallowNonAscii) 1 else 0
        return validIssueNames[index]
            // Subtract 7 bytes for hash and underscore, 4 bytes for .cbz
            ?: DiskUtil.buildValidFilename(issueName, DiskUtil.MAX_FILE_NAME_BYTES - 11, disallowNonAscii)
                .also { validIssueNames[index] = it }
    }
}
