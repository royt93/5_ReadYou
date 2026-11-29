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

## Signed AAB on the Pixel, and two more large-font bugs (same day)

Pixel only; byte-exact backups before each stage; every stage restored 15/15 `BYTE IDENTICAL`, font scale back to 1.0, `pixel_gate.py` `GATE OK`.
- **Release-signed AAB (versionCode 20261129):** a universal APK was built from the AAB with the real release key (`apksigner verify`: v2 and v3 verified, cert SHA-256 `67b2e6cd…b68b0382`, not debuggable). The debug build was uninstalled (different signature) and the signed build installed. First launch showed the Welcome/Terms screen; logcat had 3 `This request is sent from a test device.` lines, 0 `Use RequestConfiguration`, 0 `FATAL EXCEPTION`. This shows the release cert's test-device hash is honoured on this phone; it does not test real inventory. Debug was reinstalled and state restored afterwards. The trial and Play-install paths were not exercised.
- **Font scale 1.3, more sub-pages:** AI settings and Reading statistics showed no cut text. Two real defects: (1) Brain RPG streak card put the shield button beside the streak text, so "Kích hoạt Khiên (Xem quảng cáo)" broke into five one-word lines; (2) Second Brain squeezed its zoom hint into four short lines beside the reset button. Both rows are now `FlowRow`; `LargeFontFlowRowSourceTest` is red on the old code (2/2) and green after. On the phone the shield button is one line under the streak text and the hint wraps naturally with the reset button on its own line. Screenshots are named `font13-brain-rpg-BEFORE/AFTER.png` and `font13-second-brain-BEFORE/AFTER.png`.
- Not done: Watchdog and StoryCluster sheets, and the Zen, colour, interaction, WebDAV and feed-health Settings sub-pages. The AAB built earlier does **not** contain the FlowRow fixes; it must be rebuilt.
- Full JVM after these changes: 4,343 tests, 0 failures; `lintDevDebug` green.

## Play Console 20261130 AAB: signed-device install and remaining Settings screens

- Built universal APK from AAB `versionCode 20261130` with the real release keystore; `apksigner verify` confirms v2/v3 and cert `67b2e6cd…b68b0382`. Pixel debug app was uninstalled; release APK installed. First launch showed Welcome/Terms at font 1.3; Terms accepted; Feeds opened. Logcat: 3 `This request is sent from a test device.`, 0 `Use RequestConfiguration`, 0 `FATAL EXCEPTION`. Restored debug APK and byte-exact backup afterward.
- AAB 20261130 screenshots confirm Feeds and version screen, Brain RPG (shield button now a full-width row under streak instead of a 5-line narrow column), Zen, Colour & style, Interaction and Settings lower sections at font 1.3; visible descriptions wrap without clipping. Images named `release-aab-*.png` in the evidence folder.
- All Settings page destinations have not been exhausted; WebDAV, feed-health and Watchdog/StoryCluster sheets remain.
- Final full JVM after the FlowRow fixes: 4,343 tests, 0 failures, 0 errors; `lintDevDebug` green. The installed debug app is `2026.11.29`; the release AAB is `2026.11.30` and remains uninstalled.

## Final Settings and Feed Health audit; AAB 20261131

- Full `testDevDebugUnitTest --rerun-tasks` + `lintDevDebug`: **4,370 tests, 0 failures, 0 errors; lint green**.
- Feed Health had two further issues at font scale 1.3: error badges printed raw enum constants (`TIMEOUT`, `CERTIFICATE`...) in all locales, and a long source name was clamped to one line beside the status badge. Added 5 per-error localized labels plus generic fallback to all 38 locale files; names now wrap up to 3 lines. `FeedHealthErrorLabelTest` checks all locale keys/mapping; widget tests cover all 5 displayed labels and name wrapping. The Pixel screenshot `large-font-final/feed-health.png` shows only the healthy badge at 1.3 (the one feed was healthy), so the translated **error** badges are proven by the unit and widget tests only, not by a phone screenshot.
- WebDAV Settings page at 1.3: both actions visible; `Restore from Cloud` wraps to two lines but is not clipped. The paired button layout now uses `FlowRow` with a 160dp minimum width; widget tests cover configured/unconfigured states and the FlowRow layout.
- Watchdog at 1.3: heading description wraps to 3 lines, empty text and all preset chips fit. The add hint is single-line and still truncates visually, so reduced it from bodyMedium to bodySmall; the examples are visible as chips below. Watchdog behavior tests cover blank, adding/trim, rejected duplicate text retention, enabled state, close and inbox callbacks. Test before fix: 2 large-font checks red; after: 6/6 green. Screenshot `watchdog-after.png`.
- StoryCluster sheet: 6 behaviour tests cover contents, exactly one lead badge, correct article click, passing the cluster to Mark All Read, close, and single-source badge/count. A lead-badge mutation (every card marked lead) is caught: 3 badges instead of 1 turns the test red and the file was restored identical. **The StoryCluster sheet was not opened on the Pixel**: it needs several articles on one topic and no cluster was seeded, so it has no screenshot and no on-device measurement; it is covered by tests only.
- **AAB rebuilt after all of the above:** `versionCode 20261131`, `versionName 2026.11.31`, mtime `2026-11-29 20:22:49`; `app-prod-release.aab` 51,523,564 bytes; SHA-256 `b91c8e12a1bbe6285fc1ae78bf3e0c0441e1ac595113cfda5dfed921f58ebd1d`. `jarsigner`: "jar verified", release certificate SHA-256 `67:B2:E6:CD:...:8B:03:82`; manifest not debuggable; 5 ad IDs (App ID + 4 real unit IDs), zero Google sample ad units; all 4 arm64 libraries have `0x4000` alignment; zip integrity clean.
- **Pixel restore:** last test backup restored 15/15 files `BYTE IDENTICAL`; font scale 1.0; reader app stopped; `pixel_gate.py`: `GATE OK`.
- Still not done: the **20261131** AAB was built and verified but not installed on the Pixel (the signed install test was done on 20261130); the StoryCluster sheet has no on-device check; the translated Feed Health error badges have no on-device check; Watchdog's single-line add hint still truncates a little at 1.3 (reduced to the small style, not wrapped).

## Long-term signed install (owner choice: last step)

After every debug-build check and a last debug backup (`backup-LAST-debug-before-release-install`), the debug app was uninstalled and the release-signed APK built from the final AAB was installed on the Pixel and left installed: `versionCode 20261131`, `versionName 2026.11.31`, `apksigner` cert SHA-256 `67b2e6cd…b68b0382`, AAB SHA-256 `b91c8e12…58ebd1d`. First launch opened `MainActivity`; logcat had 3 `This request is sent from a test device.`, 0 `Use RequestConfiguration`, 0 `FATAL EXCEPTION`. The app was then stopped and the phone returned to the launcher; `pixel_gate.py` `GATE OK`, font scale 1.0.
Consequence: this build is not debuggable, so `device_backup.py` (which uses `run-as`) cannot back it up or restore it any more. The last debug state exists only as that backup folder on the Mac. Going back to the debug build means uninstalling this one and installing the debug APK again, which erases the signed build's app data.
