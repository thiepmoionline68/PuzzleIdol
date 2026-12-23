# PuzzleIdol: Màn duyệt web như một trình duyệt

Ngày: 23/12/2026. Trạng thái: **chờ duyệt**. Nối tiếp [nhập ảnh từ web](2026-12-23-web-import-design.md).

## 1. Yêu cầu

Ở màn mở trang web để lấy ảnh, người chơi nhập lại được địa chỉ, lùi và tiến trang như trình duyệt. **Phần in nghiêng là tôi đề xuất.**

## 2. Hiện tại

| Việc | Được chưa |
|---|---|
| Bấm link sang trang khác, kể cả sang tên miền khác | Được (chỉ `https`) |
| Lùi trang | Được, nhưng chỉ bằng nút Back của điện thoại |
| Tiến trang, tải lại | Chưa |
| Nhập địa chỉ khác | Chưa, phải quay ra màn "Tạo bộ mới" |
| Thấy địa chỉ đang mở | Chỉ thấy tên miền |
| Bấm link `http` | Không có gì xảy ra, không báo |

## 3. Giao diện

![Ba phương án](2026-12-23-browser-ui.png)

| Phương án | Được | Mất |
|---|---|---|
| **A (đề xuất)** | Nút lùi/tiến nằm sát ngón cái, cạnh nút LẤY ẢNH; trang web được nhiều chỗ | Có thêm thanh ở đáy (hiện đã có sẵn cho LẤY ẢNH) |
| B | Giống trình duyệt máy tính | Mất hai hàng phía trên, nút khó với |
| C | Trang web rộng nhất | Nút nổi che nội dung trang, khó thấy trên nền sáng |

## 4. Hành vi (theo phương án A)

- **Ô địa chỉ:** *hiện địa chỉ đầy đủ. Chạm vào thì bôi đen sẵn để gõ đè, bàn phím có nút "Đi".*
  - Gõ địa chỉ: mở trang đó, tự thêm `https://`.
  - *Gõ chữ thường (ví dụ "ảnh áo dài"): tìm trên Google, bật lọc an toàn (SafeSearch).*
  - *Gõ `http://…`: thử mở bằng `https`.*
- **◀ ▶:** lùi và tiến trong lịch sử. Mờ đi khi không lùi, không tiến được.
- **⟳:** tải lại; *đang tải thì thành ✕ để dừng.*
- **✕ góc trên:** *thoát khỏi trình duyệt, quay về màn "Tạo bộ mới".*
- **Back của điện thoại:** lùi trang; hết trang thì thoát (như hiện tại).
- **Link không phải `https`:** *báo "Chỉ mở được trang https".*
- **LẤY ẢNH:** lấy ảnh của trang đang mở, không phải địa chỉ nhập lúc đầu.
- *Ở trang kết quả Google mà bấm LẤY ẢNH không có ảnh đạt cỡ thì gợi ý: "Hãy mở một trang web trong kết quả rồi lấy ảnh".*
- Sang màn "Chọn ảnh" rồi quay lại: trang và lịch sử vẫn còn (đã có sẵn).

## 5. Rủi ro

- **Chính sách:** thêm ô địa chỉ và tìm kiếm khiến màn này là trình duyệt thật sự. Play Console phải khai "truy cập web không giới hạn", xếp hạng nội dung có thể cao hơn. SafeSearch chỉ giảm, không chặn hết nội dung người lớn, và người dùng tắt được.
- **Lừa đảo:** người dùng có thể đăng nhập tài khoản trong WebView. *Vì vậy ô địa chỉ luôn hiện tên miền thật và ổ khoá.*
- Một số trang (Google đăng nhập, ngân hàng) từ chối chạy trong WebView. Đây là giới hạn của Android.

## 6. Kỹ thuật

- Sửa `ImportWebFragment` và layout của nó. Không thêm thư viện, không đổi database.
- Một hàm thuần `addressFor(chữ gõ vào)` trả về địa chỉ cần mở (trang `https` hoặc trang tìm kiếm), test bằng unit test.
- Giữ nguyên giới hạn an toàn: chỉ `https`, không truy cập file, không mở cầu nối JavaScript.

## 7. Các bước

Nhánh mới `feat/browser` tách từ `feat/size-filter` (nhánh này chưa gộp). Viết test trước.

| # | Việc | Xong khi |
|---|---|---|
| 1 | `addressFor` | Unit test qua: địa chỉ, chữ tìm kiếm, `http`, `javascript:`, `file:` |
| 2 | Thanh địa chỉ, ◀ ▶ ⟳ ✕ | Test giao diện qua |
| 3 | Thử với trang thật, toàn bộ test, review, cài lên máy | Lùi, tiến, nhập địa chỉ chạy đúng trên emulator |

**Ngoài phạm vi:** nhiều tab, dấu trang, lịch sử lưu lâu dài, gợi ý khi gõ, tải file.

## 8. Đã chốt

1. **Giao diện A.**
2. **Gõ chữ thường thì tìm trên Google.**
3. *Đề xuất, chờ duyệt:* ô "Trang web" ở màn "Tạo bộ mới" **không bắt buộc**.
   - Có nhập: mở đúng trang đó.
   - Bỏ trống: mở trình duyệt với kết quả Google cho **tên bộ sưu tập** (bật SafeSearch).
   - Gợi ý trong ô: "Để trống để tìm theo tên bộ".
   - Mở kết quả tìm kiếm thường, không mở Google Hình ảnh: trang đó chủ yếu là ảnh thu nhỏ, sẽ bị lọc hết vì dưới 500 px (*chưa kiểm chứng*).
