package com.ripplegrove.testing

import com.ripplegrove.monetization.AdOutcome
import com.ripplegrove.monetization.DisabledAdService
import com.ripplegrove.monetization.LocalDiagnosticsAnalytics
import com.ripplegrove.monetization.RewardGrant
import com.ripplegrove.monetization.RewardPlacement
import com.ripplegrove.monetization.RewardedAdCallback
import com.ripplegrove.monetization.RewardedAdCoordinator
import com.ripplegrove.progression.SaveManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdFreeReleaseTest {
    @Test
    fun `ad-free runtime refuses every legacy placement without changing saved rewards`() {
        val save = SaveManager(null)
        val initialState = save.state
        val coordinator = RewardedAdCoordinator(
            adService = DisabledAdService,
            saveManager = save,
            analytics = LocalDiagnosticsAnalytics { false }
        )

        for (placement in RewardPlacement.entries) {
            DisabledAdService.preloadRewardedAd()
            assertFalse(coordinator.canOfferRewardedAd(placement))
            assertFalse(DisabledAdService.isRewardedAdReady(placement))
            var result: AdOutcome? = null
            coordinator.requestOptInRewardedAd(placement, userConfirmedOptIn = true) { result = it }
            assertEquals(AdOutcome.Unavailable("ads_disabled_by_config"), result)
        }

        assertEquals(initialState, save.state)
        assertTrue(save.state.processedRewardRequestIds.isEmpty())
    }

    @Test
    fun `direct legacy show calls cannot display ads or grant rewards`() {
        var failures = 0
        var shown = 0
        var rewards = 0
        var dismissals = 0
        for (placement in RewardPlacement.entries) {
            DisabledAdService.showRewardedAd(placement, "legacy_${placement.id}", object : RewardedAdCallback {
                override fun onAdShown() { shown++ }
                override fun onRewardEarned(grant: RewardGrant) { rewards++ }
                override fun onAdDismissed(rewardWasEarned: Boolean) { dismissals++ }
                override fun onAdFailed(reason: String) {
                    assertEquals("ads_disabled_by_config", reason)
                    failures++
                }
            })
        }
        assertEquals(RewardPlacement.entries.size, failures)
        assertEquals(0, shown)
        assertEquals(0, rewards)
        assertEquals(0, dismissals)
        assertFalse(DisabledAdService.isPrivacyOptionsRequired())
    }
}
