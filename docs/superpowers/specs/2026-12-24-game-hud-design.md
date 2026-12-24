# PuzzleIdol: Màn chơi có số xu, đồng hồ và xem quảng cáo khi thiếu xu

Ngày: 24/12/2026. Trạng thái: **chờ duyệt**. **Phần in nghiêng là tôi đề xuất.**

## 1. Yêu cầu

1. Bấm **GỢI Ý** mà thiếu xu thì mời xem quảng cáo thưởng để nhận 30 xu.
2. Số xu hiện có ở góc trên bên phải.
3. Đồng hồ đếm thời gian chơi ở giữa phía trên.

## 2. Hiện tại

- Hàng trên chỉ có nút quay lại (trái) và **"Lượt: n" ở chính giữa**, đúng chỗ bạn muốn đặt đồng hồ.
- GỢI Ý khi thiếu xu chỉ mời xem quảng cáo **nếu quảng cáo đã tải sẵn**; chưa sẵn thì chỉ báo thiếu xu.
- Màn chơi không hiện số xu và không đếm thời gian.

## 3. Giao diện

```
┌────────────────────────────┐
│ (‹)      [ 02:15 ]  [● 70] │
│          Lượt: 12          │
│   ┌────────────────────┐   │
│   │      bàn ghép      │   │
│   └────────────────────┘   │
│ [ XEM MẪU ]  [ GỢI Ý 30 ]  │
└────────────────────────────┘
```

- Đồng hồ và xu dùng chip trắng cùng kiểu hiện tại. *Đồng hồ dạng phút:giây, quá một giờ thì giờ:phút:giây.*
- ***"Lượt" chuyển xuống dòng ngay dưới đồng hồ**, chữ nhỏ hơn.* Cách khác: gộp thành một chip "02:15 · 12 lượt", hoặc bỏ số lượt.

## 4. Gợi ý khi thiếu xu

Giống hệt luồng ở Trang chủ bạn vừa có:

- Hộp thoại "Bạn còn thiếu N xu" với nút **Xem quảng cáo +30 xu**.
- Quảng cáo sẵn thì phát ngay; chưa sẵn thì hiện "Đang tải quảng cáo…" rồi tự phát, quá 15 giây thì báo lỗi.
- Xem hết mới cộng xu; số xu ở góc trên đổi ngay.
- *Không tự dùng gợi ý:* có xu rồi, người chơi bấm GỢI Ý lần nữa.
- Giới hạn 5 quảng cáo thưởng một ngày (chung với Trang chủ) vẫn giữ; hết lượt thì chỉ báo thiếu xu.

## 5. Đồng hồ

- Bắt đầu khi ảnh đã hiện trên bàn, dừng khi ghép xong.
- Chỉ chạy khi màn chơi đang ở phía trước: *ra ngoài app, khoá máy hoặc đang xem quảng cáo thì tạm dừng.*
- *XEM MẪU và các hộp thoại vẫn tính giờ.*
- ***Lưu cùng ván dở**:* vào lại thì đếm tiếp. Ván lưu từ trước khi có đồng hồ bắt đầu từ 00:00.

## 6. Kỹ thuật

- Đồng hồ đếm từng giây trong `GameViewModel`, chỉ khi màn ở trạng thái đang hiện.
- Thêm cột thời gian vào bảng ván dở: **database lên phiên bản 7**, có migration, tiến độ cũ giữ nguyên.
- Đưa phần "chờ tải rồi phát quảng cáo" của Trang chủ ra một chỗ dùng chung cho cả hai màn.
- Không thêm thư viện.

## 7. Các bước

Làm tiếp trên nhánh `feat/admob`. Viết test trước.

| # | Việc | Xong khi |
|---|---|---|
| 1 | Lưu thời gian trong ván dở | Test migration và lưu/đọc qua |
| 2 | Đồng hồ và số xu trên màn chơi | Test: thời gian tăng, giữ qua khi vào lại, dừng khi thắng |
| 3 | Gợi ý dùng chung luồng quảng cáo | Test cả trường hợp sẵn, đang tải, lỗi |
| 4 | Toàn bộ test, thử trên emulator, cài lên máy | Mọi test qua |

**Ngoài phạm vi:** kỷ lục thời gian, thưởng theo tốc độ, giới hạn giờ.

## 8. Đã chốt và đề xuất thêm

Hình: [mockup và các khung animation](2026-12-24-game-hud-ui.png), [bản chạy thử](2026-12-24-game-hud-ui.html).

- Xem quảng cáo xong **chỉ cộng xu**, người chơi tự bấm GỢI Ý.
- **Màn thắng hiện thời gian chơi** (chip cạnh số xu được thưởng) và số lượt. Thời gian của ván vừa thắng được truyền sang màn thắng.

### Animation "+xu"

| Lúc | Diễn ra |
|---|---|
| 0 đến 0,25 s | 10 đồng xu bung ra từ giữa màn hình |
| 0,25 đến 1,4 s | Xu bay theo đường cong về ô số dư, cách nhau 0,055 s, vừa bay vừa xoay |
| Mỗi xu chạm ô | Ô nảy to, loé vàng, số đếm lên 3 |
| Xu cuối chạm | Chữ "+30" vàng bật lên dưới ô rồi mờ dần |

- *Chỉ chạy khi màn chơi đã trở lại phía trước*, không chạy ngầm phía sau quảng cáo.
- Máy tắt hiệu ứng thì chỉ đổi số, không có xu bay. Trình đọc màn hình vẫn đọc "Đã nhận 30 xu".
- *Thay cho thông báo "Đã nhận 30 xu" ở đáy màn hình hiện nay.*
- ***Dùng cùng animation cho Trang chủ** (luồng mở bộ khoá), vì ô xu đã có sẵn ở đó.*
- Số xu trên mockup dùng ký hiệu ★ tạm; app dùng biểu tượng xu đang có.
