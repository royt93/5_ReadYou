# Publish blockers audit (2026-12-02), AAB 20261133

Read-only audit by code reading (no gradle, no device). Items marked **PROVEN** were seen in the repo; **GUESS** needs the Play Console or a browser. I re-checked H1 myself.

## Verdict
No code-level BLOCKER found. Two HIGH items are text/declaration mismatches that can fail Play review.

| ID | Severity | What | Evidence | Who acts |
|---|---|---|---|---|
| H1 | HIGH, **PROVEN**, RESOLVED 2026-12-02 in AAB 20261134 (text rewritten in 38 locales, `1f3e5c04`; 36 are machine-translated, need native review before Production, see `i18n-machine-translation-doubts.md`) | In-app Terms (`tos_content`, `tos_tips`) say "RSS Bear Hub does not collect any user data" and list only network, network state, background sync. The app has `AD_ID`, `POST_NOTIFICATIONS`, `BLUETOOTH_CONNECT`, `ACCESS_LOCAL_NETWORK`, foreground media playback, AdMob/UMP ads and optional Gemini. English `tos_content` has 0 mentions of ads, Advertising ID or Gemini (checked). "Bear Hub" is an old name (app is "RSS Hub"/"RSS Cat Hub"); it appears 8 times in `values/strings.xml` and in all 38 locales. | `values/strings.xml:153-250`, `AndroidManifest.xml:5-19` | me, after the owner approves the wording (touches 38 locale files and legal text, so it needs a plan first) |
| H2 | HIGH, GUESS | Data safety, Advertising ID and FGS declarations in Play Console were never seen from the repo (REL-03, REL-05, REL-06 say so). The declaration file in myKeyStore names build 20261131. Do not claim "encrypted in transit" (`usesCleartextTraffic="true"`). `BLUETOOTH_CONNECT` is rated high review risk there; fallback A (remove the receiver and toggle) exists. | `play-console-permission-declaration.md` | owner |
| M1 | MEDIUM, GUESS | `app-ads.txt` is not in the repo; AdMob needs it on the developer domain. | `ad-vip-followup-2026-11-29.md` | owner |
| M2 | MEDIUM, GUESS | UMP messages for EEA and US states may not be published for this App ID. Only the Google test message was exercised; `canRequestAds=true` on a test device proves nothing about regions. On the Pixel, "Ad choices" shows only the toast "no ad option in your region" (seen 2026-12-02). | REL-06, REL-05 | owner |
| M3 | MEDIUM, GUESS | Privacy policy URL is a Notion page that cannot be read without a browser (client-side render). Check logged out that it loads and mentions ads and Gemini. | `PRIVACY_POLICY_URL` in `app.properties` | owner |
| M4 | MEDIUM, GUESS | No store listing text in the repo; "Contains ads", target audience (13+/18+, not "designed for children") and content rating must match. No COPPA code found. | Play Console | owner |
| M5 | MEDIUM, PROVEN gap | Never tested: upgrade from a real store build (DB v6 to v22), the 1-day trial and Install Referrer, API 26 to 28, real TTS audio, real (non-test) ad units. 37 locales are machine translated. REL-06 says Internal testing is fine, Production is not. | REL-06 | owner |

## LOW
- `ACCESS_WIFI_STATE` is in the declaration file but not in the main manifest (comes from a merged library); declare it anyway.
- `allowBackup="true"`: Room and DataStore (with the optional own Gemini key) can go to cloud backup; mention it in the Terms.
- `.idea` is tracked and shows noise (`deviceStreaming.xml` can carry device serials).
- WebView has JavaScript on for article reading (`ui/component/base/WebView.kt:160`).
- AppLovin is still in the APK but disabled at run time; declare both SDKs in Data safety if it ships.

## Done in this session (not blockers any more)
- Back and swipe-back bug fixed (root cause: always-on `BackHandler` in `FeedsPage`); 16 of 16 scenarios pass on a Tecno and on a Pixel with the release-signed 20261132 build.
- AAB 20261133 built (SHA-256 `12d6ae52a8c9407f673614bea9c7b4b9d966b8d69c6ebddd092c700309608662`), signature, ad ids, 16 KB checked.

## Order I suggest
1. Owner approves new ToS wording, then I edit en/vi first and the other 36 locales, rebuild the AAB.
2. Owner checks Console state (H2, M4), publishes UMP (M2), `app-ads.txt` (M1), privacy URL (M3).
3. Ship to Internal testing first and test an upgrade from the store build (M5).
