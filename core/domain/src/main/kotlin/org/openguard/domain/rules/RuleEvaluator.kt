package org.openguard.domain.rules

import org.openguard.domain.model.AppTimeLimit
import org.openguard.domain.model.DowntimeSchedule

enum class AccessDecisionKind {
    ALLOWED,
    ALLOWED_WHITELISTED,
    BLOCKED_DEVICE_PAUSED,
    BLOCKED_DOWNTIME,
    BLOCKED_DAILY_LIMIT,
    BLOCKED_PENDING_APPROVAL
}

data class AccessDecision(
    val kind: AccessDecisionKind,
    val reason: String
) {
    val isBlocked: Boolean
        get() = kind != AccessDecisionKind.ALLOWED && kind != AccessDecisionKind.ALLOWED_WHITELISTED
}

data class RulePolicy(
    val isDevicePaused: Boolean = false,
    val alwaysAllowedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
    val appLimits: Map<String, AppTimeLimit> = emptyMap(),
    val schedules: List<DowntimeSchedule> = emptyList(),
    val requireNewAppApproval: Boolean = false,
    val approvedPackages: Set<String> = emptySet()
)

/** Deterministic on-device rule evaluator for screen-time limits, downtime, and app approvals. */
object RuleEvaluator {
    fun evaluateAppAccess(
        packageName: String,
        policy: RulePolicy,
        currentMinutesSinceMidnight: Int
    ): AccessDecision {
        require(currentMinutesSinceMidnight in 0 until 1440) {
            "currentMinutesSinceMidnight must be between 0 and 1439"
        }

        if (policy.alwaysAllowedPackages.contains(packageName)) {
            return AccessDecision(
                kind = AccessDecisionKind.ALLOWED_WHITELISTED,
                reason = "Always-allowed essential app"
            )
        }

        if (policy.isDevicePaused) {
            return AccessDecision(
                kind = AccessDecisionKind.BLOCKED_DEVICE_PAUSED,
                reason = "Device is currently paused by parent"
            )
        }

        val activeDowntime = policy.schedules.firstOrNull { schedule ->
            schedule.enabled && isWithinScheduleWindow(schedule, currentMinutesSinceMidnight)
        }
        if (activeDowntime != null) {
            return AccessDecision(
                kind = AccessDecisionKind.BLOCKED_DOWNTIME,
                reason = "${activeDowntime.label} schedule is active"
            )
        }

        if (policy.blockedPackages.contains(packageName)) {
            return AccessDecision(
                kind = AccessDecisionKind.BLOCKED_DAILY_LIMIT,
                reason = "App is restricted by family rules"
            )
        }

        val appLimit = policy.appLimits[packageName]
        if (appLimit != null && appLimit.dailyLimitMinutes > 0 &&
            appLimit.usedMinutesToday >= appLimit.dailyLimitMinutes
        ) {
            return AccessDecision(
                kind = AccessDecisionKind.BLOCKED_DAILY_LIMIT,
                reason = "Daily limit of ${appLimit.dailyLimitMinutes} min reached"
            )
        }

        if (policy.requireNewAppApproval && !policy.approvedPackages.contains(packageName)) {
            return AccessDecision(
                kind = AccessDecisionKind.BLOCKED_PENDING_APPROVAL,
                reason = "Waiting for parent approval before first launch"
            )
        }

        return AccessDecision(
            kind = AccessDecisionKind.ALLOWED,
            reason = "Allowed within family policy"
        )
    }

    /** Evaluates both same-day windows (16:00-18:00) and overnight windows (22:00-07:00). */
    fun isWithinScheduleWindow(
        schedule: DowntimeSchedule,
        currentMinutesSinceMidnight: Int
    ): Boolean {
        val start = schedule.startHour * 60 + schedule.startMinute
        val end = schedule.endHour * 60 + schedule.endMinute
        if (start == end) return false
        return if (start < end) {
            currentMinutesSinceMidnight in start until end
        } else {
            currentMinutesSinceMidnight >= start || currentMinutesSinceMidnight < end
        }
    }
}
