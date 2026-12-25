package com.allanabiud.himon.yacreader

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class FolderTreeTest {

    private val folders = listOf("", "/Saga", "/DC/Batman", "/DC/Robin/Annuals", "/DC/Robin", "/DCeased").map(::folder)

    @Test
    fun `a library has its folders, its series and its own comics`() {
        val level = folders.levelAt("")

        level.folders.mapValues { (_, inside) -> inside.map { it.location } } shouldBe
            mapOf("/DC" to listOf("/DC/Batman", "/DC/Robin/Annuals", "/DC/Robin"))
        level.series.map { it.location } shouldBe listOf("", "/Saga", "/DCeased")
    }

    @Test
    fun `a series with folders is a folder that has the series in it`() {
        folders.levelAt("/DC").folders.keys shouldBe setOf("/DC/Robin")
        folders.levelAt("/DC").series.map { it.location } shouldBe listOf("/DC/Batman")

        folders.levelAt("/DC/Robin").folders.keys shouldBe emptySet()
        folders.levelAt("/DC/Robin").series.map { it.location } shouldBe listOf("/DC/Robin", "/DC/Robin/Annuals")
    }

    private fun folder(location: String) = Folder(
        libraryId = 1,
        id = location,
        title = location,
        comics = listOf(Item(type = "comic", path = "$location/1.cbz")),
    )
}
