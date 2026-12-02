# Kịch bản video demo (~5 phút) và lời thuyết minh

Bám mục 10 của [MVP_SPEC.md](./MVP_SPEC.md). Mọi con số dưới đây đã được chạy thử trên app thật (Docker, dữ liệu mẫu Linh, ngày ứng dụng 02/12/2026). Số liệu ra từ thuật toán, không ghi cứng, nên lời thuyết minh đọc đúng theo màn hình.

## 0. Chuẩn bị trước khi quay

- [ ] `docker compose up --build`, đợi `http://localhost:8080/actuator/health` báo `UP`.
- [ ] File `.env` có `GEMINI_API_KEY` (đo thời gian: đọc hóa đơn khoảng 3–5 giây, lời khuyên AI khoảng 2–4 giây).
- [ ] Trình duyệt mở `http://localhost:3000`, zoom 100%, cửa sổ rộng từ 1280px, ẩn thanh dấu trang.
- [ ] Bấm **Vào tài khoản demo** (mỗi lần bấm sẽ nạp lại dữ liệu sạch). Quay hỏng giữa chừng thì bấm **Nạp lại dữ liệu mẫu** ở thanh trên cùng.
- [ ] Ảnh hóa đơn dùng ở bước 2: `docs/samples/receipts/Supermarket&Convenient_Store/synthetic_coopmart_persona_linh.jpg` (hóa đơn 29/11/2026, có dầu gội TRESemmé). Để sẵn trong thư mục dễ mở.
- [ ] Tắt thông báo hệ thống, đóng các tab khác.

## 1. Kịch bản theo thời gian

| Giờ | Màn hình | Thao tác | Lời thuyết minh |
|---|---|---|---|
| 0:00–0:25 | Trang đăng nhập | Giới thiệu rồi bấm **Vào tài khoản demo** | "Linh, 24 tuổi, lương 15 triệu, chi sinh hoạt rất đều. Nhưng cứ vài tháng, mỹ phẩm, nước hoa, thực phẩm bổ sung lại hết cùng lúc khiến Linh hụt tiền mà không lường trước. Ứng dụng của chúng tôi quản lý tiền theo **vòng đời đồ dùng**." |
| 0:25–1:00 | **Tổng quan** | Chỉ lần lượt 3 vùng | "Số dư 24,19 triệu. Hai món sắp hết trong 3 ngày: dầu gội TRESemmé và vitamin Blackmores. Tiền nhà 3,5 triệu đến hạn ngày 05. Mục tiêu của Linh: để dành 30 triệu trong 6 tháng cho chuyến đi Nhật." |
| 1:00–2:00 | **Thêm giao dịch → Ảnh hóa đơn** | Chọn file ảnh hóa đơn, bấm **Đọc hóa đơn**, chỉ dòng dầu gội, bấm **Lưu** | "Linh chụp hóa đơn siêu thị. AI bóc được 6 món, tổng 493.000đ. Dòng dầu gội được nhận ra là **món Linh đã có trong tủ**, chu kỳ hiện tại 50 ngày. Sau khi lưu, hệ thống học từ lần mua này: dầu gội lần này hết sau 44 ngày, nên chu kỳ cập nhật từ **50 xuống 47 ngày**. Đó là lần học thứ ba, qua 3 lần mua." |
| 2:00–2:25 | **Tủ đồ → Nước hoa Chanel** | Mở chi tiết món | "Nước hoa 2,4 triệu, chu kỳ đã học 150 ngày, lần mua trước 14/09, dự kiến hết **11/02/2027**. Hệ thống biết trước 2 tháng." |
| 2:25–3:25 | **Kế hoạch tiết kiệm** | Chỉ biểu đồ, bấm cột tháng 02/2027, đọc lời giải thích | "Mục tiêu 30 triệu, chia đều nhưng không đều số: tháng 02/2027 cột tiết kiệm **thấp hẳn, chỉ 2,5 triệu**, vì nước hoa, serum, kem chống nắng và vitamin cùng đến kỳ mua lại, tổng 4,245 triệu, lại sát Tết. Các tháng 01, 03, 04, 05 gánh bù. Mỗi tháng vẫn chừa cùng một khoản dư 255.000đ, và tổng đúng **30.000.000đ**. Lời giải thích này do AI viết, nhưng các con số do thuật toán tính, AI không được phép tự thêm số." |
| 3:25–4:05 | **Kiểm tra trước khi mua** | Gõ `Kem chống nắng La Roche-Posay Anthelios 50ml`, `450000`, danh mục **Mỹ phẩm & skincare**, bấm **Kiểm tra** | "Linh định mua thêm kem chống nắng 450.000đ. Hệ thống cảnh báo **trùng đồ**: tuýp hiện tại còn 19 ngày (42% vòng đời). Mua thêm sẽ vượt phần dư của tháng, khiến mục tiêu **trễ khoảng 2 ngày**. Lời khuyên bên dưới do Gemini viết từ chính các số liệu đó. Linh chọn **Để sau**." |
| 4:05–4:50 | **Thu chi** rồi **+30 ngày** | Xem mục 2 bên dưới, sau đó bấm **+30 ngày** | "Giả sử tháng 12 Linh chi nhiều hơn dự kiến. Khi tua nhanh một tháng, hệ thống nhắc hạn, **báo vượt ngân sách mua sắm**, tự **cân bằng lại kế hoạch** ngay khi chi vượt, rồi chốt tháng 12 và cân bằng lần nữa." |
| 4:50–5:20 | **Kế hoạch tiết kiệm** (v1 / v3) | Đổi phiên bản, mở **Gợi ý cắt giảm** | "Có thể so sánh từng phiên bản kế hoạch. Khi kế hoạch không còn đạt được, ứng dụng báo thiếu bao nhiêu và đưa **gợi ý cắt giảm**: giảm 20% chi mua sắm (để dành thêm khoảng 2,55 triệu), giải trí, và giãn chu kỳ mua nước hoa, serum thêm 20%. Mọi số liệu đều tính ra từ dữ liệu của Linh." |
| 5:20–5:40 | Slide kết | Roadmap | "Tiếp theo: kết nối trực tiếp ví MoMo, nhắc mua lại theo cửa hàng, và so sánh chi phí mỗi ngày dùng giữa các sản phẩm." |

## 2. Dữ liệu cần nhập trước khi bấm +30 ngày (bước tua thời gian)

Dữ liệu mẫu chỉ có đến 30/11, tháng 12 chưa có thu chi nào, nên phải nhập vào đúng lúc quay (khoảng 20 giây). Vào **Thu chi → Thêm giao dịch** (ngày mặc định là hôm nay 02/12):

1. **Thu nhập** `15.000.000` · danh mục *Thu nhập* · mô tả "Lương tháng 12".
2. **Chi tiêu** `6.000.000` · danh mục *Mua sắm* · mô tả "Quà Giáng sinh & Tết".
3. **Chi tiêu** `4.000.000` · danh mục *Giải trí* · mô tả "Du lịch cuối tuần".

Kết quả đã chạy thử (khi bấm **+30 ngày**, 02/12/2026 → 01/01/2027):

| Mốc | Sự kiện hệ thống |
|---|---|
| 03/12 | Thông báo **Vượt ngân sách: Mua sắm**; kế hoạch **v2 (Chi vượt dự kiến)**: "Tháng 12/2026: đã chi 10.000.000đ, vượt mức dự kiến 9.570.000đ" |
| 01/01/2027 | Chốt tháng 12, kế hoạch **v3 (Chốt tháng)**: tháng 12 để dành được 5.000.000đ |
| Sau cùng | Kế hoạch báo **không đạt**: tổng kế hoạch 17.170.000đ, **thiếu 12.830.000đ**; tháng 02/2027 còn 240.000đ. Khoảng 7 thông báo mới (nhắc hạn tiền điện nước, điện thoại, gym; sắp hết cà phê, kem chống nắng, nước giặt) |

Lưu ý khi thuyết minh: chi 10 triệu trong một tháng làm mức chi sinh hoạt trung bình ba tháng gần nhất tăng mạnh (5,09 triệu so với 2,6 triệu), nên kế hoạch báo thiếu nhiều. Đó là hành vi đúng của thuật toán, nên đọc là "chi vượt thì kế hoạch phải điều chỉnh và cảnh báo", không nói là lỗi.

Muốn bước này nhẹ nhàng hơn (không báo thiếu): bỏ bước nhập, chỉ bấm **+30 ngày**. Khi đó tháng 12 chốt "tiết kiệm được 0đ" và kế hoạch cũng báo thiếu, nên cách nhập ở trên cho câu chuyện rõ nghĩa hơn.

## 3. Số liệu tham chiếu (để đối chiếu khi quay)

| Mục | Giá trị |
|---|---|
| Ngày ứng dụng khi bắt đầu | 02/12/2026 |
| Số dư | 24.190.000đ |
| Món sắp hết (3 ngày, 05/12) | Dầu gội TRESemmé 650ml, Vitamin Blackmores |
| Khoản sắp trả | Tiền thuê nhà 3.500.000đ, ngày 05/12 |
| Hóa đơn mẫu | 6 món, 493.000đ, ngày 29/11/2026 |
| Chu kỳ dầu gội | 50 → 47 ngày (LEARNED), hết 15/01/2027 |
| Nước hoa Chanel | chu kỳ 150 ngày, hết 11/02/2027 |
| Kế hoạch v1 (đồng/tháng) | 12/2026: 5.430.000 · 01/2027: 5.960.000 · **02/2027: 2.500.000** · 03: 5.480.000 · 04: 5.150.000 · 05: 5.480.000 · tổng 30.000.000 |
| Chi tái mua dự phóng | 12: 1.315.000 · 01: 815.000 · **02: 4.245.000** · 03: 1.265.000 · 04: 1.590.000 · 05: 1.265.000 |
| Kiểm tra kem chống nắng 450.000đ | Trùng đồ, còn 19 ngày (42%); vượt phần dư tháng 195.000đ; trễ mục tiêu 2 ngày |

Muốn thấy thêm thẻ **vượt ngân sách**: kiểm tra `Áo khoác`, `1600000`, danh mục *Mua sắm* (ngân sách 1.500.000đ, vượt 100.000đ, trễ mục tiêu khoảng 8 ngày).

## 4. Câu hỏi giám khảo hay hỏi

- **"Số liệu có phải làm sẵn không?"** Dữ liệu đầu vào (giao dịch, lịch sử mua) là dữ liệu mẫu của nhân vật Linh, có nhãn "Dữ liệu mẫu" trên màn hình. Chu kỳ, ngày hết, kế hoạch đều do thuật toán tính. Có thể đăng ký tài khoản mới, bắt đầu từ trống, rồi tự chụp hóa đơn.
- **"AI có tự bịa số không?"** Không. Backend tính sẵn mọi con số. AI chỉ viết lời. Nếu câu trả lời chứa số không có trong dữ liệu đưa vào, hệ thống bỏ câu đó và dùng câu mẫu.
- **"AI lỗi hoặc mất mạng thì sao?"** Đọc hóa đơn chuyển sang nhập tay, lời khuyên chuyển sang câu mẫu, các kiểm tra và kế hoạch vẫn chạy bình thường.
- **"Nút +30 ngày là gì?"** Đồng hồ ảo để minh họa vòng đời dài trong vài phút. Mọi tính toán dùng ngày ảo đó, nên nên nói rõ khi quay.
- **"Chu kỳ học thế nào?"** Trung bình trượt hàm mũ (hệ số 0,5) từ số ngày thật giữa hai lần mua; bỏ qua lần mua dồn quá sớm hoặc khoảng cách quá dài.

## 5. Nếu có sự cố khi quay

| Sự cố | Cách xử lý |
|---|---|
| AI chậm hoặc lỗi | Ứng dụng tự dùng câu mẫu, quay tiếp; nếu cần, bấm **Kiểm tra** lại |
| Lỡ tay sai dữ liệu | **Nạp lại dữ liệu mẫu** (thanh trên cùng), rồi quay lại từ bước hỏng |
| Ngày ảo bị lệch | **Về ngày gốc** đưa ngày về 02/12/2026 (dữ liệu phát sinh vẫn giữ) |
| Backend vừa khởi động | Đợi `actuator/health` báo `UP` rồi tải lại trang |
