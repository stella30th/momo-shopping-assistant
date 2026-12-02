# momo-shopping-assistant

Trợ lý tài chính cá nhân theo vòng đời đồ dùng: đọc hóa đơn bằng AI → tủ đồ → dự phóng tái mua → kế hoạch tiết kiệm bất đồng bộ theo tháng → cảnh báo trước khi mua.

Đặc tả MVP: [docs/MVP_SPEC.md](docs/MVP_SPEC.md)

## Stack

| Thư mục | Công nghệ |
|---|---|
| `frontend/` | Next.js 15 (App Router, TypeScript), Tailwind 4, TanStack Query, Recharts |
| `backend/` | Java 21, Spring Boot 4, Spring Security (JWT HS256), JPA, Flyway |
| DB | PostgreSQL 16 |

## Chạy toàn bộ bằng Docker

```bash
cp .env.example .env   # điền JWT_SECRET (>= 32 ký tự) và GEMINI_API_KEY, GEMINI_MODEL
docker compose up --build
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8080 (health: `/actuator/health`)

## Chạy local để dev

```bash
docker compose -f docker-compose.dev.yml up -d   # chỉ Postgres
cd backend && ./mvnw spring-boot:run              # :8080
cd frontend && npm install && npm run dev         # :3000
```

## Cấu trúc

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
  app/(auth)/login        app/(main)/<màn hình>
  components/  features/<module>/  lib/
```

Quy ước:
- Tiền là số nguyên VND (`BIGINT`/`long`), không dùng số thực.
- Không gọi `LocalDate.now()` trong service — dùng `AppClock.today(userId)` để nút tua thời gian hoạt động.
- Chỉ module `ai/` được gọi nhà cung cấp AI; AI không tự tạo con số tiền.

## Dữ liệu demo

Bấm **"Vào tài khoản demo"** ở màn hình đăng nhập: backend xóa dữ liệu của tài khoản demo rồi nạp lại nhân vật mẫu Linh (08–11/2026, ngày ứng dụng đặt ở 02/12/2026). Máy nào chạy `docker compose up` cũng ra đúng một bộ số liệu, không cần nhập tay.

- Dữ liệu đầu vào là 4 file CSV trong `backend/src/main/resources/demo/` (bản sao của `docs/samples/persona/`; sửa cả hai nơi nếu đổi persona).
- Chỉ nạp **đầu vào** (giao dịch, lịch sử mua, khoản cố định, ngân sách). Chu kỳ học được, ngày hết dự kiến, thông báo và kế hoạch tiết kiệm do chính các thuật toán tính ra.
- Trên thanh trên cùng, tài khoản demo có nhãn **Dữ liệu mẫu**, nút **Nạp lại dữ liệu mẫu** (quay hỏng thì nạp lại) và nút **Về ngày gốc** (đưa ngày ảo về 02/12/2026).
- Tài khoản thật không bị ảnh hưởng: đăng ký mới luôn bắt đầu từ trống, và `POST /api/demo/reset` trả 403 với tài khoản không phải demo.
- Muốn nhiều người dùng chung một tài khoản demo mà không bị reset khi người khác đăng nhập, đặt `DEMO_RESET_ON_LOGIN=false`.
