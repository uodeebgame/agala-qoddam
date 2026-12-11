package com.egyphs.agalaqoddam.ads

object AdConfig {
    /**
     * Flip to true ONLY after replacing test IDs with live Play Console / AdMob IDs
     * prior to tagging a v* production release.
     */
    const val IS_PRODUCTION = true

    // TODO: Replace with your LIVE AdMob IDs from the AdMob Console before production release.
    // Test IDs must NOT ship to production (invalid-traffic / AdMob suspension risk).
    const val ADMOB_APP_ID = "ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY" // LIVE: replace with your AdMob App ID
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ" // LIVE: replace with your rewarded ad unit ID
    const val BANNER_AD_UNIT_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ" // LIVE: replace with your banner ad unit ID (optional)
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ" // LIVE: replace with your interstitial ad unit ID

    const val AUTO_INTERSTITIALS_ENABLED = true

    const val AD_CACHE_TTL_MS = 4 * 60 * 60 * 1000L // 4 hours
    const val INTERSTITIAL_COOLDOWN_MS = 90_000L    // 90 seconds
    const val INTERSTITIAL_MIN_LEVEL = 4            // Skip Levels 1-3

    // --- Rewarded ad policy (SKILL.md Phase 6.1) ---
    const val REWARDED_MAX_IMPRESSIONS_PER_SESSION = 3  // Cap at 3 impressions per session
    const val REWARDED_COOLDOWN_MS = 60_000L           // 60s cooldown between impressions
    const val REWARDED_RETRY_MAX_ATTEMPTS = 3          // Bounded retry attempts on load failure
    const val REWARDED_RETRY_BACKOFF_BASE_MS = 30_000L // 30s base backoff between retries
}
