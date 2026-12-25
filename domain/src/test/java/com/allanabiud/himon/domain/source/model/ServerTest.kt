package com.allanabiud.himon.domain.source.model

import com.allanabiud.himon.source.SourceSymbol
import io.kotest.matchers.longs.shouldBePositive
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class ServerTest {

    @Test
    fun `addresses get a scheme`() {
        normalizeAddress(" 192.168.1.10:8080/ ") shouldBe "http://192.168.1.10:8080"
        normalizeAddress("https://comics.example") shouldBe "https://comics.example"
        normalizeAddress(" ") shouldBe ""
    }

    @Test
    fun `an address has the same id every time`() {
        val id = emptyList<Server>().idFor(ServerKind.YACREADER, "http://a")

        id.shouldBePositive()
        emptyList<Server>().idFor(ServerKind.YACREADER, "http://a") shouldBe id
        emptyList<Server>().idFor(ServerKind.YACREADER, "http://b") shouldNotBe id
    }

    @Test
    fun `a removed server gets its id back`() {
        listOf(server(3, "http://a", isRemoved = true)).idFor(ServerKind.YACREADER, "http://a") shouldBe 3
    }

    @Test
    fun `the id of a server that moved isn't given to another`() {
        val id = emptyList<Server>().idFor(ServerKind.YACREADER, "http://a")

        listOf(server(id, "http://moved")).idFor(ServerKind.YACREADER, "http://a") shouldNotBe id
    }

    @Test
    fun `names are numbered when they're taken`() {
        val servers =
            listOf(server(1, name = "Comics"), server(2, name = "Comics 2"), server(3, name = "Old", isRemoved = true))

        servers.uniqueName("comics") shouldBe "comics 3"
        servers.uniqueName("Comics", id = 1) shouldBe "Comics"
        servers.uniqueName("Old") shouldBe "Old"
    }

    private fun server(id: Long, address: String = "http://$id", name: String = "Comics", isRemoved: Boolean = false) =
        Server(id, ServerKind.YACREADER, address, name, SourceSymbol.SERVER, isRemoved)
}
