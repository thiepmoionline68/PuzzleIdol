# PuzzleIdol: Thiết kế & kế hoạch Base Code

Ngày: 22/12/2026. Trạng thái: **chờ duyệt** (bản 2).
Figma: [Ghép Tranh – UI và luồng chính](https://www.figma.com/design/kpbON7jJr6GdcezALMYmZT/Gh%C3%A9p-Tranh-%E2%80%93-UI-v%C3%A0-lu%E1%BB%93ng-ch%C3%ADnh?node-id=0-1)

## 1. Mục tiêu

Dựng nền cho game ghép tranh (kéo đổi chỗ mảnh, mảnh đúng cạnh dính thành cụm) để các màn trong Figma được thêm vào mà không phải sửa nền.

**Bạn đã chốt:** UI bằng XML (không Compose), mô hình MVVM, một module `:app`, danh mục tranh là JSON trên Firebase Remote Config (dự phòng bằng dữ liệu trong app), ảnh tải theo URL, có ảnh mặc định, người chơi trên 18 tuổi.

**Trong phạm vi base:** cấu hình build, theme và view dùng chung, điều hướng đủ 8 màn, lấy danh mục và tải ảnh, lưu tiến độ, một luồng chạy thật (Trang chủ → Bộ sưu tập → Chọn độ khó → nạp ảnh vào màn chơi), test.

**Ngoài phạm vi (làm sau):** gameplay ghép mảnh, animation, mở khoá bằng xu, quảng cáo thưởng, đăng nhập, đồng bộ tiến độ, thanh toán.

## 2. Hiện trạng

Template Compose mới: AGP 9.4.1, Gradle 9.6.0, Kotlin 2.2.10, minSdk 24, compile/target SDK 37, một `MainActivity` "Hello Android". R8 đang tắt. Chưa có git. Toàn bộ phần Compose sẽ bị gỡ.

Lưu ý: Google hiện khuyến nghị Compose cho app mới. XML vẫn dùng được; phần kiến trúc (MVVM, repository, Hilt) vẫn theo khuyến nghị của Google.

## 3. Các phương án đã xét

| Vấn đề | Phương án | Đã chọn |
|---|---|---|
| UI | Compose / XML Views | XML (bạn chọn) |
| Danh mục tranh | Firestore / Remote Config JSON | Remote Config (bạn chọn): đơn giản, sửa trên Console, có cache sẵn. Giới hạn: tổng giá trị tham số khoảng 1 triệu ký tự, không lọc theo truy vấn |
| Tiến độ người chơi | Room trên máy / lưu cloud | Room (đề xuất của tôi). Gỡ app là mất tiến độ; xu có thể bị sửa trên máy root |

## 4. Kiến trúc MVVM

```
com.ls.entertainment.puzzleidol
├── PuzzleIdolApp.kt            @HiltAndroidApp
├── MainActivity.kt             single activity + NavHostFragment
├── data/
│   ├── model/                  PuzzleCollection, Picture, Difficulty, Progress
│   ├── catalog/                CatalogRepository, RemoteConfigSource, AssetSource
│   ├── image/                  ImageRepository (Coil → Bitmap)
│   ├── player/                 PlayerRepository + Room
│   └── di/                     Hilt modules
└── ui/
    ├── common/                 PictureCardAdapter, CoinChip, StreakChip
    ├── tutorial/  home/  collection/  difficulty/
    └── game/  complete/  album/  streak/

res/ layout/  navigation/nav_graph.xml  values/ (colors, themes, styles, strings)  font/  drawable/
assets/ catalog_default.json  images/
```

- **View:** Fragment + layout XML + ViewBinding; danh sách dùng RecyclerView. Fragment chỉ hiển thị và chuyển thao tác cho ViewModel.
- **ViewModel:** phát `StateFlow<XxxUiState>` (Loading / Success / Error); Fragment thu bằng `repeatOnLifecycle(STARTED)`. Không giữ Context hay View.
- **Model:** repository là interface để test bằng fake. Chưa có domain layer.
- **Điều hướng:** Navigation Component với nav graph XML và Safe Args (Navigation 3 chỉ dùng cho Compose). Route chỉ truyền ID.

| Màn | Đi tới |
|---|---|
| 01 Hướng dẫn (chỉ lần đầu) | 02 |
| 02 Trang chủ | 03, 04 (tranh hôm nay), 07 (tab Album), 08 (chip lửa) |
| 03 Bộ sưu tập | 04; back → 02 |
| 04 Chọn độ khó | 05; back → màn trước |
| 05 Đang chơi | 06 khi ghép xong; back → 04 |
| 06 Hoàn thành | 04 (ảnh tiếp theo), 07 (xem album) |
| 07 Album | back → 02 |
| 08 Thưởng chuỗi ngày (dialog) | đóng → 02 |

## 5. Dữ liệu danh mục

Một tham số Remote Config tên `catalog`:

```json
{
  "version": 1,
  "collections": [
    {
      "id": "vietnam",
      "title": "Phong cảnh Việt Nam",
      "coverUrl": "https://example.com/vietnam/cover.webp",
      "unlockPrice": 0,
      "pictures": [
        {
          "id": "vietnam_01",
          "title": "Thuyền trên sông chiều",
          "story": "Sen nở rộ nhất vào đầu mùa hạ.",
          "imageUrl": "https://example.com/vietnam/01.webp"
        }
      ]
    }
  ]
}
```

**Thứ tự lấy:** giá trị Remote Config đã kích hoạt (Remote Config tự giữ bản tải gần nhất) → nếu chưa có, rỗng hoặc JSON hỏng thì dùng `assets/catalog_default.json`. Bản mặc định dùng cùng định dạng, URL trỏ vào ảnh trong app (`file:///android_asset/...`), nên chỉ có một đường nạp.

JSON từ xa được kiểm tra trước khi dùng: thiếu `id` hoặc `imageUrl`, hay URL không phải `https`, thì bỏ mục đó.

App hiển thị ngay dữ liệu đang có, tải bản mới ở nền. Chu kỳ tải mặc định của Remote Config là 12 giờ, nên sửa trên Console không thấy ngay.

**Ảnh:** Coil tải và cache trên đĩa. Vào màn chơi: tải ảnh thành `Bitmap` theo kích thước bàn ghép rồi mới cắt mảnh; lỗi mạng thì hiện nút thử lại. Ảnh đã tải xem lại được khi offline (trừ khi cache bị dọn). Tỷ lệ ảnh đề xuất 3:4; ảnh khác tỷ lệ sẽ bị cắt giữa. Bạn cung cấp nơi host ảnh.

## 6. Công nghệ

Phiên bản ổn định tra ngày 22/12/2026, **chưa build thử**.

| Hạng mục | Chọn | Bản |
|---|---|---|
| UI | XML, ViewBinding, Material Components | material 1.14.0, constraintlayout 2.2.2, recyclerview 1.4.0 |
| Điều hướng | Navigation Component + Safe Args | 2.10.2 (fragment 1.9.2) |
| DI | Hilt + KSP | 2.61, KSP 2.3.16 |
| DB local | Room 3 | 3.0.3 |
| Firebase | Remote Config, Analytics, Crashlytics | BoM 35.3.0 |
| Ảnh | Coil 3 + OkHttp | 3.7.0 |
| JSON | kotlinx.serialization | theo bản Kotlin |
| Ngôn ngữ | Kotlin, coroutines, Flow | nâng từ 2.2.10, xác nhận ở bước 1 |

## 7. Chất lượng

- **Test:** ViewModel và repository (fake), phân tích JSON (hỏng, thiếu trường, URL sai), DAO, một UI test điều hướng.
- **Build:** version catalog, bật R8 cho release.
- **UI:** edge-to-edge có xử lý window insets; một theme sáng theo Figma; chữ trong `strings.xml`; vùng chạm ≥ 48dp; `contentDescription` cho nút icon; giới hạn bề rộng trên màn lớn.
- **Người chơi 18+:** khai báo đối tượng 18+ trên Play Console.

## 8. Các bước thực hiện

| # | Việc | Xong khi |
|---|---|---|
| 1 | `git init`, gỡ Compose, khai báo toàn bộ thư viện, Hilt + KSP, bật R8 | `assembleDebug` và `assembleRelease` chạy |
| 2 | Theme XML, style và view dùng chung theo Figma | Layout preview khớp Figma |
| 3 | Nav graph với 8 màn khung | Đi được hết luồng ở mục 4 |
| 4 | Model, `catalog_default.json`, ảnh mặc định, repository, Room | Test phân tích JSON, repository, DAO qua |
| 5 | Trang chủ, Bộ sưu tập, Chọn độ khó, nạp ảnh vào màn chơi | Chạy trên máy ảo ở chế độ máy bay với dữ liệu mặc định |
| 6 | Nối Remote Config và Crashlytics | Sửa JSON trên Console thấy đổi trong app; ảnh URL hiện ở màn chơi |

Bước 6 cần bạn: tạo Firebase project với package `com.ls.entertainment.puzzleidol`, đặt `google-services.json` vào `app/`, và đưa vài URL ảnh thật.

## 9. Tôi tự quyết (bạn kiểm tra giúp)

- Tiến độ người chơi (sao, xu, chuỗi ngày, ván dở) lưu bằng Room.
- Ảnh mặc định xuất từ tranh minh hoạ trong Figma.
- "Tranh hôm nay" chọn xoay vòng theo ngày của máy.
- Người chơi mới bắt đầu với 0 xu; số liệu trong Figma coi là minh hoạ.
- Base chỉ hiển thị bộ bị khoá, chưa làm mở khoá.
