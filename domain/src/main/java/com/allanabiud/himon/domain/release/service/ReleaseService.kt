package com.allanabiud.himon.domain.release.service

import com.allanabiud.himon.domain.release.interactor.GetApplicationRelease
import com.allanabiud.himon.domain.release.model.Release

interface ReleaseService {

    suspend fun latest(arguments: GetApplicationRelease.Arguments): Release?
}
