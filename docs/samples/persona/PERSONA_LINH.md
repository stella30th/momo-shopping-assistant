# Persona Dữ Liệu Mẫu — Nguyễn Phương Linh

> Tài liệu đặc tả nhân vật (Persona) và bộ dữ liệu chuẩn cho ứng dụng **Trợ lý tài chính & vòng đời đồ dùng**, bám sát [MVP_SPEC.md](../../MVP_SPEC.md) (Mục 6, 9 & 10).
> Ngày tham chiếu hệ thống (`simulated_today` khi bắt đầu demo): **`02/12/2026`** (dữ liệu lịch sử đã chốt trọn 4 tháng **`08/2026 → 11/2026`**; chọn `02/12` để **Tiền thuê nhà ngày 05** nằm đúng trong vùng nhắc hạn `BILL_DUE ≤ 3 ngày` theo Spec 6.3).

---

## 1. Hồ sơ nhân vật (Persona Overview)

| Thuộc tính | Chi tiết |
|---|---|
| **Họ và tên** | Nguyễn Phương Linh (email persona: `linh.nguyen@demo.momo.vn`; khi chạy demo trên BE dùng theo biến `DEMO_EMAIL`, mặc định `demo@momo.local`) |
| **Tuổi & Nghề nghiệp** | 24 tuổi (sinh năm 2002) · Chuyên viên Content Marketing tại Quận 1, TP.HCM |
| **Nơi ở & Lối sống** | Thuê phòng studio tại Quận 3; tự pha cà phê hạt mỗi sáng, tập gym đều đặn, chăm sóc da bài bản, ưu tiên thanh toán qua Ví MoMo & chuyển khoản ngân hàng |
| **Thu nhập cố định** | **15.000.000đ/tháng** (lương chuyển khoản vào sáng ngày `01` hằng tháng) |
| **Số dư đầu kỳ (`01/08/2026`)** | Tổng hợp 1 ví: `1.850.000đ` → cuối kỳ `30/11/2026`: `24.190.000đ` *(nếu tách riêng phần Ví MoMo trong file sao kê phụ: đầu kỳ `1.500.000đ` → cuối kỳ `240.000đ`)* |
| **Nỗi đau tài chính (Pain Point)** | Lương ổn định và chi sinh hoạt hằng ngày khá kỷ luật (~2,6 triệu/tháng), nhưng cứ vài tháng lại bị "vỡ trận" vì các món mỹ phẩm, nước hoa, thực phẩm bổ sung đắt tiền hết cùng một lúc mà không lường trước — đặc biệt dễ trùng vào dịp lễ/Tết. |
| **Mục tiêu tài chính** | Tiết kiệm **30.000.000đ trong 6 tháng (`12/2026 → 05/2027`)** cho *Quỹ dự phòng & chuyến đi Nhật Bản*, không muốn bị đứt gãy kế hoạch vào tháng Tết `02/2027`. |

---

## 2. Khoản chi cố định & Ngân sách danh mục

### 2.1 Khoản thanh toán cố định (`4.650.000đ/tháng`)
> Chi tiết lưu tại [linh_recurring_bills.csv](./linh_recurring_bills.csv).

| Mã | Khoản cố định | Danh mục (`code`) | Số tiền (VND) | Ngày thanh toán | Trạng thái tại `02/12/2026` |
|---|---|---|---:|---:|---|
| `BILL-01` | Tập Gym (CitiGym) | `HEALTH` | `400.000` | Ngày **01** | Đã qua kỳ 01/12 (kỳ kế tiếp `01/01/2027`, còn 30 ngày) |
| `BILL-02` | Tiền thuê nhà Quận 3 | `HOUSING` | `3.500.000` | Ngày **05** | **Còn 3 ngày (`BILL_DUE` ≤ 3 ngày)** |
| `BILL-03` | Tiền điện nước (EVN & SAWACO) | `BILLS` | `600.000` | Ngày **10** | Còn 8 ngày |
| `BILL-04` | Cước điện thoại Viettel 5G | `BILLS` | `150.000` | Ngày **15** | Còn 13 ngày |
| **Tổng** | | | **4.650.000** | | |

### 2.2 Ngân sách theo danh mục (`Budgets`)
> Chi tiết theo dõi từ `08/2026 → 05/2027` tại [linh_budgets.csv](./linh_budgets.csv).

| Danh mục | Hạn mức/tháng | T08/2026 | T09/2026 | T10/2026 | T11/2026 | Ghi chú hành vi |
|---|---:|---:|---:|---:|---:|---|
| **Đồ ăn vặt (`SNACK`)** | **800.000đ** | `640.000đ` | `555.000đ` | **`845.000đ`** *(Vượt +45k)* | `460.000đ` | Tháng 10 vượt ngân sách do bánh Trung Thu & liên hoan 20/10; tháng 11 chủ động giảm trà sữa. |
| **Mua sắm (`SHOPPING`)** | **1.500.000đ** | `570.000đ` | `410.000đ` | `540.000đ` | **`1.120.000đ`** *(Còn dư 380k)* | Tháng 11 săn sale 11.11 & Black Friday (mua Blazer + túi xách, đạt 75% hạn mức tháng 11). |

---

## 3. Tủ đồ tiêu hao & Chu kỳ học được (EWMA)

Tất cả **8 sản phẩm chủ lực** trong tủ đồ của Linh đều đã được mua **từ 2 đến 6 lần**, đủ dữ liệu thực nghiệm để thuật toán EWMA (`CycleLearner`, `α = 0.5`) chuyển trạng thái từ `DEFAULT` sang **`LEARNED`**.

> Chi tiết từng lần mua tại [linh_shopping_history.csv](./linh_shopping_history.csv) và ảnh chụp tủ đồ tại mốc `02/12/2026` tại [linh_cupboard_snapshot.csv](./linh_cupboard_snapshot.csv).

| Mã | Sản phẩm | Danh mục | Quy cách | Đơn giá | Số lần mua | Các mốc mua (Lịch sử) | Chu kỳ học được (`LEARNED`) | Dự kiến hết (`predicted_runout_on`) | Còn lại (tại `02/12/2026`) |
|---|---|---|---|---:|---:|---|---:|---|---:|
| `PROD-01` | Dầu gội TRESemmé Keratin Smooth | `PERSONAL_CARE` | `650 ml` | `175.000đ` | 2 lần | `29/08` → `16/10` *(48 ngày)* | **50 ngày** *(từ gợi ý 52)* | `05/12/2026` | **3 ngày** (`RUNOUT_SOON`) |
| `PROD-02` | Sữa rửa mặt Simple Refreshing | `SKINCARE` | `150 ml` | `155.000đ` | 2 lần | `14/09` → `11/11` *(58 ngày)* | **60 ngày** *(từ gợi ý 62)* | `10/01/2027` | 39 ngày |
| `PROD-03` | Kem chống nắng La Roche-Posay Anthelios | `SKINCARE` | `50 ml` | `450.000đ` | 3 lần | `09/08` → `21/09` *(43d)* → `06/11` *(46d)* | **45 ngày** | `21/12/2026` | **19 ngày** *(khớp test trùng đồ)* |
| `PROD-04` | Nước giặt Ariel Matic Cửa Trước | `HOUSEHOLD` | `3.6 kg` | `195.000đ` | 4 lần | `08/08` → `11/09` *(34d)* → `17/10` *(36d)* → `20/11` *(34d)* | **35 ngày** | `25/12/2026` | 23 ngày |
| `PROD-05` | Vitamin tổng hợp Blackmores | `SUPPLEMENT` | `60 pcs` | `350.000đ` | 2 lần | `08/08` → `06/10` *(59 ngày)* | **60 ngày** | `05/12/2026` | **3 ngày** (`RUNOUT_SOON`) |
| `PROD-06` | Cà phê hạt Arabica Cầu Đất | `BEVERAGE` | `500 g` | `145.000đ` | 6 lần | `17/08` → `05/09` → `26/09` → `15/10` → `03/11` → `23/11` *(19–21d)* | **20 ngày** | `13/12/2026` | 11 ngày |
| `PROD-07` | Nước hoa Chanel Chance Eau Tendre EDP | `PERFUME` | `100 ml` | `2.400.000đ` | 2 lần* | `18/04/2026`* → `14/09/2026` *(149 ngày)* | **150 ngày** | **`11/02/2027`** | 71 ngày |
| `PROD-08` | Serum Vichy Mineral 89 Booster | `SKINCARE` | `50 ml` | `900.000đ` | 2 lần | `22/08` → `20/11` *(90 ngày)* | **75 ngày** *(EWMA 60 & 90)* | **`03/02/2027`** | 63 ngày |

> **\*Ghi chú kỹ thuật cho Nước hoa 100ml (`PROD-07`):**
> Do cửa sổ sao kê giao dịch `08/2026 → 11/2026` kéo dài `122 ngày` (nhỏ hơn chu kỳ `~150 ngày`), lần mua đầu tiên (`18/04/2026`) được ghi nhận là **món khai báo tủ đồ ban đầu (`source = MANUAL`, `Thuộc kỳ sao kê = FALSE`, `transaction_id = NULL`)**, và lần mua thứ hai (`14/09/2026`) nằm trong sao kê tháng 9. Nhờ vậy:
> 1. Sao kê ngân hàng/ví vẫn gói gọn 100% trong `01/08/2026 → 30/11/2026`.
> 2. Timeline chi tiết món Nước hoa có đủ 2 mốc mua (`18/04` & `14/09`) với `cycle_source = LEARNED (150 ngày)`.
> 3. Kể cả khi chỉ nạp dữ liệu từ `08/2026` (bỏ qua dòng `18/04`), danh mục `PERFUME` 100ml có `default_days_per_unit = 150` nên ngày hết dự kiến vẫn chính xác là **`11/02/2027`**.

---

## 4. Tổng hợp Thu – Chi lịch sử (`08/2026 → 11/2026`)

> Dữ liệu giao dịch chi tiết (128 dòng) tại [linh_transaction_history.csv](./linh_transaction_history.csv).

| Tháng | Thu nhập (`INCOME`) | Khoản cố định (`FIXED`) | Sinh hoạt (`LIVING`)* | Tái mua Tủ đồ (`CUPBOARD`) | Tổng chi | Thặng dư ròng | Điểm nhấn trong tháng |
|---|---:|---:|---:|---:|---:|---:|---|
| **08/2026** | `15.000.000` | `4.650.000` | `2.700.000` | `2.215.000` | `9.565.000` | `+5.435.000` | Mua mới đợt đầu: Serum (900k), KCN (450k), Vitamin (350k), Nước giặt, Dầu gội, Cà phê |
| **09/2026** | `15.000.000` | `4.650.000` | `2.520.000` | **`3.490.000`** | `10.660.000` | `+4.340.000` | Mua lại Nước hoa Chanel 100ml (`2.400.000đ`) + KCN + Sữa rửa mặt + Nước giặt + 2 gói Cà phê |
| **10/2026** | `15.000.000` | `4.650.000` | `2.690.000` | `865.000` | `8.205.000` | `+6.795.000` | Ít đồ tủ đồ hết hạn, nhưng `SNACK` vượt trần (`845.000đ` > `800.000đ`) dịp Trung Thu & 20/10 |
| **11/2026** | `15.000.000` | `4.650.000` | `2.590.000` | `1.990.000` | `9.230.000` | `+5.770.000` | Mua lại Serum (`900k`), KCN (`450k`), SRM, Nước giặt, Cà phê + săn sale 11.11 (`SHOPPING = 1.120k`) |
| **Trung bình 3T gần nhất (T09–T11)** | **`15.000.000`** | **`4.650.000`** | **`2.600.000`** | `2.115.000` | `9.365.000` | `+5.635.000` | Cơ sở đầu vào cho thuật toán dự phóng mục 6.5 (`income_fc = 15M`, `living_fc = 2,6M`) |

*\*Chi sinh hoạt (`LIVING`) bao gồm các khoản không thuộc `recurring_bills` và không nằm trong tủ đồ tiêu hao: `FOOD` (ăn uống), `SNACK` (ăn vặt/trà sữa), `SHOPPING` (quần áo/phụ kiện), `TRANSPORT` (xăng xe/gọi xe), `ENTERTAINMENT` (xem phim/nhạc).*

---

## 5. Thiết kế "Tháng nặng" `02/2027` & Kế hoạch Tiết kiệm 30.000.000đ

### 5.1 Điểm rơi cộng hưởng tháng `02/2027` (cộng Tết Nguyên Đán Đinh Mùi — Mùng 1 Tết `06/02/2027`)

Nhờ theo dõi vòng đời từng món trong tủ đồ, hệ thống phát hiện trước **3 tháng** rằng đầu tháng **`02/2027`** (ngay tuần sát Tết Nguyên Đán) sẽ xảy ra hiện tượng **hội tụ chu kỳ tái mua**:

1. **`03/02/2027`** — **Serum Vichy Mineral 89 50ml** hết (`900.000đ`, chu kỳ 75 ngày từ lần mua `20/11/2026`).
2. **`03/02/2027`** — **Vitamin tổng hợp Blackmores 60 viên** hết lần 2 (`350.000đ`, sau lần tái mua `05/12/2026` + 60 ngày).
3. **`04/02/2027`** — **Kem chống nắng La Roche-Posay 50ml** hết lần 2 (`450.000đ`, sau lần tái mua `21/12/2026` + 45 ngày).
4. **`11/02/2027`** — **Nước hoa Chanel Chance 100ml** hết (`2.400.000đ`, chu kỳ 150 ngày từ lần mua `14/09/2026`).
5. **`11/02/2027`** — **Cà phê hạt Arabica 500g** hết (`145.000đ`, chu kỳ 20 ngày).

👉 Tổng chi tái mua tháng `02/2027` vọt lên **`4.245.000đ`** (cao gấp **5,2 lần** tháng nhẹ `01/2027` chỉ `815.000đ`), lại rơi đúng vào dịp sắm sửa Tết Nguyên Đán!

### 5.2 Phân bổ tiết kiệm bất đồng bộ ("Đệm đều" Water-Filling — Mục tiêu `30.000.000đ`)
> Chi tiết lưu tại [linh_savings_plan_forecast.csv](./linh_savings_plan_forecast.csv).
> Tham số đầu vào theo Spec 6.5: `income_fc = 15.000.000đ`, `fixed_fc = 4.650.000đ`, `living_fc = 2.600.000đ`, `buffer (5%) = 750.000đ`, tổng `Σ capacity = 31.505.000đ` → khả thi, khoản "tiền thở" mỗi tháng `λ ≈ 250.833đ` (cộng `buffer 750.000đ` = ~`1.000.000đ` dự phòng linh hoạt mỗi tháng, rất phù hợp để chi tiêu thêm dịp Tết tháng 2).

| Tháng | Thu dự kiến | Cố định | Sinh hoạt | Dự phóng Tái mua (`reorder_fc`) | Đệm 5% (`buffer`) | Khả năng (`capacity`) | **Kế hoạch cất (`planned`)** | Tiền thở còn lại (`λ`) | Lũy kế tiết kiệm | Phân loại |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| **12/2026** | `15.000.000` | `4.650.000` | `2.600.000` | `1.315.000` | `750.000` | `5.685.000` | **`5.430.000`** | `255.000` | `5.430.000` | Bình thường |
| **01/2027** | `15.000.000` | `4.650.000` | `2.600.000` | **`815.000`** | `750.000` | `6.185.000` | **`5.960.000`** | `225.000` | `11.390.000` | **Tháng nhẹ (gánh thêm)** |
| **02/2027** | `15.000.000` | `4.650.000` | `2.600.000` | **`4.245.000`** | `750.000` | `2.755.000` | **`2.500.000`** | `255.000` | `13.890.000` | **Tháng nặng + Tết** |
| **03/2027** | `15.000.000` | `4.650.000` | `2.600.000` | `1.265.000` | `750.000` | `5.735.000` | **`5.480.000`** | `255.000` | `19.370.000` | Bình thường (bù lại) |
| **04/2027** | `15.000.000` | `4.650.000` | `2.600.000` | `1.590.000` | `750.000` | `5.410.000` | **`5.150.000`** | `260.000` | `24.520.000` | Bình thường *(có Serum + Vitamin)* |
| **05/2027** | `15.000.000` | `4.650.000` | `2.600.000` | `1.265.000` | `750.000` | `5.735.000` | **`5.480.000`** | `255.000` | **`30.000.000`** | Bình thường (cán đích) |
| **Tổng 6T** | **`90.000.000`** | **`27.900.000`** | **`15.600.000`** | **`10.495.000`** | **`4.500.000`** | **`31.505.000`** | **`30.000.000`** | `1.505.000` | | **Đạt 100% mục tiêu** |

---

## 6. Điểm khớp với Kịch bản Demo 5 phút (`MVP_SPEC.md` Mục 10)

1. **Tổng quan tại `02/12/2026`**:
   - Đúng **2 món sắp hết** (`predicted_runout_on = 05/12/2026`, còn **3 ngày** ≤ 5 ngày → `RUNOUT_SOON`): **Dầu gội TRESemmé 650ml** & **Vitamin tổng hợp Blackmores**.
   - **Khoản cố định sắp đến hạn**: **Tiền thuê nhà ngày 05** (`3.500.000đ`, còn **3 ngày** ≤ 3 ngày → `BILL_DUE`).
2. **Upload hóa đơn siêu thị (ngày hóa đơn `29/11/2026`)**:
   - File ảnh dùng cho bước này: [synthetic_coopmart_persona_linh.jpg](../receipts/Supermarket%26Convenient_Store/synthetic_coopmart_persona_linh.jpg) (6 món, tổng `493.000đ`, dòng đầu là dầu gội TRESemmé 650ml).
   - Có dòng `Dầu gội TRESemmé Keratin Smooth 650ml` → khớp `PROD-01` (cách lần mua `16/10/2026` đúng `44 ngày`) → EWMA cập nhật chu kỳ từ **`50 → 47 ngày`** (`round(0.5 × 44 + 0.5 × 50) = 47`, đã học từ 3 lần mua)!
3. **Màn hình Tủ đồ → Nước hoa Chanel 100ml**:
   - Hiển thị timeline mua (`18/04/2026` → `14/09/2026`), chu kỳ học được `150 ngày`, dự kiến hết **`11/02/2027`**.
4. **Màn hình Kế hoạch tiết kiệm**:
   - Biểu đồ cột chồng cho thấy tháng **`02/2027`** cột tiết kiệm hạ thấp xuống **`2.500.000đ`** do tái mua vọt lên **`4.245.000đ`**, trong khi tháng `01/2027` (`5.960.000đ`) và `03–05/2027` (`5.15–5.48 triệu`) gánh hộ; tổng đúng **`30.000.000đ`**.
5. **Kiểm tra trước khi mua `"Kem chống nắng La Roche-Posay 50ml"` (`SKINCARE`, giá `450.000đ`) tại `02/12/2026`**:
   - **Trùng đồ**: Đang có 1 tuýp `ACTIVE` còn **19 ngày** (`21/12/2026`, còn `42%` > ngưỡng `20%`).
   - **Ngân sách danh mục**: Danh mục `SKINCARE` chưa đặt hạn mức trong [linh_budgets.csv](./linh_budgets.csv) (theo Spec Mục 9 chỉ đặt cho `SNACK` 800k & `SHOPPING` 1,5M). Nếu muốn demo thêm thẻ "Vượt ngân sách", có thể đặt thêm hạn mức `SKINCARE` tháng `12/2026` (ví dụ `400.000đ`) hoặc ghi thêm chi tiêu `SHOPPING` trong tháng 12 trước khi kiểm tra.
   - **Khoản sắp trả**: Số dư hiện tại (`24.190.000đ`) đủ thanh toán tiền thuê nhà ngày 05 (`3.500.000đ`) → an toàn thanh khoản.
   - **Tác động mục tiêu**: Vượt khoản tiền thở tháng 12 (`450.000 − 255.000 = 195.000đ`), làm chậm tiến độ mục tiêu **`~2 ngày`** (`ceil(195.000 / (5.430.000 / 30)) = 2`).
6. **Tua thời gian `+30 ngày` (`02/12/2026 → 01/01/2027`)**:
   - Khi tua qua ngày `05/12`, `13/12`, `21/12`, `25/12`, job hằng ngày tự sinh các thông báo `RUNOUT_SOON` & `BILL_DUE`.
   - Với tài khoản demo, các ngày bị bỏ qua được app tự điền lương ngày `01` (kể cả lương `01/12` còn thiếu trong sao kê), bốn khoản cố định đến hạn và chi hằng ngày theo nhịp chi 09–11/2026 (`DemoDayGenerator`). Không tự tạo hóa đơn, mặt hàng hay khoản mua lại đồ. Nhờ vậy tháng 12 chốt `actual_amount = 8.130.000đ` so với `planned = 5.430.000đ` (dư vì chưa có khoản mua lại nào), kế hoạch lên v2 `MONTH_CLOSED`, không còn "để dành 0đ".
   - Để kích hoạt **tái cân bằng do chi vượt tháng 12** (`MVP_SPEC.md` Mục 10 bước 6), cần nhập thêm chi sao cho tổng chi tháng 12 > `9.570.000đ`; riêng phần tự tạo đã là khoảng `6.870.000đ`, nên nhập thêm khoảng `3.000.000đ` trở lên là đủ (ví dụ chi Mua sắm Giáng Sinh). Lương tháng 12 nhập tay đủ `15.000.000đ` thì không bị tạo thêm lần nữa.
   - *(Lưu ý: cả 8 sản phẩm chủ lực đều có HSD xa `2027–2029` để không làm lệch dự phóng tái mua Spec 6.4; nếu cần test thêm badge `EXPIRY_SOON`, có thể thêm 1 món ngắn hạn tùy chọn lúc demo).*

---

## 7. Danh mục File dữ liệu trong `/docs/samples/persona`

> **Lưu ý về phạm vi 1 ví duy nhất (`MVP_SPEC.md` Mục 2):** Chỉ sử dụng **1 trong 2** file sao kê khi upload CSV (`linh_transaction_history.csv` cho đầy đủ thu/chi toàn bộ 1 ví; hoặc `linh_momo_wallet_statement.csv` riêng để test định dạng 1 cột số tiền âm/dương). **Không upload đồng thời cả 2 file** để tránh trùng 119 giao dịch chi tiêu.

| Tên file | Mục đích sử dụng | Tương thích trực tiếp |
|---|---|---|
| [PERSONA_LINH.md](./PERSONA_LINH.md) | Tài liệu đặc tả Persona, hành vi, công thức EWMA & bảng đối chiếu số liệu | Tài liệu thiết kế / thuyết trình |
| [linh_transaction_history.csv](./linh_transaction_history.csv) | Sao kê tổng hợp 128 giao dịch (`08/2026 → 11/2026`), định dạng 2 cột `Số tiền ghi nợ` / `Số tiền ghi có`, số dư `1.850.000đ → 24.190.000đ` | **Nguồn chính** — Upload trực tiếp ở tab **Thêm giao dịch → CSV** (`ColumnGuesser` tự nhận diện cột) |
| [linh_momo_wallet_statement.csv](./linh_momo_wallet_statement.csv) | Sao kê phụ riêng Ví MoMo 123 giao dịch (`08/2026 → 11/2026`, đầu kỳ `1.500.000đ → 240.000đ`), định dạng 1 cột `Số tiền` có dấu `+/-` *(chỉ chứa giao dịch qua MoMo, không gồm lương/tiền nhà/nước hoa)* | File test riêng cho chế độ `NEGATIVE_IS_EXPENSE` *(lưu ý: file xuất thật từ MoMo đặt nội dung ở cột `Loại giao dịch`, trong khi file mẫu này có sẵn cột `Nội dung` để khớp `ColumnGuesser` hiện tại)* |
| [linh_shopping_history.csv](./linh_shopping_history.csv) | Lịch sử mua sắm chi tiết từng mặt hàng (31 dòng: 23 lần mua đồ tủ đồ + 8 lần mua sắm quần áo/phụ kiện), ngày chuẩn ISO `YYYY-MM-DD` & `Mã nguồn giao dịch` khớp `V1__init.sql` (`MANUAL`/`CSV`/`RECEIPT`) | Seed dữ liệu `products` + `inventory_items` / đối chiếu thuật toán học chu kỳ |
| [linh_cupboard_snapshot.csv](./linh_cupboard_snapshot.csv) | Trạng thái 8 món `ACTIVE` trong tủ đồ tại mốc `02/12/2026` và lịch tái mua `12/2026 → 05/2027` | Đối chiếu màn hình **Tủ đồ (S4)** & **Tổng quan (S2)** |
| [linh_recurring_bills.csv](./linh_recurring_bills.csv) | 4 khoản thanh toán cố định hằng tháng (`Gym`, `Thuê nhà`, `Điện nước`, `Điện thoại`) tại mốc `02/12/2026` | Seed bảng `recurring_bills` |
| [linh_budgets.csv](./linh_budgets.csv) | Ngân sách danh mục (`SNACK` 800k, `SHOPPING` 1.5M) từ `08/2026 → 05/2027` kèm thực chi 4 tháng lịch sử | Seed bảng `budgets` & test cảnh báo vượt ngân sách |
| [linh_savings_plan_forecast.csv](./linh_savings_plan_forecast.csv) | Kết quả dự phóng kế hoạch tiết kiệm 6 tháng (`12/2026 → 05/2027`, mục tiêu `30.000.000đ`) | Unit test / đối chiếu màn hình **Kế hoạch tiết kiệm (S5)** |
