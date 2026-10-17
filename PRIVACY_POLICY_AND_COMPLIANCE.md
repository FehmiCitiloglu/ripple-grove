# Privacy Policy, Data Safety & AdMob Compliance Guide — Ripple Grove

> **Important Disclaimer:** Google Play and Google AdMob approval decisions are made solely by Google's review teams. This document reflects the actual technical implementation of **Ripple Grove — Living Rings** and provides the required checklists and templates for publishing. The publisher must host the finalized Privacy Policy at a public HTTPS URL and declare it in Google Play Console before submitting the app.

---

## 1. Privacy Policy Template (Based on Actual App & SDK Behavior)

```markdown
# Privacy Policy for Ripple Grove — Living Rings

**Effective Date:** [INSERT_PUBLICATION_DATE]
**Developer / Publisher:** [INSERT_DEVELOPER_OR_COMPANY_NAME]
**Contact Email:** [INSERT_CONTACT_EMAIL]

## 1. Overview
Ripple Grove — Living Rings ("the Game") is an offline-first mobile puzzle game for Android. You can play the Game without creating an account, signing in, or providing your name, email address, phone number, contacts, or precise geographical location.

## 2. Information Stored Locally on Your Device
All gameplay progress—including completed puzzle levels, Sanctuary Garden unlocks, Discovery Journal entries, Flower Petals, audio/haptic preferences, and language selection—is stored locally on your device in the application's private sandbox (`ripple_grove_save.json`).

## 3. Third-Party Advertising & Consent Management (Google AdMob & UMP)
The Game is free to play and offers **strictly optional, opt-in rewarded advertisements** (for example, choosing to watch an advertisement to receive an optional puzzle hint or bonus cosmetic Flower Petals).

To provide these optional advertisements and manage regional privacy consent (such as EEA/UK GDPR and US state privacy regulations), the Game integrates:
- **Google User Messaging Platform (UMP) SDK**
- **Google Mobile Ads (AdMob) SDK**

When you consent to or interact with optional advertisements, Google Mobile Ads SDK may automatically collect and process:
- **Device and Advertising Identifiers** (such as the Android Advertising ID, subject to your device settings and consent choices)
- **Coarse IP-based Location** (for regional consent determination and ad serving)
- **App Interaction and Diagnostic Data** related to ad loading, display, and crash/performance diagnostics.

For details on how Google processes data from apps that use its advertising services, please visit:
https://policies.google.com/technologies/partner-sites

## 4. Managing Your Privacy & Consent Choices
- **In-App Privacy Options:** You can review or withdraw your advertising consent at any time inside the Game by opening **Settings & Privacy -> Manage Ad Privacy & Consent Options**.
- **Android System Settings:** You can reset or delete your Android Advertising ID at any time in your device's **Settings -> Privacy -> Ads**.
- **Offline Play:** The Game remains fully playable offline without advertisements.

## 5. Children's Privacy
If the Game is distributed to a general audience or mixed audience, advertising requests respect applicable Google Play Families and age-appropriate consent configurations. We do not knowingly collect personal contact information from children.

## 6. Contact Us
If you have any questions about this Privacy Policy, please contact us at [INSERT_CONTACT_EMAIL].
```

---

## 2. Google Play Console — Data Safety Section Checklist

Because the app bundles `com.google.android.gms:play-services-ads:24.9.0` and `com.google.android.ump:user-messaging-platform:3.2.0`, the developer must declare the data collected by the Google Mobile Ads SDK in Play Console -> **App content -> Data safety** (even though the game code itself collects zero personal data off-device):

- **Does your app collect or share any of the required user data types?** -> **Yes** (via Google Mobile Ads SDK when ads are enabled).
- **Is all of the user data collected by your app encrypted in transit?** -> **Yes** (HTTPS/TLS used by Google Mobile Ads SDK).
- **Do you provide a way for users to request that their data be deleted?** -> Select the option applicable to ephemeral/advertising-identifier-only SDK collection (users can reset/delete their Advertising ID in Android OS settings and revoke consent via the in-app UMP Privacy Options button).
- **Data Types to Declare (per official Google Mobile Ads SDK Data Safety documentation):**
  1. **Location -> Approximate location:** Collected & Shared (for Ads/Analytics/Fraud prevention by AdMob based on IP address).
  2. **App activity -> App interactions:** Collected & Shared (ad views/clicks).
  3. **App info and performance -> Crash logs & Diagnostics:** Collected & Shared (SDK stability/performance).
  4. **Device or other IDs -> Device or other IDs (Advertising ID):** Collected & Shared (Advertising/marketing & Fraud prevention).

*Reference:* https://developers.google.com/admob/android/privacy/play-data-disclosure

---

## 3. Advertising Ethics & Policy Compliance Checklist

- [x] **Opt-in Rewarded Ads Only in v1.0:** All 4 placements (`PUZZLE_HINT`, `BONUS_FLOWERS`, `GARDEN_DECORATION`, `DISCOVERY_BONUS`) require explicit user button taps.
- [x] **Clear Upfront Reward Disclosure:** Every button displays the exact reward (`+1 Hint`, `+25 Bonus Petals`, `+30 Sanctuary Petals`, `+20 Discovery Bonus`) before the user opts in.
- [x] **Non-Monetary In-Game Rewards:** Flower Petals and Hint Tokens are strictly in-game, non-transferable, and non-withdrawable.
- [x] **No Forced Ads or Paywalls:** The **Next Level** button on the Victory screen is always immediately usable without watching an ad. Hints and Flower Petals are earned regularly through normal gameplay.
- [x] **Strict Callback Verification:** Rewards are granted exclusively inside `OnUserEarnedRewardListener` via `RewardedAdCoordinator` and `SaveManager.applyIdempotentAdReward(requestId)`. Dismissing an ad early grants zero reward.
- [x] **Idempotent Deduplication:** Every ad request generates a unique `requestId` persisted in `processedRewardRequestIds` so duplicate callbacks or Activity recreations never duplicate rewards.
- [x] **Official Test Ad Units in Development:** Uses `ca-app-pub-3940256099942544/5224354917` in `DEVELOPMENT` and `INTERNAL_TEST` builds.
- [x] **Production Ads Disabled Until Authorized:** `ripplegrove.productionAdsAuthorized=false` by default so unauthorized builds never send live production traffic.
- [x] **Banners Excluded & Interstitials Disabled in v1.0:** No banner ads exist; `InterstitialPolicyGuard` has `isFeatureFlagEnabled = false` in v1.0.

---

## 4. `app-ads.txt` Setup Instructions

Before enabling production ads (`ripplegrove.productionAdsAuthorized=true`), you must publish an `app-ads.txt` file at the root of the developer website listed on your Google Play Store listing (`https://yourdomain.com/app-ads.txt`):

1. Create a plain-text file named `app-ads.txt`.
2. Add your authorized Google AdMob publisher line (replace `pub-0000000000000000` with your real 16-digit AdMob Publisher ID):
   ```text
   google.com, pub-0000000000000000, DIRECT, f08c47fec0942fa0
   ```
3. Host the file at `https://<your-developer-domain>/app-ads.txt` with `Content-Type: text/plain`.
4. Verify in the AdMob console under **Apps -> View all apps -> app-ads.txt** that the file is crawled and verified.
