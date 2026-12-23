# PuzzleIdol: Tạo bộ sưu tập từ một trang web

Ngày: 23/12/2026. Trạng thái: **chờ duyệt**. Nối tiếp [thiết kế gameplay](2026-12-22-gameplay-design.md).

## 1. Yêu cầu

Người chơi nhập địa chỉ một trang web và tên bộ sưu tập. App lấy các ảnh trong trang, lưu thành một bộ riêng, chơi ghép được như các bộ có sẵn. Giao diện cùng phong cách hiện tại.

**Phần in nghiêng là tôi đề xuất**, bạn chưa nói.

## 2. Phát hiện ảnh hưởng tới cách làm

Tôi thử tải trang bằng lệnh HTTP thường (giả làm Chrome Android), ngày 23/12/2026:

| Trang | Kết quả |
|---|---|
| Pexels (trang bạn từng dùng) | **HTTP 403**, không có ảnh nào |
| Unsplash | **HTTP 401**, không có ảnh nào |
| Wikipedia | HTTP 200, 34 thẻ `<img>` |

Nhiều trang ảnh chặn kiểu tải này, hoặc chỉ hiện ảnh sau khi chạy JavaScript và cuộn xuống. Vì vậy app cần mở trang như một trình duyệt thật.

## 3. Phương án lấy ảnh

| | Cách làm | Được | Mất |
|---|---|---|---|
| **A (đề xuất)** | Mở trang trong WebView ngay trong app; người chơi cuộn xem, bấm **LẤY ẢNH**; app đọc danh sách ảnh đang có trên trang | Chạy được với trang dùng JavaScript, ảnh tải dần; người chơi thấy mình đang lấy từ đâu; không thêm thư viện | Thêm một bước bấm; phải giới hạn WebView cho an toàn |
| B | Tải HTML rồi phân tích bằng Jsoup | Đơn giản, tự động hoàn toàn | Thất bại với Pexels, Unsplash (xem bảng trên); thêm thư viện |
| C | Máy chủ riêng lấy ảnh hộ | Sửa được mà không cần cập nhật app | Phải dựng và trả tiền máy chủ; bạn thành người tải ảnh về |

*Phương án A chưa được thử với Pexels trong WebView. Đó là việc đầu tiên khi làm (bước 1); nếu bị chặn, tôi dừng và báo bạn.*

## 4. Luồng màn hình

```
Trang chủ            (1) Tạo bộ mới         (2) Trang web            (3) Chọn ảnh
┌────────┐┌────────┐  ┌──────────────────┐   ┌──────────────────┐    ┌──────────────────┐
│ Áo dài ││Dạo phố │  │ ‹   Tạo bộ mới   │   │ ‹  ten-trang.com │    │ ‹  Chọn ảnh 18/24│
└────────┘└────────┘  │ Tên bộ  [______] │   │                  │    │ [✓] [✓] [ ]      │
┌────────┐            │ Trang web [_____]│   │   trang web      │    │ [✓] [✓] [✓]      │
│   +    │            │                  │   │                  │    │ [ ] [✓] [✓]      │
│Tạo bộ  │            │  [  MỞ TRANG  ]  │   │ [   LẤY ẢNH    ] │    │ [ THÊM 18 ẢNH ]  │
└────────┘            └──────────────────┘   └──────────────────┘    └──────────────────┘
```

- Thẻ **+ Tạo bộ mới** nằm cuối lưới bộ sưu tập, cùng kiểu thẻ trắng viền tím.
- Các màn dùng lại nền gradient, nút bo tròn, chip trắng, font Baloo 2, thẻ ảnh 3:4 và hiệu ứng chuyển màn đang có. Figma chưa vẽ các màn này nên tôi tự dựng theo đó.
- Khi tải ảnh: thanh tiến độ "Đang tải 7/18", có nút huỷ. Xong thì mở thẳng bộ vừa tạo.

## 5. Quy tắc

**Lấy ảnh**
- *Chỉ nhận trang và ảnh `https`.*
- *Đọc `img` (lấy bản lớn nhất trong `srcset`), ảnh đại diện trang (`og:image`) và link trỏ thẳng tới file ảnh.*
- *Bỏ ảnh có cạnh ngắn dưới 500 px (logo, biểu tượng), GIF, SVG, ảnh trùng, file trên 10 MB.*
- *Tối đa 30 ảnh một bộ.* Ảnh ngang bị cắt giữa thành 3:4 như hiện tại.

**Lưu**
- *Tải hẳn ảnh về máy, thu còn tối đa 1440 px.* Chơi được khi không có mạng và không hỏng khi trang gốc xoá ảnh.
- *Ảnh tải lỗi thì bỏ qua và báo số ảnh lỗi. Huỷ hoặc không tải được ảnh nào thì không tạo bộ.*
- *Nhập trùng tên một bộ tự tạo thì thêm vào bộ đó.*
- *Xoá được bộ tự tạo (có hỏi lại), kèm ảnh, sao và ván dở.*

**Xu và thưởng**
- *Bộ tự tạo có sao, ván dở, album, huy hiệu, tính chuỗi ngày.*
- ***Không** cho xu, không có rương 100 xu, không vào "Tranh hôm nay".* Nếu cho xu, ai cũng có thể nhập ảnh liên tục để cày đủ xu mở mọi bộ.

**Lỗi cần báo rõ:** địa chỉ sai, không có mạng, trang không có ảnh đạt yêu cầu, máy hết dung lượng.

## 6. Thiết kế kỹ thuật

```
data/custom/CustomCollectionDao      2 bảng mới: bộ tự tạo, ảnh của bộ (database lên bản 5, có migration)
data/custom/ImageImporter            tải, kiểm tra, thu nhỏ, lưu vào noBackupFilesDir
data/catalog/CatalogRepository       ghép bộ tự tạo vào danh mục đang có
ui/import_/                          3 màn: nhập tên và địa chỉ, trang web, chọn ảnh
assets/collect_images.js             đoạn script đọc danh sách ảnh trong trang
```

- **Điểm mấu chốt:** bộ tự tạo được ghép ngay ở `CatalogRepository`, nên màn bộ sưu tập, độ khó, chơi, hoàn thành và album dùng lại được, chỉ sửa ở chỗ liên quan tới xu.
- Ảnh không đưa vào bản sao lưu Google. Khi khôi phục máy mới, ảnh thiếu file được ẩn đi.
- **An toàn WebView:** tắt truy cập file, không mở cầu nối JavaScript vào app, chặn chuyển sang địa chỉ không phải `https`. Danh sách trang trả về coi là dữ liệu không tin cậy, kiểm tra lại trước khi tải.
- Tải ảnh gửi kèm cookie và địa chỉ trang, để qua được trang chặn tải trực tiếp.

## 7. Rủi ro về chính sách

- **Bản quyền:** người chơi có thể lấy ảnh không được phép. Ảnh chỉ nằm trên máy họ, app không chia sẻ. *Màn nhập có dòng "Chỉ nhập ảnh bạn có quyền sử dụng".* Trang mô tả trên cửa hàng không nên quảng bá việc "tải ảnh từ web".
- **Nội dung người lớn:** WebView cho phép mở bất kỳ trang nào. Khi khai xếp hạng nội dung trên Play Console phải khai app có truy cập web không giới hạn.
- Một số trang cấm lấy ảnh tự động trong điều khoản của họ.
- Tôi không bảo đảm Google sẽ duyệt tính năng này.

## 8. Các bước triển khai

Làm trên nhánh mới `feat/web-import` tách từ `develop`, viết test trước.

| # | Việc | Xong khi |
|---|---|---|
| 1 | Thử WebView và script lấy ảnh với Pexels, Unsplash, Wikipedia | Biết trang nào lấy được bao nhiêu ảnh |
| 2 | Bảng mới, migration, ghép vào danh mục | Test migration và danh mục qua; tiến độ cũ còn nguyên |
| 3 | Tải và lọc ảnh | Test lọc kích thước, trùng, lỗi, huỷ, giới hạn 30 qua |
| 4 | 3 màn nhập và thẻ "Tạo bộ mới" | Chạy trọn luồng trên emulator với trang thử nội bộ |
| 5 | Xoá bộ; chặn xu, rương, tranh hôm nay | Test chứng minh không cày được xu |
| 6 | Chạy lại toàn bộ test, bản release, review, cài lên máy bạn | Mọi test qua |

**Ngoài phạm vi:** đổi tên bộ, xoá từng ảnh, nhập từ thư viện ảnh trên máy, tự cuộn trang, đi qua nhiều trang con, đồng bộ giữa các máy.

## 9. Cần bạn xác nhận

1. **Màn chọn ảnh:** giữ (đề xuất, mặc định chọn hết, bỏ chọn ảnh rác) hay thêm luôn tất cả?
2. **Xu:** bộ tự tạo không cho xu (đề xuất) hay cho như bộ thường?
3. **Giới hạn 30 ảnh một bộ** và việc **xoá bộ** như trên đã ổn chưa?
