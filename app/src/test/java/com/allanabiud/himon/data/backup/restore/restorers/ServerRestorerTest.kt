package com.allanabiud.himon.data.backup.restore.restorers

import com.allanabiud.himon.data.backup.models.Backup
import com.allanabiud.himon.data.backup.models.BackupPreference
import com.allanabiud.himon.data.backup.models.BackupServer
import com.allanabiud.himon.data.backup.models.BackupSourcePreferences
import com.allanabiud.himon.data.backup.models.StringPreferenceValue
import com.allanabiud.himon.data.backup.models.toBackup
import com.allanabiud.himon.domain.source.model.Server
import com.allanabiud.himon.domain.source.model.ServerKind
import com.allanabiud.himon.source.SourceSymbol
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ServerRestorerTest {

    @Test
    fun `servers come back as they were`() {
        val server = Server(7, ServerKind.YACREADER, "http://comics:8080", "Comics", SourceSymbol.STAR)

        getServers(Backup(emptyList(), backupServers = listOf(server.toBackup()))) shouldBe listOf(server)
    }

    @Test
    fun `servers of an unknown kind are left out`() {
        val server = BackupServer(id = 7, kind = "OTHER", address = "http://comics", name = "Comics")

        getServers(Backup(emptyList(), backupServers = listOf(server))).shouldBeEmpty()
    }

    @Test
    fun `the server of the YACReader extension keeps its id`() {
        getServers(extensionBackup("192.168.1.10:8080/")) shouldBe listOf(
            Server(
                id = 4409974496344702482,
                kind = ServerKind.YACREADER,
                address = "http://192.168.1.10:8080",
                name = "YACReader",
                symbol = SourceSymbol.YACREADER,
            ),
        )
        getServers(extensionBackup("")).shouldBeEmpty()
    }

    private fun extensionBackup(address: String) = Backup(
        emptyList(),
        backupSourcePreferences = listOf(
            BackupSourcePreferences("source_1", listOf(BackupPreference("address", StringPreferenceValue("other")))),
            BackupSourcePreferences(
                "source_4409974496344702482",
                listOf(BackupPreference("address", StringPreferenceValue(address))),
            ),
        ),
    )
}
