package com.allanabiud.himon.data

import app.cash.sqldelight.ColumnAdapter
import com.allanabiud.himon.core.common.extensions.toByteArray
import com.allanabiud.himon.core.common.extensions.toJsonObject
import com.allanabiud.himon.domain.issue.model.ReleaseDate
import com.allanabiud.himon.domain.series.model.Creator
import com.allanabiud.himon.source.model.CreatorRole
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

object InstantColumnAdapter : ColumnAdapter<Instant, Long> {
    override fun decode(databaseValue: Long): Instant = Instant.fromEpochMilliseconds(databaseValue)
    override fun encode(value: Instant): Long = value.toEpochMilliseconds()
}

private const val LIST_OF_STRINGS_SEPARATOR = ", "
object StringListColumnAdapter : ColumnAdapter<List<String>, String> {
    override fun decode(databaseValue: String) = if (databaseValue.isEmpty()) {
        emptyList()
    } else {
        databaseValue.split(LIST_OF_STRINGS_SEPARATOR)
    }
    override fun encode(value: List<String>) = value.joinToString(
        separator = LIST_OF_STRINGS_SEPARATOR,
    )
}

/** A line for each creator, their role first. */
object CreatorsColumnAdapter : ColumnAdapter<List<Creator>, String> {
    override fun decode(databaseValue: String): List<Creator> = databaseValue.lines().mapNotNull { line ->
        val role = CreatorRole.entries.find { it.name == line.substringBefore(' ') } ?: return@mapNotNull null
        Creator(line.substringAfter(' '), role)
    }

    override fun encode(value: List<Creator>): String =
        value.joinToString("\n") { "${it.role.name} ${it.name.replace('\n', ' ')}" }
}

object ReleaseDateColumnAdapter : ColumnAdapter<ReleaseDate, String> {
    override fun decode(databaseValue: String): ReleaseDate =
        ReleaseDate.parse(databaseValue) ?: error("Invalid date $databaseValue")

    override fun encode(value: ReleaseDate): String = value.toString()
}

object MemoColumnAdapter : ColumnAdapter<JsonObject, ByteArray> {
    override fun decode(databaseValue: ByteArray): JsonObject = databaseValue.toJsonObject()
    override fun encode(value: JsonObject): ByteArray = value.toByteArray()
}

// SQLite has one integer type, so a column holding a value that cannot exceed Int range narrows
// here rather than at every call site that reads or writes it.
object IntColumnAdapter : ColumnAdapter<Int, Long> {
    override fun decode(databaseValue: Long): Int = databaseValue.toInt()
    override fun encode(value: Int): Long = value.toLong()
}
