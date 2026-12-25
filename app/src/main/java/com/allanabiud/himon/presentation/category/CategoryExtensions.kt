package com.allanabiud.himon.presentation.category

import android.content.Context
import androidx.compose.runtime.Composable
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.core.i18n.stringResource

val Category.visualName: String
    @Composable
    get() = when {
        isSystemCategory -> stringResource(MR.strings.label_default)
        else -> name
    }

fun Category.visualName(context: Context): String =
    when {
        isSystemCategory -> context.stringResource(MR.strings.label_default)
        else -> name
    }
