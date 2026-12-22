# PuzzleIdol: Bộ ảnh mới và vòng chơi ghép hình

Ngày: 22/12/2026. Trạng thái: **chờ duyệt**. Nối tiếp [base code](2026-12-22-base-code-design.md).

## 1. Mục tiêu

Thay tranh minh hoạ bằng ảnh thật, và chơi được trọn một ván: chọn ảnh → ghép → thắng nhận sao và xu → mở bộ khoá.

**Bạn đã chốt:** ảnh lấy từ [Pexels, từ khoá "girl xinh"](https://www.pexels.com/vi-vn/tim-kiem/girl%20xinh/), khoảng 10 ảnh một bộ; một phần đóng gói trong app, phần còn lại là URL; làm trọn vòng chơi.

**Ngoài phạm vi:** quảng cáo, màn Album, popup thưởng chuỗi ngày, hướng dẫn lần đầu có minh hoạ, nút tạm dừng (Figma chưa thiết kế), animation theo Figma, âm thanh, hỗ trợ TalkBack riêng cho bàn ghép.

## 2. Ảnh

**5 bộ × 10 ảnh**, thay 5 bộ hiện tại (đề xuất, bạn đổi được):

| Bộ | Giá mở | Đóng gói trong app |
|---|---|---|
| Áo dài | 0 | 3 ảnh |
| Dạo phố | 0 | 3 ảnh |
| Cà phê | 0 | 3 ảnh |
| Giữa thiên nhiên | 300 xu | 1 ảnh |
| Sắc hoa | 500 xu | 1 ảnh |

- 11 ảnh đóng gói (900×1200, WebP, ước chừng 1–2 MB), 39 ảnh còn lại trỏ URL `https://images.pexels.com/...`, tải khi cần.
- **Chỉ chọn người lớn thấy rõ**, ăn mặc bình thường. Trang tìm kiếm có lẫn trẻ em và thiếu niên; những ảnh đó bị loại, cả ảnh không chắc tuổi.
- Ghi nguồn từng ảnh (trang Pexels, tác giả) vào `docs/photo-credits.md`.
- **Tải file:** khoảng 50 ảnh JPG từ pexels.com, tổng khoảng 10 MB. Duyệt plan là đồng ý tải.

**Giấy phép** ([Pexels](https://www.pexels.com/vi-vn/license/)): dùng miễn phí, không bắt buộc ghi nguồn; không được đặt người trong ảnh vào bối cảnh xấu, không ngầm ý họ xác nhận cho sản phẩm.

**Rủi ro bạn nên biết**
- Pexels không cam kết người trong ảnh đã ký đồng ý cho dùng hình. App thương mại xoay quanh gương mặt của họ có rủi ro bị khiếu nại quyền hình ảnh.
- Trỏ thẳng URL của Pexels thì họ có thể đổi hoặc chặn bất cứ lúc nào. Trước khi phát hành nên chuyển ảnh sang máy chủ của bạn (ví dụ Firebase Hosting); khi đó chỉ sửa JSON.

## 3. Tải ảnh

Đã có: tải theo URL, cache trên đĩa, cắt 3:4, báo lỗi và thử lại. Bổ sung:
- Trường tuỳ chọn `thumbUrl` cho ảnh nhỏ trong danh sách, để không tải ảnh lớn chỉ để hiện thẻ.
- Mở một bộ thì tải trước ảnh lớn của bộ đó ở nền.
- Ảnh chưa tải được hiện khung chờ, không để ô trống.

Cache có thể bị hệ thống dọn; khi đó ảnh được tải lại.

## 4. Luật chơi

Theo Dev note Figma; phần in nghiêng là tôi đề xuất vì Figma không nói.

- Bàn 3×4, 4×5 hoặc 5×7. *Xáo sao cho lúc đầu không có hai mảnh nào dính sẵn.*
- Kéo mảnh này thả lên mảnh kia để đổi chỗ. Hai mảnh đúng cạnh nhau dính thành cụm, kéo cả cụm; *mảnh bị đè chuyển vào chỗ cụm vừa rời (nếu nó thuộc cụm khác thì cụm đó bị tách); thả ra ngoài bàn thì cụm về chỗ cũ.*
- *Chạm một mảnh rồi chạm mảnh khác cũng đổi chỗ được.*
- "Lượt: n" đếm số lần đổi. Không giới hạn giờ, không thua.
- XEM MẪU: hiện ảnh hoàn chỉnh cho đến khi chạm để đóng.
- GỢI Ý (30 xu): đưa một mảnh về đúng chỗ. Không đủ xu thì nút mờ.
- Ván dở được lưu theo từng ảnh và độ khó; vào lại thì chơi tiếp. *Chưa có nút chơi lại từ đầu.*
- Thắng: nhận 1 sao cho độ khó đó và 10 / 20 / 35 xu. *Chỉ tính xu lần đầu hoàn thành mỗi ảnh ở mỗi độ khó, để không cày lại một ảnh.*
- "Tranh hôm nay": thưởng thêm 30 xu khi thắng ảnh đó ở bất kỳ độ khó nào, *một lần mỗi ngày, tính theo ngày thắng.*
- *Chuỗi ngày: thắng ít nhất một ván trong ngày thì cộng 1; bỏ một ngày thì tính lại từ 1. Chỉ hiện trên chip, chưa có popup thưởng.*
- *Ngày lấy theo đồng hồ máy, nên chỉnh giờ có thể gian lận; chấp nhận khi xu chưa bán bằng tiền thật.*
- Mở bộ khoá: chạm thẻ → hộp xác nhận → trừ 300 hoặc 500 xu. Thiếu xu thì báo còn thiếu bao nhiêu.
- Màn Hoàn thành: ảnh, sao, xu vừa nhận, câu giới thiệu, ẢNH TIẾP THEO (*ảnh chưa xong kế tiếp trong bộ; hết thì về bộ sưu tập*). XEM ALBUM tạm ẩn vì màn Album chưa làm.

## 5. Các phương án cho bàn ghép

| | Cách làm | Được | Mất |
|---|---|---|---|
| **A (đề xuất)** | Một custom View vẽ mảnh bằng Canvas; luật chơi nằm trong lớp Kotlin thuần | Kéo cả cụm dễ, mượt với 35 mảnh, test luật bằng unit test, không thêm thư viện | Tự xử lý chạm và vẽ |
| B | RecyclerView + ItemTouchHelper | Có sẵn kéo thả một ô | Không kéo được cụm, đúng phần cốt lõi của game |
| C | Game engine (libGDX) | Hiệu ứng phong phú | Thêm engine cho một bàn ghép, lệch kiến trúc XML + MVVM |

```
game/PuzzleBoard.kt        hoán vị mảnh, tìm cụm, di chuyển, gợi ý, kiểm tra thắng (thuần Kotlin)
ui/game/PuzzleBoardView.kt vẽ và nhận thao tác kéo
ui/game/GameViewModel.kt   giữ bàn, lưu ván, xử lý thắng
data/player/               thêm bảng ván dở, bộ đã mở; giao dịch xu trong một transaction
```

Database lên phiên bản 2, có migration.

## 6. Các bước

| # | Việc | Xong khi |
|---|---|---|
| 1 | Chọn, tải, xử lý ảnh; cập nhật `catalog_default.json`; `thumbUrl`, tải trước | Test đọc catalog qua; 11 ảnh đóng gói chơi được khi offline |
| 2 | `PuzzleBoard`: xáo, cụm, di chuyển, gợi ý, thắng | Unit test qua, gồm mọi kích thước bàn |
| 3 | `PuzzleBoardView` và màn chơi: lượt, XEM MẪU | Chơi được một ván trên emulator |
| 4 | Lưu ván dở | Thoát app, mở lại, bàn y như cũ |
| 5 | Thắng: sao, xu, thưởng ngày, màn Hoàn thành | Test giao dịch qua; không cộng xu hai lần |
| 6 | Gợi ý bằng xu, mở bộ khoá | Xu không âm; bấm đúp không trừ hai lần |
| 7 | Chạy lại toàn bộ test, bản release, review | Mọi test qua |

Làm trên nhánh mới tách từ `feat/base-code` (nhánh này chưa gộp vào `main`).

## 7. Cần bạn xác nhận

1. **5 bộ ảnh ở mục 2 đã đúng ý chưa?** Toàn bộ 5 bộ cũ (phong cảnh, món ăn, mèo cún…) bị thay.
2. **Màn Album:** đề xuất để đợt sau và ẩn nút XEM ALBUM. Nếu cần ngay, một lưới ảnh đã ghép là việc nhỏ, tôi thêm vào bước 5.

## 8. Để người làm tự quyết

Thuật toán xáo, kiểu vẽ viền cụm, cấu trúc bảng, chọn từng ảnh cụ thể trong tiêu chí ở mục 2.
