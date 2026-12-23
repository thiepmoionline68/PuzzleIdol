# PuzzleIdol: Lọc ảnh theo kích cỡ khi nhập từ web

Ngày: 23/12/2026. Trạng thái: **chờ duyệt**. Nối tiếp [nhập ảnh từ web](2026-12-23-web-import-design.md).

## 1. Yêu cầu

Khi lấy ảnh từ một trang web, người chơi lọc được theo kích cỡ trước khi thêm vào bộ sưu tập. **Phần in nghiêng là tôi đề xuất.**

## 2. Hiện tại

- Màn "Chọn ảnh" chỉ có địa chỉ ảnh, **không biết kích cỡ**.
- Ảnh có cạnh ngắn dưới 500 px chỉ bị loại **sau khi tải xong**.
- Hệ quả đã thấy khi chạy thử với Wikipedia: chọn 30 ảnh, chỉ 3 ảnh được thêm, 27 ảnh bị bỏ vì quá nhỏ.

Vậy lọc theo kích cỡ vừa đáp ứng yêu cầu, vừa sửa chỗ khó chịu này.

## 3. Lấy kích cỡ bằng cách nào

| | Cách làm | Được | Mất |
|---|---|---|---|
| **A (đề xuất)** | Ở màn "Chọn ảnh", đọc **phần đầu** của mỗi file để biết rộng × cao | Đúng với mọi ảnh, chỉ tốn vài chục KB mỗi ảnh | Thêm tối đa 100 lượt kết nối; kích cỡ hiện dần |
| B | Hỏi trang web lúc bấm "Lấy ảnh" | Không tốn mạng | Chỉ biết ảnh trang đã tải, và thường là bản nhỏ đang hiển thị chứ không phải bản lớn nhất: lọc sai |
| C | Tải hẳn từng ảnh rồi mới cho chọn | Chính xác tuyệt đối | Tốn mạng và chờ lâu cho cả những ảnh không chọn |

## 4. Giao diện

```
┌──────────────────────────┐
│ ‹        Chọn ảnh        │
│  Đã chọn 12 trong 14 ảnh │
│ (Đạt)(≥1000)(≥1440)(Tất cả)
│ [✓      ] [✓      ] [✓  ] │
│  1200×1600  800×1200  …   │
│ [      THÊM 12 ẢNH      ] │
└──────────────────────────┘
```

- *Một hàng nút chọn mức lọc, cùng kiểu chip trắng của app.* Lọc theo **cạnh ngắn**, nên ảnh dọc hay ngang tính như nhau.

| Mức | Cạnh ngắn | Ý nghĩa |
|---|---|---|
| *Đạt (mặc định)* | từ 500 px | ảnh thêm được |
| *≥ 1000* | từ 1000 px | nét trên điện thoại |
| *≥ 1440* | từ 1440 px | nét nhất app lưu được |
| *Tất cả* | mọi cỡ | gồm ảnh quá nhỏ, để mờ và không chọn được |

- *Mỗi thẻ ảnh ghi kích cỡ, ví dụ "1200×1600".*

## 5. Quy tắc

- *Chỉ ảnh đang hiện mới được thêm.* Số trên nút "THÊM n ẢNH" luôn đúng bằng số ảnh sẽ tải.
- *Đổi mức lọc thì app chọn lại tối đa 30 ảnh đang hiện; ảnh bạn đã tự bỏ chọn vẫn bị bỏ.*
- *Trong lúc đang đo, ảnh chưa rõ kích cỡ hiện "…" và chưa bị ẩn;* đo xong mới lọc. Có dòng "Đang đo 40/100".
- *Ảnh không đo được (lỗi mạng, bị chặn) chỉ nằm ở "Tất cả".*
- Mức lọc không có ảnh nào: hiện "Không có ảnh cỡ này".

## 6. Kỹ thuật

```
data/custom/ImageProbe          đọc rộng × cao từ phần đầu file, gửi cùng tiêu đề như khi tải
ui/webimport/ImportViewModel    đo 4 ảnh một lúc, giữ mức lọc, tính danh sách đang hiện
ui/webimport/ImportPickFragment hàng chip và nhãn kích cỡ
```

- Dùng `BitmapFactory` ở chế độ chỉ đọc kích thước, ngắt kết nối ngay khi đã biết. Không thêm thư viện, không đổi database.
- Rời màn thì dừng đo.
- *Chưa chắc chắn:* vài trang có thể chặn hoặc giới hạn khi bị hỏi dồn; đo 4 ảnh một lúc để giảm rủi ro.

## 7. Các bước

Nhánh mới `feat/size-filter` tách từ `develop`. Viết test trước.

| # | Việc | Xong khi |
|---|---|---|
| 1 | `ImageProbe` | Test qua với JPG, PNG, WebP, file hỏng, file không phải ảnh |
| 2 | Đo và lọc trong ViewModel | Test mức lọc, giới hạn 30, ảnh bỏ chọn tay, đo lỗi |
| 3 | Chip và nhãn kích cỡ | Test giao diện đổi mức lọc qua |
| 4 | Toàn bộ test, thử với trang thật, review, cài lên máy | Mọi test qua; số ảnh thêm được bằng số đã chọn |

**Ngoài phạm vi:** lọc theo dung lượng file (KB/MB), lọc dọc/ngang, sắp xếp theo kích cỡ, nhớ mức lọc cho lần sau.

## 8. Cần bạn xác nhận

1. **"Kích cỡ" là số điểm ảnh** (rộng × cao) như trên, hay dung lượng file?
2. **Lọc ở màn "Chọn ảnh"** như đề xuất, hay bạn muốn chọn cỡ ngay ở màn trang web trước khi bấm "Lấy ảnh"?
3. Bốn mức lọc ở mục 4 đã ổn chưa? Có cần thêm lọc **chỉ ảnh dọc** không (bàn ghép là 3:4 nên ảnh ngang bị cắt nhiều)?
