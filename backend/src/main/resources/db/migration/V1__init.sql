-- Core schema for MVP. Money = BIGINT (whole VND). Dates = DATE.

CREATE TABLE users (
    id               BIGSERIAL PRIMARY KEY,
    email            VARCHAR(255) NOT NULL UNIQUE,
    password_hash    VARCHAR(255) NOT NULL,
    display_name     VARCHAR(100) NOT NULL,
    opening_balance  BIGINT       NOT NULL DEFAULT 0,
    simulated_today  DATE,
    is_demo          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE categories (
    id                     BIGSERIAL PRIMARY KEY,
    code                   VARCHAR(40)  NOT NULL UNIQUE,
    name                   VARCHAR(100) NOT NULL,
    is_consumable          BOOLEAN      NOT NULL DEFAULT FALSE,
    default_days_per_unit  INTEGER,
    reference_size         NUMERIC(10, 2),
    size_unit              VARCHAR(10),
    elasticity             VARCHAR(20)  NOT NULL CHECK (elasticity IN ('ESSENTIAL', 'FLEXIBLE', 'DISCRETIONARY')),
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE products (
    id                 BIGSERIAL PRIMARY KEY,
    user_id            BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category_id        BIGINT       NOT NULL REFERENCES categories (id),
    name               VARCHAR(200) NOT NULL,
    normalized_name    VARCHAR(200) NOT NULL,
    size_value         NUMERIC(10, 2),
    size_unit          VARCHAR(10),
    cycle_days         INTEGER      NOT NULL CHECK (cycle_days > 0),
    cycle_source       VARCHAR(10)  NOT NULL DEFAULT 'DEFAULT' CHECK (cycle_source IN ('DEFAULT', 'LEARNED')),
    observation_count  INTEGER      NOT NULL DEFAULT 0,
    last_unit_price    BIGINT,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (user_id, normalized_name)
);

CREATE TABLE receipts (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    image_path    VARCHAR(500) NOT NULL,
    status        VARCHAR(20)  NOT NULL CHECK (status IN ('PENDING', 'PARSED', 'CONFIRMED', 'FAILED')),
    merchant      VARCHAR(200),
    purchased_on  DATE,
    total_amount  BIGINT,
    ai_raw_json   JSONB,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE transactions (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type         VARCHAR(10)  NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    amount       BIGINT       NOT NULL CHECK (amount > 0),
    occurred_on  DATE         NOT NULL,
    category_id  BIGINT       NOT NULL REFERENCES categories (id),
    description  VARCHAR(300),
    source       VARCHAR(10)  NOT NULL CHECK (source IN ('MANUAL', 'CSV', 'RECEIPT', 'BILL')),
    receipt_id   BIGINT       REFERENCES receipts (id) ON DELETE SET NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_transactions_user_date ON transactions (user_id, occurred_on);

CREATE TABLE inventory_items (
    id                   BIGSERIAL PRIMARY KEY,
    user_id              BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    product_id           BIGINT       NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    transaction_id       BIGINT       REFERENCES transactions (id) ON DELETE SET NULL,
    purchased_on         DATE         NOT NULL,
    quantity             INTEGER      NOT NULL DEFAULT 1 CHECK (quantity > 0),
    unit_price           BIGINT       NOT NULL CHECK (unit_price >= 0),
    expiry_date          DATE,
    predicted_runout_on  DATE         NOT NULL,
    status               VARCHAR(12)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'USED_UP', 'EXPIRED', 'DISCARDED')),
    finished_on          DATE,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_inventory_user_status ON inventory_items (user_id, status);
CREATE INDEX idx_inventory_product ON inventory_items (product_id, purchased_on);

CREATE TABLE recurring_bills (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name          VARCHAR(100) NOT NULL,
    amount        BIGINT       NOT NULL CHECK (amount > 0),
    day_of_month  SMALLINT     NOT NULL CHECK (day_of_month BETWEEN 1 AND 31),
    category_id   BIGINT       NOT NULL REFERENCES categories (id),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE budgets (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category_id   BIGINT      NOT NULL REFERENCES categories (id),
    month         DATE        NOT NULL CHECK (EXTRACT(DAY FROM month) = 1),
    limit_amount  BIGINT      NOT NULL CHECK (limit_amount >= 0),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, category_id, month)
);

CREATE TABLE savings_goals (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name             VARCHAR(100) NOT NULL,
    target_amount    BIGINT       NOT NULL CHECK (target_amount > 0),
    start_month      DATE         NOT NULL CHECK (EXTRACT(DAY FROM start_month) = 1),
    months           SMALLINT     NOT NULL CHECK (months BETWEEN 1 AND 60),
    status           VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DONE', 'CANCELLED')),
    current_version  INTEGER      NOT NULL DEFAULT 1,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE savings_plan_versions (
    id          BIGSERIAL PRIMARY KEY,
    goal_id     BIGINT      NOT NULL REFERENCES savings_goals (id) ON DELETE CASCADE,
    version     INTEGER     NOT NULL,
    reason      VARCHAR(15) NOT NULL CHECK (reason IN ('INITIAL', 'MONTH_CLOSED', 'OVERSPEND', 'MANUAL')),
    note        VARCHAR(500),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (goal_id, version)
);

CREATE TABLE savings_plan_months (
    id              BIGSERIAL PRIMARY KEY,
    goal_id         BIGINT      NOT NULL REFERENCES savings_goals (id) ON DELETE CASCADE,
    version         INTEGER     NOT NULL,
    month           DATE        NOT NULL,
    income_fc       BIGINT      NOT NULL,
    fixed_fc        BIGINT      NOT NULL,
    living_fc       BIGINT      NOT NULL,
    reorder_fc      BIGINT      NOT NULL,
    capacity        BIGINT      NOT NULL,
    planned_amount  BIGINT      NOT NULL,
    actual_amount   BIGINT,
    reorder_items   JSONB       NOT NULL DEFAULT '[]'::jsonb,
    ai_explanation  TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (goal_id, version, month)
);

CREATE TABLE notifications (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type        VARCHAR(20)  NOT NULL CHECK (type IN ('RUNOUT_SOON', 'EXPIRY_SOON', 'EXPIRED', 'BILL_DUE', 'BUDGET_OVER', 'PLAN_REBALANCED')),
    title       VARCHAR(200) NOT NULL,
    body        TEXT,
    ref_type    VARCHAR(30),
    ref_id      BIGINT,
    dedupe_key  VARCHAR(200) NOT NULL UNIQUE,
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user_unread ON notifications (user_id, read_at);
