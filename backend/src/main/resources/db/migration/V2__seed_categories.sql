-- System categories. default_days_per_unit applies to reference_size (cycle = days * size / reference_size).
INSERT INTO categories (code, name, is_consumable, default_days_per_unit, reference_size, size_unit, elasticity) VALUES
    ('INCOME',        'Thu nhập',            FALSE, NULL, NULL,  NULL, 'ESSENTIAL'),
    ('HOUSING',       'Nhà ở',               FALSE, NULL, NULL,  NULL, 'ESSENTIAL'),
    ('BILLS',         'Hóa đơn & dịch vụ',   FALSE, NULL, NULL,  NULL, 'ESSENTIAL'),
    ('FOOD',          'Ăn uống',             FALSE, NULL, NULL,  NULL, 'FLEXIBLE'),
    ('GROCERY',       'Thực phẩm khô',       TRUE,  30,   1000,  'g',  'ESSENTIAL'),
    ('SNACK',         'Đồ ăn vặt',           TRUE,  10,   NULL,  NULL, 'DISCRETIONARY'),
    ('BEVERAGE',      'Cà phê & đồ uống',    TRUE,  20,   500,   'g',  'FLEXIBLE'),
    ('PERSONAL_CARE', 'Chăm sóc cá nhân',    TRUE,  45,   400,   'ml', 'ESSENTIAL'),
    ('SKINCARE',      'Mỹ phẩm & skincare',  TRUE,  60,   100,   'ml', 'FLEXIBLE'),
    ('PERFUME',       'Nước hoa',            TRUE,  150,  100,   'ml', 'DISCRETIONARY'),
    ('HOUSEHOLD',     'Hóa phẩm gia dụng',   TRUE,  35,   3000,  'g',  'ESSENTIAL'),
    ('SUPPLEMENT',    'Thực phẩm bổ sung',   TRUE,  60,   60,    'pcs','FLEXIBLE'),
    ('TRANSPORT',     'Đi lại',              FALSE, NULL, NULL,  NULL, 'FLEXIBLE'),
    ('ENTERTAINMENT', 'Giải trí',            FALSE, NULL, NULL,  NULL, 'DISCRETIONARY'),
    ('SHOPPING',      'Mua sắm',             FALSE, NULL, NULL,  NULL, 'DISCRETIONARY'),
    ('HEALTH',        'Sức khỏe & thể thao', FALSE, NULL, NULL,  NULL, 'ESSENTIAL'),
    ('OTHER',         'Khác',                FALSE, NULL, NULL,  NULL, 'FLEXIBLE');
