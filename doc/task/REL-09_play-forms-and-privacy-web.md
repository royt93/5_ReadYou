# [REL-09] Data safety từng câu, ghi chú FGS, và nội dung trang Privacy Policy web

Soạn 2026-12-03 cho bản `20261135`, đối chiếu lại 2026-12-06 với `20261142` (đổi: nút báo cáo AI có hộp chọn lý do, dòng quyền do thư viện thêm, token cho service CommuteCast; xem `REL-06`). Tôi **không thấy** biểu mẫu thật trong Play Console và **không đọc được** trang web Privacy Policy hiện tại (URL ở `myKeyStore/.../app.properties`, khoá `PRIVACY_POLICY_URL`). Tên câu hỏi dưới đây theo mẫu Data safety chung của Google; owner đối chiếu từng ô với màn hình thật. Không có gì ở đây đã được nộp.

## 1. Data safety, trả lời theo thứ tự của Console

### 1.1 Câu hỏi mở đầu

| Câu hỏi | Trả lời đề xuất | Lý do |
|---|---|---|
| App có thu thập hoặc chia sẻ dữ liệu người dùng bắt buộc không? | **Có** | Advertising ID và IP gửi tới AdMob |
| Mọi dữ liệu được mã hoá khi truyền? | **Không** | `usesCleartextTraffic="true"`, nhiều nguồn RSS chỉ có HTTP |
| Cho người dùng yêu cầu xoá dữ liệu? | **Không có máy chủ nhà phát triển**; dữ liệu nằm trên máy, gỡ app là xoá | không có tài khoản |
| Tuân thủ Families policy? | **Không** (không nhắm trẻ em) | |

### 1.2 Loại dữ liệu

| Nhóm / loại | Thu thập | Chia sẻ | Bắt buộc/tuỳ chọn | Mục đích | Xử lý tạm thời? |
|---|---|---|---|---|---|
| **Mã định danh thiết bị hoặc khác > Device or other IDs** (Advertising ID, App set ID) | Có | **Có** (Google AdMob) | Bắt buộc (người dùng từ chối quảng cáo cá nhân hoá thì không dùng để cá nhân hoá) | Quảng cáo hoặc tiếp thị, phòng chống gian lận | Không |
| **Thông tin app và hiệu suất > Diagnostics** (chẩn đoán SDK quảng cáo) | Có | **Có** (Google AdMob) | Bắt buộc | Phân tích, phòng chống gian lận | Không |
| **Hoạt động trong app > Tương tác với quảng cáo** (App interactions) | Có | **Có** (Google AdMob) | Bắt buộc | Quảng cáo, phân tích | Không |
| **Vị trí gần đúng** | Khai theo trang Google về AdMob nếu Console đòi (SDK suy ra từ IP) | Có | Bắt buộc | Quảng cáo | Không |
| **Nội dung do người dùng tạo hoặc tin nhắn** (tiêu đề, đoạn bài khi chạy tính năng AI) | Có | **Có** (Google Gemini) | **Tuỳ chọn** (chỉ khi người dùng đồng ý hộp thoại) | Chức năng app | Không |
| **Thông tin cá nhân > User IDs** (tên đăng nhập, mật khẩu WebDAV, Fever, Google Reader) | **Không tới nhà phát triển** | Không | Tuỳ chọn | Chức năng app | Gửi tới máy chủ **do chính người dùng nhập** |

Ghi chú:
- Chi tiết SDK quảng cáo lấy từ [Google AdMob Play data disclosure](https://developers.google.com/admob/android/privacy/play-data-disclosure); phiên bản SDK `play-services-ads 24.5.0` và `ump 4.0.0`. Nếu Google cập nhật trang, theo trang mới.
- AppLovin có trong APK; `IS_ENABLE_ADMOB` là cờ lúc chạy nên không nên nói "đã tắt lúc build". Owner đã chọn khai cả hai SDK (`REL-05`). Nếu Console hỏi AppLovin, dùng trang công bố của AppLovin.
- **Không khai** "dữ liệu được mã hoá khi truyền" cho toàn app.
- Bản `20261135` đã bỏ `TrustManager` tin tất cả; chứng chỉ được xác thực cho mọi kết nối, ngoại lệ chỉ cho một máy chủ do người dùng bật công tắc. Việc này không thay đổi câu trả lời "không mã hoá toàn bộ" vì còn HTTP.

## 2. Khai báo Foreground service (loại Media playback)

Nội dung nằm ở `REL-07` mục 1 và `myKeyStore/.../play-console-permission-declaration.md` (mỗi ô ≤ 300 ký tự). Video: `myKeyStore/com.mckimquyen.reader/evidence/fgs_media_playback_demo.mp4` (7,1 MB, quay bản `2026.11.28` trên Pixel; bản này khác chủ yếu UI). Play cần **link** video: tải lên YouTube chế độ không công khai rồi dán link.

## 3. Trang Privacy Policy web (bản đề xuất, khớp văn bản trong app)

Đăng ở `PRIVACY_POLICY_URL`. Văn bản dưới đây bám sát `tos_content` tiếng Anh của bản `20261142` (bản này có thêm dòng "Other permissions … Play licence check" ở mục Permissions; nếu trang web chưa có dòng đó, thêm vào); ngày cập nhật owner điền khi đăng.

> **RSS Cat Hub — Privacy Policy**
> Last updated: ____
>
> I take your privacy seriously. RSS Cat Hub has no developer server and no account. The developer does not receive your reading data: what the app sends goes to the services listed below, never to the developer.
>
> **What stays on your device.** Your sources, articles, settings and reading history are stored in the app database on your device. Passwords for your own servers (WebDAV, Fever, FreshRSS) are stored on the device and sent only to the server you entered.
>
> **What can leave your device.**
> - Ads: the app shows ads served by Google AdMob. Google receives your IP address and ad interactions. With your consent (where the law asks for it), Google and its partners may also use your Advertising ID and device data to show and measure ads. You can change your choice under Settings > Privacy & Security > Ad choices, where it is offered, and reset the Advertising ID in Android settings.
> - Google Gemini (AI features, off until you agree): the first time you open an AI summary, mind map, Deep Read chat or daily digest, the app asks. If you agree, the article text goes to Google Gemini: up to 12,000 characters per article, and for the daily digest up to 20 articles of 2,000 characters each. In Deep Read your questions and the chat so far go too. Quizzes, podcast scripts, Oracle claims and commute scripts send only titles and short previews of up to 500 characters each, and Oracle and commute scripts can run in the background after you agree. Deep Dive reports send the title and up to 6,000 characters. Each of these asks its own question. AI answers are generated by Google and can be wrong: use the flag on an answer to report it. If you set your own Gemini key, requests use it first and fall back to the app's shared key when yours is limited. Google may keep this text under its Gemini terms. If you say no, summaries and mind maps are made on your phone.
> - Servers you choose: your feed sources, FreshRSS, Miniflux, Nextcloud/WebDAV, Bluesky, Nostr relays and DNS-over-HTTPS providers receive the requests needed to do what you asked. The site icon of each new feed is loaded from a Google service, which sees the feed's domain name. Some feeds and servers use plain http, which is not encrypted.
> - On-device translation: the first time you translate an article, Google ML Kit downloads a language model of about 30 MB. ML Kit may send device information and usage statistics to Google.
> - Android backup: Android may back up the app data to your Google account. This includes your feeds, articles and reading history, the login details of FreshRSS or Fever accounts and your own Gemini key.
>
> **Permissions.** RSS Cat Hub uses these permissions to provide the service:
> - Internet and network state (to load content you choose)
> - Notifications (optional keyword alerts and media controls)
> - Foreground service for media playback (read aloud and podcasts, started by you)
> - Bluetooth connect (optional, off by default, to play today's commute briefing when headphones connect)
> - Local network (optional device-to-device sync and Second Screen on the same network)
> - Advertising ID (ads, only after consent where required)
> - Wake lock (keeps audio playback and sync running)
> - Wi-Fi state is added by an ad library and is not used by the app itself
>
> **Third Party Services.** This policy does not apply to third-party services that you use with RSS Cat Hub. Google AdMob, Google Gemini and Google ML Kit have their own privacy policies. Ad partners are listed in the AdMob consent form.
>
> **More information.** Your data stays on your device and uninstalling the app removes it; backups kept in your Google account are managed by Google. The developer holds no copy of your data, so there is nothing to export or delete on a server. The app is not directed to children. To ask a question or report a problem, write to roy.mobile.dev@gmail.com. The full privacy policy is linked on the app's Google Play listing.
>
> **Children.** The app is not directed to children.
>
> **Contact.** roy.mobile.dev@gmail.com

Nguồn: `tos_content` tiếng Anh của bản `20261136` (cùng văn bản với trang trong app). Nếu sửa một nơi, sửa cả hai.

Việc owner cần làm: điền ngày và email, đăng, rồi mở URL kiểm trang tải được, không cần đăng nhập, công khai.

## 4. Tên app và HTTP (rủi ro thấp)

- Từ `20261136` nhãn launcher, màn Welcome, màn Giới thiệu và ToS đều là **RSS Cat Hub** (trước đó nhãn là "RSS Hub"). Owner kiểm tên, biểu tượng và ảnh chụp trên store khớp tên đó; Play có thể từ chối nếu tên store gây hiểu nhầm.
- Không khai "mã hoá toàn bộ khi truyền" (xem mục 1.1).
