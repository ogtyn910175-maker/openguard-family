package org.openguard.family

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import org.openguard.family.ui.FamilyViewModel
import org.openguard.family.ui.OpenGuardRootScreen
import org.openguard.family.ui.theme.OpenGuardTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FamilyViewModel by viewModels()

    private val requestNotifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()

        setContent {
            val state by viewModel.uiState.collectAsState()
            OpenGuardTheme {
                OpenGuardRootScreen(
                    state = state,
                    onSelectRole = viewModel::selectRole,
                    onSavePin = viewModel::saveParentPin,
                    onGeneratePairing = viewModel::generatePairingCode,
                    onSubmitPairing = viewModel::submitChildPairingCode,
                    onTogglePause = viewModel::toggleDevicePause,
                    onToggleSafeDns = viewModel::toggleSafeDns,
                    onToggleNewAppApproval = viewModel::toggleNewAppApprovalLock,
                    onToggleBedtime = viewModel::toggleBedtimeSchedule,
                    onApproveApp = viewModel::approvePendingApp,
                    onTriggerSos = viewModel::triggerSosAlert,
                    onRequestExtraTime = { viewModel.requestExtraTime(15) },
                    onRefreshUsage = viewModel::refreshLocalUsage,
                    onOpenUsageSettings = viewModel::openUsageSettings,
                    onEvaluateSample = { pkg ->
                        val res = viewModel.evaluateSampleApp(pkg)
                        "${res.kind.name} (${res.reason})"
                    },
                    onWipeAll = viewModel::wipeAllLocalData
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
