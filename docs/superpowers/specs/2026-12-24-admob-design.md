# PuzzleIdol: Tích hợp quảng cáo AdMob (SDK Next-Gen)

Ngày: 24/12/2026. Trạng thái: **chờ duyệt**.
Tài liệu gốc: [AdMob Next-Gen quick start](https://developers.google.com/admob/android/next-gen/quick-start?hl=vi).
**Phần in nghiêng là tôi đề xuất.**

## 1. Yêu cầu

Tích hợp AdMob, có một lớp quản lý việc tải và hiện mọi định dạng quảng cáo, code gọn và dễ gắn vào màn mới.

## 2. Dự án có khớp không

| SDK yêu cầu | Dự án |
|---|---|
| minSdk 24 | 24 |
| compileSdk 35 | 37 |
| Kotlin 1.9 | 2.4.21 |

- Thư viện: `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0`.
- Form xin đồng ý (UMP): `com.google.android.ump:user-messaging-platform` (*tài liệu không ghi toạ độ và phiên bản, tôi kiểm tra khi làm*).
- *Chưa kiểm chứng:* SDK mới build được cùng Firebase và R8 của dự án. Đó là bước 1.

## 3. Thiết kế lớp quản lý

Một cửa duy nhất là `AdsManager` (interface, Hilt singleton). Màn hình không đụng tới SDK.

```kotlin
interface AdsManager {
    /** Xin đồng ý rồi khởi tạo SDK; gọi mỗi lần mở app. */
    fun start(activity: Activity)

    // Quảng cáo nằm trong màn: tự tải, tự huỷ theo vòng đời màn
    fun banner(container: ViewGroup, owner: LifecycleOwner)
    fun native(container: ViewGroup, owner: LifecycleOwner)

    // Toàn màn hình
    fun interstitial(activity: Activity, onClosed: () -> Unit)   // luôn gọi onClosed, có quảng cáo hay không
    suspend fun rewarded(activity: Activity): Boolean            // true = được thưởng
    suspend fun rewardedInterstitial(activity: Activity): Boolean

    val privacyOptionsRequired: StateFlow<Boolean>
    fun showPrivacyOptions(activity: Activity)
}
```

Quảng cáo mở app (app open) do lớp này tự hiện khi quay lại app, màn hình không phải gọi.

Gắn vào màn mới chỉ một dòng:

```kotlin
ads.banner(binding.adSlot, viewLifecycleOwner)
ads.interstitial(requireActivity()) { goNext() }
if (ads.rewarded(requireActivity())) viewModel.grantCoins()
```

```
ads/AdsManager.kt        interface ở trên
ads/AdMobAdsManager.kt   cài đặt: khởi tạo, banner, native
ads/FullScreenAds.kt     bốn định dạng toàn màn hình, tải trước
ads/Consent.kt           form đồng ý UMP
ads/AdPolicy.kt          khi nào được hiện (thuần Kotlin, test được)
data/di/AdsModule.kt
```

Quy tắc trong lớp:
- Khởi tạo ở luồng nền (tài liệu yêu cầu, tránh treo app); mọi việc hiện và trả kết quả về luồng chính.
- Chỉ tải quảng cáo khi đã đồng ý (`canRequestAds()`).
- *Quảng cáo toàn màn hình dùng bộ tải trước (Preloader) của SDK để hiện ngay, mỗi loại một đơn vị.* Bộ này đang ở bản beta; nếu không ổn thì chuyển sang tải từng lần, không ảnh hưởng màn hình.
- Lỗi tải hay không có mạng: app chạy như không có quảng cáo, không chặn người chơi.
- Mã đơn vị: bản debug luôn dùng **mã thử của Google**. Bản release lấy mã thật; *thiếu mã thật thì tắt quảng cáo, không bao giờ phát hành bằng mã thử.*

## 4. Vị trí đề xuất trong game

| Định dạng | Vị trí | Giới hạn |
|---|---|---|
| Rewarded | Bấm **GỢI Ý** khi thiếu xu: "Xem quảng cáo, nhận 30 xu" | *5 lần một ngày* |
| Interstitial | Rời màn thắng (Ảnh tiếp theo, Album) | *Cứ 3 ván thắng, cách nhau ít nhất 90 giây* |
| Rewarded interstitial | Màn thắng: "Nhân đôi xu", có màn giới thiệu và nút bỏ qua | *1 lần mỗi ván* |
| Banner | Cuối màn Bộ sưu tập và Album | |
| Native | Một thẻ trong lưới Trang chủ, cùng kiểu thẻ hiện có | *1 thẻ* |
| App open | Quay lại app sau khi ra ngoài | *Không ở lần mở đầu; cách nhau ít nhất 4 phút* |

**Không đặt quảng cáo ở:**
- Màn ghép hình (đang kéo mảnh, rất dễ bấm nhầm).
- Hướng dẫn lần đầu.
- **Trình duyệt, màn chọn ảnh và các bộ tự tạo:** người chơi có thể nhập nội dung bất kỳ, kể cả nội dung người lớn. Quảng cáo đặt cạnh nội dung đó có thể làm tài khoản AdMob bị khoá.
- App open cũng không hiện khi vừa quay lại từ trình duyệt trong app, cài đặt hình nền hoặc một quảng cáo khác.

## 5. Việc bạn cần làm trên trang AdMob

1. Tạo app và **App ID**, sáu **đơn vị quảng cáo**.
2. Tạo thông điệp đồng ý trong *Quyền riêng tư và thông điệp* (không có thì người dùng châu Âu không thấy quảng cáo).
3. Khai trên Play Console: có quảng cáo, dùng mã quảng cáo, chính sách quyền riêng tư.
4. Đưa file `app-ads.txt` lên trang web của nhà phát triển.

Chưa có mã thật vẫn làm và kiểm thử đầy đủ được bằng mã thử.

## 6. Rủi ro

- **Ảnh và chính sách:** ảnh người thật (Pexels) và tính năng nhập ảnh từ web có thể khiến AdMob xét duyệt kỹ hơn. Tôi không bảo đảm được duyệt. *Đặt mức nội dung quảng cáo tối đa là "T".*
- Xem quảng cáo đổi xu làm kinh tế trong game dễ hơn; vì vậy có giới hạn mỗi ngày.
- Không tự bấm vào quảng cáo thật khi thử, tài khoản có thể bị khoá.
- APK lớn hơn.

## 7. Các bước

Nhánh mới `feat/admob` tách từ `develop`. Viết test trước.

| # | Việc | Xong khi |
|---|---|---|
| 1 | Thêm thư viện, App ID thử, khởi tạo | Debug và release build được, chạy không crash cùng Firebase |
| 2 | `AdPolicy` và form đồng ý | Unit test giới hạn tần suất qua; thử form với vị trí giả lập ở châu Âu |
| 3 | `AdsManager` cho sáu định dạng | Quảng cáo thử của từng loại hiện trên emulator |
| 4 | Gắn vào màn hình, cộng xu | Test giao diện dùng `AdsManager` giả qua; không cộng xu hai lần |
| 5 | Toàn bộ test, bản release, review, cài lên máy | Mọi test qua |

**Ngoài phạm vi:** mediation, mua gói bỏ quảng cáo, xác minh thưởng phía máy chủ, picture-in-picture và squeezeback.

## 8. Cần bạn xác nhận

1. **Vị trí và tần suất ở mục 4** ổn chưa? Muốn bớt định dạng nào không (lớp quản lý vẫn hỗ trợ đủ)?
2. Bạn đã có **tài khoản AdMob và mã thật** chưa?
3. *Đề xuất thêm một công tắc trên Firebase Remote Config để tắt quảng cáo hoặc đổi tần suất mà không cần phát hành lại.* Có làm không?
