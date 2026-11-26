package org.openguard.domain.dns

enum class DnsDecision {
    ALLOW,
    BLOCK_CUSTOM,
    BLOCK_CATEGORY
}

/** Privacy-preserving domain-only DNS matcher (never inspects HTTPS payloads). */
object DnsBlocklistFilter {
    fun normalizeDomain(raw: String): String =
        raw.trim().trimEnd('.').lowercase()

    fun matchesDomainOrParent(rawDomain: String, rules: Set<String>): Boolean {
        val domain = normalizeDomain(rawDomain)
        if (domain.isEmpty() || rules.isEmpty()) return false

        val normalizedRules = rules.asSequence().map { normalizeDomain(it) }.toSet()
        var current = domain
        while (current.isNotEmpty()) {
            if (normalizedRules.contains(current)) return true
            val dot = current.indexOf('.')
            if (dot < 0 || dot + 1 >= current.length) break
            current = current.substring(dot + 1)
        }
        return false
    }

    fun evaluateDomain(
        rawDomain: String,
        customWhitelist: Set<String>,
        customBlacklist: Set<String>,
        categoryBlocklist: Set<String>
    ): DnsDecision {
        if (matchesDomainOrParent(rawDomain, customWhitelist)) {
            return DnsDecision.ALLOW
        }
        if (matchesDomainOrParent(rawDomain, customBlacklist)) {
            return DnsDecision.BLOCK_CUSTOM
        }
        if (matchesDomainOrParent(rawDomain, categoryBlocklist)) {
            return DnsDecision.BLOCK_CATEGORY
        }
        return DnsDecision.ALLOW
    }
}
