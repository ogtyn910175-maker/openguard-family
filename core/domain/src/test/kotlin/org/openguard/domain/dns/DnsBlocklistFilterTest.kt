package org.openguard.domain.dns

import org.junit.Assert.assertEquals
import org.junit.Test

class DnsBlocklistFilterTest {

    @Test
    fun blocksExactAndSubdomains_whileWhitelistOverrides() {
        val whitelist = setOf("safe.example.com")
        val customBlacklist = setOf("distract.org")
        val categories = setOf("example.com")

        assertEquals(
            DnsDecision.ALLOW,
            DnsBlocklistFilter.evaluateDomain("safe.example.com.", whitelist, customBlacklist, categories)
        )
        assertEquals(
            DnsDecision.BLOCK_CATEGORY,
            DnsBlocklistFilter.evaluateDomain("sub.example.com", whitelist, customBlacklist, categories)
        )
        assertEquals(
            DnsDecision.BLOCK_CUSTOM,
            DnsBlocklistFilter.evaluateDomain("m.distract.org", whitelist, customBlacklist, categories)
        )
        assertEquals(
            DnsDecision.ALLOW,
            DnsBlocklistFilter.evaluateDomain("notexample.com", whitelist, customBlacklist, categories)
        )
    }
}
