package org.openguard.family

import org.junit.Assert.assertTrue
import org.junit.Test
import org.openguard.domain.rules.RuleEvaluator
import org.openguard.domain.rules.RulePolicy

class RuleIntegrationTest {
    @Test
    fun emergencyDialer_alwaysAllowedUnderPause() {
        val decision = RuleEvaluator.evaluateAppAccess(
            packageName = "com.android.dialer",
            policy = RulePolicy(
                isDevicePaused = true,
                alwaysAllowedPackages = setOf("com.android.dialer")
            ),
            currentMinutesSinceMidnight = 600
        )
        assertTrue(!decision.isBlocked)
    }
}
