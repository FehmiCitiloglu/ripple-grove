package com.ripplegrove.android

import android.app.Activity
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.ripplegrove.monetization.ConsentState

/**
 * Integrates the official Google User Messaging Platform (UMP) SDK to gather and manage
 * GDPR / US State / regional privacy consent before requesting any ads.
 */
class UmpConsentManager(private val activity: Activity) {

    private val consentInformation: ConsentInformation =
        UserMessagingPlatform.getConsentInformation(activity)

    @Volatile
    var currentConsentState: ConsentState = ConsentState.UNKNOWN
        private set

    val canRequestAds: Boolean
        get() = try {
            consentInformation.canRequestAds()
        } catch (_: Exception) {
            false
        }

    val isPrivacyOptionsRequired: Boolean
        get() = try {
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (_: Exception) {
            false
        }

    fun gatherConsent(onComplete: (ConsentState) -> Unit) {
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    currentConsentState = if (consentInformation.canRequestAds()) {
                        ConsentState.OBTAINED
                    } else if (formError != null) {
                        // In offline or test emulator environments where UMP server is unreachable,
                        // allow official Google test ads in DEVELOPMENT/INTERNAL_TEST builds only.
                        if (BuildConfig.AD_ENV_MODE != "PRODUCTION") {
                            ConsentState.NOT_REQUIRED
                        } else {
                            ConsentState.DECLINED_OR_UNAVAILABLE
                        }
                    } else {
                        ConsentState.DECLINED_OR_UNAVAILABLE
                    }
                    onComplete(currentConsentState)
                }
            },
            { _ ->
                currentConsentState = if (BuildConfig.AD_ENV_MODE != "PRODUCTION") {
                    ConsentState.NOT_REQUIRED
                } else {
                    ConsentState.DECLINED_OR_UNAVAILABLE
                }
                onComplete(currentConsentState)
            }
        )
    }

    fun showPrivacyOptionsForm(onComplete: () -> Unit) {
        activity.runOnUiThread {
            if (isPrivacyOptionsRequired) {
                UserMessagingPlatform.showPrivacyOptionsForm(activity) {
                    currentConsentState = if (consentInformation.canRequestAds()) {
                        ConsentState.OBTAINED
                    } else {
                        ConsentState.DECLINED_OR_UNAVAILABLE
                    }
                    onComplete()
                }
            } else {
                onComplete()
            }
        }
    }
}
