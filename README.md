# PuzzleIdol

Game ghép tranh. XML Views, MVVM, Hilt, Room 3, Coil 3, Navigation Component, Firebase Remote Config.

## Chạy

Mở bằng Android Studio, hoặc:

```powershell
.\gradlew.bat installDebug
```

Chưa có Firebase thì app dùng `app/src/main/assets/catalog_default.json`.

## Nối Firebase

1. Tạo project trên Firebase Console, thêm app Android với package `com.ls.entertainment.puzzleidol`.
2. Đặt `google-services.json` vào `app/` (file này không commit).
3. Trong Remote Config, tạo tham số `catalog` kiểu JSON theo mẫu dưới rồi Publish.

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
          "imageUrl": "https://example.com/vietnam/01.webp",
          "thumbUrl": "https://example.com/vietnam/01-small.webp"
        }
      ]
    }
  ]
}
```

- `imageUrl` phải là `https`. Mục thiếu `id` hoặc `imageUrl` bị bỏ qua; nếu không còn gì dùng được, app dùng dữ liệu mặc định.
- `id` tranh phải duy nhất trên toàn danh mục; đổi `id` làm mất sao đã đạt của tranh đó.
- Tỷ lệ ảnh 3:4, ảnh khác tỷ lệ bị cắt giữa.
- Bản debug tải lại mỗi lần mở app; bản release tối đa 12 giờ một lần.

## Test

```powershell
.\gradlew.bat testDebugUnitTest
```

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

Lệnh thứ hai cần thiết bị hoặc emulator. Nó chạy trên mọi thiết bị đang nối; đặt `$env:ANDROID_SERIAL='emulator-5554'` để chỉ chạy trên emulator.

## Phát hành

Khai báo đối tượng người dùng 18+ trên Play Console.

## Ghi chú phiên bản

Kotlin giữ ở 2.4 (Hilt 2.61 chưa đọc được 2.5). Coil giữ ở 3.6.3 (3.7 cần compileSdk 37.1).
