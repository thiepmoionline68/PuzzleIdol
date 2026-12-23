# PuzzleIdol: Đặt ảnh đã ghép làm hình nền

Ngày: 23/12/2026. Trạng thái: **chờ duyệt**.

## 1. Yêu cầu

Ảnh đã ghép xong, nằm trong Album, đặt được làm hình nền điện thoại. **Phần in nghiêng là tôi đề xuất**, bạn chưa nói.

## 2. Hiện tại

- Album đã liệt kê mọi ảnh ghép xong (ít nhất 1 sao, gồm cả bộ tự tạo).
- Chạm một ảnh trong Album đang mở thẳng màn chọn độ khó.
- Ảnh trong app có tỉ lệ **3:4**, lớn nhất 1080×1440.

## 3. Hai điều ảnh hưởng tới thiết kế

**Ảnh không khớp màn hình.** Màn hình máy bạn là 1080×2400. Phủ kín màn hình thì mất khoảng 40% chiều ngang, và ảnh bị phóng to 1,7 lần (ảnh đóng gói trong app là 2 lần) nên hơi mềm. Vì vậy cần cho người chơi **chọn phần ảnh giữ lại**.

**Giấy phép Pexels.** [Giấy phép](https://www.pexels.com/license/) không cho phân phối lại ảnh trên "nền tảng kho ảnh hoặc hình nền khác". Một game cho đặt ảnh làm hình nền cá nhân chưa chắc bị coi là nền tảng hình nền, nhưng đây là vùng rủi ro. Ảnh của 5 bộ có sẵn đều từ Pexels. Xem câu hỏi 1.

## 4. Phương án

| | Cách làm | Được | Mất |
|---|---|---|---|
| **A (đề xuất)** | Màn xem ảnh trong app: kéo ngang chọn khung, chọn nơi đặt, app gọi `WallpaperManager` | Cùng phong cách app, giống nhau trên mọi máy, xem trước đúng cái sẽ đặt | Tự làm phần kéo khung |
| B | Mở màn "cắt và đặt hình nền" của hệ thống | Ít code | Mỗi hãng một kiểu, có máy không có; phải chia sẻ file ra ngoài app |
| C | Một nút, cắt giữa rồi đặt luôn | Ít code nhất | Người trong ảnh dễ bị cắt mất, không xem trước, lỡ bấm là đổi nền |

## 5. Luồng

```
Album              (1) Xem ảnh                     (2) Chọn nơi đặt
┌────┐┌────┐       ┌──────────────────────┐        ┌──────────────────┐
│ ▓▓ ││ ▓▓ │  ──▶  │ ‹                    │        │ Màn hình chính   │
└────┘└────┘       │   ảnh khung đúng tỉ  │        │ Màn hình khoá    │
                   │   lệ màn hình máy    │  ──▶   │ Cả hai           │
                   │   ◀ kéo để chọn ▶    │        │            Huỷ   │
                   │ [ ĐẶT LÀM HÌNH NỀN ] │        └──────────────────┘
                   │ [     CHƠI LẠI     ] │
                   └──────────────────────┘
```

- *Chạm ảnh trong Album mở màn xem, thay vì vào thẳng chọn độ khó.* "Chơi lại" giữ việc cũ, thêm một lần chạm.
- *Ảnh hiện trong khung đúng tỉ lệ màn hình; mặc định cắt giữa, kéo ngang để đổi.*
- *Đặt xong báo "Đã đặt hình nền" và ở lại màn xem.*
- Giao diện dùng nền gradient, nút bo tròn, font và hiệu ứng chuyển màn hiện có.

**Trường hợp lỗi**
- Ảnh tải từ mạng mà đang offline: báo lỗi, có nút thử lại.
- Máy không cho đổi hình nền (máy công ty, một số tablet): ẩn nút đặt, ghi lý do.
- Đặt thất bại: báo lỗi, hình nền cũ giữ nguyên.

## 6. Kỹ thuật

- Quyền mới: `SET_WALLPAPER`. Loại thường, không hỏi người dùng.
- `WallpaperManager.setBitmap(..., which)` có từ Android 7.0, đúng bằng mức thấp nhất app hỗ trợ.

```
data/wallpaper/WallpaperRepository   đặt bitmap vào màn hình chính / khoá / cả hai
ui/picture/                          màn xem ảnh, ViewModel, khung cắt kéo được
nav_graph                            Album → Xem ảnh → Chọn độ khó
```

Không đổi database, không thêm thư viện.

**Chưa chắc chắn:** một số máy Xiaomi (MIUI) bỏ qua việc đặt nền màn hình khoá từ app thường. Máy bạn là Xiaomi, nên bước 1 là thử việc này.

## 7. Các bước

Nhánh mới `feat/wallpaper` tách từ `feat/web-import` (nhánh này chưa gộp). Viết test trước.

| # | Việc | Xong khi |
|---|---|---|
| 1 | Thử đặt cả hai loại nền trên máy bạn. **Việc này đổi hình nền máy bạn**, tôi sẽ báo trước khi chạy | Biết MIUI có cho đặt nền khoá không |
| 2 | Tính khung cắt và lớp đặt hình nền | Test khung cắt qua với các tỉ lệ màn hình |
| 3 | Màn xem ảnh, nối từ Album | Test giao diện qua bằng lớp đặt nền giả |
| 4 | Toàn bộ test, bản release, review, cài lên máy | Mọi test qua; đặt thật trên emulator thành công |

**Ngoài phạm vi:** hình nền động, tự đổi nền theo ngày, lưu ảnh vào thư viện máy, chia sẻ, phóng to thu nhỏ khi cắt.

## 8. Cần bạn xác nhận

1. **Ảnh nào được đặt làm nền?** Đề xuất: mọi ảnh đã ghép, và bạn chấp nhận rủi ro giấy phép ở mục 3. Cách an toàn hơn: chỉ ảnh người chơi tự nhập, hoặc bạn thay ảnh bằng ảnh bạn có quyền phân phối.
2. **Chạm ảnh trong Album mở màn xem** (đề xuất), hay giữ như cũ và thêm nút nhỏ trên mỗi ảnh?
3. Có cần nút đặt hình nền **ngay ở màn thắng** không? Đề xuất: chưa.
