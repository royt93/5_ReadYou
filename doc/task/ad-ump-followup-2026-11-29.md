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

## Sheets and sub-pages on Pixel (follow-up, same day)

Same Pixel only. Byte-exact backup `backup-retry` before; restored 15/15 files `BYTE IDENTICAL` after; font scale back to 1.0; `pixel_gate.py` `GATE OK`.
- A helper that refuses to tap unless the reader's `MainActivity` is on top was used from this point. Earlier blind taps had opened Calendar (the log shows the launcher sending a `content://com.android.calendar` VIEW from the area I tapped); a phone-wide check found no other session driving the phone, but one gate did show LensLauncher in the foreground afterwards, so a second session on this phone was not ruled out.
- **Oracle sheet:** one test row (`HAS_CLAIM`) was written into a local copy of the DB and pushed back with the app stopped (the phone has no `sqlite3`); the "Kèo Dự Đoán" badge and sheet appeared. Last text line sits 108 px above the gesture pill. The row was removed by the byte-exact restore (count 0).
- **Deep Dive sheet:** opened from the article menu; consent card and both buttons fully visible. "Đồng ý" was **not** pressed, so no article text was sent to Gemini.
- **Podcast Studio sheet:** opened with "Dùng kịch bản ngoại tuyến" (offline script), again sending nothing to Gemini. Transport controls end 96 px above the gesture pill.
- **Font scale 1.3, in-app sub-pages:** Settings, Accounts, VIP, Languages and the About section show wrapped descriptions with no cut text. One blind tap earlier opened an in-app Custom Tab (Chrome) from an ad; it was closed with Back.
- Not done: Watchdog and StoryCluster sheets, Settings sub-pages beyond the four above, and installing the signed AAB on the phone.
