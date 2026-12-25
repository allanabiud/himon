package com.allanabiud.himon.data.backup

import com.allanabiud.himon.data.backup.models.Backup
import com.allanabiud.himon.data.backup.models.BackupCategory
import com.allanabiud.himon.data.backup.models.BackupExtensionStore
import com.allanabiud.himon.data.backup.models.BackupHistory
import com.allanabiud.himon.data.backup.models.BackupIssue
import com.allanabiud.himon.data.backup.models.BackupPreference
import com.allanabiud.himon.data.backup.models.BackupSeries
import com.allanabiud.himon.data.backup.models.BackupSource
import com.allanabiud.himon.data.backup.models.BackupSourcePreferences
import com.allanabiud.himon.data.backup.models.BooleanPreferenceValue
import com.allanabiud.himon.data.backup.models.StringPreferenceValue
import com.allanabiud.himon.data.backup.models.StringSetPreferenceValue
import io.kotest.matchers.shouldBe
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import okio.Buffer
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import java.io.IOException

@Execution(ExecutionMode.CONCURRENT)
class BackupStreamTest {

    private val parser = ProtoBuf

    @Test
    fun `writer output is the plain encoding`() {
        val backup = backup()

        val bytes = write(backup)

        bytes shouldBe encode(backup)
        encode(parser.decodeFromByteArray(Backup.serializer(), bytes)) shouldBe encode(backup)
    }

    @Test
    fun `reader reads the plain encoding`() {
        val backup = backup()

        val (entries, metadata) = read(encode(backup))

        entries.map(::encode) shouldBe backup.backupSeries.map(::encode)
        encode(metadata) shouldBe encode(backup.copy(backupSeries = emptyList()))
    }

    @Test
    fun `reader counts entries without decoding them`() {
        val backup = backup()
        val reader = BackupReader(Buffer().write(encode(backup)), parser)

        var count = 0
        while (reader.nextEntry()) {
            reader.skipEntry()
            count++
        }

        count shouldBe backup.backupSeries.size
        encode(reader.readMetadata()) shouldBe encode(backup.copy(backupSeries = emptyList()))
    }

    @Test
    fun `reader decodes only the fields an entry class declares`() {
        val backup = backup()
        val reader = BackupReader(Buffer().write(encode(backup)), parser)

        val entries = buildList {
            while (reader.nextEntry()) add(reader.readEntry(PartialSeries.serializer()))
        }

        entries.map { Triple(it.source, it.url, it.issues.map(::encode)) } shouldBe backup.backupSeries.map {
            Triple(it.source, it.url, it.issues.map(::encode))
        }
        encode(reader.readMetadata()) shouldBe encode(backup.copy(backupSeries = emptyList()))
    }

    @Test
    fun `reader skips tracking from backups that still have it`() {
        val series = BackupSeries(source = 1L, url = "/series/1", title = "First", notes = "Note")
        val tracking = byteArrayOf(0x08, 0x02, 0x10, 0x03)
        val entry = Buffer()
            .write(encode(series))
            // Field 18, length-delimited
            .writeByte(0x92).writeByte(0x01).writeByte(tracking.size).write(tracking)
            .readByteArray()
        val input = Buffer().writeByte(0x0A).writeByte(entry.size).write(entry).readByteArray()

        val (entries, _) = read(input)

        entries.map(::encode) shouldBe listOf(encode(series))
    }

    @Test
    fun `reader takes fields in any order`() {
        val backup = backup()
        val (first, second, third) = backup.backupSeries
        val input = Buffer()
            .write(encode(Backup(emptyList(), backupSources = backup.backupSources)))
            .write(encode(Backup(listOf(first))))
            // Fields Backup doesn't know, one of each remaining wire type
            .writeByte(3 shl 3 or 0).writeByte(0x96).writeByte(0x01)
            .writeByte(4 shl 3 or 1).writeLongLe(42)
            .write(encode(Backup(listOf(second), backupCategories = backup.backupCategories)))
            .writeByte(5 shl 3 or 5).writeIntLe(42)
            .write(encode(Backup(emptyList(), backupPreferences = backup.backupPreferences)))
            .write(encode(Backup(listOf(third), backupExtensionStores = backup.backupExtensionStores)))
            .write(encode(Backup(emptyList(), backupSourcePreferences = backup.backupSourcePreferences)))
            .readByteArray()

        val (entries, metadata) = read(input)

        entries.map(::encode) shouldBe backup.backupSeries.map(::encode)
        encode(metadata) shouldBe encode(backup.copy(backupSeries = emptyList()))
    }

    @Test
    fun `empty backup`() {
        val sink = Buffer()
        val writer = BackupWriter(sink, parser)
        writer.writeMetadata(Backup(emptyList()))

        writer.isEmpty shouldBe true
        sink.size shouldBe 0L

        val (entries, metadata) = read(ByteArray(0))
        entries shouldBe emptyList()
        encode(metadata) shouldBe ByteArray(0)
    }

    @Test
    fun `truncated input throws`() {
        val bytes = encode(backup())

        // Cut inside the last entry, inside the metadata, and right after a tag
        val entryEnd = encode(Backup(backup().backupSeries)).size
        listOf(entryEnd - 1, bytes.size - 1, entryEnd + 1).forEach { size ->
            assertThrows<IOException> { read(bytes.copyOf(size)) }
        }
    }

    @Test
    fun `garbage input throws`() {
        listOf(
            // Wire type 7 doesn't exist
            byteArrayOf(0x0F),
            // Field number 0
            byteArrayOf(0x02, 0x00),
            // A varint that never ends
            ByteArray(11) { 0xFF.toByte() },
            // An entry longer than the input
            byteArrayOf(0x0A, 0x10, 0x01),
            // An entry that isn't a BackupSeries
            byteArrayOf(0x0A, 0x02, 0x0F, 0x00),
        ).forEach { input ->
            assertThrows<IOException> { read(input) }
        }
    }

    private fun write(backup: Backup): ByteArray {
        val sink = Buffer()
        val writer = BackupWriter(sink, parser)
        backup.backupSeries.forEach(writer::writeEntry)
        writer.writeMetadata(backup.copy(backupSeries = emptyList()))
        writer.isEmpty shouldBe false
        return sink.readByteArray()
    }

    private fun read(bytes: ByteArray): Pair<List<BackupSeries>, Backup> {
        val reader = BackupReader(Buffer().write(bytes), parser)
        val entries = buildList {
            while (reader.nextEntry()) add(reader.readEntry())
        }
        return entries to reader.readMetadata()
    }

    private fun encode(backup: Backup) = parser.encodeToByteArray(Backup.serializer(), backup)

    private fun encode(series: BackupSeries) = parser.encodeToByteArray(BackupSeries.serializer(), series)

    private fun encode(issue: BackupIssue) = parser.encodeToByteArray(BackupIssue.serializer(), issue)

    @Serializable
    private class PartialSeries(
        @ProtoNumber(1) val source: Long,
        @ProtoNumber(2) val url: String,
        @ProtoNumber(16) val issues: List<BackupIssue> = emptyList(),
    )

    private fun backup() = Backup(
        backupSeries = listOf(
            BackupSeries(
                source = 1L,
                url = "/series/1",
                title = "First",
                genre = listOf("Action", "Drama"),
                issues = listOf(
                    BackupIssue(url = "/issue/1", name = "Issue 1", read = true, issueNumber = 1f),
                    BackupIssue(url = "/issue/2", name = "Issue 2", bookmark = true, lastPageRead = 4),
                ),
                categories = listOf(0L, 1L),
                history = listOf(BackupHistory(url = "/issue/1", lastRead = 1_700_000_000_000L, readDuration = 60)),
                excludedScanlators = listOf("Group"),
            ),
            BackupSeries(source = 2L, url = "/series/2", title = "Second", favorite = false),
            BackupSeries(
                source = 1L,
                url = "/series/3",
                title = "Third",
                description = "x".repeat(300),
                issues = List(200) { BackupIssue(url = "/issue/3/$it", name = "Issue $it") },
            ),
        ),
        backupCategories = listOf(
            BackupCategory(name = "Reading", order = 0),
            BackupCategory(name = "Done", order = 1),
        ),
        backupSources = listOf(BackupSource(name = "One", sourceId = 1L), BackupSource(name = "Two", sourceId = 2L)),
        backupPreferences = listOf(
            BackupPreference("flag", BooleanPreferenceValue(true)),
            BackupPreference("tags", StringSetPreferenceValue(setOf("a", "b"))),
        ),
        backupSourcePreferences = listOf(
            BackupSourcePreferences("source_1", listOf(BackupPreference("lang", StringPreferenceValue("en")))),
        ),
        backupExtensionStores = listOf(
            BackupExtensionStore(
                indexUrl = "https://example.org/index.min.json",
                name = "Store",
                badgeLabel = null,
                signingKey = "key",
                contactWebsite = "https://example.org",
                contactDiscord = null,
                extensionListUrl = null,
            ),
        ),
    )
}
