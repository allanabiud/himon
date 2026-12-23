package app.himon.presentation.more.onboarding

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.himon.di.appGraph
import app.himon.i18n.MR
import app.himon.icons.materialsymbols.MaterialSymbols
import app.himon.icons.materialsymbols.rounded.Check
import app.himon.icons.materialsymbols.rounded.Download
import app.himon.icons.materialsymbols.rounded.Info
import app.himon.icons.materialsymbols.rounded.Notifications
import app.himon.icons.materialsymbols.rounded.Sync
import app.himon.icons.materialsymbols.rounded.VerifiedUser
import app.himon.presentation.core.components.material.padding
import app.himon.presentation.core.i18n.stringResource
import app.himon.presentation.core.util.collectAsState
import app.himon.presentation.core.util.secondaryItemAlpha
import app.himon.presentation.util.rememberRequestPackageInstallsPermissionState
import app.himon.util.system.launchRequestPackageInstallsPermission
import app.himon.util.system.telemetryIncluded

internal class PermissionStep : OnboardingStep {

    private var notificationGranted by mutableStateOf(false)
    private var batteryGranted by mutableStateOf(false)

    override val icon: ImageVector = MaterialSymbols.Rounded.VerifiedUser

    override val isComplete: Boolean = true

    @Composable
    override fun title(): String = stringResource(MR.strings.onboarding_permission_heading)

    @Composable
    override fun description(): String =
        stringResource(MR.strings.onboarding_permission_description, stringResource(MR.strings.app_name))

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val privacyPreferences = remember { context.appGraph.privacyPreferences }
        val lifecycleOwner = LocalLifecycleOwner.current

        val installGranted = rememberRequestPackageInstallsPermissionState()

        DisposableEffect(lifecycleOwner.lifecycle) {
            val observer = object : DefaultLifecycleObserver {
                override fun onResume(owner: LifecycleOwner) {
                    notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                            PackageManager.PERMISSION_GRANTED
                    } else {
                        true
                    }
                    batteryGranted = context.getSystemService<PowerManager>()!!
                        .isIgnoringBatteryOptimizations(context.packageName)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        OnboardingRowGroup {
            PermissionRow(
                icon = MaterialSymbols.Rounded.Download,
                title = stringResource(MR.strings.onboarding_permission_install_apps),
                subtitle = stringResource(MR.strings.onboarding_permission_install_apps_description),
                granted = installGranted,
                onButtonClick = {
                    context.launchRequestPackageInstallsPermission()
                },
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val permissionRequester = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = {
                        // no-op. resulting checks is being done on resume
                    },
                )
                PermissionRow(
                    icon = MaterialSymbols.Rounded.Notifications,
                    title = stringResource(MR.strings.onboarding_permission_notifications),
                    subtitle = stringResource(MR.strings.onboarding_permission_notifications_description),
                    granted = notificationGranted,
                    onButtonClick = { permissionRequester.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }

            PermissionRow(
                icon = MaterialSymbols.Rounded.Sync,
                title = stringResource(MR.strings.onboarding_permission_ignore_battery_opts),
                subtitle = stringResource(MR.strings.onboarding_permission_ignore_battery_opts_description),
                granted = batteryGranted,
                onButtonClick = {
                    @SuppressLint("BatteryLife")
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = "package:${context.packageName}".toUri()
                    }
                    context.startActivity(intent)
                },
            )
        }

        if (!telemetryIncluded) return

        OnboardingRowGroup(modifier = Modifier.padding(top = MaterialTheme.padding.medium)) {
            val crashlyticsPref = privacyPreferences.crashlytics
            val crashlytics by crashlyticsPref.collectAsState()
            OnboardingRow(
                icon = MaterialSymbols.Rounded.Info,
                title = stringResource(MR.strings.onboarding_permission_crashlytics),
                subtitle = stringResource(MR.strings.onboarding_permission_crashlytics_description),
            ) {
                Switch(checked = crashlytics, onCheckedChange = crashlyticsPref::set)
            }

            val analyticsPref = privacyPreferences.analytics
            val analytics by analyticsPref.collectAsState()
            OnboardingRow(
                icon = MaterialSymbols.Rounded.Info,
                title = stringResource(MR.strings.onboarding_permission_analytics),
                subtitle = stringResource(MR.strings.onboarding_permission_analytics_description),
            ) {
                Switch(checked = analytics, onCheckedChange = analyticsPref::set)
            }
        }
    }

    @Composable
    private fun PermissionRow(
        icon: ImageVector,
        title: String,
        subtitle: String,
        granted: Boolean,
        onButtonClick: () -> Unit,
    ) {
        OnboardingRow(
            icon = icon,
            title = title,
            subtitle = subtitle,
        ) {
            if (granted) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Check,
                    contentDescription = stringResource(MR.strings.onboarding_permission_granted),
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                        .padding(horizontal = 24.dp, vertical = 9.dp)
                        .size(18.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            } else {
                OutlinedButton(onClick = onButtonClick) {
                    Text(stringResource(MR.strings.onboarding_permission_action_grant))
                }
            }
        }
    }
}
