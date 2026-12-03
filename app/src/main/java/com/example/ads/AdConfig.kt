package com.example.ads

object AdConfig {
    /**
     * Flip to true ONLY after replacing test IDs with live Play Console / AdMob IDs
     * prior to tagging a v* production release.
     */
    const val IS_PRODUCTION = false

    const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    const val AUTO_INTERSTITIALS_ENABLED = false

    const val AD_CACHE_TTL_MS = 4 * 60 * 60 * 1000L // 4 hours
    const val INTERSTITIAL_COOLDOWN_MS = 90_000L    // 90 seconds
    const val INTERSTITIAL_MIN_LEVEL = 4            // Skip Levels 1-3
}
