-- Problem 32.5: a materialized view of sales per category, and refreshing it
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Views_Functions_Triggers\problem5.sql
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

-- the normal view from 32.1, to compare with
CREATE VIEW order_summary AS
SELECT c.full_name                   AS customer_name,
       o.order_id,
       o.order_date,
       SUM(i.qty * i.unit_price)     AS order_total
FROM orders o
JOIN customers c   ON c.customer_id = o.customer_id
JOIN order_items i ON i.order_id    = o.order_id
GROUP BY c.full_name, o.order_id, o.order_date;

-- ===================================================================================
-- The answer
-- ===================================================================================
-- Unlike a view, a MATERIALIZED view runs its SELECT once and STORES the result.
-- Reading it is fast, but it doesn't change until you REFRESH it.
CREATE MATERIALIZED VIEW category_sales AS
SELECT cat.name                           AS category,
       COALESCE(SUM(i.qty), 0)            AS units_sold,
       COALESCE(SUM(i.qty * i.unit_price), 0) AS revenue
FROM categories cat
LEFT JOIN products p     ON p.category_id = cat.category_id
LEFT JOIN order_items i  ON i.product_id  = p.product_id
GROUP BY cat.name;

-- REFRESH ... CONCURRENTLY (below) needs a unique index on the materialized view
CREATE UNIQUE INDEX category_sales_category ON category_sales (category);

SELECT * FROM category_sales ORDER BY category;

-- A new order: 2 more Clean Code books for Neha
INSERT INTO orders (customer_id, order_date) VALUES (3, '2026-12-15');
INSERT INTO order_items (order_id, product_id, qty, unit_price)
VALUES ((SELECT max(order_id) FROM orders), (SELECT product_id FROM products WHERE name = 'Clean Code'), 2, 650);

-- the materialized view is now out of date: Books still shows the old numbers
SELECT 'before refresh' AS moment, * FROM category_sales WHERE category = 'Books';

-- CONCURRENTLY lets other sessions keep reading the old numbers while it refreshes.
-- (A plain REFRESH MATERIALIZED VIEW locks readers out until it finishes.)
REFRESH MATERIALIZED VIEW CONCURRENTLY category_sales;

SELECT 'after refresh' AS moment, * FROM category_sales WHERE category = 'Books';

-- the normal view needed no refresh: Neha's order is already in it
SELECT * FROM order_summary WHERE customer_name = 'Neha Iyer';

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT units_sold || '/' || revenue INTO got FROM category_sales WHERE category = 'Books';
    IF got <> '4/2749.00' THEN RAISE EXCEPTION '32.5 wrong: %', got; END IF;

    RAISE NOTICE '32.5 is correct';
END $$;
