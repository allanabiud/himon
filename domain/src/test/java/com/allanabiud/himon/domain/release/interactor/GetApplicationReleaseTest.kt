package com.allanabiud.himon.domain.release.interactor

import com.allanabiud.himon.domain.release.model.Release
import com.allanabiud.himon.domain.release.service.ReleaseService
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetApplicationReleaseTest {

    private lateinit var getApplicationRelease: GetApplicationRelease
    private lateinit var releaseService: ReleaseService

    @BeforeEach
    fun beforeEach() {
        releaseService = mockk()

        getApplicationRelease = GetApplicationRelease(releaseService)
    }

    @Test
    fun `When has update but is nightly expect new update`() = runTest {
        val release = Release(
            "r2000",
            "info",
            "http://example.com/release_link",
            "http://example.com/release_link.apk",
        )

        coEvery { releaseService.latest(any()) } returns release

        val result = getApplicationRelease.await(
            GetApplicationRelease.Arguments(
                isFoss = false,
                isNightly = true,
                commitCount = 1000,
                versionName = "",
                repository = "test",
            ),
        )

        (result as GetApplicationRelease.Result.NewUpdate).release shouldBe GetApplicationRelease.Result.NewUpdate(
            release,
        ).release
    }

    @Test
    fun `When has update expect new update`() = runTest {
        val release = Release(
            "v2.0.0",
            "info",
            "http://example.com/release_link",
            "http://example.com/release_link.apk",
        )

        coEvery { releaseService.latest(any()) } returns release

        val result = getApplicationRelease.await(
            GetApplicationRelease.Arguments(
                isFoss = false,
                isNightly = false,
                commitCount = 0,
                versionName = "v1.0.0",
                repository = "test",
            ),
        )

        (result as GetApplicationRelease.Result.NewUpdate).release shouldBe GetApplicationRelease.Result.NewUpdate(
            release,
        ).release
    }

    @Test
    fun `When has no update expect no new update`() = runTest {
        val release = Release(
            "v1.0.0",
            "info",
            "http://example.com/release_link",
            "http://example.com/release_link.apk",
        )

        coEvery { releaseService.latest(any()) } returns release

        val result = getApplicationRelease.await(
            GetApplicationRelease.Arguments(
                isFoss = false,
                isNightly = false,
                commitCount = 0,
                versionName = "v2.0.0",
                repository = "test",
            ),
        )

        result shouldBe GetApplicationRelease.Result.NoNewUpdate
    }

    @Test
    fun `versions are compared from the first number on`() = runTest {
        isUpdate(from = "0.2.0", to = "v0.1.5") shouldBe false
        isUpdate(from = "1.0.0", to = "v0.9.9") shouldBe false
        isUpdate(from = "0.1.5", to = "v0.2.0") shouldBe true
        isUpdate(from = "0.1.9", to = "v0.1.10") shouldBe true
        isUpdate(from = "0.1.0", to = "v0.1.0") shouldBe false
    }

    @Test
    fun `missing numbers count as zero`() = runTest {
        isUpdate(from = "1.0.0", to = "v1.0") shouldBe false
        isUpdate(from = "1.0", to = "v1.0.1") shouldBe true
    }

    private suspend fun isUpdate(from: String, to: String): Boolean {
        coEvery { releaseService.latest(any()) } returns Release(to, "", "", "")

        val result = getApplicationRelease.await(
            GetApplicationRelease.Arguments(
                isFoss = false,
                isNightly = false,
                commitCount = 0,
                versionName = from,
                repository = "test",
            ),
        )
        return result is GetApplicationRelease.Result.NewUpdate
    }
}
