package com.allanabiud.himon.data.updater

import com.allanabiud.himon.BuildConfig
import com.allanabiud.himon.domain.release.interactor.GetApplicationRelease
import com.allanabiud.himon.util.system.isFossBuildType
import com.allanabiud.himon.util.system.isNightlyBuildType
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Inject
class AppUpdateChecker(
    private val getApplicationRelease: GetApplicationRelease,
) {

    suspend fun checkForUpdate(forceCheck: Boolean = false): GetApplicationRelease.Result {
        // Disable app update checks for older Android versions that we're going to drop support for
        // if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        //     return GetApplicationRelease.Result.OsTooOld
        // }

        return withContext(Dispatchers.IO) {
            val result = getApplicationRelease.await(
                GetApplicationRelease.Arguments(
                    isFossBuildType,
                    isNightlyBuildType,
                    BuildConfig.COMMIT_COUNT.toInt(),
                    BuildConfig.VERSION_NAME,
                    GITHUB_REPO,
                    forceCheck,
                ),
            )

            result
        }
    }
}

const val GITHUB_REPO = "allanabiud/himon"

/** As of the commit this build was made from. */
val CHANGELOG_URL = "https://github.com/$GITHUB_REPO/blob/${BuildConfig.COMMIT_SHA}/CHANGELOG.md"
