# [REL-08] Gói nộp bản update 20261142 lên Play (app đã có trên store)

Soạn 2026-12-03. Tôi không vào được Play Console; mọi ô dưới đây là đề xuất để owner đối chiếu với màn hình thật. Không có gì đã được nộp.

## 1. Khác biệt so với bản đang live (theo git, owner xác nhận lại versionCode live)

Bản cũ nhất tôi thấy trong git: `20260906` (manifest chỉ có 4 quyền). Bản nay `20261142` (các mục 8 đến 13 dưới đây là lịch sử của `20261135`; kết quả của `20261141` ở `REL-06`).

| Quyền / thành phần | Bản `20260906` | Bản `20261142` (cùng tập quyền với `20261135`) | Play xử lý |
|---|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE`, `AD_ID`, `POST_NOTIFICATIONS` | có | có | không đổi |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` + 3 service `mediaPlayback` | không | có | **bắt buộc khai FGS + video** |
| `BLUETOOTH_CONNECT` | không | có | quyền nhạy cảm, hay bị hỏi |
| `ACCESS_LOCAL_NETWORK` | không | có | Android 17, khai lý do |
| `FOREGROUND_SERVICE`, `WAKE_LOCK` | không | có | quyền thường, không cần khai |
| Văn bản Terms/Privacy trong app | sai (nói không thu dữ liệu) | đã viết lại, 38 ngôn ngữ | phải khớp Data safety |

## 2. Rủi ro bị reject, xếp theo khả năng

| # | Rủi ro | Mức | Việc cần làm |
|---|---|---|---|
| 1 | **Chưa khai Foreground service** (Media playback) hoặc thiếu video | Cao | Khai trước khi tải AAB, mục 3 |
| 2 | **Data safety không khớp** app (Advertising ID, Gemini, IP/diagnostics AdMob) | Cao | Điền theo `REL-07` mục 2 |
| 3 | **Privacy policy trên web** khác văn bản trong app (URL nằm ở `app.properties`, tôi không đọc nội dung web) | Cao | Cập nhật trang web cho khớp văn bản mới trong app |
| 4 | **ĐÃ SỬA ở 20261135.** Cảnh báo "unsafe TrustManager": `OkHttpClientModule.kt:125-137` còn một `X509TrustManager` rỗng (`trustAllCerts`) và `hostnameVerifier { true }`, dùng cho host tự ký người dùng cho phép. Kiểm tra tĩnh của Play bắt theo mẫu code, không theo việc chạy thật. **Đây là suy đoán của tôi về cách Play quét, chưa gặp cảnh báo thật.** | Trung bình | Nếu Play Console hiện cảnh báo: thay bằng `HostTrust.kt` (đã có, uỷ quyền cho trust hệ thống). Cần owner đồng ý vì đổi hành vi |
| 5 | **`BLUETOOTH_CONNECT`** bị soi nội dung khai | Trung bình | Dùng lý do trong `play-console-permission-declaration.md`; phương án A: bỏ receiver và công tắc |
| 6 | **Tên app** trong app là "RSS Cat Hub"; tên trên store có thể khác | Thấp-TB | Owner kiểm tên/ảnh trên store khớp tên trong app |
| 7 | **Nâng cấp DB v6→v22 trên máy thật chưa thử** (chỉ có unit test) | Kỹ thuật, không phải reject | Thử qua Internal testing, mục 4 |
| 8 | `usesCleartextTraffic="true"` | Thấp | Không khai "mã hoá khi truyền cho mọi dữ liệu" |
| 9 | Bản dịch máy ToS (36 ngôn ngữ) chưa người duyệt | Thấp với Play, cao với người dùng | Ghi trong `i18n-machine-translation-doubts.md` |

## 3. Chuẩn bị trước khi tải AAB (owner làm trong Play Console)

1. **App content > Foreground service permissions:** loại Media playback. Dán nội dung từ `play-console-permission-declaration.md` (mỗi ô ≤ 300 ký tự). Video demo: `myKeyStore/com.mckimquyen.reader/evidence/fgs_media_playback_demo.mp4` (7,1 MB). Play cần **link video** (YouTube không công khai), tải lên rồi dán link.
2. **App content > Data safety:** điền theo `REL-07` mục 2; xác nhận mọi dòng trên màn hình thật.
3. **Sensitive permissions** (nếu Console hỏi `BLUETOOTH_CONNECT`): dùng văn bản trong declaration.
4. **Privacy policy URL:** mở trang, đối chiếu với văn bản mới (quảng cáo, Advertising ID, Gemini, quyền).
5. **Ads declaration = Yes.** Target audience: không phải trẻ em.
6. AdMob: publish UMP (EEA đã publish; US states chưa kiểm), `app-ads.txt` trên domain developer.

## 4. Thứ tự đưa lên (khuyến nghị)

1. **Internal testing trước, không vào Production ngay.** Cài bản live từ Play lên Tecno, nhận bản 20261142 qua Internal testing. Chỉ đường này thử được nâng cấp thật, vì bản ký bằng upload key sideload không đè được bản cài từ Play (Play App Signing ký lại).
2. Kiểm: mở app, dữ liệu cũ còn nguyên (feed, bài đã đọc), Welcome/UMP hiện, tag `Ads` có "test device", Back.
3. Sau đó tạo bản **Production, staged rollout 10-20%**, theo dõi crash 48 giờ rồi tăng.
4. `versionCode` phải lớn hơn bản live (20261142 lớn hơn 20260906). Nếu live cao hơn, phải bump và dựng lại.

## 5. Nội dung "What's new" (≤ 500 ký tự)

**English**
> New: Zen reading, Commute audio (text-to-speech, podcasts, headset auto-play), local Wi-Fi sync between your devices, keyword watchdog alerts, optional AI summaries (your own Gemini key), home-screen widget, 38 languages. Terms and Privacy text updated to describe ads, permissions and AI use. Bug fixes for the Back gesture and layouts.

**Tiếng Việt**
> Mới: đọc Zen, nghe khi đi đường (đọc bài, podcast, tự phát khi cắm tai nghe), đồng bộ Wi-Fi nội bộ giữa các máy, cảnh báo theo từ khoá, tóm tắt AI tuỳ chọn (dùng khoá Gemini của bạn), widget màn hình chính, 38 ngôn ngữ. Cập nhật điều khoản và chính sách riêng tư mô tả quảng cáo, quyền và AI. Sửa lỗi cử chỉ Back và bố cục.

(Chỉ giữ ý đúng với tính năng thật trong bản live; owner sửa theo changelog mong muốn.)

## 6. Lời nhắn cho reviewer (ô "Notes", nếu có) - cập nhật cho 20261142

> RSS Cat Hub is an RSS reader. Foreground services (mediaPlayback) run only when the user taps Read Aloud, a podcast episode or a CommuteCast briefing, and can be stopped from the notification. One opt-in setting (off by default, Settings > Privacy) auto-plays today's CommuteCast briefing when headphones connect; BLUETOOTH_CONNECT is requested only when the user turns it on. ACCESS_LOCAL_NETWORK is used only to sync the user's own devices and for Second Screen, started by the user. Ads use AdMob with the UMP consent form. AI summaries, mind maps, Deep Read and the daily digest ask the user before any article text goes to Google Gemini; every AI result has a flag button that asks what was wrong and opens a pre-filled email to the developer (no article text attached). Extra permissions such as VIBRATE, ACCESS_ADSERVICES_* and the Play install referrer come from the ads and Play libraries and are listed in the in-app Terms.

(Đã xác minh trong code: `commuteAutoPlayOnHeadset ?: false` ở `ExtDataStore.kt:177`, quyền xin khi bật công tắc ở `PrivacySettingsPage.kt:75-85`; nút cờ ở `ReadingAiConsent.kt` (`ReportAiAnswerButton`, `ReportAiDialog`).)

**Checklist nộp Internal testing (owner làm, tôi không đụng Play Console):**
1. Tải `app-prod-release.aab` của `20261142` (hash ở `REL-06`), đối chiếu SHA-256 trước khi tải.
2. Khai Foreground service (Media playback) + link video; Data safety theo `REL-07`; Ads declaration = Yes.
3. Dán Notes ở trên (≤ 500 ký tự mỗi ô nếu Console giới hạn, cắt bớt câu cuối nếu cần).
4. Cài từ Internal testing lên máy đang chạy bản live để thử nâng cấp thật (DB v6 → v22, link cũ không bị trùng); xem Back và ad test.
5. Chỉ chuyển Production sau khi Internal testing sạch, rồi staged rollout 10-20%.

## 7. Bằng chứng kỹ thuật của AAB

SHA-256 `f39bdb5a2198d3cbeaca68f214afd177085d374ad0e8c9d2634ac22580e9067f`, 51.567.325 byte, commit `abdaf72f`; JVM 4403 pass, lint 0 lỗi, 16 KB ok, chữ ký ok. Chi tiết: `REL-06_release-readiness-summary.md`.

## 8. Cài thử AAB trên máy thật (2026-12-03, chỉ Tecno KJ7)

- `bundletool build-apks --connected-device` từ đúng AAB `4ff83eee…99ba318`, ký bằng keystore trong myKeyStore, `install-apks` lên Tecno `115333744A005844` (gate OK trước khi cài; máy chưa có bản chính nên không có dữ liệu cần backup).
- `versionCode=20261134`, `versionName=2026.11.34` đã cài.
- Lần chạy đầu: logcat tag `Ads` có `This request is sent from a test device.`, không có `Use RequestConfiguration`, không crash. Màn Welcome ghi "RSS Cat Hub". Mở "Terms of Service and Privacy Policy" thấy văn bản mới (quảng cáo AdMob, Advertising ID, Gemini tuỳ chọn).
- **Chưa làm:** bấm Agree, thử UMP, chạy lại 16 kịch bản Back, nâng cấp từ bản cũ (cần bản cài từ Play). Không có bản dịch nào ngoài tiếng Anh được xem trên máy.

## 9. Thử bản 20261135 trên Tecno (2026-12-03, chỉ Tecno KJ7)

Cài đè bằng `bundletool install-apks` từ đúng AAB `f39bdb5a…e9067f` (gate OK; dữ liệu giữ nguyên vì cùng chữ ký). `versionCode=20261135`.

- **Quảng cáo:** logcat `This request is sent from a test device.` (3 lần), không có `Use RequestConfiguration`; quảng cáo hiện nhãn "Test Ad". Đã đóng bằng nút "Continue to app" sau đếm ngược, không bấm vào nội dung quảng cáo.
- **TLS, máy chủ tự ký `https://localhost:8443` (Python, qua `adb reverse`), trang WebDAV, bấm Backup Now:**
  - Công tắc "Trust a self-signed certificate" **tắt**: app từ chối, toast `CertPathValidatorException: Trust anchor for…`, **máy chủ không nhận request nào**.
  - Công tắc **bật**: kết nối thành công, máy chủ trả `501` vì không phải WebDAV thật, app báo `WebDAV PUT failed with HTTP code 501`. Tức TLS qua được cho đúng host đã cho phép.
  - Không `FATAL`, không `NetworkOnMainThreadException` khi bật/tắt công tắc.
- Dọn xong: tắt máy chủ, `adb reverse --remove-all`, xoá khoá tạm. Công tắc đã trả về tắt. Dữ liệu thử (URL `localhost`, user `probe`) còn trong ô nhập của trang WebDAV và có thể còn trong tuỳ chọn của app; Tecno là máy test.
- **Chưa thử:** 16 kịch bản Back (chưa bấm Agree ở màn Welcome), nâng cấp từ bản cũ, Fever/Google Reader với host tự ký (cùng đường code `credentialHttpClientFrom`, đã có test JVM chạy handshake thật).

## 10. Kịch bản Back trên Tecno, bản release 20261135 (2026-12-03, chỉ Tecno KJ7)

Script `adb` + `uiautomator dump` (bản release không còn dòng log `roy93~Flow` vì R8 xoá `Log.d`, nên màn hình được nhận diện bằng chữ trên cây UI). Chạy 19 kiểm tra (S1 đến S16, kèm S1b, S2b, S3b). Gate OK trước khi chạy; test ad tự đóng bằng nút "Continue to app". Script nằm ở `/tmp`, không lưu vào repo.

- **18 trên 19 đạt.** Gồm Back cứng, vuốt cạnh, nút mũi tên, sau khi ra nền rồi quay lại, Back sau 0,3 giây, hai Back nhanh, ở Privacy, Accounts và Settings. Back ở Settings luôn về Feeds, không ra Home.
- **S15 không đạt:** ở Privacy vuốt cạnh hai lần liên tiếp, không nghỉ, chỉ về Settings (đúng ra về Feeds).
- **Tái hiện riêng:** vuốt hai lần không nghỉ: sai 4 trên 4 lần. Vuốt có nghỉ 0,5 s hoặc 1 s hoặc 2,5 s: đúng. Hai lần phím Back không nghỉ, nghỉ 0,1 s, nghỉ 0,5 s: đúng (3 trên 3, cộng S11 và S14).
- **Nguyên nhân (đã điều tra, 2026-12-03):** hai lần vuốt không nghỉ chỉ tạo **một** phím Back. Log hệ thống trong lúc vuốt hai lần: `SysUI(260109)_EdgeBackGestureHandler: injectInputEvent action = 0 code = 4` và `action = 1 code = 4` đúng một cặp, cửa sổ `TrEdgeBackGestureHandler0` (SystemUI của Tecno) được tạo lại giữa hai lần. Tức app chưa nhận được sự kiện Back thứ hai; lần vuốt thứ hai bị lớp cử chỉ của hệ thống bỏ qua khi nó còn dựng lại vùng bắt vuốt. Manifest không bật `enableOnBackInvokedCallback` nên app dùng đường Back cũ, không liên quan. Hai lần phím Back cứng liền nhau đều đúng (S11, S14).
- **Kết luận:** hành vi của hệ thống Tecno, không phải lỗi điều hướng của app. Không sửa code. Chưa thử trên máy khác (Pixel đang bị cấm theo khoá thiết bị), nên không khẳng định mọi máy giống Tecno.
- Chưa thử: vuốt tay thật (adb `swipe` kéo 250 ms, khác ngón tay người), Fever/Google Reader, nâng cấp từ bản cũ.

Script đã lưu vào repo: `tools/device/back_scenarios.py <serial>` (test: `tools/device/test_back_scenarios.py`). Chạy gate trước. Trên Tecno bản release `20261135` cho **19/19 đạt**, trong đó S15 là hai lần vuốt **có nghỉ 2,5 giây** (hai lần vuốt không nghỉ bị lớp cử chỉ hệ thống bỏ qua, xem trên).

## 11. Cài sạch và luồng Welcome → Agree trên Tecno (2026-12-03, chỉ Tecno KJ7)

Theo lựa chọn của owner: gỡ cài `com.mckimquyen.reader` (xoá hết dữ liệu app trên Tecno, chỉ có dữ liệu thử) rồi cài sạch bằng `bundletool` từ AAB `f39bdb5a…e9067f` (hash kiểm lại trước khi cài), `versionCode=20261135`.

- Mở lần đầu: màn **Welcome** ghi "RSS Cat Hub"; link "Terms of Service and Privacy Policy" mở hộp ToS, **cuộn tới cuối** thấy đủ Disclaimers, Open Source License, Appendix.
- **Agree** → vào thẳng Feeds, không treo, không crash. Ra nền rồi quay lại: không `FATAL`, không `Use RequestConfiguration`.
- Quảng cáo: logcat `This request is sent from a test device.` (3 lần ở lần mở đầu).
- **Chưa thấy form UMP**: Tecno không ở EEA nên không mong đợi form; luồng EEA đã xem ở Pixel ngày 2026-11-23 (`evidence/consent-eea-pixel-20261123`), chưa xem lại trên bản này.

## 12. Thử nâng cấp DB v6 → v22 trên Tecno: HUỶ, không có kết quả (2026-12-03)

**Kết luận: migration v6→v22 vẫn chưa được thử trên thiết bị.** Chỉ có `RoomUpgradeFromV6ToV22Test` (JVM). Owner đã chọn huỷ phép thử.

Cách làm: dựng debug từ commit cũ `e4d90a31` (`2026.09.06`, DB v6, sẵn trong git), ký lại bằng keystore release để cài đè được bản release, cài lên Tecno, mở app để tạo dữ liệu, rồi cài đè AAB `20261135`.

Vì sao dừng:
- Mở bản cũ trên Tecno thì app **hiện quảng cáo toàn màn hình của AppLovin** (`AppLovinFullscreenActivity`, nội dung bán dung lượng lưu trữ). Chưa bấm vào quảng cáo, đã `force-stop` ngay khi thấy.
- **Không chắc đó là quảng cáo thật, nhưng phải coi là thật:** log không có dấu hiệu test (`This request is sent from a test device.`); mã bản cũ dùng AppLovin làm nhà cung cấp chính với ID thật và có sẵn ID AdMob thật `ca-app-pub-3612191981543807/…`, chưa có cơ chế test-device hiện tại. Quy tắc của owner: thấy quảng cáo thật thì dừng.
- Hệ quả: một lần hiện quảng cáo thật trên máy test, có thể bị tính là lưu lượng không hợp lệ cho tài khoản quảng cáo. Nguyên nhân là tôi cài bản cũ chưa kiểm ID quảng cáo của nó trước khi chạy; lẽ ra phải đọc `app/build.gradle` của commit đó trước khi cài.
- Dữ liệu DB v6 không được tạo đủ để kiểm: lần mở đầu chỉ thấy `databases/Reader`, và khi kiểm lại trước lúc cài đè thì không còn file; không đọc được `user_version` (máy không có `sqlite3`).

Việc đã dọn: gỡ git worktree tạm, xoá APK cũ đã ký lại và file mật khẩu tạm. Tecno hiện giữ `20261135` (cài đè), app đã `force-stop`, ở launcher; dữ liệu app trên Tecno không đáng tin vì đi qua bản cũ.

**Việc owner nên làm:** thử nâng cấp thật qua Internal testing (bản live từ Play lên bản mới), hoặc chấp nhận rủi ro đã nêu ở mục 2 (rủi ro 7). Nếu cần kiểm hai ID AdMob thật `…3612191981543807/…` có còn là app khác hay đã bỏ, kiểm trong AdMob Console.

## 13. Sửa theo audit độc lập (trạng thái mã, 2026-12-05)

Ba audit độc lập trên `20261135`: AAB `UPLOAD-OK` có điều kiện; nâng cấp `UPGRADE-RISKY-TEST-FIRST`; chính sách Play `SUBMIT-WITH-FIXES`. Sau đó đã sửa trong cây `dev` (chưa dựng lại AAB và chưa audit lại):
- **G1:** một cờ consent chung cho Summary, Mind map, Deep Read, Digest và Bounty entity context; Bounty vẫn chỉ dùng key riêng. Từ chối: Summary/Mind map/Deep Read offline; Digest/Bounty không gọi cloud. Có công tắc thu hồi ở Privacy.
- **Consent state:** dismiss khi đang AwaitingConsent reset state, tránh hộp hỏi cũ bật lại ngoài ý muốn. Hộp hỏi cuộn được ở cỡ chữ lớn.
- **AI reporting:** nút report qua mail, không đính kèm bài/answer, trên Summary, Mind map, Deep Read, Digest, Deep Dive, Bounty, Quiz và Podcast (Podcast chỉ khi nguồn Gemini). Hộp consent cuộn được ở cỡ chữ lớn; đóng hộp khi đang chờ sẽ xoá trạng thái AwaitingConsent.
- **F1:** kiểm trùng link thô cũ với link tracking-clean chỉ khi tuỳ chọn URL clean đang bật. **F2:** Retraction Radar cũng chuẩn hoá link cũ và link mới theo cùng tuỳ chọn, tránh đánh nhầm bài đã xoá.
- **F2:** Retraction Radar chuẩn hoá cả link stored và fetched trước khi so khi URL clean bật; khi tắt thì so raw.
- **Tên:** label, Splash, About đổi từ "RSS Hub" sang "RSS Cat Hub".
- **ToS:** EN/VI đã cập nhật về Bounty consent/data; 36 locale vẫn chưa được dịch lại/kiểm nội dung cuối, do các lần gọi dịch bị rate-limit. Chưa apply 36 locale mới và chưa ghi batch cuối.
- Các sửa F1/F2, Bounty consent, dismiss-state chưa có AAB mới; AAB cũ `20261137`/hash `e67d9f56…` KHÔNG chứa các sửa cuối.

**Chưa giải quyết:** bản dịch máy chưa người bản ngữ duyệt; nâng cấp DB v6→v22 thật chưa chạy; Gemini billing/EEA; GPL-3.0 với SDK đóng và User-Agent "ReadYou"; `installLatestApk`; language override; VIP state khi đổi SDK; `MainActivity exported`; hai URL policy khác nhau. Nút report AI qua mail là cách báo cáo trong app, nhưng chưa xác nhận Play chấp nhận cách này.

**Test sau lần sửa cuối:** trọng tâm consent/Bounty, Digest, F1, F2 và các sheet đã chạy riêng lẻ và đạt; cần chạy lại JVM đầy đủ, lint, bundle, rồi audit lại binary và consent/policy trước khi nộp.


**Đồng ý device test 2026-12-05:** owner chọn gỡ bản cũ/cài sạch trên Pixel, không backup. Việc này xoá toàn bộ DataStore của Pixel; chỉ tiến hành sau khi gate Pixel và xác nhận app hiện cài có đúng package và chữ ký dự kiến. Pixel là thiết bị duy nhất hiện tại; không dùng Tecno. Thấy ad thật thì dừng ngay.
