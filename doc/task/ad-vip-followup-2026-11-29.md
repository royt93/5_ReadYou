# Ad / VIP follow-up (2026-11-29)

Từ review code (không phải từ QC):
1. **Rewarded xong nhưng `AdManager.grantVipDays` trả `false`**: màn VIP im lặng, không dialog. Sửa: `VipRedeem.grantRewarded` + hộp thoại `vip_rewarded_grant_failed`. Test: `VipRedeemTest` (3 test mới), mutation (bỏ nhánh báo lỗi) làm test đỏ.
2. **Interstitial sau "bài tiếp theo" có callback rỗng**: không biết vì sao không thấy quảng cáo. Sửa: log `roy93~Flow: ad: interstitial-after-next-article shown=<bool>`. Đã thấy trên Pixel: tap thứ 3 hiện interstitial test, log `shown=true`. Test: `AdVipFollowUpSourceTest`.
3. **`CommuteCastSheet` đọc VIP một lần** (`remember { }`): đổi VIP ở nơi khác thì nút không đổi tới khi mở lại sheet. Sửa: làm mới ở `ON_RESUME` như `VipBadge`. Test: `AdVipFollowUpSourceTest` (mutation làm đỏ).

Chưa chứng minh (cần log máy QC, không có trong repo):
- QC báo "ad SDK không hoạt động". Từ code: banner chỉ ở màn đọc bài (`ReadingPage`), interstitial mỗi 3 lần "bài tiếp theo", App Open khi quay lại sau nền. Feeds, Flow, Settings không có banner theo thiết kế. Khả năng cao QC không vào màn đọc.
- `app-ads.txt` không có trong repo; chưa kiểm trên domain developer.
- Máy QC có nằm trong `ADMOB_TEST_DEVICE_IDS` hay danh sách auto-VIP cũ: cần `app.properties` và log `roy93~Ad` của máy đó.
- Không có Play Billing, không có inventory thật: test ad của Google, không chứng minh doanh thu.
