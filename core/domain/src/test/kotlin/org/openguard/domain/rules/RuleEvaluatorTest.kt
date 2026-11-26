package org.openguard.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openguard.domain.model.AppTimeLimit
import org.openguard.domain.model.DowntimeSchedule

class RuleEvaluatorTest {

    private val bedtime = DowntimeSchedule(
        id = "bedtime",
        label = "Bedtime",
        startHour = 22,
        startMinute = 0,
        endHour = 7,
        endMinute = 0,
        enabled = true
    )

    @Test
    fun whitelistedApp_remainsAllowedEvenWhenPausedOrInBedtime() {
        val policy = RulePolicy(
            isDevicePaused = true,
            alwaysAllowedPackages = setOf("com.android.dialer"),
            schedules = listOf(bedtime)
        )
        val decision = RuleEvaluator.evaluateAppAccess("com.android.dialer", policy, 23 * 60)
        assertFalse(decision.isBlocked)
        assertEquals(AccessDecisionKind.ALLOWED_WHITELISTED, decision.kind)
    }

    @Test
    fun overnightSchedule_blocksAcrossMidnightAndAllowsDuringDay() {
        val policy = RulePolicy(schedules = listOf(bedtime))
        assertTrue(RuleEvaluator.evaluateAppAccess("com.example.game", policy, 23 * 60 + 30).isBlocked)
        assertTrue(RuleEvaluator.evaluateAppAccess("com.example.game", policy, 6 * 60 + 15).isBlocked)
        assertFalse(RuleEvaluator.evaluateAppAccess("com.example.game", policy, 12 * 60).isBlocked)
    }

    @Test
    fun dailyLimit_blocksOnlyWhenQuotaReached() {
        val policy = RulePolicy(
            appLimits = mapOf(
                "com.example.video" to AppTimeLimit(
                    packageName = "com.example.video",
                    appLabel = "Videos",
                    dailyLimitMinutes = 60,
                    usedMinutesToday = 60
                )
            )
        )
        val decision = RuleEvaluator.evaluateAppAccess("com.example.video", policy, 15 * 60)
        assertTrue(decision.isBlocked)
        assertEquals(AccessDecisionKind.BLOCKED_DAILY_LIMIT, decision.kind)
    }

    @Test
    fun newAppApprovalLock_blocksUnapprovedPackagesUntilApproved() {
        val policy = RulePolicy(
            requireNewAppApproval = true,
            approvedPackages = setOf("org.openguard.edu")
        )
        assertEquals(
            AccessDecisionKind.BLOCKED_PENDING_APPROVAL,
            RuleEvaluator.evaluateAppAccess("com.new.game", policy, 14 * 60).kind
        )
        assertEquals(
            AccessDecisionKind.ALLOWED,
            RuleEvaluator.evaluateAppAccess("org.openguard.edu", policy, 14 * 60).kind
        )
    }
}
