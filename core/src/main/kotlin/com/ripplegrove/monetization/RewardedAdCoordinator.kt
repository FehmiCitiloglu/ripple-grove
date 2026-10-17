package com.ripplegrove.monetization

import com.ripplegrove.progression.SaveManager
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates opt-in rewarded advertisements, enforcing:
 * - Strict opt-in confirmation (user can decline before or during flow).
 * - Consent and configuration verification before ad requests.
 * - Reward delivery ONLY on the verified reward-earned callback (never merely on display or dismissal).
 * - Idempotent reward processing keyed by unique [requestId] so duplicate callbacks, race conditions,
 *   or Activity recreations never award duplicate rewards.
 * - Conservative frequency protection.
 */
class RewardedAdCoordinator(
    val adService: AdService,
    private val saveManager: SaveManager,
    private val analytics: AnalyticsService,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val minIntervalBetweenRewardsMs: Long = 5_000L
) {
    private val requestCounter = AtomicLong(1L)
    private var lastRewardGrantedAtMs: Long = -1_000_000L

    var lastRewardedShownAtMs: Long = -1_000_000L
        private set

    fun nextRequestId(placement: RewardPlacement): String {
        return "${placement.id}_${clockMillis()}_${requestCounter.getAndIncrement()}_${UUID.randomUUID().toString().take(8)}"
    }

    fun canOfferRewardedAd(placement: RewardPlacement): Boolean {
        if (!adService.isAdsEnabledByConfig) return false
        if (!adService.consentState.canRequestAds) return false
        if (!adService.isNetworkAvailable) return false
        if (clockMillis() - lastRewardGrantedAtMs < minIntervalBetweenRewardsMs) return false
        return adService.isRewardedAdReady(placement)
    }

    /**
     * Initiates an opt-in rewarded ad flow.
     * If [userConfirmedOptIn] is false, immediately returns [AdOutcome.UserDeclined] without requesting or showing an ad.
     */
    fun requestOptInRewardedAd(
        placement: RewardPlacement,
        userConfirmedOptIn: Boolean = true,
        customRequestId: String? = null,
        onResult: (AdOutcome) -> Unit
    ) {
        if (!userConfirmedOptIn) {
            analytics.logEvent("rewarded_ad_declined", mapOf("placement" to placement.id))
            onResult(AdOutcome.UserDeclined)
            return
        }

        if (!adService.isAdsEnabledByConfig) {
            onResult(AdOutcome.Unavailable("ads_disabled_by_config"))
            return
        }

        if (!adService.consentState.canRequestAds) {
            onResult(AdOutcome.Unavailable("consent_unavailable"))
            return
        }

        if (!adService.isNetworkAvailable) {
            onResult(AdOutcome.Unavailable("no_internet"))
            return
        }

        if (clockMillis() - lastRewardGrantedAtMs < minIntervalBetweenRewardsMs) {
            onResult(AdOutcome.Unavailable("cooldown_active"))
            return
        }

        if (!adService.isRewardedAdReady(placement)) {
            analytics.logEvent("rewarded_ad_not_ready", mapOf("placement" to placement.id))
            adService.preloadRewardedAd()
            onResult(AdOutcome.Unavailable("ad_not_loaded"))
            return
        }

        val reqId = customRequestId ?: nextRequestId(placement)
        analytics.logEvent("rewarded_ad_opt_in", mapOf("placement" to placement.id, "requestId" to reqId))

        var rewardCommittedForThisSession = false
        var finalCallbackDelivered = false

        adService.showRewardedAd(
            placement = placement,
            requestId = reqId,
            callback = object : RewardedAdCallback {
                override fun onAdShown() {
                    lastRewardedShownAtMs = clockMillis()
                }

                override fun onRewardEarned(grant: RewardGrant) {
                    // Idempotently apply reward in SaveManager using grant.requestId
                    val applied = saveManager.applyIdempotentAdReward(
                        requestId = grant.requestId,
                        petalsDelta = grant.petalsGranted,
                        hintsDelta = grant.hintsGranted
                    )
                    if (applied) {
                        rewardCommittedForThisSession = true
                        lastRewardGrantedAtMs = clockMillis()
                        analytics.logEvent(
                            "reward_earned",
                            mapOf(
                                "placement" to placement.id,
                                "requestId" to grant.requestId,
                                "petals" to grant.petalsGranted.toString(),
                                "hints" to grant.hintsGranted.toString()
                            )
                        )
                        if (!finalCallbackDelivered) {
                            finalCallbackDelivered = true
                            onResult(AdOutcome.RewardEarned(grant))
                        }
                    }
                }

                override fun onAdDismissed(rewardWasEarned: Boolean) {
                    adService.preloadRewardedAd()
                    if (!rewardCommittedForThisSession && !finalCallbackDelivered) {
                        finalCallbackDelivered = true
                        analytics.logEvent("rewarded_ad_closed_without_reward", mapOf("placement" to placement.id))
                        onResult(AdOutcome.ClosedWithoutReward)
                    }
                }

                override fun onAdFailed(reason: String) {
                    analytics.logEvent("rewarded_ad_failed", mapOf("placement" to placement.id, "reason" to reason))
                    if (!finalCallbackDelivered) {
                        finalCallbackDelivered = true
                        onResult(AdOutcome.FailedToShow(reason))
                    }
                }
            }
        )
    }
}

/**
 * Optional, feature-flag-controlled interstitial policy guard (Section 8.4).
 * Kept strictly DISABLED in version 1.0 (enabled = false by default).
 */
class InterstitialPolicyGuard(
    var isFeatureFlagEnabled: Boolean = false,
    private val minCompletedLevelsForOnboarding: Int = 5,
    private val minLevelsBetweenInterstitials: Int = 4,
    private val minSecondsBetweenInterstitials: Long = 180L,
    private val minSecondsAfterRewardedAd: Long = 120L
) {
    private var levelsCompletedSinceLastInterstitial: Int = 0
    private var lastInterstitialShownEpochSec: Long = -10_000L

    fun onLevelCompleted() {
        levelsCompletedSinceLastInterstitial++
    }

    fun isEligibleAtNaturalLevelTransition(
        totalCompletedLevels: Int,
        currentEpochSec: Long,
        lastRewardedAdEpochSec: Long,
        consentCanRequestAds: Boolean,
        isAdReady: Boolean
    ): Boolean {
        if (!isFeatureFlagEnabled) return false
        if (!consentCanRequestAds || !isAdReady) return false
        if (totalCompletedLevels <= minCompletedLevelsForOnboarding) return false
        if (levelsCompletedSinceLastInterstitial < minLevelsBetweenInterstitials) return false
        if (currentEpochSec - lastInterstitialShownEpochSec < minSecondsBetweenInterstitials) return false
        if (currentEpochSec - lastRewardedAdEpochSec < minSecondsAfterRewardedAd) return false
        return true
    }

    fun recordInterstitialShown(currentEpochSec: Long) {
        levelsCompletedSinceLastInterstitial = 0
        lastInterstitialShownEpochSec = currentEpochSec
    }
}

/**
 * Functional Mock AdService (Section 8.3 & Section 14) for validating reward flows, offline resilience,
 * and edge cases without simulating real production impressions or revenue.
 */
class MockAdService(
    override var environmentMode: AdEnvironmentMode = AdEnvironmentMode.DEVELOPMENT,
    override var isAdsEnabledByConfig: Boolean = true,
    override var consentState: ConsentState = ConsentState.OBTAINED,
    override var isNetworkAvailable: Boolean = true,
    var adReady: Boolean = true,
    var simulatedBehavior: SimulatedBehavior = SimulatedBehavior.COMPLETE_WITH_REWARD
) : AdService {

    enum class SimulatedBehavior {
        COMPLETE_WITH_REWARD,
        CLOSE_EARLY_NO_REWARD,
        LOAD_FAILURE,
        DISPLAY_FAILURE,
        DUPLICATE_REWARD_CALLBACK,
        ACTIVITY_INTERRUPTION_BEFORE_REWARD
    }

    override fun isRewardedAdReady(placement: RewardPlacement): Boolean {
        if (!isAdsEnabledByConfig || !consentState.canRequestAds || !isNetworkAvailable) return false
        if (simulatedBehavior == SimulatedBehavior.LOAD_FAILURE) return false
        return adReady
    }

    override fun preloadRewardedAd() {
        if (isAdsEnabledByConfig && consentState.canRequestAds && isNetworkAvailable &&
            simulatedBehavior != SimulatedBehavior.LOAD_FAILURE
        ) {
            adReady = true
        }
    }

    override fun showRewardedAd(
        placement: RewardPlacement,
        requestId: String,
        callback: RewardedAdCallback
    ) {
        if (!isRewardedAdReady(placement)) {
            callback.onAdFailed("ad_not_ready")
            return
        }

        val grant = RewardGrant(
            requestId = requestId,
            placement = placement,
            petalsGranted = placement.rewardPetals,
            hintsGranted = placement.rewardHints
        )

        when (simulatedBehavior) {
            SimulatedBehavior.COMPLETE_WITH_REWARD -> {
                callback.onAdShown()
                callback.onRewardEarned(grant)
                callback.onAdDismissed(true)
            }
            SimulatedBehavior.CLOSE_EARLY_NO_REWARD -> {
                callback.onAdShown()
                callback.onAdDismissed(false)
            }
            SimulatedBehavior.LOAD_FAILURE -> {
                callback.onAdFailed("load_failed")
            }
            SimulatedBehavior.DISPLAY_FAILURE -> {
                callback.onAdFailed("display_failed")
            }
            SimulatedBehavior.DUPLICATE_REWARD_CALLBACK -> {
                callback.onAdShown()
                callback.onRewardEarned(grant)
                // Simulate accidental duplicate SDK callback or Activity recreation retry with same requestId
                callback.onRewardEarned(grant)
                callback.onAdDismissed(true)
            }
            SimulatedBehavior.ACTIVITY_INTERRUPTION_BEFORE_REWARD -> {
                callback.onAdShown()
                callback.onAdDismissed(false)
            }
        }
    }

    override fun isPrivacyOptionsRequired(): Boolean = true

    override fun showPrivacyOptionsForm(onComplete: () -> Unit) {
        onComplete()
    }
}
