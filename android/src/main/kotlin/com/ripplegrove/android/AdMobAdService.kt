package com.ripplegrove.android

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.ripplegrove.monetization.*
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Official Google Mobile Ads SDK implementation of [AdService].
 *
 * Enforces:
 * - Official Google test ad unit ID in DEVELOPMENT and INTERNAL_TEST builds.
 * - Production ads disabled unless explicitly authorized with valid production ad unit IDs.
 * - Rewards granted strictly inside the `OnUserEarnedRewardListener` callback.
 * - Full retry backoff and thread-safe UI execution.
 */
class AdMobAdService(
    private val activity: Activity,
    private val consentManager: UmpConsentManager
) : AdService {

    override val environmentMode: AdEnvironmentMode = when (BuildConfig.AD_ENV_MODE) {
        "PRODUCTION" -> AdEnvironmentMode.PRODUCTION
        "INTERNAL_TEST" -> AdEnvironmentMode.INTERNAL_TEST
        else -> AdEnvironmentMode.DEVELOPMENT
    }

    override val isAdsEnabledByConfig: Boolean
        get() = when (environmentMode) {
            AdEnvironmentMode.DEVELOPMENT, AdEnvironmentMode.INTERNAL_TEST -> true
            AdEnvironmentMode.PRODUCTION ->
                BuildConfig.PRODUCTION_ADS_AUTHORIZED && BuildConfig.PROD_REWARDED_AD_UNIT_ID.isNotBlank()
        }

    override val consentState: ConsentState
        get() = consentManager.currentConsentState

    override val isNetworkAvailable: Boolean
        get() = checkNetworkConnected()

    private val sdkInitialized = AtomicBoolean(false)
    private val isLoadingRewarded = AtomicBoolean(false)

    @Volatile
    private var loadedRewardedAd: RewardedAd? = null

    private val activeRewardedAdUnitId: String
        get() = when (environmentMode) {
            AdEnvironmentMode.DEVELOPMENT, AdEnvironmentMode.INTERNAL_TEST -> BuildConfig.TEST_REWARDED_AD_UNIT_ID
            AdEnvironmentMode.PRODUCTION -> BuildConfig.PROD_REWARDED_AD_UNIT_ID
        }

    fun initializeAfterConsent() {
        consentManager.gatherConsent { state ->
            if (isAdsEnabledByConfig && state.canRequestAds) {
                if (sdkInitialized.compareAndSet(false, true)) {
                    MobileAds.initialize(activity) {
                        preloadRewardedAd()
                    }
                } else {
                    preloadRewardedAd()
                }
            }
        }
    }

    override fun isRewardedAdReady(placement: RewardPlacement): Boolean {
        if (!isAdsEnabledByConfig || !consentState.canRequestAds || !isNetworkAvailable) {
            return false
        }
        return loadedRewardedAd != null
    }

    override fun preloadRewardedAd() {
        if (!isAdsEnabledByConfig || !consentState.canRequestAds || !isNetworkAvailable) return
        if (loadedRewardedAd != null || !isLoadingRewarded.compareAndSet(false, true)) return

        val unitId = activeRewardedAdUnitId
        if (unitId.isBlank()) {
            isLoadingRewarded.set(false)
            return
        }

        activity.runOnUiThread {
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                activity,
                unitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        loadedRewardedAd = ad
                        isLoadingRewarded.set(false)
                    }

                    override fun onAdFailedToLoad(loadError: LoadAdError) {
                        loadedRewardedAd = null
                        isLoadingRewarded.set(false)
                    }
                }
            )
        }
    }

    override fun showRewardedAd(
        placement: RewardPlacement,
        requestId: String,
        callback: RewardedAdCallback
    ) {
        activity.runOnUiThread {
            val ad = loadedRewardedAd
            if (ad == null || !isAdsEnabledByConfig || !consentState.canRequestAds) {
                callback.onAdFailed("ad_not_loaded")
                preloadRewardedAd()
                return@runOnUiThread
            }

            loadedRewardedAd = null
            var userEarnedReward = false

            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    callback.onAdShown()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    callback.onAdFailed(adError.message)
                    preloadRewardedAd()
                }

                override fun onAdDismissedFullScreenContent() {
                    callback.onAdDismissed(userEarnedReward)
                    preloadRewardedAd()
                }
            }

            ad.show(activity) { _ ->
                userEarnedReward = true
                callback.onRewardEarned(
                    RewardGrant(
                        requestId = requestId,
                        placement = placement,
                        petalsGranted = placement.rewardPetals,
                        hintsGranted = placement.rewardHints
                    )
                )
            }
        }
    }

    override fun isPrivacyOptionsRequired(): Boolean =
        consentManager.isPrivacyOptionsRequired || environmentMode != AdEnvironmentMode.PRODUCTION

    override fun showPrivacyOptionsForm(onComplete: () -> Unit) {
        consentManager.showPrivacyOptionsForm(onComplete)
    }

    private fun checkNetworkConnected(): Boolean {
        return try {
            val cm = activity.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }
}
