# [QA] Ad / UMP follow-up — 2026-11-29

Target was only Google Pixel 7 Pro `2B051FDH3006MU`. Fresh byte-exact backup: `~/exc-flaky-evidence/audit-20261128-pixel/backup-interstitial-followup`.

## Observed on device

- Launcher App Open: AdMob test ad displayed with “Quảng cáo thử nghiệm” and `This is a 468x60 test ad.`; closed through “Tiếp tục đến ứng dụng”, no creative click.
- UMP: `requestConsentInfoUpdate` completed; `consent canRequestAds=true`. Tapping Privacy Settings → “Tùy chọn quảng cáo” did not open a form because UMP reported `consent form completed or not needed`; no consent prefs were reset and no debug geography was forced.
- Banner: opened a BBC News article and scrolled to the bottom. Logs show `loadBanner`, AdView created with Google’s test banner unit ID, `✅ Loaded`, and `👁️ Impression`. Screenshot `banner-test-ad.png` shows the labeled test banner at article bottom.
- Interstitial: `InterstitialPacer` permits a show only after every third user-requested "Next article" action. On a clean launch, three taps on the Next-article button produced `showInterstitial called, isVIPMember=false` then `AdMobInter: SHOW adLoaded=true`, and `AdActivity` came to the top with the Google "This is an interstitial test ad." creative and the "Quảng cáo thử nghiệm" label (screenshot `interstitial-test-ad.png`). It was closed with its X button, not by touching the creative. After closing, the SDK requested and loaded the next interstitial. The SDK did not print an explicit `DISMISSED` line for interstitials (unlike rewarded and App Open), so the close is evidenced by `MainActivity` regaining top focus and the follow-up preload, not by a callback log line.
- Rewarded/VIP: prior smoke remains valid: test rewarded ad displayed; SDK earned callback fired; app granted 3 VIP days; screen showed expiration. No creative was clicked.
- Play Billing: purchase rows say “sắp ra mắt”; no billing transaction can be demonstrated from this app build.

## Consent-isolation constraint

A fresh EEA/US form requires an eligible geography/test setup. This follow-up did not clear `__GOOGLE_FUNDING_CHOICE_SDK_INTERNAL__` or other UMP state and did not override Pixel geography. Those actions would alter user privacy state. Actual EEA/US form presentation remains unverified; use a separate test profile/device or explicit owner-approved disposable state for that scenario.

## Restore

App force-stopped; `device_backup.py restore` restored `backup-interstitial-followup`, reported byte-identical files; `pixel_gate.py` returned `GATE OK`.
