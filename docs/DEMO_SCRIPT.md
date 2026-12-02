# Kịch bản video demo (2 phút 50 giây) và lời thuyết minh

Thể lệ: video **tối đa 3 phút, MP4, quay sản phẩm chạy thật; phần vượt quá 3 phút không được xem.** Kịch bản dưới đây dài **2:50**, chừa 10 giây an toàn. Xuất file xong phải kiểm tra thời lượng thật **dưới 3:00**.

Mọi con số đã được chạy thử trên app thật (dữ liệu mẫu Linh, ngày ứng dụng 02/12/2026). Số liệu do thuật toán tính, không ghi cứng, nên lời thuyết minh đọc đúng theo màn hình.

## 0. Chuẩn bị trước khi quay

- [ ] Quay trên bản deploy thật (`https://momo-assistant-system.vercel.app`), hoặc `docker compose up --build` cục bộ. Đợi `/actuator/health` báo `UP`.
- [ ] `GEMINI_API_KEY` còn hoạt động (đọc hóa đơn khoảng 3–5 giây, lời khuyên AI khoảng 2–4 giây).
- [ ] Trình duyệt zoom 100%, cửa sổ rộng từ 1280px, ẩn thanh dấu trang, tắt thông báo hệ thống, đóng tab khác.
- [ ] Bấm **Vào tài khoản demo** để nạp dữ liệu sạch. Quay hỏng thì bấm **Nạp lại dữ liệu mẫu** ở thanh trên cùng.
- [ ] Ảnh hóa đơn: `docs/samples/receipts/Supermarket&Convenient_Store/synthetic_coopmart_persona_linh.jpg` (hóa đơn 29/11/2026, có dầu gội TRESemmé). Để sẵn ở nơi mở nhanh.
- [ ] Chuẩn bị sẵn chuỗi gõ cho bước kiểm tra mua: `Kem chống nắng La Roche-Posay Anthelios 50ml`, `450000`, danh mục **Mỹ phẩm & skincare**.
- [ ] Tập đọc 2 lần theo đồng hồ. Cắt bớt chữ nếu vượt thời gian; **không tăng tốc giọng đọc**.

## 1. Kịch bản theo thời gian

| Giờ | Màn hình | Thao tác | Lời thuyết minh |
|---|---|---|---|
| 0:00–0:20 | Trang đăng nhập | Bấm **Vào tài khoản demo** | "Linh, 24 tuổi, lương 15 triệu, chi tiêu hằng ngày rất đều. Nhưng cứ vài tháng, mỹ phẩm, nước hoa, thực phẩm bổ sung lại hết cùng lúc, Linh hụt tiền mà không lường trước. Ứng dụng của chúng tôi quản lý tiền theo **vòng đời đồ dùng**." |
| 0:20–0:40 | **Tổng quan** | Chỉ 3 vùng: số dư, món sắp hết, khoản đến hạn | "Số dư 24,19 triệu. Hai món sắp hết trong 3 ngày: dầu gội TRESemmé và vitamin Blackmores. Tiền nhà 3,5 triệu đến hạn ngày 05. Mục tiêu của Linh: để dành 30 triệu trong 6 tháng." |
| 0:40–1:15 | **Thêm giao dịch → Ảnh hóa đơn** | Chọn sẵn file ảnh, bấm **Đọc hóa đơn**, chỉ dòng dầu gội, bấm **Lưu** | "Linh chụp hóa đơn siêu thị. AI bóc được 6 món, tổng 493.000đ, và nhận ra dầu gội đã có trong tủ. Sau khi lưu, hệ thống học từ lần mua này: chu kỳ dầu gội từ **50 xuống 47 ngày**." |
| 1:15–1:50 | **Kế hoạch tiết kiệm** | Chỉ biểu đồ, bấm cột **02/2027**, đọc lời giải thích | "Mục tiêu 30 triệu được chia **không đều**. Tháng 02/2027 chỉ để dành **2,5 triệu**, vì nước hoa, serum, kem chống nắng và vitamin cùng đến kỳ mua lại, tổng 4,2 triệu, lại sát Tết. Các tháng khác gánh bù, tổng vẫn đúng **30 triệu**. Lời giải thích do AI viết, nhưng số liệu do thuật toán tính, AI không được tự thêm số." |
| 1:50–2:25 | **Kiểm tra trước khi mua** | Gõ chuỗi đã chuẩn bị, bấm **Kiểm tra**, chỉ cảnh báo và lời khuyên, bấm **Để sau** | "Linh định mua thêm kem chống nắng 450.000đ. Hệ thống cảnh báo **trùng đồ**: tuýp hiện tại còn 19 ngày. Mua thêm sẽ làm mục tiêu **trễ khoảng 2 ngày**. Lời khuyên do Gemini viết từ chính các số liệu đó. Linh chọn để sau." |
| 2:25–2:45 | Thanh trên cùng → **Thông báo** → **Kế hoạch tiết kiệm** | Bấm **+30 ngày**, mở Thông báo, rồi quay lại Kế hoạch | "Tua nhanh một tháng: hệ thống nhắc khoản đến hạn, báo món sắp hết, và tự **cân bằng lại kế hoạch**. Khi không còn đạt mục tiêu, ứng dụng báo thiếu bao nhiêu và đưa gợi ý cắt giảm." |
| 2:45–2:50 | Màn hình kết (logo hoặc **Tổng quan**) | Dừng hình | "Trợ lý tài chính theo vòng đời đồ dùng: biết trước để không bị hụt tiền." |

Mẹo dựng:
- Cắt khoảng chờ AI (đợi đọc hóa đơn, đợi lời khuyên) bằng cách cắt hình, đừng để màn hình đứng.
- Quay riêng từng đoạn rồi ghép, vì mỗi đoạn có thể quay lại độc lập. Bước 2:25 phải quay **sau cùng** vì nó làm đổi ngày ứng dụng và kế hoạch.
- Nếu tổng vượt 2:55 thì bỏ câu "Mục tiêu của Linh…" ở 0:20 và rút lời giải thích AI ở 1:15.

## 2. Bước tua thời gian: chuyện gì xảy ra

Chỉ bấm **+30 ngày** (02/12/2026 → 01/01/2027), không cần nhập thêm thu chi. Khi đó tháng 12 chưa có giao dịch nên hệ thống chốt "để dành 0đ" và kế hoạch báo không đạt, kèm gợi ý cắt giảm. Đây là hành vi đúng; thuyết minh theo hướng "kế hoạch tự điều chỉnh và cảnh báo".

Nếu muốn câu chuyện rõ hơn khi trình bày vòng chung kết (không cần cho video 3 phút), nhập trước ở **Thu chi → Thêm giao dịch** (ngày 02/12): thu nhập `15.000.000` (Lương tháng 12), chi `6.000.000` danh mục *Mua sắm*, chi `4.000.000` danh mục *Giải trí*. Khi tua sẽ có thông báo **vượt ngân sách Mua sắm**, kế hoạch v2 "Chi vượt dự kiến" và v3 "Chốt tháng", cuối cùng báo thiếu 12.830.000đ.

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

## 4. Câu hỏi giám khảo hay hỏi (vòng chung kết)

- **"Số liệu có phải làm sẵn không?"** Dữ liệu đầu vào (giao dịch, lịch sử mua) là dữ liệu mẫu của nhân vật Linh, có nhãn "Dữ liệu mẫu" trên màn hình. Chu kỳ, ngày hết, kế hoạch đều do thuật toán tính. Có thể đăng ký tài khoản mới, bắt đầu từ trống, rồi tự chụp hóa đơn.
- **"AI có tự bịa số không?"** Không. Backend tính sẵn mọi con số. AI chỉ viết lời. Nếu câu trả lời chứa số không có trong dữ liệu đưa vào, hệ thống bỏ câu đó và dùng câu mẫu.
- **"AI lỗi hoặc mất mạng thì sao?"** Đọc hóa đơn chuyển sang nhập tay, lời khuyên chuyển sang câu mẫu, các kiểm tra và kế hoạch vẫn chạy bình thường.
- **"Nút +30 ngày là gì?"** Đồng hồ ảo để minh họa vòng đời dài trong vài phút. Mọi tính toán dùng ngày ảo đó, nên nói rõ khi quay.
- **"Chu kỳ học thế nào?"** Trung bình trượt hàm mũ (hệ số 0,5) từ số ngày thật giữa hai lần mua; bỏ qua lần mua dồn quá sớm hoặc khoảng cách quá dài.

## 5. Nếu có sự cố khi quay

| Sự cố | Cách xử lý |
|---|---|
| AI chậm hoặc lỗi | Ứng dụng tự dùng câu mẫu, quay tiếp; nếu cần, bấm **Kiểm tra** lại |
| Lỡ tay sai dữ liệu | **Nạp lại dữ liệu mẫu** (thanh trên cùng), rồi quay lại từ bước hỏng |
| Ngày ảo bị lệch | **Về ngày gốc** đưa ngày về 02/12/2026 (dữ liệu phát sinh vẫn giữ) |
| Backend vừa khởi động | Đợi `actuator/health` báo `UP` rồi tải lại trang |
