-- Problem 32.1: a view showing customer name, order id and order total
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Views_Functions_Triggers\problem1.sql
-- Runs on its own: it rebuilds the schema day32 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day32 CASCADE;
CREATE SCHEMA day32;
SET search_path TO day32;

CREATE TABLE customers (
    customer_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80) NOT NULL,
    city        VARCHAR(60) NOT NULL
);

CREATE TABLE categories (
    category_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE products (
    product_id  INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100)   NOT NULL,
    category_id INT            NOT NULL REFERENCES categories (category_id),
    price       NUMERIC(10, 2) NOT NULL CHECK (price > 0),
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE TABLE orders (
    order_id    INT  GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id INT  NOT NULL REFERENCES customers (customer_id),
    order_date  DATE NOT NULL
);

CREATE TABLE order_items (
    order_id   INT            NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    product_id INT            NOT NULL REFERENCES products (product_id),
    qty        INT            NOT NULL CHECK (qty > 0),
    unit_price NUMERIC(10, 2) NOT NULL CHECK (unit_price > 0),   -- the price paid at the time
    PRIMARY KEY (order_id, product_id)
);

INSERT INTO customers (full_name, city) VALUES
    ('Asha Patil', 'Pune'), ('Rohan Mehta', 'Mumbai'), ('Neha Iyer', 'Chennai');   -- Neha never orders

INSERT INTO categories (name) VALUES ('Electronics'), ('Books'), ('Stationery');

INSERT INTO products (name, category_id, price) VALUES
    ('Keyboard', 1, 1200), ('Mouse', 1, 450), ('Monitor', 1, 9500),
    ('Effective Java', 2, 799), ('Clean Code', 2, 650),
    ('Notebook A5', 3, 85.50);

INSERT INTO orders (customer_id, order_date) VALUES
    (1, '2026-12-01'), (1, '2026-12-05'), (2, '2026-12-07');

INSERT INTO order_items (order_id, product_id, qty, unit_price) VALUES
    (1, 1, 1, 1200), (1, 2, 2, 450),                  -- order 1: 1200 + 900       = 2100.00
    (2, 4, 1,  799), (2, 6, 4, 85.50),                -- order 2: 799  + 342       = 1141.00
    (3, 3, 1, 9500), (3, 5, 1,  650);                 -- order 3: 9500 + 650       = 10150.00

-- ===================================================================================
-- The answer
-- ===================================================================================
-- A view is a saved SELECT. It stores no data: every time you read it, the SELECT runs
-- again, so it always shows the current rows.
CREATE VIEW order_summary AS
SELECT c.full_name                   AS customer_name,
       o.order_id,
       o.order_date,
       SUM(i.qty * i.unit_price)     AS order_total
FROM orders o
JOIN customers c   ON c.customer_id = o.customer_id
JOIN order_items i ON i.order_id    = o.order_id
GROUP BY c.full_name, o.order_id, o.order_date;

SELECT * FROM order_summary ORDER BY order_id;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(order_id || '=' || order_total, ', ' ORDER BY order_id) INTO got FROM order_summary;
    IF got <> '1=2100.00, 2=1141.00, 3=10150.00' THEN RAISE EXCEPTION '32.1 wrong: %', got; END IF;

    RAISE NOTICE '32.1 is correct';
END $$;
