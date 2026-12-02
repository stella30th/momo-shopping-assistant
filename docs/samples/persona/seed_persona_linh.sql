-- =============================================================================
-- Seed Data: Persona Nguyễn Phương Linh (Demo chuẩn theo PERSONA_LINH.md)
-- Tương thích: PostgreSQL 15+ / Supabase (schema V1__init.sql .. V3__notification_date.sql)
-- =============================================================================
-- Tài khoản demo:
--   Email         : demo@momo.local  (khớp app.demo.email mặc định trên backend)
--   Mật khẩu      : Demo@123456      (hoặc bấm nút "Dùng thử tài khoản Demo")
--   simulated_today: 2026-12-02
--   Số dư đầu kỳ  : 1.850.000đ (01/08/2026) -> Số dư cuối kỳ: 24.190.000đ (30/11/2026)
-- =============================================================================
-- Script chạy idempotent: xóa dữ liệu cũ của demo@momo.local (nếu có) rồi nạp mới.
-- Yêu cầu: đã chạy Flyway migration V1__init.sql, V2__seed_categories.sql, V3__notification_date.sql.
-- =============================================================================

BEGIN;

DO $$
DECLARE
    v_user_id BIGINT;
    v_goal_id BIGINT;
    -- Category IDs (tra cứu theo code từ V2__seed_categories.sql)
    v_cat_beverage BIGINT;
    v_cat_bills BIGINT;
    v_cat_entertainment BIGINT;
    v_cat_food BIGINT;
    v_cat_health BIGINT;
    v_cat_household BIGINT;
    v_cat_housing BIGINT;
    v_cat_income BIGINT;
    v_cat_perfume BIGINT;
    v_cat_personal_care BIGINT;
    v_cat_shopping BIGINT;
    v_cat_skincare BIGINT;
    v_cat_snack BIGINT;
    v_cat_supplement BIGINT;
    v_cat_transport BIGINT;
    -- Product IDs (8 sản phẩm chủ lực trong tủ đồ)
    v_prod_01 BIGINT;
    v_prod_02 BIGINT;
    v_prod_03 BIGINT;
    v_prod_04 BIGINT;
    v_prod_05 BIGINT;
    v_prod_06 BIGINT;
    v_prod_07 BIGINT;
    v_prod_08 BIGINT;
    -- Transaction IDs cho 22 lượt mua tủ đồ trong kỳ sao kê 08/2026 -> 11/2026
    v_tx_10 BIGINT;
    v_tx_11 BIGINT;
    v_tx_12 BIGINT;
    v_tx_22 BIGINT;
    v_tx_27 BIGINT;
    v_tx_33 BIGINT;
    v_tx_43 BIGINT;
    v_tx_48 BIGINT;
    v_tx_51 BIGINT;
    v_tx_52 BIGINT;
    v_tx_59 BIGINT;
    v_tx_65 BIGINT;
    v_tx_76 BIGINT;
    v_tx_85 BIGINT;
    v_tx_86 BIGINT;
    v_tx_87 BIGINT;
    v_tx_103 BIGINT;
    v_tx_107 BIGINT;
    v_tx_111 BIGINT;
    v_tx_121 BIGINT;
    v_tx_120 BIGINT;
    v_tx_123 BIGINT;
    -- Active inventory item IDs & Bill IDs cho thông báo ban đầu tại 2026-12-02
    v_inv_prod_01_active BIGINT;
    v_inv_prod_05_active BIGINT;
    v_bill_02 BIGINT;
BEGIN
    -- -------------------------------------------------------------------------
    -- 0. Tra cứu Category IDs
    -- -------------------------------------------------------------------------
    SELECT id INTO STRICT v_cat_beverage FROM categories WHERE code = 'BEVERAGE';
    SELECT id INTO STRICT v_cat_bills FROM categories WHERE code = 'BILLS';
    SELECT id INTO STRICT v_cat_entertainment FROM categories WHERE code = 'ENTERTAINMENT';
    SELECT id INTO STRICT v_cat_food FROM categories WHERE code = 'FOOD';
    SELECT id INTO STRICT v_cat_health FROM categories WHERE code = 'HEALTH';
    SELECT id INTO STRICT v_cat_household FROM categories WHERE code = 'HOUSEHOLD';
    SELECT id INTO STRICT v_cat_housing FROM categories WHERE code = 'HOUSING';
    SELECT id INTO STRICT v_cat_income FROM categories WHERE code = 'INCOME';
    SELECT id INTO STRICT v_cat_perfume FROM categories WHERE code = 'PERFUME';
    SELECT id INTO STRICT v_cat_personal_care FROM categories WHERE code = 'PERSONAL_CARE';
    SELECT id INTO STRICT v_cat_shopping FROM categories WHERE code = 'SHOPPING';
    SELECT id INTO STRICT v_cat_skincare FROM categories WHERE code = 'SKINCARE';
    SELECT id INTO STRICT v_cat_snack FROM categories WHERE code = 'SNACK';
    SELECT id INTO STRICT v_cat_supplement FROM categories WHERE code = 'SUPPLEMENT';
    SELECT id INTO STRICT v_cat_transport FROM categories WHERE code = 'TRANSPORT';

    -- -------------------------------------------------------------------------
    -- 1. Tạo lại tài khoản Demo: Nguyễn Phương Linh (demo@momo.local)
    -- -------------------------------------------------------------------------
    DELETE FROM users WHERE LOWER(email) = 'demo@momo.local';

    INSERT INTO users (email, password_hash, display_name, opening_balance, simulated_today, is_demo)
    VALUES (
        'demo@momo.local',
        '{bcrypt}$2a$10$rVkFTxzZwMXkKYhXVfFPvu5M0C48kP6ZUyHxF9mEhZxqqeHm7GOg.',
        'Nguyễn Phương Linh',
        1850000,
        DATE '2026-12-02',
        TRUE
    )
    RETURNING id INTO v_user_id;

    -- -------------------------------------------------------------------------
    -- 2. Khoản thanh toán cố định (4 recurring_bills = 4.650.000đ/tháng)
    -- -------------------------------------------------------------------------
    INSERT INTO recurring_bills (user_id, name, amount, day_of_month, category_id, active) VALUES (v_user_id, 'Tập Gym (CitiGym)', 400000, 1, v_cat_health, TRUE);
    INSERT INTO recurring_bills (user_id, name, amount, day_of_month, category_id, active) VALUES (v_user_id, 'Tiền thuê nhà', 3500000, 5, v_cat_housing, TRUE) RETURNING id INTO v_bill_02;
    INSERT INTO recurring_bills (user_id, name, amount, day_of_month, category_id, active) VALUES (v_user_id, 'Tiền điện nước', 600000, 10, v_cat_bills, TRUE);
    INSERT INTO recurring_bills (user_id, name, amount, day_of_month, category_id, active) VALUES (v_user_id, 'Cước điện thoại 5G', 150000, 15, v_cat_bills, TRUE);

    -- -------------------------------------------------------------------------
    -- 3. Ngân sách danh mục (20 dòng: SNACK 800k & SHOPPING 1.5M từ 08/2026 -> 05/2027)
    -- -------------------------------------------------------------------------
    INSERT INTO budgets (user_id, category_id, month, limit_amount) VALUES
        (v_user_id, v_cat_snack, DATE '2026-08-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2026-08-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2026-09-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2026-09-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2026-10-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2026-10-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2026-11-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2026-11-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2026-12-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2026-12-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2027-01-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2027-01-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2027-02-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2027-02-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2027-03-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2027-03-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2027-04-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2027-04-01', 1500000),
        (v_user_id, v_cat_snack, DATE '2027-05-01', 800000),
        (v_user_id, v_cat_shopping, DATE '2027-05-01', 1500000);

    -- -------------------------------------------------------------------------
    -- 4. Danh mục 8 sản phẩm tiêu hao chủ lực (products, cycle_source = LEARNED)
    -- -------------------------------------------------------------------------
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_personal_care, 'Dầu gội TRESemmé Keratin Smooth 650ml', 'dau goi tresemme keratin smooth 650ml', 650, 'ml', 50, 'LEARNED', 1, 175000) RETURNING id INTO v_prod_01;
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_skincare, 'Sữa rửa mặt Simple Refreshing Facial Wash 150ml', 'sua rua mat simple refreshing facial wash 150ml', 150, 'ml', 60, 'LEARNED', 1, 155000) RETURNING id INTO v_prod_02;
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_skincare, 'Kem chống nắng La Roche-Posay Anthelios 50ml', 'kem chong nang la roche posay anthelios 50ml', 50, 'ml', 45, 'LEARNED', 2, 450000) RETURNING id INTO v_prod_03;
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_household, 'Nước giặt Ariel Matic Cửa Trước 3.6kg', 'nuoc giat ariel matic cua truoc 3 6kg', 3.6, 'kg', 35, 'LEARNED', 3, 195000) RETURNING id INTO v_prod_04;
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_supplement, 'Vitamin tổng hợp Blackmores Multivitamins 60 viên', 'vitamin tong hop blackmores multivitamins 60 vien', 60, 'pcs', 60, 'LEARNED', 1, 350000) RETURNING id INTO v_prod_05;
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_beverage, 'Cà phê hạt Arabica Cầu Đất 500g', 'ca phe hat arabica cau dat 500g', 500, 'g', 20, 'LEARNED', 5, 145000) RETURNING id INTO v_prod_06;
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_perfume, 'Nước hoa Chanel Chance Eau Tendre EDP 100ml', 'nuoc hoa chanel chance eau tendre edp 100ml', 100, 'ml', 150, 'LEARNED', 1, 2400000) RETURNING id INTO v_prod_07;
    INSERT INTO products (user_id, category_id, name, normalized_name, size_value, size_unit, cycle_days, cycle_source, observation_count, last_unit_price) VALUES (v_user_id, v_cat_skincare, 'Serum Vichy Mineral 89 Booster 50ml', 'serum vichy mineral 89 booster 50ml', 50, 'ml', 75, 'LEARNED', 1, 900000) RETURNING id INTO v_prod_08;

    -- -------------------------------------------------------------------------
    -- 5. Lịch sử 128 giao dịch (01/08/2026 -> 30/11/2026)
    --    Số dư đầu kỳ 1.850.000đ + Thu 60.000.000đ - Chi 37.660.000đ = 24.190.000đ
    -- -------------------------------------------------------------------------
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'INCOME', 15000000, DATE '2026-08-01', v_cat_income, 'Công ty TNHH Creative Media thanh toán lương tháng 07/2026', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 400000, DATE '2026-08-01', v_cat_health, 'Thanh toán thẻ tập CitiGym định kỳ tháng 08/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 130000, DATE '2026-08-02', v_cat_food, 'Bún đậu mắm tôm Mạc Văn Khoa cuối tuần', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-08-03', v_cat_snack, 'Trà sữa Phúc Long Nguyễn Thị Minh Khai', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-08-04', v_cat_transport, 'Đổ xăng Petrolimex RON95 Quận 3', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-08-04', v_cat_food, 'GrabFood Cơm tấm Phúc Lộc Thọ bữa trưa', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 3500000, DATE '2026-08-05', v_cat_housing, 'Chuyển khoản tiền thuê nhà Quận 3 tháng 08/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 60000, DATE '2026-08-06', v_cat_snack, 'Highlands Coffee Freeze trà xanh', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 95000, DATE '2026-08-07', v_cat_food, 'Phở Hòa Pasteur bữa tối', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 195000, DATE '2026-08-08', v_cat_household, 'Nước giặt Ariel Matic Cửa Trước 3.6kg · Co.opmart Cống Quỳnh', 'RECEIPT') RETURNING id INTO v_tx_10;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 350000, DATE '2026-08-08', v_cat_supplement, 'Vitamin tổng hợp Blackmores Multivitamins 60 viên · Nhà thuốc Long Châu', 'CSV') RETURNING id INTO v_tx_11;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 450000, DATE '2026-08-09', v_cat_skincare, 'Kem chống nắng La Roche-Posay Anthelios 50ml · Hasaki Quận 3', 'CSV') RETURNING id INTO v_tx_12;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 600000, DATE '2026-08-10', v_cat_bills, 'Thanh toán hóa đơn điện nước EVN HCMC & SAWACO tháng 08/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-08-11', v_cat_snack, 'Bánh ngọt Tous Les Jours & trà đào', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 150000, DATE '2026-08-11', v_cat_food, 'Mua thịt cá rau củ WinMart nấu cơm hộp', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 320000, DATE '2026-08-12', v_cat_shopping, 'Thanh toán Áo sơ mi lụa công sở nữ (Shopee VN)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 75000, DATE '2026-08-14', v_cat_food, 'ShopeeFood Bún bò Huế Đông Ba', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-08-14', v_cat_snack, 'Trà sữa KOI Thé chung đơn văn phòng', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 150000, DATE '2026-08-15', v_cat_bills, 'Thanh toán cước di động trả sau Viettel 5G tháng 08/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 220000, DATE '2026-08-16', v_cat_food, 'Ăn tối lẩu băng chuyền Kichi-Kichi cùng bạn', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 55000, DATE '2026-08-16', v_cat_transport, 'Xanh SM Bike đi về trời mưa', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-08-17', v_cat_beverage, 'Cà phê hạt Arabica Cầu Đất 500g · The Married Beans Coffee', 'CSV') RETURNING id INTO v_tx_22;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 130000, DATE '2026-08-18', v_cat_entertainment, 'Gia hạn Spotify Premium & Netflix chia nhóm', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 95000, DATE '2026-08-19', v_cat_snack, 'Ăn vặt bánh tráng trộn & chè khúc bạch', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 140000, DATE '2026-08-20', v_cat_food, 'Mua trứng sữa rau sạch Bách Hóa Xanh nấu ăn', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-08-21', v_cat_transport, 'Đổ xăng Petrolimex & phí gửi xe tòa nhà', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 900000, DATE '2026-08-22', v_cat_skincare, 'Serum Vichy Mineral 89 Booster 50ml · Watsons Bitexco', 'CSV') RETURNING id INTO v_tx_27;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 115000, DATE '2026-08-23', v_cat_snack, 'Bánh croissant & trà sữa The Coffee House', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 250000, DATE '2026-08-24', v_cat_shopping, 'Thanh toán Ô dù gấp gọn chống UV và bình giữ nhiệt (TikTok Shop)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 70000, DATE '2026-08-25', v_cat_food, 'GrabFood Cơm gà xối mỡ Su Su', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 75000, DATE '2026-08-27', v_cat_snack, 'Trà sữa Gong Cha ưu đãi chiều thứ Năm', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 115000, DATE '2026-08-28', v_cat_food, 'Mì Ý Jollibee & salad bữa tối thứ Sáu', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 175000, DATE '2026-08-29', v_cat_personal_care, 'Dầu gội TRESemmé Keratin Smooth 650ml · Guardian Nguyễn Thị Minh Khai', 'CSV') RETURNING id INTO v_tx_33;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-08-30', v_cat_snack, 'Kem bơ & bánh flan ăn vặt cuối tuần', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-08-31', v_cat_food, 'Bánh mì Huỳnh Hoa & sữa hạt buổi sáng', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'INCOME', 15000000, DATE '2026-09-01', v_cat_income, 'Công ty TNHH Creative Media thanh toán lương tháng 08/2026', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 400000, DATE '2026-09-01', v_cat_health, 'Thanh toán thẻ tập CitiGym định kỳ tháng 09/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-09-02', v_cat_snack, 'Highlands Coffee & bánh phô mai nghỉ lễ 2/9', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 215000, DATE '2026-09-02', v_cat_food, 'Liên hoan nướng BBQ nghỉ lễ 2/9 chia bill', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-09-03', v_cat_transport, 'Đổ xăng Petrolimex RON95 Võ Thị Sáu', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-09-04', v_cat_food, 'GrabFood Cơm tấm Cali bữa trưa', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 3500000, DATE '2026-09-05', v_cat_housing, 'Chuyển khoản tiền thuê nhà Quận 3 tháng 09/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-09-05', v_cat_beverage, 'Cà phê hạt Arabica Cầu Đất 500g · The Married Beans Coffee', 'CSV') RETURNING id INTO v_tx_43;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-09-07', v_cat_snack, 'Trà sữa Phúc Long ô long sữa', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 150000, DATE '2026-09-08', v_cat_food, 'Mua thực phẩm tươi sống Co.opmart nấu cơm', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 275000, DATE '2026-09-09', v_cat_shopping, 'Thanh toán Chân váy chữ A công sở săn sale 9.9 (Shopee VN)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 600000, DATE '2026-09-10', v_cat_bills, 'Thanh toán hóa đơn điện nước EVN HCMC & SAWACO tháng 09/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 195000, DATE '2026-09-11', v_cat_household, 'Nước giặt Ariel Matic Cửa Trước 3.6kg · Co.opmart Cống Quỳnh', 'RECEIPT') RETURNING id INTO v_tx_48;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 90000, DATE '2026-09-12', v_cat_food, 'Phở Việt Nam Quận 1 cuối tuần', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 75000, DATE '2026-09-12', v_cat_snack, 'Chè bưởi & bánh su kem Beard Papa''s', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 155000, DATE '2026-09-14', v_cat_skincare, 'Sữa rửa mặt Simple Refreshing Facial Wash 150ml · Hasaki Quận 3', 'CSV') RETURNING id INTO v_tx_51;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 2400000, DATE '2026-09-14', v_cat_perfume, 'Nước hoa Chanel Chance Eau Tendre EDP 100ml · Takashimaya Quận 1', 'CSV') RETURNING id INTO v_tx_52;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 70000, DATE '2026-09-14', v_cat_transport, 'GrabBike từ Takashimaya Quận 1 về nhà', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 150000, DATE '2026-09-15', v_cat_bills, 'Thanh toán cước di động trả sau Viettel 5G tháng 09/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 70000, DATE '2026-09-16', v_cat_food, 'ShopeeFood Bún thịt nướng Kiều Bảo', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 90000, DATE '2026-09-17', v_cat_snack, 'Ăn vặt cá viên chiên & trà tắc cùng team', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 185000, DATE '2026-09-19', v_cat_food, 'Ăn tối Pizza 4P''s chia bill cùng bạn đại học', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 170000, DATE '2026-09-20', v_cat_entertainment, 'Vé xem phim CGV Vincom Đồng Khởi', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 450000, DATE '2026-09-21', v_cat_skincare, 'Kem chống nắng La Roche-Posay Anthelios 50ml · Guardian Nguyễn Thị Minh Khai', 'CSV') RETURNING id INTO v_tx_59;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-09-22', v_cat_snack, 'Trà đào cam sả The Coffee House', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 140000, DATE '2026-09-23', v_cat_food, 'Mua ức gà rau củ WinMart nấu cơm trưa', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 135000, DATE '2026-09-23', v_cat_shopping, 'Thanh toán Ốp lưng điện thoại và cáp sạc nhanh Anker (TikTok Shop)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-09-24', v_cat_transport, 'Đổ xăng Petrolimex & gửi xe tháng', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 95000, DATE '2026-09-25', v_cat_snack, 'Bánh ngọt ABC Bakery & sữa chua uống', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-09-26', v_cat_beverage, 'Cà phê hạt Arabica Cầu Đất 500g · The Married Beans Coffee', 'CSV') RETURNING id INTO v_tx_65;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-09-27', v_cat_food, 'Cơm niêu Sài Gòn cuối tuần', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-09-29', v_cat_snack, 'Trà sữa Katinat Saigon Kafe', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-09-30', v_cat_food, 'GrabFood Hủ tiếu Nam Vang Thành Đạt', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'INCOME', 15000000, DATE '2026-10-01', v_cat_income, 'Công ty TNHH Creative Media thanh toán lương tháng 09/2026', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 400000, DATE '2026-10-01', v_cat_health, 'Thanh toán thẻ tập CitiGym định kỳ tháng 10/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 135000, DATE '2026-10-02', v_cat_snack, 'Bánh Trung Thu Kinh Đô & trà ô long', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 165000, DATE '2026-10-03', v_cat_food, 'Mua thịt heo rau củ Co.opmart nấu ăn tuần', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-10-04', v_cat_transport, 'Đổ xăng Petrolimex RON95 Quận 3', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 3500000, DATE '2026-10-05', v_cat_housing, 'Chuyển khoản tiền thuê nhà Quận 3 tháng 10/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 75000, DATE '2026-10-05', v_cat_snack, 'Trà sữa Phúc Long chiều thứ Hai', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 350000, DATE '2026-10-06', v_cat_supplement, 'Vitamin tổng hợp Blackmores Multivitamins 60 viên · Pharmacity Nguyễn Đình Chiểu', 'CSV') RETURNING id INTO v_tx_76;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-10-07', v_cat_food, 'GrabFood Cơm tấm Bùi Viện bữa trưa', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 95000, DATE '2026-10-09', v_cat_snack, 'Bánh ngọt Starbucks & Cold Brew', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 600000, DATE '2026-10-10', v_cat_bills, 'Thanh toán hóa đơn điện nước EVN HCMC & SAWACO tháng 10/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 370000, DATE '2026-10-10', v_cat_shopping, 'Thanh toán Giày búp bê da mềm đi làm sale 10.10 (Shopee Mall Juno)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 185000, DATE '2026-10-11', v_cat_food, 'Ăn tối Marukame Udon Vincom', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-10-13', v_cat_snack, 'Ăn vặt bánh tráng cuốn bơ & trà mãng cầu', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 70000, DATE '2026-10-14', v_cat_food, 'ShopeeFood Bún cá Nha Trang', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 150000, DATE '2026-10-15', v_cat_bills, 'Thanh toán cước di động trả sau Viettel 5G tháng 10/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-10-15', v_cat_beverage, 'Cà phê hạt Arabica Cầu Đất 500g · The Married Beans Coffee', 'CSV') RETURNING id INTO v_tx_85;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 175000, DATE '2026-10-16', v_cat_personal_care, 'Dầu gội TRESemmé Keratin Smooth 650ml · Co.opmart Cống Quỳnh', 'RECEIPT') RETURNING id INTO v_tx_86;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 195000, DATE '2026-10-17', v_cat_household, 'Nước giặt Ariel Matic Cửa Trước 3.6kg · Bách Hóa Xanh Quận 3', 'CSV') RETURNING id INTO v_tx_87;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 110000, DATE '2026-10-17', v_cat_snack, 'Trà sữa KOI Thé & bánh tiramisu cuối tuần', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 160000, DATE '2026-10-18', v_cat_food, 'Mua cá hồi trứng sữa WinMart nấu cơm hộp', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 110000, DATE '2026-10-18', v_cat_entertainment, 'Thanh toán Netflix & Spotify Premium chia gói', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 55000, DATE '2026-10-19', v_cat_transport, 'Xanh SM Bike về nhà mưa ngập', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-10-20', v_cat_snack, 'Góp tiền bánh kem & trà sữa liên hoan 20/10', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 170000, DATE '2026-10-20', v_cat_shopping, 'Thanh toán Khăn lụa phụ kiện công sở 20/10 (Shopee VN)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 75000, DATE '2026-10-22', v_cat_food, 'GrabFood Phở bò Phú Vương', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-10-24', v_cat_transport, 'Đổ xăng Petrolimex & phí gửi xe', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 90000, DATE '2026-10-25', v_cat_snack, 'Cà phê muối & bánh sừng bò Katinat', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 175000, DATE '2026-10-26', v_cat_food, 'Cơm gà Hải Nam & canh rong biển bữa tối', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-10-29', v_cat_food, 'ShopeeFood Mì Quảng Mỹ Sơn', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 110000, DATE '2026-10-31', v_cat_snack, 'Set bánh kẹo & nước ăn vặt Halloween', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'INCOME', 15000000, DATE '2026-11-01', v_cat_income, 'Công ty TNHH Creative Media thanh toán lương tháng 10/2026', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 400000, DATE '2026-11-01', v_cat_health, 'Thanh toán thẻ tập CitiGym định kỳ tháng 11/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 140000, DATE '2026-11-02', v_cat_food, 'Mua thịt bò rau củ Co.opmart nấu cơm hộp', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-11-03', v_cat_beverage, 'Cà phê hạt Arabica Cầu Đất 500g · The Married Beans Coffee', 'CSV') RETURNING id INTO v_tx_103;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-11-04', v_cat_snack, 'Trà sữa Phúc Long chiều thứ Tư', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 3500000, DATE '2026-11-05', v_cat_housing, 'Chuyển khoản tiền thuê nhà Quận 3 tháng 11/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-11-06', v_cat_transport, 'Đổ xăng Petrolimex RON95 Quận 3', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 450000, DATE '2026-11-06', v_cat_skincare, 'Kem chống nắng La Roche-Posay Anthelios 50ml · Hasaki Quận 3', 'RECEIPT') RETURNING id INTO v_tx_107;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 90000, DATE '2026-11-07', v_cat_food, 'Bún chả Hà Nội Quận 3 cuối tuần', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-11-08', v_cat_snack, 'Bánh su kem & trà đào Highlands Coffee', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 600000, DATE '2026-11-10', v_cat_bills, 'Thanh toán hóa đơn điện nước EVN HCMC & SAWACO tháng 11/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 155000, DATE '2026-11-11', v_cat_skincare, 'Sữa rửa mặt Simple Refreshing Facial Wash 150ml · Shopee Mall Unilever Beauty', 'CSV') RETURNING id INTO v_tx_111;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 680000, DATE '2026-11-11', v_cat_shopping, 'Thanh toán Áo khoác Blazer công sở Hàn Quốc sale 11.11 (Shopee Mall)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 65000, DATE '2026-11-12', v_cat_food, 'GrabFood Cơm tấm sườn bì chả', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 70000, DATE '2026-11-13', v_cat_snack, 'Ăn vặt xoài lắc & trà tắc văn phòng', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 150000, DATE '2026-11-15', v_cat_bills, 'Thanh toán cước di động trả sau Viettel 5G tháng 11/2026', 'BILL');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-11-16', v_cat_food, 'Mua thực phẩm Bách Hóa Xanh nấu bữa tối', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-11-18', v_cat_snack, 'Trà sữa Gong Cha chung đơn đồng nghiệp', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 120000, DATE '2026-11-18', v_cat_entertainment, 'Vé xem phim CGV thứ Tư vui vẻ', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 25000, DATE '2026-11-19', v_cat_transport, 'Phí gửi xe Vincom & trung tâm thương mại', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 900000, DATE '2026-11-20', v_cat_skincare, 'Serum Vichy Mineral 89 Booster 50ml · Watsons Bitexco', 'CSV') RETURNING id INTO v_tx_120;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 195000, DATE '2026-11-20', v_cat_household, 'Nước giặt Ariel Matic Cửa Trước 3.6kg · Co.opmart Cống Quỳnh', 'RECEIPT') RETURNING id INTO v_tx_121;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 180000, DATE '2026-11-22', v_cat_food, 'Ăn tối lẩu tokbokki Dookki Vincom cùng bạn thân', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 145000, DATE '2026-11-23', v_cat_beverage, 'Cà phê hạt Arabica Cầu Đất 500g · The Married Beans Coffee', 'CSV') RETURNING id INTO v_tx_123;
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 75000, DATE '2026-11-24', v_cat_snack, 'Bánh bông lan trứng muối & sữa đậu nành', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-11-25', v_cat_transport, 'Đổ xăng Petrolimex RON95 cuối tháng', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 80000, DATE '2026-11-26', v_cat_food, 'ShopeeFood Phở gà ta Hương Việt', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 440000, DATE '2026-11-27', v_cat_shopping, 'Thanh toán Túi đeo vai công sở Black Friday (TikTok Shop)', 'CSV');
    INSERT INTO transactions (user_id, type, amount, occurred_on, category_id, description, source) VALUES (v_user_id, 'EXPENSE', 85000, DATE '2026-11-29', v_cat_snack, 'Chè khúc bạch & bánh flan cuối tuần', 'CSV');

    -- -------------------------------------------------------------------------
    -- 6. Lịch sử 23 lượt mua tủ đồ tiêu hao (inventory_items: 15 USED_UP + 8 ACTIVE)
    --    Lưu ý: PUR-020 (18/04/2026, Nước hoa Chanel) là khai báo trước kỳ sao kê -> transaction_id = NULL
    -- -------------------------------------------------------------------------
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_07, NULL, DATE '2026-04-18', 1, 2400000, DATE '2029-04-01', DATE '2026-09-15', 'USED_UP', DATE '2026-09-14');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_04, v_tx_10, DATE '2026-08-08', 1, 195000, DATE '2029-07-01', DATE '2026-09-12', 'USED_UP', DATE '2026-09-11');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_05, v_tx_11, DATE '2026-08-08', 1, 350000, DATE '2028-05-01', DATE '2026-10-07', 'USED_UP', DATE '2026-10-06');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_03, v_tx_12, DATE '2026-08-09', 1, 450000, DATE '2028-10-01', DATE '2026-09-23', 'USED_UP', DATE '2026-09-21');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_06, v_tx_22, DATE '2026-08-17', 1, 145000, DATE '2027-08-17', DATE '2026-09-06', 'USED_UP', DATE '2026-09-05');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_08, v_tx_27, DATE '2026-08-22', 1, 900000, DATE '2028-11-01', DATE '2026-10-21', 'USED_UP', DATE '2026-11-20');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_01, v_tx_33, DATE '2026-08-29', 1, 175000, DATE '2029-06-15', DATE '2026-10-20', 'USED_UP', DATE '2026-10-16');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_06, v_tx_43, DATE '2026-09-05', 1, 145000, DATE '2027-09-05', DATE '2026-09-25', 'USED_UP', DATE '2026-09-26');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_04, v_tx_48, DATE '2026-09-11', 1, 195000, DATE '2029-08-01', DATE '2026-10-16', 'USED_UP', DATE '2026-10-17');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_02, v_tx_51, DATE '2026-09-14', 1, 155000, DATE '2029-03-10', DATE '2026-11-15', 'USED_UP', DATE '2026-11-11');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_07, v_tx_52, DATE '2026-09-14', 1, 2400000, DATE '2029-09-01', DATE '2027-02-11', 'ACTIVE', NULL);
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_03, v_tx_59, DATE '2026-09-21', 1, 450000, DATE '2028-11-15', DATE '2026-11-04', 'USED_UP', DATE '2026-11-06');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_06, v_tx_65, DATE '2026-09-26', 1, 145000, DATE '2027-09-26', DATE '2026-10-17', 'USED_UP', DATE '2026-10-15');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_05, v_tx_76, DATE '2026-10-06', 1, 350000, DATE '2028-08-15', DATE '2026-12-05', 'ACTIVE', NULL) RETURNING id INTO v_inv_prod_05_active;
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_06, v_tx_85, DATE '2026-10-15', 1, 145000, DATE '2027-10-15', DATE '2026-11-04', 'USED_UP', DATE '2026-11-03');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_01, v_tx_86, DATE '2026-10-16', 1, 175000, DATE '2029-08-20', DATE '2026-12-05', 'ACTIVE', NULL) RETURNING id INTO v_inv_prod_01_active;
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_04, v_tx_87, DATE '2026-10-17', 1, 195000, DATE '2029-09-15', DATE '2026-11-22', 'USED_UP', DATE '2026-11-20');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_06, v_tx_103, DATE '2026-11-03', 1, 145000, DATE '2027-11-03', DATE '2026-11-23', 'USED_UP', DATE '2026-11-23');
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_03, v_tx_107, DATE '2026-11-06', 1, 450000, DATE '2029-01-20', DATE '2026-12-21', 'ACTIVE', NULL);
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_02, v_tx_111, DATE '2026-11-11', 1, 155000, DATE '2029-05-15', DATE '2027-01-10', 'ACTIVE', NULL);
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_04, v_tx_121, DATE '2026-11-20', 1, 195000, DATE '2029-10-20', DATE '2026-12-25', 'ACTIVE', NULL);
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_08, v_tx_120, DATE '2026-11-20', 1, 900000, DATE '2029-02-01', DATE '2027-02-03', 'ACTIVE', NULL);
    INSERT INTO inventory_items (user_id, product_id, transaction_id, purchased_on, quantity, unit_price, expiry_date, predicted_runout_on, status, finished_on) VALUES (v_user_id, v_prod_06, v_tx_123, DATE '2026-11-23', 1, 145000, DATE '2027-11-23', DATE '2026-12-13', 'ACTIVE', NULL);

    -- -------------------------------------------------------------------------
    -- 7. Mục tiêu tiết kiệm & Kế hoạch 6 tháng v1 (12/2026 -> 05/2027, mục tiêu 30.000.000đ)
    -- -------------------------------------------------------------------------
    INSERT INTO savings_goals (user_id, name, target_amount, start_month, months, status, current_version)
    VALUES (v_user_id, 'Quỹ dự phòng & chuyến đi Nhật Bản', 30000000, DATE '2026-12-01', 6, 'ACTIVE', 1)
    RETURNING id INTO v_goal_id;

    INSERT INTO savings_plan_versions (goal_id, version, reason, note)
    VALUES (v_goal_id, 1, 'INITIAL', NULL);

    INSERT INTO savings_plan_months (goal_id, version, month, income_fc, fixed_fc, living_fc, reorder_fc, capacity, planned_amount, actual_amount, reorder_items)
    VALUES (v_goal_id, 1, DATE '2026-12-01', 15000000, 4650000, 2600000, 1315000, 5685000, 5430000, NULL,
        jsonb_build_array(
            jsonb_build_object('productId', v_prod_01, 'name', 'Dầu gội TRESemmé Keratin Smooth 650ml', 'on', '2026-12-05', 'price', 175000),
            jsonb_build_object('productId', v_prod_05, 'name', 'Vitamin tổng hợp Blackmores Multivitamins 60 viên', 'on', '2026-12-05', 'price', 350000),
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2026-12-13', 'price', 145000),
            jsonb_build_object('productId', v_prod_03, 'name', 'Kem chống nắng La Roche-Posay Anthelios 50ml', 'on', '2026-12-21', 'price', 450000),
            jsonb_build_object('productId', v_prod_04, 'name', 'Nước giặt Ariel Matic Cửa Trước 3.6kg', 'on', '2026-12-25', 'price', 195000)
        )
    );
    INSERT INTO savings_plan_months (goal_id, version, month, income_fc, fixed_fc, living_fc, reorder_fc, capacity, planned_amount, actual_amount, reorder_items)
    VALUES (v_goal_id, 1, DATE '2027-01-01', 15000000, 4650000, 2600000, 815000, 6185000, 5960000, NULL,
        jsonb_build_array(
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-01-02', 'price', 145000),
            jsonb_build_object('productId', v_prod_02, 'name', 'Sữa rửa mặt Simple Refreshing Facial Wash 150ml', 'on', '2027-01-10', 'price', 155000),
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-01-22', 'price', 145000),
            jsonb_build_object('productId', v_prod_01, 'name', 'Dầu gội TRESemmé Keratin Smooth 650ml', 'on', '2027-01-24', 'price', 175000),
            jsonb_build_object('productId', v_prod_04, 'name', 'Nước giặt Ariel Matic Cửa Trước 3.6kg', 'on', '2027-01-29', 'price', 195000)
        )
    );
    INSERT INTO savings_plan_months (goal_id, version, month, income_fc, fixed_fc, living_fc, reorder_fc, capacity, planned_amount, actual_amount, reorder_items)
    VALUES (v_goal_id, 1, DATE '2027-02-01', 15000000, 4650000, 2600000, 4245000, 2755000, 2500000, NULL,
        jsonb_build_array(
            jsonb_build_object('productId', v_prod_05, 'name', 'Vitamin tổng hợp Blackmores Multivitamins 60 viên', 'on', '2027-02-03', 'price', 350000),
            jsonb_build_object('productId', v_prod_08, 'name', 'Serum Vichy Mineral 89 Booster 50ml', 'on', '2027-02-03', 'price', 900000),
            jsonb_build_object('productId', v_prod_03, 'name', 'Kem chống nắng La Roche-Posay Anthelios 50ml', 'on', '2027-02-04', 'price', 450000),
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-02-11', 'price', 145000),
            jsonb_build_object('productId', v_prod_07, 'name', 'Nước hoa Chanel Chance Eau Tendre EDP 100ml', 'on', '2027-02-11', 'price', 2400000)
        )
    );
    INSERT INTO savings_plan_months (goal_id, version, month, income_fc, fixed_fc, living_fc, reorder_fc, capacity, planned_amount, actual_amount, reorder_items)
    VALUES (v_goal_id, 1, DATE '2027-03-01', 15000000, 4650000, 2600000, 1265000, 5735000, 5480000, NULL,
        jsonb_build_array(
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-03-03', 'price', 145000),
            jsonb_build_object('productId', v_prod_04, 'name', 'Nước giặt Ariel Matic Cửa Trước 3.6kg', 'on', '2027-03-05', 'price', 195000),
            jsonb_build_object('productId', v_prod_02, 'name', 'Sữa rửa mặt Simple Refreshing Facial Wash 150ml', 'on', '2027-03-11', 'price', 155000),
            jsonb_build_object('productId', v_prod_01, 'name', 'Dầu gội TRESemmé Keratin Smooth 650ml', 'on', '2027-03-15', 'price', 175000),
            jsonb_build_object('productId', v_prod_03, 'name', 'Kem chống nắng La Roche-Posay Anthelios 50ml', 'on', '2027-03-21', 'price', 450000),
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-03-23', 'price', 145000)
        )
    );
    INSERT INTO savings_plan_months (goal_id, version, month, income_fc, fixed_fc, living_fc, reorder_fc, capacity, planned_amount, actual_amount, reorder_items)
    VALUES (v_goal_id, 1, DATE '2027-04-01', 15000000, 4650000, 2600000, 1590000, 5410000, 5150000, NULL,
        jsonb_build_array(
            jsonb_build_object('productId', v_prod_05, 'name', 'Vitamin tổng hợp Blackmores Multivitamins 60 viên', 'on', '2027-04-04', 'price', 350000),
            jsonb_build_object('productId', v_prod_04, 'name', 'Nước giặt Ariel Matic Cửa Trước 3.6kg', 'on', '2027-04-09', 'price', 195000),
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-04-12', 'price', 145000),
            jsonb_build_object('productId', v_prod_08, 'name', 'Serum Vichy Mineral 89 Booster 50ml', 'on', '2027-04-19', 'price', 900000)
        )
    );
    INSERT INTO savings_plan_months (goal_id, version, month, income_fc, fixed_fc, living_fc, reorder_fc, capacity, planned_amount, actual_amount, reorder_items)
    VALUES (v_goal_id, 1, DATE '2027-05-01', 15000000, 4650000, 2600000, 1265000, 5735000, 5480000, NULL,
        jsonb_build_array(
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-05-02', 'price', 145000),
            jsonb_build_object('productId', v_prod_01, 'name', 'Dầu gội TRESemmé Keratin Smooth 650ml', 'on', '2027-05-04', 'price', 175000),
            jsonb_build_object('productId', v_prod_03, 'name', 'Kem chống nắng La Roche-Posay Anthelios 50ml', 'on', '2027-05-05', 'price', 450000),
            jsonb_build_object('productId', v_prod_02, 'name', 'Sữa rửa mặt Simple Refreshing Facial Wash 150ml', 'on', '2027-05-10', 'price', 155000),
            jsonb_build_object('productId', v_prod_04, 'name', 'Nước giặt Ariel Matic Cửa Trước 3.6kg', 'on', '2027-05-14', 'price', 195000),
            jsonb_build_object('productId', v_prod_06, 'name', 'Cà phê hạt Arabica Cầu Đất 500g', 'on', '2027-05-22', 'price', 145000)
        )
    );

    -- -------------------------------------------------------------------------
    -- 8. Thông báo ban đầu tại mốc simulated_today = 2026-12-02 (khớp DailyRules.java)
    --    - 2 món RUNOUT_SOON (<= 5 ngày): Dầu gội TRESemmé & Vitamin Blackmores (hết 05/12/2026)
    --    - 1 khoản BILL_DUE (<= 3 ngày): Tiền thuê nhà 3.500.000đ (hạn 05/12/2026)
    -- -------------------------------------------------------------------------
    INSERT INTO notifications (user_id, type, title, body, ref_type, ref_id, dedupe_key, notify_on) VALUES
        (v_user_id, 'RUNOUT_SOON', 'Sắp hết: Dầu gội TRESemmé Keratin Smooth 650ml', 'Dự kiến hết vào 05/12/2026 (còn 3 ngày). Nhớ lên danh sách mua lại.', 'INVENTORY_ITEM', v_inv_prod_01_active, v_user_id || ':RUNOUT_SOON:INVENTORY_ITEM-' || v_inv_prod_01_active || ':2026-12-05', DATE '2026-12-02'),
        (v_user_id, 'RUNOUT_SOON', 'Sắp hết: Vitamin tổng hợp Blackmores Multivitamins 60 viên', 'Dự kiến hết vào 05/12/2026 (còn 3 ngày). Nhớ lên danh sách mua lại.', 'INVENTORY_ITEM', v_inv_prod_05_active, v_user_id || ':RUNOUT_SOON:INVENTORY_ITEM-' || v_inv_prod_05_active || ':2026-12-05', DATE '2026-12-02'),
        (v_user_id, 'BILL_DUE', 'Sắp đến hạn: Tiền thuê nhà', '3.500.000đ đến hạn 05/12/2026 (còn 3 ngày).', 'RECURRING_BILL', v_bill_02, v_user_id || ':BILL_DUE:RECURRING_BILL-' || v_bill_02 || ':2026-12-05', DATE '2026-12-02');
END $$;

COMMIT;
