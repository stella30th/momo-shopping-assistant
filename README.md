# momo-shopping-assistant

> **MoMo Tech Contest 2026** · Đội: **WENEEDJOB**

Trợ lý tài chính cá nhân theo **vòng đời đồ dùng**: đọc hóa đơn bằng AI → tủ đồ → dự phóng tái mua → kế hoạch tiết kiệm bất đồng bộ theo tháng → cảnh báo trước khi mua.

Vấn đề: lương và chi tiêu hằng ngày thì ổn định, nhưng mỹ phẩm, nước hoa, thực phẩm bổ sung… hết cùng lúc khiến người dùng hụt tiền mà không lường trước. Ứng dụng biết món nào sắp hết, ước tính ngày mua lại, rồi chia kế hoạch tiết kiệm **không đều** giữa các tháng để tháng nào "nặng" thì tiết kiệm ít đi, tháng nào "nhẹ" thì gánh bù, và tổng vẫn đúng mục tiêu.

---

## 1. Sản phẩm chạy thử (dành cho Ban Giám khảo)

| Mục | Giá trị |
|---|---|
| Link sản phẩm | https://momo-assistant-system.vercel.app |
| Tài khoản dùng thử | Bấm nút **"Vào tài khoản demo"** ở màn hình đăng nhập, không cần mật khẩu. Hệ thống tự nạp nhân vật mẫu *Linh* (dữ liệu 08–11/2026, ngày ứng dụng đặt ở 02/12/2026). |
| Nếu muốn dùng tài khoản riêng | Ở màn hình đăng nhập, chọn **"Tạo tài khoản"** rồi nhập họ tên, email và mật khẩu. Có thể nhập số dư hiện có làm số dư đầu kỳ; bỏ trống thì bắt đầu từ 0. Đăng ký xong sẽ vào ứng dụng. Các lần sau đăng nhập bằng email/mật khẩu đã tạo. |
| Thời hạn duy trì | Sản phẩm sẽ được giữ hoạt động đến hết ngày Techday (11/12/2026).|


---

## 2. Tính năng chính

- **Đọc hóa đơn bằng AI** (Gemini): chụp/tải ảnh hóa đơn siêu thị, sàn TMĐT, hóa đơn GTGT → tách từng món, giá, ngày; người dùng xác nhận rồi lưu.
- **Nhập sao kê CSV** (ví MoMo, ngân hàng): tự đoán cột, khử trùng lặp, AI phân loại giao dịch.
- **Tủ đồ & vòng đời**: mỗi món có chu kỳ dùng, ngày hết dự kiến; hệ thống **học chu kỳ** từ các lần mua thực tế.
- **Dự phóng tái mua & kế hoạch tiết kiệm**: chia mục tiêu theo tháng, tránh các tháng nhiều món cùng hết; tự **cân bằng lại** khi chi vượt; so sánh các phiên bản kế hoạch; gợi ý cắt giảm khi kế hoạch không còn đạt được.
- **Kiểm tra trước khi mua**: cảnh báo trùng đồ đang còn, tác động tới mục tiêu (trễ bao nhiêu ngày), kèm lời khuyên AI.
- **Thu chi, ngân sách, khoản cố định, thông báo**, và nút **tua thời gian** (+30 ngày) để demo.

Nguyên tắc: **AI không tự tạo con số tiền.** Mọi số liệu do thuật toán trong backend tính; AI chỉ đọc ảnh, phân loại và diễn giải bằng lời. Có lớp `NumberGuard` chặn lời giải thích chứa số lạ.

---

## 3. Công nghệ sử dụng

| Thư mục | Công nghệ |
|---|---|
| `frontend/` | Next.js 16 (App Router, TypeScript), React 19, Tailwind CSS 4, TanStack Query 5, Recharts 3; test bằng Vitest + Testing Library |
| `backend/` | Java 21, Spring Boot 4.2, Spring Security (JWT HS256), Spring Data JPA, Flyway, Lombok |
| DB | PostgreSQL 16 |
| AI | Google Gemini (Gemini API / AI Studio), chỉ gọi từ backend (module `ai/`) |
| Hạ tầng | Docker / Docker Compose; GitHub Actions; frontend triển khai trên Vercel, backend triển khai trên AWS EC2 (SSM), cơ sở dữ liệu PostgreSQL trên Supabase, sao lưu hằng ngày lên AWS S3 |


---

## 4. Cách chạy

### Yêu cầu
- Docker + Docker Compose (cách nhanh nhất), hoặc JDK 21 + Node.js 22 để chạy tách rời.
- 1 khóa Gemini API: lấy tại https://aistudio.google.com/ (miễn phí hạn mức thấp).

### Chạy toàn bộ bằng Docker

```bash
cp .env.example .env   # điền JWT_SECRET (>= 32 ký tự) và GEMINI_API_KEY, GEMINI_MODEL
docker compose up --build
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8080 (health: `/actuator/health`)
- Mở frontend, bấm **"Vào tài khoản demo"** hoặc **"Tạo tài khoản"** để dùng tài khoản riêng.

### Chạy local để dev

```bash
docker compose -f docker-compose.dev.yml up -d   # chỉ Postgres
cd backend && ./mvnw spring-boot:run              # :8080
cd frontend && npm install && npm run dev         # :3000
```

### Biến môi trường quan trọng (xem `.env.example`)

| Biến | Ý nghĩa |
|---|---|
| `JWT_SECRET` | Khóa ký JWT, tối thiểu 32 byte |
| `GEMINI_API_KEY` | Khóa Gemini, chỉ backend dùng, không lộ ra trình duyệt |
| `GEMINI_MODEL`, `GEMINI_FALLBACK_MODELS` | Model chính và danh sách model dự phòng khi quá tải (503/429) |
| `PUBLIC_API_URL`, `FRONTEND_URL` | Địa chỉ backend (nhúng vào bản build frontend) và origin cho CORS |
| `DEMO_RESET_ON_LOGIN` | `false` nếu nhiều người dùng chung 1 tài khoản demo mà không muốn reset mỗi lần đăng nhập |

### Chạy test

```bash
cd backend && ./mvnw test
cd frontend && npm test
```

---

## 5. Dữ liệu demo

Bấm **"Vào tài khoản demo"**: backend xóa dữ liệu của tài khoản demo rồi nạp lại nhân vật mẫu **Linh** (08–11/2026, ngày ứng dụng đặt ở 02/12/2026). Máy nào chạy `docker compose up` cũng ra đúng một bộ số liệu.

- Đầu vào là 4 file CSV trong `backend/src/main/resources/demo/` (bản sao của `docs/samples/persona/`; sửa cả hai nơi nếu đổi persona).
- Chỉ nạp **đầu vào** (giao dịch, lịch sử mua, khoản cố định, ngân sách). Chu kỳ học được, ngày hết dự kiến, thông báo và kế hoạch tiết kiệm do chính các thuật toán tính ra.
- Tài khoản demo có nhãn **Dữ liệu mẫu**, nút **Nạp lại dữ liệu mẫu** và nút **Về ngày gốc**.
- Khi tài khoản demo tua ngày (+1 / +7 / +30), các ngày bị bỏ qua được tự điền lương, khoản cố định đến hạn và chi tiêu hằng ngày theo nhịp chi của Linh, để kế hoạch tiết kiệm chốt tháng được. Tua lại cùng khoảng ngày không tạo bản ghi trùng. Không tự tạo hóa đơn hay mặt hàng. Mỗi ngày được xử lý trọn gói (giao dịch, job hằng ngày, rồi mới dời ngày ảo), nên tua lỗi giữa chừng thì ngày ảo dừng ở ngày cuối thành công và lần tua sau làm tiếp. Khoản cố định thêm sau ngày đến hạn của tháng hiện tại chỉ bắt đầu từ kỳ kế tiếp (cột `last_settled_month`, migration V4).
- Tài khoản riêng mới không có giao dịch, tủ đồ hay kế hoạch mẫu; số dư đầu kỳ là số người dùng nhập khi đăng ký (mặc định 0). `POST /api/demo/reset` trả 403 với tài khoản không phải demo.

---

## 6. Khai báo dữ liệu (theo Điều 12 Thể lệ)

Bản chạy tại link sản phẩm lưu dữ liệu ứng dụng trong PostgreSQL do Supabase cung cấp; bản Docker local dùng PostgreSQL riêng. Supabase là hạ tầng lưu trữ, không phải nguồn của bộ dữ liệu demo. Bộ dữ liệu demo được tạo từ các file CSV của đội và nạp qua backend vào tài khoản demo trên từng môi trường.

| Dữ liệu | Nguồn | Phạm vi sử dụng | Căn cứ được phép dùng |
|---|---|---|---|
| Persona *Nguyễn Phương Linh* và 4 CSV demo (`docs/samples/persona/`, `backend/src/main/resources/demo/`) | **Do đội tự tạo** (dữ liệu giả lập) | Nạp vào tài khoản demo | Dữ liệu tổng hợp, không chứa thông tin người thật |
| Sao kê mẫu `docs/samples/csv/synthetic_bank_statement.csv` | Tự tạo (synthetic) | Thử chức năng nhập CSV | Dữ liệu tổng hợp |
| `docs/samples/csv/sample_momo_transaction_history.csv`, `sample_MB_transaction_history.csv` | Sao kê xuất từ ví MoMo và tài khoản ngân hàng MB của một thành viên trong đội | Thử chức năng nhập CSV | Đã **ẩn danh hóa** (xóa số tài khoản và tên người), chủ dữ liệu là thành viên đội và đồng ý sử dụng |
| Ảnh hóa đơn mẫu `docs/samples/receipts/` (Shopee, TikTok, siêu thị, GTGT, `synthetic_coopmart*.jpg`) | Các file `synthetic_*` do đội tự tạo. Các ảnh còn lại (đơn Shopee/TikTok Shop, hóa đơn siêu thị và cửa hàng tiện lợi, hóa đơn GTGT/xuất kho) là hóa đơn của chính thành viên đội, gồm cả ảnh khó đọc (nhòe, nghiêng) để thử độ bền | Chỉ để thử chức năng đọc hóa đơn | Đã **ẩn danh hóa**: che tên, số điện thoại, số thẻ; thành viên đội đồng ý sử dụng |
| Ảnh hóa đơn/sao kê do người dùng tải lên khi chạy | Người dùng cuối | Gửi tới Gemini API để bóc tách, lưu trong DB và thư mục upload của backend | Do chính người dùng chủ động tải lên.|
| Bảng chu kỳ dùng mặc định của danh mục sản phẩm (Flyway seed `db/migration/`) | Do đội tự ước lượng | Khởi tạo chu kỳ trước khi học được từ dữ liệu | Số liệu ước lượng của đội, không lấy từ dữ liệu cá nhân |

Không sử dụng dữ liệu nội bộ do MoMo hay doanh nghiệp khác cung cấp. Các sao kê và hóa đơn mẫu của thành viên được khai báo riêng ở bảng trên.

---

## 7. Tài sản có sẵn, thư viện mã nguồn mở và công cụ AI

### 7.1 Tài sản có sẵn (Điều 12 và Điều 28 Thể lệ)
Repo bắt đầu từ commit đầu tiên ngày **25/11/2026**, sau khi đề thi công bố (20/11/2026). Không có sản phẩm nào được phát triển trước cuộc thi cho chính bài toán này.

- Khung dự án sinh từ **Spring Initializr** (backend) và **create-next-app** (frontend).
- Không dùng template, UI kit, ảnh hay mã nguồn nào khác có sẵn ngoài các thư viện mã nguồn mở ở mục 7.2.

### 7.2 Thư viện mã nguồn mở chính

| Thư viện | Dùng cho | Giấy phép |
|---|---|---|
| Spring Boot 4.2 (Web MVC, Data JPA, Security, OAuth2 Resource Server, Validation, Actuator) | Backend | Apache-2.0 |
| Flyway (+ `flyway-database-postgresql`) | Migration CSDL | Apache-2.0 |
| PostgreSQL JDBC driver | Kết nối DB | BSD-2-Clause |
| Project Lombok | Giảm code lặp | MIT |
| Next.js, React | Frontend | MIT |
| Tailwind CSS 4 | Giao diện | MIT |
| TanStack Query | Gọi API / cache | MIT |
| Recharts | Biểu đồ | MIT |
| clsx | Ghép class | MIT |
| Vitest, Testing Library, jsdom | Kiểm thử frontend | MIT |
| Font **Be Vietnam Pro** (qua `next/font/google`) | Phông chữ | SIL OFL 1.1 |
| PostgreSQL 16 | CSDL | PostgreSQL License |

Danh sách đầy đủ và phiên bản cụ thể: [`backend/pom.xml`](backend/pom.xml), [`frontend/package.json`](frontend/package.json).

### 7.3 Dịch vụ AI chạy trong sản phẩm
- **Google Gemini API**: đọc ảnh hóa đơn, phân loại giao dịch, viết lời giải thích/lời khuyên. Model cấu hình qua `GEMINI_MODEL` (hiện ghi trong `.env.example`: `gemini-3.5-flash-lite`, dự phòng `gemini-3.8-flash`, `gemini-3.5-flash`). 

### 7.4 Công cụ AI dùng khi phát triển
- **Claude Code (Anthropic)**: hỗ trợ viết/refactor code, test và tài liệu.
- **Codex (OpenAI)**: hỗ trợ viết code và kiểm thử.
- **Antigravity (Google)**: hỗ trợ viết code trong IDE.
- **CodeRabbit**: AI review code trên pull request.
- Mã do AI sinh ra đều được thành viên đọc lại, chạy thử và kiểm thử trước khi đưa vào repo.

---

## 8. Cấu trúc mã nguồn

```
backend/src/main/java/com/momoassistant/
  common/        config, security (JWT), AppClock (đồng hồ ảo), Vnd (tiền), web (lỗi)
  auth/ user/    đăng ký, đăng nhập, tài khoản demo, /api/me
  category/ transaction/ bill/ budget/
  ingestion/     ảnh hóa đơn + AI, CSV
  inventory/     tủ đồ, vòng đời, học chu kỳ
  savings/       dự phóng tái mua, phân bổ tiết kiệm, tái cân bằng
  advisor/       kiểm tra trước khi mua, lời giải thích AI
  notification/ scheduler/ demo/ ai/
backend/src/main/resources/db/migration/   Flyway

frontend/src/
  app/(auth)/login|register   app/(main)/<màn hình>
  components/  features/<module>/  lib/
```

Quy ước:
- Tiền là số nguyên VND (`BIGINT`/`long`), không dùng số thực.
- Không gọi `LocalDate.now()` trong service, dùng `AppClock.today(userId)` để nút tua thời gian hoạt động.
- Chỉ module `ai/` được gọi nhà cung cấp AI; AI không tự tạo con số tiền.

---

## 9. Thành viên

| Họ tên | Vai trò | MSSV / Trường |
|---|---|---|
| **Hồ Lê Thiên An** (Trưởng nhóm) | Đặc tả MVP, dựng monorepo, backend và giao diện, tích hợp Gemini (đọc hóa đơn, lời khuyên), dự phóng tái mua và kế hoạch tiết kiệm, kịch bản demo, slide, rà soát và nộp bài | SE201566 · Đại học FPT |
| **Nguyễn Xuân Tân** | Kiểm thử (thu chi, nhập tay, tủ đồ), chuẩn bị ảnh hóa đơn và CSV mẫu, soạn dữ liệu persona demo, đối chiếu số liệu kế hoạch tiết kiệm, chạy thử kịch bản demo, quay và dựng video | SE201466 · Đại học FPT |
| **Nguyễn Huy Phong** | Hạ tầng và triển khai: máy chủ AWS EC2, Docker, domain/HTTPS, CI/CD (GitHub Actions), sao lưu DB hằng ngày, theo dõi hạn mức Gemini, deploy bản chính thức | SE201436 · Đại học FPT |

