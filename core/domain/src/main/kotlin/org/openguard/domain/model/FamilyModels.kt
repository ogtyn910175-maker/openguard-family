package org.openguard.domain.model

/** Active operating role chosen explicitly during device setup. */
enum class DeviceRole {
    UNSET,
    PARENT,
    CHILD
}

/** Per-app daily screen-time limit and tracked usage summary. */
data class AppTimeLimit(
    val packageName: String,
    val appLabel: String,
    val dailyLimitMinutes: Int,
    val usedMinutesToday: Int = 0
)

/** Time-of-day window during which non-whitelisted apps are paused. */
data class DowntimeSchedule(
    val id: String,
    val label: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val enabled: Boolean = true
)

/** High-level supervision status synced between Parent and Child devices. */
data class ChildDeviceState(
    val deviceId: String,
    val displayName: String,
    val batteryPercent: Int,
    val isPaused: Boolean,
    val screenTimeMinutesToday: Int,
    val safeDnsEnabled: Boolean,
    val requireNewAppApproval: Boolean,
    val lastSyncEpochMs: Long
)

/** Newly installed app waiting for Parent approval when approval lock is enabled. */
data class PendingAppApproval(
    val packageName: String,
    val appLabel: String,
    val installedAtEpochMs: Long
)

/** Explicit safety and status alert categories sent to the Parent dashboard. */
enum class AlertKind {
    SOS_EMERGENCY,
    LOW_BATTERY,
    NEW_APP_INSTALL,
    EXTRA_TIME_REQUEST
}

/** Alert shown on the Parent dashboard feed. */
data class SafetyAlert(
    val id: String,
    val kind: AlertKind,
    val title: String,
    val detail: String,
    val timestampEpochMs: Long,
    val acknowledged: Boolean = false
)

/** Visible audit entry shown on the Child device so supervision stays transparent. */
data class TransparencyLogEntry(
    val id: String,
    val timestampEpochMs: Long,
    val category: String,
    val summary: String
)

/** Short-lived one-time pairing token generated on the Parent device. */
data class PairingToken(
    val code: String,
    val familyId: String,
    val createdAtEpochMs: Long,
    val expiresAtEpochMs: Long
)
