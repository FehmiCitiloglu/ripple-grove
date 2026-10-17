package com.ripplegrove.monetization

/** No network, SDK initialization, ad loading, or rewards in the ad-free release. */
object DisabledAdService : AdService {
    override val environmentMode = AdEnvironmentMode.PRODUCTION
    override val isAdsEnabledByConfig = false
    override val consentState = ConsentState.NOT_REQUIRED
    override val isNetworkAvailable = false

    override fun isRewardedAdReady(placement: RewardPlacement) = false
    override fun preloadRewardedAd() = Unit

    override fun showRewardedAd(
        placement: RewardPlacement,
        requestId: String,
        callback: RewardedAdCallback
    ) {
        callback.onAdFailed("ads_disabled_by_config")
    }

    override fun isPrivacyOptionsRequired() = false
    override fun showPrivacyOptionsForm(onComplete: () -> Unit) = onComplete()
}
