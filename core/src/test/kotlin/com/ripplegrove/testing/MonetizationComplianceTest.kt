package com.ripplegrove.testing

import com.ripplegrove.monetization.*
import com.ripplegrove.presentation.Localization
import com.ripplegrove.progression.SaveManager
import org.junit.Assert.*
import org.junit.Test

/**
 * Verifies all 12 advertising edge cases and policy requirements from Section 8 & Section 14.
 */
class MonetizationComplianceTest {

    private fun createHarness(
        adService: MockAdService = MockAdService(),
        clockProvider: () -> Long = { 100_000L }
    ): Triple<SaveManager, MockAdService, RewardedAdCoordinator> {
        val saveManager = SaveManager(null)
        saveManager.updateSettings { it.copy(analyticsOptIn = true) }
        val analytics = LocalDiagnosticsAnalytics { saveManager.state.settings.analyticsOptIn }
        val coordinator = RewardedAdCoordinator(
            adService = adService,
            saveManager = saveManager,
            analytics = analytics,
            clockMillis = clockProvider,
            minIntervalBetweenRewardsMs = 1_000L
        )
        return Triple(saveManager, adService, coordinator)
    }

    @Test
    fun `1 - ads unavailable handled gracefully without crashing or granting reward`() {
        val (save, mockAd, coord) = createHarness(MockAdService(adReady = false))
        val initialPetals = save.state.flowerPetals
        var outcome: AdOutcome? = null

        coord.requestOptInRewardedAd(RewardPlacement.BONUS_FLOWERS) { outcome = it }

        assertTrue(outcome is AdOutcome.Unavailable)
        assertEquals(initialPetals, save.state.flowerPetals)
        assertTrue("Should trigger background preload when not ready", mockAd.adReady)
    }

    @Test
    fun `2 - no internet blocks ad request gracefully`() {
        val (save, _, coord) = createHarness(MockAdService(isNetworkAvailable = false))
        val initialPetals = save.state.flowerPetals
        var outcome: AdOutcome? = null

        assertFalse(coord.canOfferRewardedAd(RewardPlacement.BONUS_FLOWERS))
        coord.requestOptInRewardedAd(RewardPlacement.BONUS_FLOWERS) { outcome = it }

        assertEquals(AdOutcome.Unavailable("no_internet"), outcome)
        assertEquals(initialPetals, save.state.flowerPetals)
    }

    @Test
    fun `3 - user declines ads does not display ad or alter state`() {
        val (save, _, coord) = createHarness()
        val initialHints = save.state.hintTokens
        var outcome: AdOutcome? = null

        coord.requestOptInRewardedAd(RewardPlacement.PUZZLE_HINT, userConfirmedOptIn = false) { outcome = it }

        assertEquals(AdOutcome.UserDeclined, outcome)
        assertEquals(initialHints, save.state.hintTokens)
    }

    @Test
    fun `4 - reward successfully earned grants exact disclosed amount`() {
        val (save, _, coord) = createHarness()
        val initialPetals = save.state.flowerPetals
        var outcome: AdOutcome? = null

        coord.requestOptInRewardedAd(RewardPlacement.BONUS_FLOWERS) { outcome = it }

        assertTrue(outcome is AdOutcome.RewardEarned)
        assertEquals(initialPetals + RewardPlacement.BONUS_FLOWERS.rewardPetals, save.state.flowerPetals)
    }

    @Test
    fun `5 - ad closed without reward grants zero reward`() {
        val (save, _, coord) = createHarness(
            MockAdService(simulatedBehavior = MockAdService.SimulatedBehavior.CLOSE_EARLY_NO_REWARD)
        )
        val initialPetals = save.state.flowerPetals
        var outcome: AdOutcome? = null

        coord.requestOptInRewardedAd(RewardPlacement.BONUS_FLOWERS) { outcome = it }

        assertEquals(AdOutcome.ClosedWithoutReward, outcome)
        assertEquals("Dismissing ad early must NEVER award petals", initialPetals, save.state.flowerPetals)
    }

    @Test
    fun `6 - ad load failure prevents offering ad and does not grant reward`() {
        val (save, _, coord) = createHarness(
            MockAdService(simulatedBehavior = MockAdService.SimulatedBehavior.LOAD_FAILURE)
        )
        assertFalse(coord.canOfferRewardedAd(RewardPlacement.GARDEN_DECORATION))
        var outcome: AdOutcome? = null
        coord.requestOptInRewardedAd(RewardPlacement.GARDEN_DECORATION) { outcome = it }
        assertTrue(outcome is AdOutcome.Unavailable)
        assertEquals(20, save.state.flowerPetals)
    }

    @Test
    fun `7 - ad display failure reports FailedToShow and grants zero reward`() {
        val (save, _, coord) = createHarness(
            MockAdService(simulatedBehavior = MockAdService.SimulatedBehavior.DISPLAY_FAILURE)
        )
        var outcome: AdOutcome? = null
        coord.requestOptInRewardedAd(RewardPlacement.DISCOVERY_BONUS) { outcome = it }
        assertTrue(outcome is AdOutcome.FailedToShow)
        assertEquals(20, save.state.flowerPetals)
    }

    @Test
    fun `8 - activity interruption before reward callback grants zero reward`() {
        val (save, _, coord) = createHarness(
            MockAdService(simulatedBehavior = MockAdService.SimulatedBehavior.ACTIVITY_INTERRUPTION_BEFORE_REWARD)
        )
        var outcome: AdOutcome? = null
        coord.requestOptInRewardedAd(RewardPlacement.PUZZLE_HINT) { outcome = it }
        assertEquals(AdOutcome.ClosedWithoutReward, outcome)
        assertEquals(3, save.state.hintTokens)
    }

    @Test
    fun `9 & 12 - duplicate reward callback and repeated requestId are strictly idempotent`() {
        val (save, _, coord) = createHarness(
            MockAdService(simulatedBehavior = MockAdService.SimulatedBehavior.DUPLICATE_REWARD_CALLBACK)
        )
        val initialPetals = save.state.flowerPetals
        var callbackCount = 0

        coord.requestOptInRewardedAd(
            placement = RewardPlacement.BONUS_FLOWERS,
            customRequestId = "req_fixed_123"
        ) {
            callbackCount++
        }

        assertEquals("Outcome callback must fire only once", 1, callbackCount)
        assertEquals(
            "Duplicate SDK reward callback must grant reward exactly once",
            initialPetals + RewardPlacement.BONUS_FLOWERS.rewardPetals,
            save.state.flowerPetals
        )

        // Direct replay with the same requestId in SaveManager must be rejected
        val secondAttempt = save.applyIdempotentAdReward("req_fixed_123", petalsDelta = 25)
        assertFalse("SaveManager must reject already-processed requestId", secondAttempt)
        assertEquals(initialPetals + RewardPlacement.BONUS_FLOWERS.rewardPetals, save.state.flowerPetals)
    }

    @Test
    fun `10 - consent unavailable blocks ad requests`() {
        val (save, _, coord) = createHarness(
            MockAdService(consentState = ConsentState.DECLINED_OR_UNAVAILABLE)
        )
        assertFalse(coord.canOfferRewardedAd(RewardPlacement.PUZZLE_HINT))
        var outcome: AdOutcome? = null
        coord.requestOptInRewardedAd(RewardPlacement.PUZZLE_HINT) { outcome = it }
        assertEquals(AdOutcome.Unavailable("consent_unavailable"), outcome)
        assertEquals(3, save.state.hintTokens)
    }

    @Test
    fun `11 - ads disabled by configuration blocks ad requests`() {
        val (save, _, coord) = createHarness(
            MockAdService(
                environmentMode = AdEnvironmentMode.PRODUCTION,
                isAdsEnabledByConfig = false
            )
        )
        assertFalse(coord.canOfferRewardedAd(RewardPlacement.BONUS_FLOWERS))
        var outcome: AdOutcome? = null
        coord.requestOptInRewardedAd(RewardPlacement.BONUS_FLOWERS) { outcome = it }
        assertEquals(AdOutcome.Unavailable("ads_disabled_by_config"), outcome)
        assertEquals(20, save.state.flowerPetals)
    }

    @Test
    fun `interstitial policy guard is disabled in v1_0 and enforces conservative caps when tested`() {
        val guard = InterstitialPolicyGuard()
        assertFalse("Interstitials must be disabled by default in v1.0", guard.isFeatureFlagEnabled)
        repeat(10) { guard.onLevelCompleted() }
        assertFalse(
            guard.isEligibleAtNaturalLevelTransition(
                totalCompletedLevels = 20,
                currentEpochSec = 1000L,
                lastRewardedAdEpochSec = 0L,
                consentCanRequestAds = true,
                isAdReady = true
            )
        )

        // Verify conservative rules if feature flag is tested
        guard.isFeatureFlagEnabled = true
        assertFalse(
            "Never show during onboarding (first 5 levels)",
            guard.isEligibleAtNaturalLevelTransition(5, 1000L, 0L, true, true)
        )
        assertFalse(
            "Skip when a rewarded ad was recently viewed",
            guard.isEligibleAtNaturalLevelTransition(12, 1000L, 950L, true, true)
        )
        assertTrue(
            guard.isEligibleAtNaturalLevelTransition(12, 1000L, 0L, true, true)
        )
        guard.recordInterstitialShown(1000L)
        guard.onLevelCompleted()
        assertFalse(
            "Must require at least 4 completed levels and 180s between interstitials",
            guard.isEligibleAtNaturalLevelTransition(13, 1050L, 0L, true, true)
        )
    }

    @Test
    fun `english and turkish localizations exist for all key UI and ad labels`() {
        val keys = listOf(
            "app_title", "app_subtitle", "menu_play", "menu_daily", "menu_sanctuary",
            "ad_btn_hint", "ad_btn_bonus_petals", "ad_btn_garden_bonus", "ad_btn_discovery_bonus",
            "region_1_title", "region_6_title", "victory_title", "settings_title"
        )
        for (k in keys) {
            val enVal = Localization.get(k, "en")
            val trVal = Localization.get(k, "tr")
            assertNotEquals("Missing EN key $k", k, enVal)
            assertNotEquals("Missing TR key $k", k, trVal)
        }
    }
}
