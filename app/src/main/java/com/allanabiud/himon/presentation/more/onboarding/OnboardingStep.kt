package com.allanabiud.himon.presentation.more.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter

internal interface OnboardingStep {

    @Composable
    fun icon(): Painter

    val isComplete: Boolean

    @Composable
    fun title(): String

    @Composable
    fun description(): String

    @Composable
    fun Content()
}
