package com.egyphs.agalaqoddam.ads

import com.egyphs.agalaqoddam.BuildConfig

/**
 * Every ad id lives in app/build.gradle.kts and arrives here through BuildConfig:
 * the four live ids in release, Google's test ids in debug. Do not paste ids in this file.
 */
object AdConfig {
    /** Set per build type in build.gradle.kts: true for release, false for debug. */
    val IS_PRODUCTION: Boolean = BuildConfig.IS_PRODUCTION

    val ADMOB_APP_ID: String =
        if (IS_PRODUCTION) BuildConfig.ADMOB_PROD_APP_ID else BuildConfig.ADMOB_TEST_APP_ID
    val REWARDED_AD_UNIT_ID: String =
        if (IS_PRODUCTION) BuildConfig.ADMOB_PROD_REWARDED_ID else BuildConfig.ADMOB_TEST_REWARDED_ID
    val INTERSTITIAL_AD_UNIT_ID: String =
        if (IS_PRODUCTION) BuildConfig.ADMOB_PROD_INTERSTITIAL_ID else BuildConfig.ADMOB_TEST_INTERSTITIAL_ID
    val BANNER_AD_UNIT_ID: String =
        if (IS_PRODUCTION) BuildConfig.ADMOB_PROD_BANNER_ID else BuildConfig.ADMOB_TEST_BANNER_ID

    /** Kept off until the interstitial has been tried on a real device. */
    val AUTO_INTERSTITIALS_ENABLED: Boolean = false

    const val AD_CACHE_TTL_MS = 4 * 60 * 60 * 1000L // 4 hours
    const val INTERSTITIAL_COOLDOWN_MS = 90_000L    // 90 seconds
    const val INTERSTITIAL_MIN_LEVEL = 4            // Skip Levels 1-3

    // Rewarded ad policy
    const val REWARDED_MAX_IMPRESSIONS_PER_SESSION = 3  // Cap at 3 impressions per session
    const val REWARDED_COOLDOWN_MS = 60_000L           // 60s cooldown between impressions
}
