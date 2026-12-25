package com.allanabiud.himon.presentation.util

import android.content.Context
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.data.source.NoResultsException
import com.allanabiud.himon.domain.source.model.SourceNotInstalledException
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.network.HttpException
import com.allanabiud.himon.util.system.isOnline
import java.net.UnknownHostException

context(context: Context)
val Throwable.formattedMessage: String
    get() {
        when (this) {
            is HttpException -> return context.stringResource(MR.strings.exception_http_code, code)
            is UnknownHostException -> {
                return if (!context.isOnline()) {
                    context.stringResource(MR.strings.exception_offline)
                } else {
                    context.stringResource(MR.strings.exception_unknown_host, message ?: "")
                }
            }

            is NoResultsException -> return context.stringResource(MR.strings.no_results_found)
            is SourceNotInstalledException -> return context.stringResource(MR.strings.loader_not_implemented_error)
        }
        return when (val className = this::class.simpleName) {
            "Exception", "IOException" -> message ?: className
            else -> "$className: $message"
        }
    }
