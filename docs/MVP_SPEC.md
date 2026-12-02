# MVP Spec — Trợ lý tài chính & vòng đời đồ dùng (bản rút gọn)

> Phạm vi: **Giai đoạn A – bản nộp cuộc thi, hạn 03/12/2026**.
> Nguyên tắc: một lát cắt dọc mỏng nhưng trọn câu chuyện — **từ ảnh hóa đơn → tủ đồ → dự phóng tái mua → kế hoạch tiết kiệm thay đổi theo tháng → cảnh báo trước khi mua**.
> Quy tắc vàng: **AI đọc và giải thích, thuật toán tính tiền.** AI không bao giờ tự sinh con số tiền cuối cùng.

---

## 1. Câu chuyện sản phẩm (1 câu)

"Ứng dụng biết khi nào đồ trong tủ của bạn sắp hết, nên biết trước tháng nào bạn sẽ phải chi nhiều — và tự chia kế hoạch tiết kiệm sao cho tháng nặng tiết kiệm ít, tháng nhẹ tiết kiệm nhiều, cuối kỳ vẫn đủ."

## 2. Phạm vi

| Nhóm | Nội dung |
|---|---|
| **Làm kỹ** | Nhập từ ảnh hóa đơn / ảnh đơn hàng bằng AI · Tủ đồ với vòng đời ước lượng · Dự phóng chi tái mua theo tháng · Kế hoạch tiết kiệm bất đồng bộ + tái cân bằng + biểu đồ · Kiểm tra trước khi mua (trùng đồ, ngân sách, khoản sắp trả, tác động mục tiêu) có lời giải thích AI · Cron nhắc hạn hằng ngày |
| **Làm đơn giản** | Nhập CSV (không .xlsx) · Form nhập tay tối giản · Khoản thanh toán cố định do người dùng tự nhập · Học chu kỳ từ lần mua thứ 2 bằng EWMA · Một ví duy nhất (không nhiều tài khoản) |
| **Tùy chọn nếu dư giờ** | Màn hình so sánh "chi phí mỗi ngày dùng" cho 2–3 sản phẩm mẫu có ghi nguồn (dữ liệu tĩnh) |
| **Hoãn (slide roadmap)** | Đổi sản phẩm thay thế thật, đồng bộ ngân hàng/ví, đa ngôn ngữ, phân loại tự học |
| **Bỏ** | Mọi thứ cần cào dữ liệu hoặc dữ liệu độc quyền |

## 3. Kiến trúc & công nghệ

| Lớp | Lựa chọn |
|---|---|
| Frontend | Next.js 15 (App Router, TypeScript), Tailwind + shadcn/ui, TanStack Query, Recharts |
| Backend | Java 21, Spring Boot 3.x (Web, Security + JWT, Data JPA, Validation, Scheduling), Flyway, springdoc-openapi |
| DB | PostgreSQL 16 |
| AI | Google Gemini API (model đọc được ảnh) gọi từ backend — đọc ảnh hóa đơn, chuẩn hóa tên/danh mục, viết lời giải thích. Output ép JSON schema (`responseSchema`) |
| Lưu ảnh | Volume Docker local (`/data/uploads`), không cần S3 cho MVP |
| Hạ tầng | Docker Compose: `frontend`, `backend`, `postgres`. Deploy 1 VPS |

Quy ước tiền: **`BIGINT` đơn vị VND**, không dùng float/double ở bất kỳ đâu.

### Đồng hồ ảo (nút "tua thời gian")
- Mọi logic lấy ngày qua `AppClock.today(userId)` = `users.simulated_today` nếu có, ngược lại ngày thật.
- `POST /api/demo/time-travel {days}`: tăng `simulated_today`, **chạy lại job hằng ngày cho từng ngày bị bỏ qua** → thông báo, trạng thái tủ đồ, tái cân bằng xuất hiện đúng như thật.
- Job idempotent nhờ `notifications.dedupe_key` (unique).
- **Chỉ tài khoản demo**: trước job của mỗi ngày bị bỏ qua, `DemoDayGenerator` bổ sung những gì còn thiếu của ngày đó: lương ngày 01, khoản cố định đến hạn, chi tiêu hằng ngày (lặp lại nhịp chi của sao kê mẫu). Đó là đủ để kế hoạch tiết kiệm chốt tháng (thu − chi) và dự phóng các tháng sau. Không tạo hóa đơn, mặt hàng hay tủ đồ. Hàm chỉ trả về phần *còn thiếu*, nên tua lại cùng khoảng ngày không sinh bản ghi trùng. Mỗi khoản cố định nhớ tháng đã thanh toán gần nhất (`recurring_bills.last_settled_month`): khoản thêm sau ngày đến hạn bắt đầu từ kỳ kế tiếp, và sửa số tiền/ngày không làm khoản đã trả bị ghi lại. Mỗi ngày được lưu cùng giao dịch của nó rồi mới đặt ngày ảo sang ngày đó; lượt tua lỗi dừng ở ngày hoàn tất cuối cùng và lượt sau làm tiếp. Tài khoản thường không có bước này.
- **Về ngày gốc** chỉ đặt lại ngày ảo; giao dịch đã tạo vẫn còn. **Nạp lại dữ liệu mẫu** mới đưa tài khoản demo về trạng thái ban đầu. Tua ngày không tự ghi chi mua lại đồ: khoản đó chỉ xuất hiện khi lưu hóa đơn hoặc nhập tay, nên số tiết kiệm thực tế có thể cao hơn kế hoạch dự phóng.

---

## 4. Màn hình

| # | Màn hình | Nội dung chính |
|---|---|---|
| S1 | **Đăng nhập** | Email/mật khẩu + nút **"Vào tài khoản demo"** (reset & nạp dữ liệu mẫu) |
| S2 | **Tổng quan** | Số dư · thu/chi tháng này · thẻ tiến độ mục tiêu (đã tích lũy / kế hoạch tháng này) · "Sắp hết / sắp hết hạn trong 7 ngày" · "Khoản sắp phải trả" · 3 thông báo mới nhất · **Thanh tua thời gian** ở header (+1 ngày / +7 / +30, hiển thị ngày ảo) |
| S3 | **Thêm giao dịch** | 3 tab: **Ảnh hóa đơn** (upload/chụp) · **CSV** · **Nhập tay** → đều dẫn tới S3b |
| S3b | **Xem lại trước khi lưu** | Bảng món: tên, danh mục, SL, đơn giá, dung tích, HSD, chu kỳ dự kiến; cột "khớp với đồ đã có" (gợi ý match). Sửa được từng ô. Tổng hóa đơn vs tổng dòng (cảnh báo lệch). Nút Lưu |
| S4 | **Tủ đồ** | Nhóm theo danh mục; mỗi món: thanh "còn lại ~x ngày", ngày dự kiến hết, HSD, badge (Sắp hết / Hết hạn / Trùng) · Nút "Đã dùng hết", "Bỏ đi" |
| S4b | **Chi tiết món** | Lịch sử các lần mua (timeline) · Chu kỳ: *mặc định danh mục* vs *đã học từ N lần mua* · giá trung bình · dự báo lần mua tới |
| S5 | **Kế hoạch tiết kiệm** | Tạo mục tiêu (số tiền, số tháng) · **Biểu đồ cột chồng theo tháng**: chi cố định / chi sinh hoạt / chi tái mua / **tiết kiệm** / đệm · đường tích lũy vs mục tiêu · Click tháng → lời AI giải thích vì sao tháng này ít/nhiều · Danh sách **gợi ý cắt giảm** (khoản co giãn) · Lịch sử tái cân bằng (phiên bản kế hoạch v1, v2…) |
| S6 | **Kiểm tra trước khi mua** | Nhập tên món + giá (hoặc chọn từ tủ đồ) → 4 thẻ kết quả: Trùng đồ · Ngân sách danh mục · Khoản sắp trả · Tác động mục tiêu ("làm trễ ~N ngày") + đoạn tư vấn AI + nút "Vẫn mua" (ghi giao dịch) / "Để sau" |
| S7 | **Thu chi** | Danh sách giao dịch (lọc tháng/danh mục) · Khoản cố định (tên, số tiền, ngày trong tháng) · Ngân sách theo danh mục |
| S8 | **Thông báo** | Danh sách, đánh dấu đã đọc |
| S9 | *(tùy chọn)* **Chi phí mỗi ngày dùng** | So sánh 2–3 sản phẩm mẫu tĩnh: giá, dung tích, ngày dùng, VND/ngày, tiết kiệm/năm, nguồn |

---

## 5. Mô hình dữ liệu

> Tất cả bảng có `id BIGSERIAL PK`, `created_at`, `updated_at`. Tiền = `BIGINT` (VND). Ngày = `DATE`.

**users** — `email (unique)`, `password_hash`, `display_name`, `opening_balance`, `simulated_today (nullable)`, `is_demo`

**categories** (seed hệ thống)
| cột | ghi chú |
|---|---|
| `code`, `name` | `FOOD`, `SNACK`, `SKINCARE`, `PERFUME`, `HOUSEHOLD`, `PERSONAL_CARE`, `SUPPLEMENT`, `ENTERTAINMENT`, `SHOPPING`, `BILLS`, `INCOME`… |
| `is_consumable` | có vào tủ đồ không |
| `default_days_per_unit` | vòng đời chuẩn cho 1 "đơn vị chuẩn" |
| `reference_size`, `size_unit` | vd 400 ml cho dầu gội → 45 ngày |
| `elasticity` | `ESSENTIAL` / `FLEXIBLE` / `DISCRETIONARY` — dùng cho gợi ý cắt giảm |

**products** — "món" của riêng user (để nhận ra mua lặp lại)
| cột | ghi chú |
|---|---|
| `user_id`, `category_id` | |
| `name`, `normalized_name` | normalized = lowercase, bỏ dấu, bỏ ký tự thừa; unique (`user_id`, `normalized_name`) |
| `size_value`, `size_unit` | |
| `cycle_days` | chu kỳ hiện dùng |
| `cycle_source` | `DEFAULT` / `LEARNED` |
| `observation_count` | số khoảng thời gian đã quan sát |
| `last_unit_price` | |

**receipts** — `user_id`, `image_path`, `status (PENDING/PARSED/CONFIRMED/FAILED)`, `merchant`, `purchased_on`, `total_amount`, `ai_raw_json (JSONB)`

**transactions** — `user_id`, `type (INCOME/EXPENSE)`, `amount`, `occurred_on`, `category_id`, `description`, `source (MANUAL/CSV/RECEIPT/BILL)`, `receipt_id (nullable)`

**inventory_items** — 1 dòng = 1 lần mua 1 món
| cột | ghi chú |
|---|---|
| `user_id`, `product_id`, `transaction_id` | |
| `purchased_on`, `quantity`, `unit_price` | |
| `expiry_date (nullable)` | |
| `predicted_runout_on` | = purchased_on + cycle_days × quantity |
| `status` | `ACTIVE` / `USED_UP` / `EXPIRED` / `DISCARDED` |
| `finished_on (nullable)` | |

**recurring_bills** — `user_id`, `name`, `amount`, `day_of_month`, `category_id`, `active`

**budgets** — `user_id`, `category_id`, `month (DATE, ngày 1)`, `limit_amount`; unique (user, category, month)

**savings_goals** — `user_id`, `name`, `target_amount`, `start_month`, `months`, `status (ACTIVE/DONE/CANCELLED)`, `current_version`

**savings_plan_months** — snapshot kế hoạch theo phiên bản
| cột | ghi chú |
|---|---|
| `goal_id`, `version`, `month` | unique (goal, version, month) |
| `income_fc`, `fixed_fc`, `living_fc`, `reorder_fc` | các thành phần dự phóng |
| `capacity` | khả năng tiết kiệm |
| `planned_amount` | số phải tiết kiệm tháng đó |
| `actual_amount (nullable)` | thực tế sau khi chốt tháng |
| `reorder_items (JSONB)` | danh sách món dự kiến mua lại trong tháng (để giải thích) |
| `ai_explanation (TEXT)` | cache lời giải thích |

**savings_plan_versions** — `goal_id`, `version`, `reason (INITIAL/MONTH_CLOSED/OVERSPEND/MANUAL)`, `note`

**notifications** — `user_id`, `type (RUNOUT_SOON/EXPIRY_SOON/EXPIRED/BILL_DUE/BUDGET_OVER/PLAN_REBALANCED)`, `title`, `body`, `ref_type`, `ref_id`, `dedupe_key (unique)`, `read_at`

---

## 6. Thuật toán

### 6.1 Vòng đời lần mua đầu (mặc định theo danh mục)
```
cycle_days = round(default_days_per_unit × size_value / reference_size)
```
Nếu không có dung tích → dùng `default_days_per_unit`. AI có thể đề xuất `cycle_days` khi đọc hóa đơn; backend **kẹp** đề xuất AI trong `[0.5×, 2×]` giá trị mặc định danh mục.

### 6.2 Học chu kỳ từ lần mua thứ 2 (EWMA)
Khi lưu một lần mua mới của `product` đã có lần mua trước:
```
observed = (ngày mua mới − ngày mua trước) / quantity_lần_trước
nếu observed ∉ [0.3 × cycle, 3 × cycle] → bỏ qua (ngoại lai: mua dự trữ, quên ghi…)
α = 0.5
cycle_new = round(α × observed + (1 − α) × cycle_old)
cycle_source = LEARNED; observation_count += 1
```
Đồng thời món cũ đang `ACTIVE` chuyển `USED_UP` với `finished_on = ngày mua mới` (trừ khi người dùng giữ lại). Bấm "Đã dùng hết" thủ công cũng tạo 1 quan sát tương tự.

### 6.3 Job hằng ngày (cron 06:00 + chạy theo từng ngày khi tua thời gian)
Với mỗi user, ngày `d`:
1. `ACTIVE` có `predicted_runout_on − d ≤ 5` → `RUNOUT_SOON`
2. `expiry_date − d ≤ 7` → `EXPIRY_SOON`; `expiry_date < d` → `status=EXPIRED` + `EXPIRED`
3. `recurring_bills` đến hạn trong 3 ngày → `BILL_DUE`
4. Ngày 1 của tháng → **chốt tháng trước** (6.6)

`dedupe_key = type:ref_id:mốc` để chạy lại không sinh trùng.

### 6.4 Dự phóng chi tái mua theo tháng
Cho mỗi product có món `ACTIVE` (hoặc đã mua ≥ 1 lần), trong khoảng kế hoạch:
```
next = min(predicted_runout_on, expiry_date)
while next ≤ cuối kỳ:
    reorder[tháng(next)] += last_unit_price
    next += cycle_days
```
Kết quả: `reorder_fc[m]` + danh sách món của từng tháng (lưu JSONB để giải thích).

### 6.5 Phân bổ tiết kiệm bất đồng bộ ("đệm đều")
Với tháng `m = 1..N`:
```
income_fc[m] = thu nhập trung bình 3 tháng gần nhất
fixed_fc[m]  = tổng recurring_bills
living_fc[m] = trung bình chi KHÔNG thuộc tủ đồ/khoản cố định 3 tháng gần nhất
reorder_fc[m] = mục 6.4
buffer[m]    = 5% income_fc[m]
capacity[m]  = income − fixed − living − reorder − buffer   (≥ 0)
```
- Nếu `Σcapacity < G` → **không khả thi**: báo thiếu bao nhiêu, đưa (a) gợi ý cắt giảm 6.7, (b) số tháng tối thiểu cần để đạt.
- Ngược lại, chia sao cho **mọi tháng chừa cùng một khoản đệm λ** (water-filling):
```
λ = (Σcapacity − G) / N
planned[m] = capacity[m] − λ
nếu có planned[m] < 0 → planned[m] = 0, loại tháng đó, tính lại λ cho các tháng còn lại
```
- Làm tròn xuống bội 10.000đ, phần dư dồn vào tháng có capacity lớn nhất → **Σplanned = G tuyệt đối**.

Ý nghĩa để giải thích: tháng nào nhiều đồ đến kỳ mua lại thì capacity thấp → tiết kiệm ít; tháng nhẹ gánh nhiều hơn; tháng nào cũng còn cùng một mức "tiền thở" λ.

### 6.6 Tái cân bằng
Kích hoạt khi: chốt tháng (ngày 1), hoặc chi thực tế trong tháng vượt `capacity` dự kiến.
```
saved_so_far = Σ actual_amount các tháng đã chốt
actual tháng = thu thực − chi thực của tháng (kẹp ≥ 0)
G' = G − saved_so_far, chạy lại 6.4 + 6.5 cho các tháng còn lại với dữ liệu mới
→ tạo version mới (reason = MONTH_CLOSED/OVERSPEND) + thông báo PLAN_REBALANCED
```
UI so sánh v(n) với v(n−1): tháng nào bị cộng thêm bao nhiêu.

### 6.7 Gợi ý cắt giảm
Xếp hạng chi 3 tháng gần nhất theo danh mục có `elasticity = DISCRETIONARY` rồi `FLEXIBLE`; với món tủ đồ thuộc nhóm co giãn: đề xuất **giãn chu kỳ 20%** → tính số tiền tiết kiệm trong kỳ. Thuật toán ra con số, AI viết câu gợi ý.

### 6.8 Kiểm tra trước khi mua
Input: tên món, giá, danh mục (AI đoán nếu thiếu).
| Kiểm tra | Luật |
|---|---|
| Trùng đồ | Có món `ACTIVE` cùng product (hoặc cùng danh mục + tên gần giống) còn > 20% vòng đời → cảnh báo, ghi "còn ~x ngày" |
| Ngân sách | `chi tháng của danh mục + giá > limit` → vượt bao nhiêu |
| Khoản sắp trả | `số dư − giá < tổng bill 7 ngày tới` → rủi ro thanh khoản |
| Mục tiêu | `overflow = max(0, giá − đệm còn lại của tháng)`; `trễ_ngày = ceil(overflow / (planned tháng này / 30))` |

Backend trả về **facts JSON đã tính sẵn** → AI chỉ viết 2–4 câu tư vấn từ facts đó (cấm thêm số mới; backend kiểm tra mọi số trong câu trả lời phải có trong facts, nếu không thì dùng template dự phòng).

---

## 7. AI — điểm dùng & hợp đồng

| Điểm | Input | Output (JSON schema) | Dự phòng khi AI lỗi |
|---|---|---|---|
| Đọc hóa đơn / ảnh đơn hàng | ảnh | `{merchant, purchased_on, total, items:[{name, normalized_name, category_code, quantity, unit_price, size_value, size_unit, expiry_date?, suggested_cycle_days?}]}` | Màn hình review trống để nhập tay |
| Chuẩn hóa dòng CSV/nhập tay | tên món | `{normalized_name, category_code, size_value?, size_unit?}` | Danh mục "Khác" |
| Giải thích tháng kế hoạch | facts tháng | đoạn văn ≤ 80 từ | Template câu cố định |
| Tư vấn trước khi mua | facts 6.8 | đoạn văn ≤ 80 từ | Template |
| Gợi ý cắt giảm | facts 6.7 | danh sách câu | Template |

- Gọi AI **chỉ từ backend** (key không lộ ra FE). Có timeout + cache theo hash input.
- Ảnh demo chuẩn bị sẵn 3–4 hóa đơn để đảm bảo đọc đúng khi trình diễn.

## 8. API (REST, prefix `/api`)

```
POST /auth/register | /auth/login | /auth/demo
GET  /dashboard
POST /receipts (multipart) → parse;  GET /receipts/{id};  POST /receipts/{id}/confirm
POST /imports/csv (multipart) → preview;  POST /imports/csv/confirm
GET|POST /transactions;  GET|POST|PUT|DELETE /recurring-bills;  GET|PUT /budgets
GET  /inventory;  GET /inventory/products/{id};  POST /inventory/{id}/finish | /discard
GET|POST /savings-goals;  GET /savings-goals/{id}/plan?version=;  POST /savings-goals/{id}/rebalance
GET  /savings-goals/{id}/months/{month}/explanation;  GET /savings-goals/{id}/cut-suggestions
POST /purchase-check
GET  /notifications;  POST /notifications/{id}/read
POST /demo/time-travel {days};  POST /demo/reset
```

## 9. Dữ liệu demo

**Persona:** Linh, 24 tuổi, nhân viên văn phòng, lương 15.000.000đ/tháng, dữ liệu từ **08/2026 → 11/2026**.

- Khoản cố định: thuê nhà 3.500.000 (ngày 5), điện nước 600.000 (ngày 10), điện thoại 150.000 (ngày 15), gym 400.000 (ngày 1).
- Tủ đồ (đã mua ≥ 2 lần để có chu kỳ học được): dầu gội 650ml (~50 ngày), sữa rửa mặt (~60), kem chống nắng (~45), nước giặt 3.6kg (~35), vitamin tổng hợp (~60), cà phê hạt (~20), **nước hoa 100ml 2.400.000đ (~150 ngày)**, serum 900.000đ (~75).
- Cố ý để **tháng 02/2027** trùng: nước hoa + serum + kem chống nắng + vitamin hết cùng lúc (cộng Tết) → tháng "nặng".
- Đây là **dự phóng chi mua lại** trong kế hoạch, không phải giao dịch mua thật được tự tạo khi tua ngày. Muốn kiểm tra kịch bản chi vượt hoặc mua sắm Tết, nhập khoản chi riêng hoặc lưu hóa đơn trong buổi demo.
- Mục tiêu: **30.000.000đ trong 6 tháng (12/2026 → 05/2027)**.
- Ngân sách: Ăn vặt 800.000, Mua sắm 1.500.000.

## 10. Kịch bản demo (~5 phút)

1. **Đăng nhập demo** → Tổng quan: số dư, 2 món sắp hết, tiền nhà sắp đến hạn.
2. **Chụp hóa đơn siêu thị** (ảnh mẫu) → AI bóc 6 món, gợi ý "dầu gội này khớp món bạn đã có" → Lưu → chu kỳ dầu gội cập nhật từ 50 → 47 ngày (*đã học từ 3 lần mua*).
3. **Tủ đồ** → mở nước hoa: timeline mua, dự kiến hết 02/2027.
4. **Kế hoạch tiết kiệm** → biểu đồ dự phóng tháng 02/2027 thấp vì nhiều món đến kỳ mua lại; mở tháng 2 để xem chi tiết. AI diễn giải từ số thuật toán đã tính; khi AI không sẵn sàng, UI dùng câu mẫu.
5. **Kiểm tra trước khi mua**: "Kem chống nắng 450.000đ" → xem cảnh báo trùng món, khoản sắp trả và tác động mục tiêu theo dữ liệu lúc kiểm tra; bấm **Để sau** để không ghi giao dịch. Muốn mồi cache AI, chạy thử sau bước lưu hóa đơn với cùng đầu vào; không giả định cache luôn trúng hoặc phản hồi 0 ms.
6. **Nhập chi Mua sắm 10.000.000đ rồi tua +30 ngày** từ 02/12/2026 → 01/01/2027. Tài khoản demo tự thêm lương còn thiếu, khoản cố định và chi thường ngày; không nhập lương tháng 12 lần nữa. Tháng 12 được chốt theo **toàn bộ** thu chi thực tế, kế hoạch tái cân bằng và thông báo xuất hiện. Đọc tiến độ, phiên bản và gợi ý cắt giảm theo kết quả màn hình, không dùng số từ kịch bản trước khi có dữ liệu tự tạo.
7. *(tùy chọn)* Màn hình chi phí mỗi ngày dùng → slide roadmap.

## 11. Kế hoạch 7 ngày

| Ngày | Việc |
|---|---|
| 27/11 | Chốt spec · dựng sườn monorepo, Docker Compose, Flyway V1, auth JWT, layout FE |
| 28/11 | Giao dịch, khoản cố định, ngân sách, nhập tay, tủ đồ + 6.1/6.2 |
| 29/11 | Upload ảnh + AI đọc hóa đơn + màn hình review · CSV import |
| 30/11 | Job hằng ngày, thông báo, đồng hồ ảo + tua thời gian |
| 01/12 | Dự phóng tái mua + phân bổ tiết kiệm + biểu đồ + tái cân bằng |
| 02/12 | Kiểm tra trước khi mua + lời AI · seed dữ liệu demo · (tùy chọn S9) |
| 03/12 | Deploy VPS, chạy thử kịch bản, sửa lỗi, quay video, nộp |

## 12. Cấu trúc repo (xem trước — dựng sau khi chốt spec)

```
momo-shopping-assistant/
├─ docker-compose.yml          # postgres + backend + frontend
├─ docker-compose.dev.yml      # chỉ postgres (chạy app local)
├─ .env.example
├─ docs/                       # spec, ADR, ảnh hóa đơn mẫu
├─ backend/                    # Spring Boot, package-by-feature
│  ├─ Dockerfile
│  └─ src/main/java/.../
│     ├─ common/               # AppClock, Money, exception, config, security
│     ├─ auth/  user/
│     ├─ transaction/  bill/  budget/
│     ├─ ingestion/            # receipt, csv
│     ├─ inventory/            # product, item, lifecycle
│     ├─ savings/              # forecast, allocator, rebalance
│     ├─ advisor/              # purchase-check, ai explanation
│     ├─ notification/  scheduler/  demo/
│     └─ ai/                   # client Gemini, prompt, schema
│     └─ resources/db/migration/   # Flyway V1__init.sql, V2__seed_categories.sql
└─ frontend/                   # Next.js App Router
   ├─ Dockerfile
   └─ src/
      ├─ app/(auth)/  app/(main)/dashboard|add|inventory|savings|check|money|notifications
      ├─ components/  features/<module>/   # api hooks + component theo module
      └─ lib/          # api client, format tiền VND, date
```
Mỗi feature backend chia `controller / service / repository / dto / domain`; thuật toán (6.2, 6.4, 6.5, 6.8) là **lớp thuần Java không phụ thuộc Spring** để viết unit test dễ.

## 13. Câu hỏi cần chốt

1. ~~Nhà cung cấp AI~~ → **Đã chốt: Google Gemini.**
2. Có cần đăng ký tài khoản thật, hay chỉ cần tài khoản demo + đăng nhập đơn giản?
3. Giao diện: web responsive là đủ, hay cần trông như app mobile (khung điện thoại)?
4. Có làm màn hình S9 (chi phí mỗi ngày dùng) không?
5. Nơi deploy: VPS riêng hay dịch vụ khác (Railway/Render/Fly)?
