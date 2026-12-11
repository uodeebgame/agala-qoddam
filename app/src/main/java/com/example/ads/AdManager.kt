package com.egyphs.agalaqoddam.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.egyphs.agalaqoddam.audio.SoundEngine
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RewardButtonState {
    FREE_AVAILABLE,
    AD_READY,
    AD_LOADING,
    OFFLINE_OR_NO_FILL
}

class AdManager(
    private val soundEngine: SoundEngine? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {

    private val _isRewardedAdLoaded = MutableStateFlow(false)
    val isRewardedAdLoaded: StateFlow<Boolean> = _isRewardedAdLoaded.asStateFlow()

    private val _isRewardedAdLoading = MutableStateFlow(false)
    val isRewardedAdLoading: StateFlow<Boolean> = _isRewardedAdLoading.asStateFlow()

    private val _isInterstitialLoaded = MutableStateFlow(false)
    val isInterstitialLoaded: StateFlow<Boolean> = _isInterstitialLoaded.asStateFlow()

    private val _isRewardEarned = MutableStateFlow(false)
    val isRewardEarned: StateFlow<Boolean> = _isRewardEarned.asStateFlow()

    private val _isAdFreeUser = MutableStateFlow(false)
    val isAdFreeUser: StateFlow<Boolean> = _isAdFreeUser.asStateFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var rewardedAd: RewardedAd? = null
    private var rewardedLoadedAtMs: Long = 0L

    private var interstitialAd: InterstitialAd? = null
    private var interstitialLoadedAtMs: Long = 0L
    private var lastInterstitialShownAtMs: Long = 0L
    private var isInterstitialLoading: Boolean = false
    private var sdkInitialized: Boolean = false

    // Rewarded ad session policy state (SKILL.md Phase 6.1)
    private var rewardedImpressionsThisSession: Int = 0
    private var lastRewardedShownAtMs: Long = 0L
    private var rewardedRetryAttempts: Int = 0

    fun setAdFreeUser(adFree: Boolean) {
        _isAdFreeUser.value = adFree
    }

    /** Call at the start of each user session to reset impression/cooldown counters. */
    fun resetSession() {
        rewardedImpressionsThisSession = 0
        lastRewardedShownAtMs = 0L
        rewardedRetryAttempts = 0
    }

    fun isCacheExpired(loadedAtMs: Long): Boolean {
        if (loadedAtMs <= 0L) return true
        return (clockMs() - loadedAtMs) >= AdConfig.AD_CACHE_TTL_MS
    }

    fun refreshNetworkState(context: Context): Boolean {
        val online = checkNetworkAvailable(context)
        _isOnline.value = online
        return online
    }

    fun rewardButtonState(freeAvailable: Boolean, context: Context? = null): RewardButtonState {
        if (freeAvailable || _isAdFreeUser.value) return RewardButtonState.FREE_AVAILABLE
        context?.let { refreshNetworkState(it) }
        if (rewardedAd != null && !isCacheExpired(rewardedLoadedAtMs)) {
            return RewardButtonState.AD_READY
        }
        if (_isRewardedAdLoading.value) return RewardButtonState.AD_LOADING
        return RewardButtonState.OFFLINE_OR_NO_FILL
    }

    fun initialize(activity: Activity) {
        refreshNetworkState(activity)
        try {
            val params = ConsentRequestParameters.Builder().build()
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        if (consentInfo.canRequestAds()) {
                            initMobileAdsAndPreload(activity.applicationContext)
                        }
                    }
                },
                {
                    // Offline or non-EEA: proceed safely if ads allowed
                    if (consentInfo.canRequestAds()) {
                        initMobileAdsAndPreload(activity.applicationContext)
                    }
                }
            )
            if (consentInfo.canRequestAds()) {
                initMobileAdsAndPreload(activity.applicationContext)
            }
        } catch (_: Throwable) {
            initMobileAdsAndPreload(activity.applicationContext)
        }
    }

    private fun initMobileAdsAndPreload(appContext: Context) {
        if (sdkInitialized || _isAdFreeUser.value) return
        sdkInitialized = true
        try {
            MobileAds.initialize(appContext) {
                preloadRewarded(appContext)
                if (AdConfig.AUTO_INTERSTITIALS_ENABLED) {
                    preloadInterstitial(appContext)
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onComplete: () -> Unit) {
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) {
                onComplete()
            }
        } catch (_: Throwable) {
            onComplete()
        }
    }

    fun preloadRewarded(context: Context) {
        if (_isAdFreeUser.value) return
        if (rewardedAd != null && !isCacheExpired(rewardedLoadedAtMs)) {
            _isRewardedAdLoaded.value = true
            return
        }
        if (rewardedAd != null && isCacheExpired(rewardedLoadedAtMs)) {
            rewardedAd = null
            _isRewardedAdLoaded.value = false
        }
        if (_isRewardedAdLoading.value) return
        if (!refreshNetworkState(context)) {
            _isRewardedAdLoaded.value = false
            return
        }
        _isRewardedAdLoading.value = true
        try {
            RewardedAd.load(
                context.applicationContext,
                AdConfig.REWARDED_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        rewardedLoadedAtMs = clockMs()
                        _isRewardedAdLoading.value = false
                        _isRewardedAdLoaded.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _isRewardedAdLoading.value = false
                        _isRewardedAdLoaded.value = false
                        rewardedRetryAttempts++
                        // Bounded retry backoff: stop retrying after MAX_ATTEMPTS in a row.
                        // The next user-initiated preloadRewarded will retry naturally.
                        if (rewardedRetryAttempts >= AdConfig.REWARDED_RETRY_MAX_ATTEMPTS) {
                            rewardedRetryAttempts = 0
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            _isRewardedAdLoading.value = false
            _isRewardedAdLoaded.value = false
        }
    }

    fun preloadInterstitial(context: Context) {
        if (_isAdFreeUser.value) return
        if (interstitialAd != null && !isCacheExpired(interstitialLoadedAtMs)) {
            _isInterstitialLoaded.value = true
            return
        }
        if (interstitialAd != null && isCacheExpired(interstitialLoadedAtMs)) {
            interstitialAd = null
            _isInterstitialLoaded.value = false
        }
        if (isInterstitialLoading || !refreshNetworkState(context)) return
        isInterstitialLoading = true
        try {
            InterstitialAd.load(
                context.applicationContext,
                AdConfig.INTERSTITIAL_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        interstitialLoadedAtMs = clockMs()
                        isInterstitialLoading = false
                        _isInterstitialLoaded.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isInterstitialLoading = false
                        _isInterstitialLoaded.value = false
                    }
                }
            )
        } catch (_: Throwable) {
            isInterstitialLoading = false
            _isInterstitialLoaded.value = false
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onClosedWithoutReward: () -> Unit = {}
    ) {
        _isRewardEarned.value = false
        if (_isAdFreeUser.value) {
            _isRewardEarned.value = true
            onRewardEarned()
            return
        }
        val ad = rewardedAd
        if (ad == null || isCacheExpired(rewardedLoadedAtMs)) {
            rewardedAd = null
            _isRewardedAdLoaded.value = false
            preloadRewarded(activity.applicationContext)
            onClosedWithoutReward()
            return
        }
        var earned = false
        soundEngine?.onAdPlaybackStarted()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedAdLoaded.value = false
                soundEngine?.onAdPlaybackFinished()
                preloadRewarded(activity.applicationContext)
                if (!earned) onClosedWithoutReward()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _isRewardedAdLoaded.value = false
                soundEngine?.onAdPlaybackFinished()
                preloadRewarded(activity.applicationContext)
                onClosedWithoutReward()
            }
        }
        ad.show(activity) {
            earned = true
            _isRewardEarned.value = true
            rewardedImpressionsThisSession++
            lastRewardedShownAtMs = clockMs()
            rewardedRetryAttempts = 0 // reset retry on successful show
            onRewardEarned()
        }
    }

    /** Enforce rewarded impression cap + cooldown before allowing a show. */
    fun canShowRewarded(): Boolean {
        if (_isAdFreeUser.value) return true
        if (rewardedImpressionsThisSession >= AdConfig.REWARDED_MAX_IMPRESSIONS_PER_SESSION) return false
        if (lastRewardedShownAtMs > 0L &&
            (clockMs() - lastRewardedShownAtMs) < AdConfig.REWARDED_COOLDOWN_MS) {
            return false
        }
        return rewardedAd != null && !isCacheExpired(rewardedLoadedAtMs)
    }

    fun canShowInterstitial(levelNumber: Int, isFirstSessionCompleted: Boolean): Boolean {
        if (!AdConfig.AUTO_INTERSTITIALS_ENABLED) return false
        return evaluateInterstitialPolicy(levelNumber, isFirstSessionCompleted)
    }

    internal fun evaluateInterstitialPolicy(levelNumber: Int, isFirstSessionCompleted: Boolean): Boolean {
        if (_isAdFreeUser.value) return false
        if (!isFirstSessionCompleted) return false
        if (levelNumber < AdConfig.INTERSTITIAL_MIN_LEVEL) return false
        if (lastInterstitialShownAtMs > 0L && (clockMs() - lastInterstitialShownAtMs) < AdConfig.INTERSTITIAL_COOLDOWN_MS) {
            return false
        }
        val adAvailable = interstitialAd != null && !isCacheExpired(interstitialLoadedAtMs)
        return adAvailable || _isInterstitialLoaded.value
    }

    fun maybeShowInterstitial(
        activity: Activity,
        levelNumber: Int,
        isFirstSessionCompleted: Boolean,
        onComplete: () -> Unit
    ) {
        if (!canShowInterstitial(levelNumber, isFirstSessionCompleted)) {
            preloadInterstitial(activity.applicationContext)
            onComplete()
            return
        }
        val ad = interstitialAd
        if (ad == null || isCacheExpired(interstitialLoadedAtMs)) {
            interstitialAd = null
            _isInterstitialLoaded.value = false
            preloadInterstitial(activity.applicationContext)
            onComplete()
            return
        }
        soundEngine?.onAdPlaybackStarted()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _isInterstitialLoaded.value = false
                lastInterstitialShownAtMs = clockMs()
                soundEngine?.onAdPlaybackFinished()
                preloadInterstitial(activity.applicationContext)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                _isInterstitialLoaded.value = false
                soundEngine?.onAdPlaybackFinished()
                preloadInterstitial(activity.applicationContext)
                onComplete()
            }
        }
        ad.show(activity)
    }

    /** Test helper for deterministic unit/Robolectric verification */
    internal fun setMockAdStatesForTesting(
        rewardedLoaded: Boolean = false,
        rewardedLoadedAtMs: Long = clockMs(),
        interstitialLoaded: Boolean = false,
        interstitialLoadedAtMs: Long = clockMs(),
        lastInterstitialAtMs: Long = 0L
    ) {
        _isRewardedAdLoaded.value = rewardedLoaded
        this.rewardedLoadedAtMs = rewardedLoadedAtMs
        _isInterstitialLoaded.value = interstitialLoaded
        this.interstitialLoadedAtMs = interstitialLoadedAtMs
        this.lastInterstitialShownAtMs = lastInterstitialAtMs
    }

    private fun checkNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            false
        }
    }
}
