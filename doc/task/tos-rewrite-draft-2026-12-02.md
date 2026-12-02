# Draft: new Terms of Service / Privacy text (for owner review, NOT applied yet)

Why: the current in-app text says "RSS Bear Hub does not collect any user data" and lists only network, network state and background sync. The app also shows ads (AdMob, Advertising ID after UMP consent), can send article text to Google Gemini when the user opts in, uses notifications, optional Bluetooth auto-play, local-network P2P sync, and Android cloud backup. The old brand "RSS Bear Hub" is wrong; the app is **RSS Hub** (`read_you`) / **RSS Cat Hub** (APK name).

Open question for the owner: which name must the Terms use? I propose **RSS Hub** (the name shown in the app). Also a contact e-mail or web page for privacy requests is needed; I do not know one and will not invent it.

## English (proposed `tos_content`, `tos_tips` keeps the same sentence with the new name)

**Privacy Policy**

I take your privacy seriously. RSS Hub has no developer server and no account, and the developer does not collect your reading data.

What stays on your device: your sources, articles, settings and reading history are stored in the app database on your device. A WebDAV password you enter is stored on the device only.

What can leave your device:
- Ads: the app shows ads served by Google AdMob. With your consent (where the law asks for it) Google and its partners may use your Advertising ID and device data to show and measure ads. You can change your choice under Settings > Privacy & Security > Ad choices where it is offered.
- Google Gemini (optional, off until you agree): if you use an AI feature, the text it needs (for a quiz only the title and a short preview; for some reports up to 6,000 characters of the article) is sent to Google Gemini. You are asked before the first use.
- Servers you choose: sources, FreshRSS, Miniflux, Nextcloud/WebDAV, Bluesky, Nostr relays and DNS-over-HTTPS providers receive the requests needed to do what you asked.
- Android backup: Android may back up the app data, which can include your own Gemini key, to your Google account.

Permissions: Internet and network state (load content you choose); notifications (optional keyword alerts and media controls); foreground service for media playback (read-aloud and podcasts); Bluetooth connect (optional, off by default, to resume audio when headphones connect); local network and Wi-Fi state (optional device-to-device sync on the same network); advertising ID (ads, only after consent where required); wake lock (keeps audio and sync running).

**Third-party services**: this policy does not cover the services you use through RSS Hub. Read their privacy policies on their websites.

**Disclaimers**: RSS Hub is a content collection tool. Your use is subject to the laws of your country, and you are responsible for your actions.

**Open Source License**: RSS Hub is open source under the GNU GPL 3.0 [1]. Details: [2].

[1] https://github.com/Ashinch/ReadYou  [2] https://www.gnu.org/licenses/gpl-3.0.html

## Tiếng Việt (đề xuất)

**Chính sách quyền riêng tư**

Tôi coi trọng quyền riêng tư của bạn. RSS Hub không có máy chủ của nhà phát triển, không có tài khoản, và nhà phát triển không thu thập dữ liệu đọc của bạn.

Dữ liệu ở lại trên máy: nguồn tin, bài viết, cài đặt và lịch sử đọc nằm trong cơ sở dữ liệu của ứng dụng trên máy bạn. Mật khẩu WebDAV bạn nhập chỉ lưu trên máy.

Dữ liệu có thể rời khỏi máy:
- Quảng cáo: ứng dụng hiển thị quảng cáo của Google AdMob. Khi bạn đồng ý (ở nơi luật yêu cầu), Google và đối tác có thể dùng mã quảng cáo (Advertising ID) và dữ liệu thiết bị để hiển thị và đo lường quảng cáo. Bạn đổi lựa chọn tại Cài đặt > Quyền riêng tư & Bảo mật > Tùy chọn quảng cáo, ở nơi mục này được cung cấp.
- Google Gemini (tùy chọn, tắt cho đến khi bạn đồng ý): nếu dùng tính năng AI, phần văn bản cần thiết (với trắc nghiệm chỉ gồm tiêu đề và đoạn xem trước ngắn; với một số báo cáo tối đa 6.000 ký tự của bài) được gửi tới Google Gemini. Ứng dụng hỏi trước lần dùng đầu tiên.
- Máy chủ do bạn chọn: nguồn tin, FreshRSS, Miniflux, Nextcloud/WebDAV, Bluesky, relay Nostr và nhà cung cấp DNS-over-HTTPS nhận các yêu cầu cần thiết để làm việc bạn yêu cầu.
- Sao lưu Android: Android có thể sao lưu dữ liệu ứng dụng, có thể gồm khóa Gemini riêng của bạn, lên tài khoản Google của bạn.

Quyền: Internet và trạng thái mạng (tải nội dung bạn chọn); thông báo (cảnh báo từ khóa tùy chọn và nút điều khiển phát nhạc); dịch vụ nền phát media (đọc to, podcast); Bluetooth (tùy chọn, mặc định tắt, tự phát lại âm thanh khi nối tai nghe); mạng nội bộ và trạng thái Wi-Fi (đồng bộ giữa hai máy trong cùng mạng, tùy chọn); mã quảng cáo (quảng cáo, chỉ sau khi đồng ý ở nơi luật yêu cầu); giữ máy thức (giữ âm thanh và đồng bộ chạy tiếp).

**Dịch vụ của bên thứ ba**: chính sách này không áp dụng cho các dịch vụ bạn dùng qua RSS Hub. Hãy đọc chính sách riêng tư của họ trên trang web của họ.

**Tuyên bố từ chối trách nhiệm**: RSS Hub là công cụ thu thập nội dung. Việc bạn sử dụng tuân theo luật của quốc gia bạn, và bạn chịu trách nhiệm về hành động của mình.

**Giấy phép mã nguồn mở**: RSS Hub là mã nguồn mở theo GNU GPL 3.0 [1]. Chi tiết: [2].

## Facts I checked in the code (so the text is not a guess)
- No developer server, no analytics/crash SDK found (REL-03 section 2).
- Quiz sends only the title and a short preview; Deep Dive sends the title and up to 6,000 characters (`quiz_ai_consent_message`, `deep_dive_consent_message`).
- Bluetooth toggle is off by default and needs a runtime permission (STRAT-01); notifications are optional.
- Backup rules exclude `pairing_store`, `webdav_backup_prefs` and `loitp_admob`; Room and DataStore are still backed up.
- Ads: App Open on return, banner on the reading screen, interstitial every third "next article", rewarded for VIP days; consent via UMP.

## What I will do after you approve the wording
1. Replace `tos_content` and `tos_tips` in `values` and `values-vi`, keep the HTML tags and the two links, update the tests (`TosContentTranslatedSourceTest`).
2. Machine-translate the other 36 locales, mark them in `doc/task/i18n-machine-translation-doubts.md`.
3. Bump to 20261134, rebuild the AAB, re-check signature, ad ids and 16 KB, update REL-06/REL-07 and the myKeyStore checklist.
