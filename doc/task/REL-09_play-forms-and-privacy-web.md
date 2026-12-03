# [REL-09] Data safety từng câu, ghi chú FGS, và nội dung trang Privacy Policy web

Soạn 2026-12-03 cho bản `20261135`. Tôi **không thấy** biểu mẫu thật trong Play Console và **không đọc được** trang web Privacy Policy hiện tại (URL ở `myKeyStore/.../app.properties`, khoá `PRIVACY_POLICY_URL`). Tên câu hỏi dưới đây theo mẫu Data safety chung của Google; owner đối chiếu từng ô với màn hình thật. Không có gì ở đây đã được nộp.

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
- AppLovin có trong APK nhưng **không chạy** khi `IS_ENABLE_ADMOB=true`; owner đã chọn khai cả hai SDK (`REL-05`). Nếu Console hỏi AppLovin, dùng trang công bố của AppLovin.
- **Không khai** "dữ liệu được mã hoá khi truyền" cho toàn app.
- Bản `20261135` đã bỏ `TrustManager` tin tất cả; chứng chỉ được xác thực cho mọi kết nối, ngoại lệ chỉ cho một máy chủ do người dùng bật công tắc. Việc này không thay đổi câu trả lời "không mã hoá toàn bộ" vì còn HTTP.

## 2. Khai báo Foreground service (loại Media playback)

Nội dung nằm ở `REL-07` mục 1 và `myKeyStore/.../play-console-permission-declaration.md` (mỗi ô ≤ 300 ký tự). Video: `myKeyStore/com.mckimquyen.reader/evidence/fgs_media_playback_demo.mp4` (7,1 MB, quay bản `2026.11.28` trên Pixel; bản này khác chủ yếu UI). Play cần **link** video: tải lên YouTube chế độ không công khai rồi dán link.

## 3. Trang Privacy Policy web (bản đề xuất, khớp văn bản trong app)

Đăng ở `PRIVACY_POLICY_URL`. Văn bản dưới đây bám sát `tos_content` tiếng Anh của bản `20261135`; ngày cập nhật owner điền khi đăng.

> **RSS Cat Hub — Privacy Policy**
> Last updated: ____
>
> RSS Cat Hub (package `com.mckimquyen.reader`) has no developer server and no account. The developer does not collect your reading data.
>
> **What stays on your device.** Your feeds, articles, settings and reading history are stored in the app database on your device. A WebDAV password you enter is stored on the device only. Uninstalling the app removes this data.
>
> **What can leave your device.**
> - *Ads.* The app shows ads served by Google AdMob. With your consent (where the law requires it), Google and its partners may use your Advertising ID and device data to show and measure ads. Google also receives IP address, ad interactions and diagnostics. You can change your choice under Settings > Privacy & Security > Ad choices, where it is offered, and reset your Advertising ID in Android settings.
> - *Google Gemini (optional, off until you agree).* If you use an AI feature, the text it needs is sent to Google Gemini. A quiz sends only the title and a short preview; some reports send up to 6,000 characters of the article. You are asked before the first use. You can use your own Gemini key.
> - *Servers you choose.* Your feed sources, FreshRSS, Miniflux, Nextcloud/WebDAV, Bluesky, Nostr relays and DNS-over-HTTPS providers receive the requests needed to do what you asked. Credentials for your own servers go only to those servers, never to the developer.
> - *Android backup.* Android may back up app data, which can include your own Gemini key, to your Google account.
>
> **Permissions.** Internet and network state (load content you choose); notifications (optional keyword alerts and media controls); foreground service for media playback (read aloud, podcasts, commute briefings, started by you); Bluetooth connect (optional, off by default, resumes audio when headphones connect); local network and Wi-Fi state (optional device-to-device sync on the same network); Advertising ID (ads, only after consent where required); wake lock (keeps audio and sync running).
>
> **Children.** The app is not directed to children.
>
> **Third-party services.** Google AdMob and Google Gemini have their own privacy policies; this policy does not replace them.
>
> **Contact.** ____ (owner điền email liên hệ).

Việc owner cần làm: điền ngày và email, đăng, rồi mở URL kiểm trang tải được, không cần đăng nhập, công khai.

## 4. Tên app và HTTP (rủi ro thấp)

- Tên trong app là **RSS Cat Hub**. Owner kiểm tên, biểu tượng và ảnh chụp trên store khớp tên đó; Play có thể từ chối nếu tên store giả mạo hoặc gây hiểu nhầm.
- Không khai "mã hoá toàn bộ khi truyền" (xem mục 1.1).
