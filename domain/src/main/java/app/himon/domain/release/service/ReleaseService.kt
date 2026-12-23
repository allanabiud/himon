package app.himon.domain.release.service

import app.himon.domain.release.interactor.GetApplicationRelease
import app.himon.domain.release.model.Release

interface ReleaseService {

    suspend fun latest(arguments: GetApplicationRelease.Arguments): Release?
}
