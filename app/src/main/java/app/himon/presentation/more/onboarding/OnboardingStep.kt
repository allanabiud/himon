package app.himon.presentation.more.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

internal interface OnboardingStep {

    val icon: ImageVector

    val isComplete: Boolean

    @Composable
    fun title(): String

    @Composable
    fun description(): String

    @Composable
    fun Content()
}
