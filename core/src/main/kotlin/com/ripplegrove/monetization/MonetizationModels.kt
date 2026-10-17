package com.ripplegrove.monetization

/**
 * The four opt-in rewarded ad opportunities defined in Section 8.1.
 * Every placement discloses its exact non-monetary gameplay reward upfront before opt-in.
 */
enum class RewardPlacement(
    val id: String,
    val rewardPetals: Int,
    val rewardHints: Int,
    val buttonLabelKey: String
) {
    PUZZLE_HINT("puzzle_hint", rewardPetals = 0, rewardHints = 1, buttonLabelKey = "ad_btn_hint"),
    BONUS_FLOWERS("bonus_flowers", rewardPetals = 25, rewardHints = 0, buttonLabelKey = "ad_btn_bonus_petals"),
    GARDEN_DECORATION("garden_decoration", rewardPetals = 30, rewardHints = 0, buttonLabelKey = "ad_btn_garden_bonus"),
    DISCOVERY_BONUS("discovery_bonus", rewardPetals = 20, rewardHints = 0, buttonLabelKey = "ad_btn_discovery_bonus")
}

enum class ConsentState {
    UNKNOWN,
    OBTAINED,
    NOT_REQUIRED,
    DECLINED_OR_UNAVAILABLE;

    val canRequestAds: Boolean
        get() = this == OBTAINED || this == NOT_REQUIRED
}

enum class AdEnvironmentMode {
    DEVELOPMENT,
    INTERNAL_TEST,
    PRODUCTION
}

data class RewardGrant(
    val requestId: String,
    val placement: RewardPlacement,
    val petalsGranted: Int,
    val hintsGranted: Int
)

sealed class AdOutcome {
    data class RewardEarned(val grant: RewardGrant) : AdOutcome()
    data object ClosedWithoutReward : AdOutcome()
    data object UserDeclined : AdOutcome()
    data class Unavailable(val reason: String) : AdOutcome()
    data class FailedToLoad(val reason: String) : AdOutcome()
    data class FailedToShow(val reason: String) : AdOutcome()
}

interface RewardedAdCallback {
    fun onAdShown() {}
    fun onRewardEarned(grant: RewardGrant)
    fun onAdDismissed(rewardWasEarned: Boolean)
    fun onAdFailed(reason: String)
}

/**
 * Platform-independent abstraction for Advertising and Privacy Consent.
 * Game logic in :core depends strictly on this interface, never on Google Mobile Ads classes.
 */
interface AdService {
    val environmentMode: AdEnvironmentMode
    val isAdsEnabledByConfig: Boolean
    val consentState: ConsentState
    val isNetworkAvailable: Boolean

    fun isRewardedAdReady(placement: RewardPlacement): Boolean
    fun preloadRewardedAd()
    fun showRewardedAd(
        placement: RewardPlacement,
        requestId: String,
        callback: RewardedAdCallback
    )

    fun isPrivacyOptionsRequired(): Boolean
    fun showPrivacyOptionsForm(onComplete: () -> Unit)
}

/**
 * Privacy-conscious analytics abstraction (Section 13).
 * Tracks local gameplay & monetization health only when permitted by user settings.
 */
interface AnalyticsService {
    fun logEvent(name: String, params: Map<String, String> = emptyMap())
    fun getRecordedEvents(): List<Pair<String, Map<String, String>>>
}

class LocalDiagnosticsAnalytics(
    private val isPermittedProvider: () -> Boolean
) : AnalyticsService {
    private val events = mutableListOf<Pair<String, Map<String, String>>>()

    @Synchronized
    override fun logEvent(name: String, params: Map<String, String>) {
        if (!isPermittedProvider()) return
        if (events.size >= 500) {
            events.removeAt(0)
        }
        events.add(name to params)
    }

    @Synchronized
    override fun getRecordedEvents(): List<Pair<String, Map<String, String>>> = events.toList()
}
