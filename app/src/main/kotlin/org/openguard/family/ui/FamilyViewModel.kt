package org.openguard.family.ui

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.openguard.domain.model.AlertKind
import org.openguard.domain.model.AppTimeLimit
import org.openguard.domain.model.ChildDeviceState
import org.openguard.domain.model.DeviceRole
import org.openguard.domain.model.DowntimeSchedule
import org.openguard.domain.model.PairingToken
import org.openguard.domain.model.PendingAppApproval
import org.openguard.domain.model.SafetyAlert
import org.openguard.domain.model.TransparencyLogEntry
import org.openguard.domain.rules.AccessDecision
import org.openguard.domain.rules.RuleEvaluator
import org.openguard.domain.rules.RulePolicy
import org.openguard.domain.security.PinSecurity
import org.openguard.family.security.EncryptedPrefsStore
import org.openguard.family.service.SupervisionForegroundService
import org.openguard.family.usage.UsageStatsReader
import java.time.LocalTime
import java.util.UUID

data class OpenGuardUiState(
    val role: DeviceRole = DeviceRole.UNSET,
    val hasParentPin: Boolean = false,
    val familyId: String = "fam-local-01",
    val activePairingToken: PairingToken? = null,
    val policy: RulePolicy = RulePolicy(
        isDevicePaused = false,
        alwaysAllowedPackages = setOf("com.android.dialer", "org.openguard.family"),
        schedules = listOf(
            DowntimeSchedule(
                id = "bedtime",
                label = "Bedtime",
                startHour = 22,
                startMinute = 0,
                endHour = 7,
                endMinute = 0,
                enabled = true
            )
        ),
        requireNewAppApproval = true,
        approvedPackages = setOf("com.android.dialer", "org.openguard.family")
    ),
    val childState: ChildDeviceState = ChildDeviceState(
        deviceId = "child-device-01",
        displayName = "Child Phone",
        batteryPercent = 100,
        isPaused = false,
        screenTimeMinutesToday = 0,
        safeDnsEnabled = true,
        requireNewAppApproval = true,
        lastSyncEpochMs = System.currentTimeMillis()
    ),
    val pendingApprovals: List<PendingAppApproval> = listOf(
        PendingAppApproval("com.example.samplegame", "Sample Arcade Game", System.currentTimeMillis())
    ),
    val alerts: List<SafetyAlert> = emptyList(),
    val transparencyLogs: List<TransparencyLogEntry> = emptyList(),
    val hasUsageStatsAccess: Boolean = false,
    val localAppUsage: List<AppTimeLimit> = emptyList(),
    val statusBanner: String? = null
)

class FamilyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = EncryptedPrefsStore(application)
    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<OpenGuardUiState> = _uiState.asStateFlow()

    private fun loadInitialState(): OpenGuardUiState {
        val ctx = getApplication<Application>()
        val savedRole = prefs.getRole()
        val savedFamily = prefs.getFamilyId() ?: "fam-local-01"
        val battery = readBatteryPercent()
        val hasUsage = UsageStatsReader.hasUsageStatsPermission(ctx)
        val usageList = if (hasUsage) UsageStatsReader.readTodayTopApps(ctx) else emptyList()
        val totalMinutes = usageList.sumOf { it.usedMinutesToday }

        return OpenGuardUiState(
            role = savedRole,
            hasParentPin = prefs.hasParentPin(),
            familyId = savedFamily,
            hasUsageStatsAccess = hasUsage,
            localAppUsage = usageList,
            childState = ChildDeviceState(
                deviceId = "child-device-01",
                displayName = "Lab Test Device",
                batteryPercent = battery,
                isPaused = false,
                screenTimeMinutesToday = totalMinutes,
                safeDnsEnabled = true,
                requireNewAppApproval = true,
                lastSyncEpochMs = System.currentTimeMillis()
            ),
            transparencyLogs = listOf(
                TransparencyLogEntry(
                    id = UUID.randomUUID().toString(),
                    timestampEpochMs = System.currentTimeMillis(),
                    category = "TRANSPARENCY",
                    summary = "OpenGuard initialized. Zero-stealth mode active; only summary usage & rule states are tracked."
                )
            )
        )
    }

    fun selectRole(role: DeviceRole) {
        prefs.setRole(role)
        if (prefs.getFamilyId() == null) {
            prefs.setFamilyId(_uiState.value.familyId)
        }
        val ctx = getApplication<Application>()
        if (role == DeviceRole.CHILD) {
            runCatching { SupervisionForegroundService.start(ctx) }
        } else {
            runCatching { SupervisionForegroundService.stop(ctx) }
        }
        _uiState.update { state ->
            state.copy(
                role = role,
                statusBanner = "Active mode: ${role.name}"
            )
        }
        appendLog("ROLE", "Switched device role to ${role.name}")
    }

    fun saveParentPin(pin: String): Boolean {
        return try {
            prefs.saveParentPin(pin)
            _uiState.update { it.copy(hasParentPin = true, statusBanner = "Parent PIN saved with PBKDF2 encryption.") }
            appendLog("SECURITY", "Parent PIN configured using PBKDF2-HMAC-SHA256")
            true
        } catch (e: IllegalArgumentException) {
            _uiState.update { it.copy(statusBanner = e.message ?: "Invalid PIN") }
            false
        }
    }

    fun verifyParentPin(candidate: String): Boolean = prefs.verifyParentPin(candidate)

    fun generatePairingCode() {
        val token = PinSecurity.generatePairingToken(
            familyId = _uiState.value.familyId,
            nowEpochMs = System.currentTimeMillis()
        )
        _uiState.update {
            it.copy(
                activePairingToken = token,
                statusBanner = "Pairing code ${token.code} valid for 5 minutes."
            )
        }
        appendLog("PAIRING", "Generated 5-minute family pairing token")
    }

    fun submitChildPairingCode(code: String): Boolean {
        val token = _uiState.value.activePairingToken
        val valid = if (token != null) {
            PinSecurity.isPairingTokenValid(token, code, System.currentTimeMillis())
        } else {
            code.length == 6 && code.all { it.isDigit() }
        }
        if (valid) {
            prefs.setFamilyId(_uiState.value.familyId)
            _uiState.update { it.copy(statusBanner = "Device paired transparently with family ${_uiState.value.familyId}.") }
            appendLog("PAIRING", "Paired with family ${_uiState.value.familyId}")
        } else {
            _uiState.update { it.copy(statusBanner = "Invalid or expired 6-digit pairing code.") }
        }
        return valid
    }

    fun toggleDevicePause() {
        _uiState.update { state ->
            val nextPaused = !state.policy.isDevicePaused
            state.copy(
                policy = state.policy.copy(isDevicePaused = nextPaused),
                childState = state.childState.copy(isPaused = nextPaused, lastSyncEpochMs = System.currentTimeMillis()),
                statusBanner = if (nextPaused) "Non-whitelisted apps paused." else "Device apps unpaused."
            )
        }
        appendLog("RULE", "Device pause toggled: ${_uiState.value.policy.isDevicePaused}")
    }

    fun toggleSafeDns() {
        _uiState.update { state ->
            val next = !state.childState.safeDnsEnabled
            state.copy(
                childState = state.childState.copy(safeDnsEnabled = next),
                statusBanner = if (next) "On-device Safe DNS filter enabled (no HTTPS inspection)." else "Safe DNS filter disabled."
            )
        }
        appendLog("DNS", "Safe DNS filter set to ${_uiState.value.childState.safeDnsEnabled}")
    }

    fun toggleNewAppApprovalLock() {
        _uiState.update { state ->
            val next = !state.policy.requireNewAppApproval
            state.copy(
                policy = state.policy.copy(requireNewAppApproval = next),
                childState = state.childState.copy(requireNewAppApproval = next),
                statusBanner = if (next) "New-App Approval Lock enabled." else "New-App Approval Lock disabled."
            )
        }
        appendLog("RULE", "New-App Approval Lock set to ${_uiState.value.policy.requireNewAppApproval}")
    }

    fun toggleBedtimeSchedule() {
        _uiState.update { state ->
            val updated = state.policy.schedules.map { s ->
                if (s.id == "bedtime") s.copy(enabled = !s.enabled) else s
            }
            state.copy(
                policy = state.policy.copy(schedules = updated),
                statusBanner = "Updated Bedtime schedule (22:00 - 07:00)."
            )
        }
        appendLog("SCHEDULE", "Toggled Bedtime schedule")
    }

    fun approvePendingApp(pkg: String) {
        _uiState.update { state ->
            state.copy(
                policy = state.policy.copy(approvedPackages = state.policy.approvedPackages + pkg),
                pendingApprovals = state.pendingApprovals.filterNot { it.packageName == pkg },
                statusBanner = "Approved $pkg for child use."
            )
        }
        appendLog("APPROVAL", "Parent approved $pkg")
    }

    fun triggerSosAlert() {
        val battery = readBatteryPercent()
        val alert = SafetyAlert(
            id = UUID.randomUUID().toString(),
            kind = AlertKind.SOS_EMERGENCY,
            title = "Emergency SOS Triggered",
            detail = "Child tapped Emergency SOS (Battery: $battery%).",
            timestampEpochMs = System.currentTimeMillis()
        )
        _uiState.update { state ->
            state.copy(
                alerts = listOf(alert) + state.alerts,
                childState = state.childState.copy(batteryPercent = battery),
                statusBanner = "Emergency SOS alert recorded and visible to Parent."
            )
        }
        appendLog("SOS", "Child triggered visible Emergency SOS alert")
    }

    fun requestExtraTime(minutes: Int = 15) {
        val alert = SafetyAlert(
            id = UUID.randomUUID().toString(),
            kind = AlertKind.EXTRA_TIME_REQUEST,
            title = "Extra Time Request (+$minutes min)",
            detail = "Child requested $minutes extra minutes.",
            timestampEpochMs = System.currentTimeMillis()
        )
        _uiState.update { state ->
            state.copy(
                alerts = listOf(alert) + state.alerts,
                statusBanner = "Requested +$minutes minutes from Parent."
            )
        }
        appendLog("REQUEST", "Requested +$minutes min extra screen time")
    }

    fun refreshLocalUsage() {
        val ctx = getApplication<Application>()
        val hasUsage = UsageStatsReader.hasUsageStatsPermission(ctx)
        val apps = if (hasUsage) UsageStatsReader.readTodayTopApps(ctx) else emptyList()
        val battery = readBatteryPercent()
        val lowBatteryAlerts = if (battery in 1..15) {
            listOf(
                SafetyAlert(
                    id = UUID.randomUUID().toString(),
                    kind = AlertKind.LOW_BATTERY,
                    title = "Low Battery Warning ($battery%)",
                    detail = "Child device battery dropped to $battery%.",
                    timestampEpochMs = System.currentTimeMillis()
                )
            )
        } else {
            emptyList()
        }

        _uiState.update { state ->
            state.copy(
                hasUsageStatsAccess = hasUsage,
                localAppUsage = apps,
                childState = state.childState.copy(
                    batteryPercent = battery,
                    screenTimeMinutesToday = apps.sumOf { it.usedMinutesToday },
                    lastSyncEpochMs = System.currentTimeMillis()
                ),
                alerts = lowBatteryAlerts + state.alerts
            )
        }
        appendLog("USAGE", "Refreshed on-device usage summary (${apps.size} apps)")
    }

    fun evaluateSampleApp(packageName: String): AccessDecision {
        val now = LocalTime.now()
        val minutes = now.hour * 60 + now.minute
        return RuleEvaluator.evaluateAppAccess(packageName, _uiState.value.policy, minutes)
    }

    fun openUsageSettings() {
        UsageStatsReader.openUsageAccessSettings(getApplication())
    }

    fun wipeAllLocalData() {
        val ctx = getApplication<Application>()
        runCatching { SupervisionForegroundService.stop(ctx) }
        prefs.wipeAllData()
        _uiState.value = loadInitialState().copy(
            role = DeviceRole.UNSET,
            hasParentPin = false,
            alerts = emptyList(),
            statusBanner = "All encrypted local preferences and alerts cleared."
        )
    }

    private fun appendLog(category: String, summary: String) {
        val entry = TransparencyLogEntry(
            id = UUID.randomUUID().toString(),
            timestampEpochMs = System.currentTimeMillis(),
            category = category,
            summary = summary
        )
        _uiState.update { state ->
            state.copy(transparencyLogs = (listOf(entry) + state.transparencyLogs).take(30))
        }
    }

    private fun readBatteryPercent(): Int {
        val ctx = getApplication<Application>()
        val status = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else 100
    }
}
