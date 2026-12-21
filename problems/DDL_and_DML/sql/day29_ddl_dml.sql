-- Day 29: DDL and DML, in the retail_db database from Day 28.5.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\DDL_and_DML\sql\day29_ddl_dml.sql
-- The tables go into their own schema, day29, so the file can't clash with your tables.
-- It starts by dropping that schema, so you can run it again any time.
--
-- DDL (Data Definition Language) = statements that define tables: CREATE, ALTER, DROP
-- DML (Data Manipulation Language) = statements that change rows: INSERT, UPDATE, DELETE

DROP SCHEMA IF EXISTS day29 CASCADE;
CREATE SCHEMA day29;
SET search_path TO day29;

-- ===================================================================================
-- 29.1  customers and orders, with a foreign key between them
-- ===================================================================================
CREATE TABLE customers (
    customer_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)  NOT NULL,
    email       VARCHAR(120) NOT NULL UNIQUE,
    city        VARCHAR(60)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE orders (
    order_id    INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- the foreign key: every order must belong to a customer that exists
    customer_id INT            NOT NULL REFERENCES customers (customer_id) ON DELETE RESTRICT,
    order_date  DATE           NOT NULL DEFAULT CURRENT_DATE,
    status      VARCHAR(10)    NOT NULL DEFAULT 'PENDING'
                CHECK (status IN ('PENDING', 'SHIPPED', 'DELIVERED', 'CANCELLED')),
    amount      NUMERIC(10, 2) NOT NULL CHECK (amount >= 0)
);

-- ===================================================================================
-- 29.3  insert 5 customers in ONE insert statement
-- ===================================================================================
-- One statement with several VALUES rows: one trip to the server, and all 5 or none.
INSERT INTO customers (full_name, email, city) VALUES
    ('Asha Patil',    'asha@example.com',   'Pune'),
    ('Rohan Mehta',   'rohan@example.com',  'Mumbai'),
    ('Neha Iyer',     'neha@example.com',   'Chennai'),
    ('Kiran Joshi',   'kiran@example.com',  'Pune'),
    ('Farhan Shaikh', 'farhan@example.com', 'Bengaluru')
RETURNING customer_id, full_name, city;          -- RETURNING shows the ids the database chose

INSERT INTO orders (customer_id, order_date, status, amount) VALUES
    (1, '2026-12-01', 'DELIVERED', 2400.00),
    (1, '2026-12-10', 'PENDING',    450.00),
    (2, '2026-12-05', 'SHIPPED',   9500.00);

-- The foreign key at work
DO $$
BEGIN
    INSERT INTO orders (customer_id, amount) VALUES (999, 100);
    RAISE EXCEPTION 'the foreign key did not stop it';
EXCEPTION WHEN foreign_key_violation THEN
    RAISE NOTICE 'Refused, as it should be: an order for customer 999, who does not exist';
END $$;

DO $$
BEGIN
    DELETE FROM customers WHERE email = 'asha@example.com';
    RAISE EXCEPTION 'the foreign key did not stop it';
-- RESTRICT has its own error code (23001), the default NO ACTION gives foreign_key_violation (23503)
EXCEPTION WHEN restrict_violation OR foreign_key_violation THEN
    RAISE NOTICE 'Refused, as it should be: deleting Asha, who still has orders (ON DELETE RESTRICT)';
END $$;

-- ===================================================================================
-- 29.2  a CHECK so a product's price must be greater than 0
-- ===================================================================================
CREATE TABLE categories (
    category_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE products (
    product_id  INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku         VARCHAR(20)    NOT NULL UNIQUE,      -- 29.5 needs this to be unique
    name        VARCHAR(100)   NOT NULL,
    category_id INT            NOT NULL REFERENCES categories (category_id),
    price       NUMERIC(10, 2) NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

-- "Add" a CHECK to a table that already exists. (Written inside CREATE TABLE, it would be
-- CHECK (price > 0) after the column.) Naming it makes the error message easy to read.
ALTER TABLE products ADD CONSTRAINT price_must_be_positive CHECK (price > 0);

INSERT INTO categories (name) VALUES ('Electronics'), ('Books'), ('Stationery');

INSERT INTO products (sku, name, category_id, price) VALUES
    ('EL-001', 'Keyboard',            1,  1200.00),
    ('EL-002', 'Mouse',               1,   450.00),
    ('EL-003', 'Monitor 24"',         1,  9500.00),
    ('BK-001', 'Effective Java',      2,   799.00),
    ('BK-002', 'Clean Code',          2,   650.00),
    ('ST-001', 'Notebook A5',         3,    85.50);

DO $$
BEGIN
    INSERT INTO products (sku, name, category_id, price) VALUES ('ST-009', 'Free pen', 3, 0);
    RAISE EXCEPTION 'the CHECK did not stop it';
EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'Refused, as it should be: a price of 0 (%)', SQLERRM;
END $$;

DO $$
BEGIN
    UPDATE products SET price = -10 WHERE sku = 'BK-001';
    RAISE EXCEPTION 'the CHECK did not stop it';
EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'Refused, as it should be: changing a price to -10';
END $$;

-- ===================================================================================
-- 29.4  increase every price in ONE category by 10%
-- ===================================================================================
SELECT p.sku, p.name, p.price AS price_before
FROM products p JOIN categories c ON c.category_id = p.category_id
WHERE c.name = 'Electronics'
ORDER BY p.sku;

UPDATE products
SET price      = round(price * 1.10, 2),            -- keep 2 decimal places
    updated_at = now()
WHERE category_id = (SELECT category_id FROM categories WHERE name = 'Electronics')
RETURNING sku, name, price AS price_after;

-- the other categories didn't change
SELECT c.name AS category, p.sku, p.price
FROM products p JOIN categories c ON c.category_id = p.category_id
ORDER BY p.sku;

-- ===================================================================================
-- 29.5  insert a product, or update its price if the SKU already exists (ON CONFLICT)
-- ===================================================================================
-- This is called an "upsert". ON CONFLICT (sku) needs a UNIQUE constraint on sku.
-- EXCLUDED is the row we tried to insert, so EXCLUDED.price is the new price.
-- (xmax = 0) is a PostgreSQL trick: true when the row was inserted, false when updated.

-- a new SKU: inserted
INSERT INTO products (sku, name, category_id, price)
VALUES ('ST-002', 'Gel pen (pack of 5)', 3, 120.00)
ON CONFLICT (sku) DO UPDATE
    SET price = EXCLUDED.price, updated_at = now()
RETURNING sku, name, price, (xmax = 0) AS inserted;

-- the same SKU again with a new price: updated, not duplicated
INSERT INTO products (sku, name, category_id, price)
VALUES ('ST-002', 'Gel pen (pack of 5)', 3, 135.00)
ON CONFLICT (sku) DO UPDATE
    SET price = EXCLUDED.price, updated_at = now()
RETURNING sku, name, price, (xmax = 0) AS inserted;

-- a price list with several rows at once: two existing SKUs and one new one
INSERT INTO products (sku, name, category_id, price) VALUES
    ('BK-001', 'Effective Java',      2,  749.00),
    ('BK-002', 'Clean Code',          2,  650.00),     -- same price as before
    ('BK-003', 'Head First Java',     2,  899.00)
ON CONFLICT (sku) DO UPDATE
    SET price = EXCLUDED.price, updated_at = now()
    WHERE products.price IS DISTINCT FROM EXCLUDED.price   -- skip rows whose price is the same
RETURNING sku, name, price, (xmax = 0) AS inserted;

-- Even through an upsert, the CHECK still protects the price
DO $$
BEGIN
    INSERT INTO products (sku, name, category_id, price) VALUES ('ST-002', 'Gel pen (pack of 5)', 3, -1)
    ON CONFLICT (sku) DO UPDATE SET price = EXCLUDED.price;
    RAISE EXCEPTION 'the CHECK did not stop it';
EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'Refused, as it should be: an upsert that would set the price to -1';
END $$;

SELECT sku, name, price FROM products ORDER BY sku;
SELECT count(*) AS products, count(DISTINCT sku) AS different_skus FROM products;
