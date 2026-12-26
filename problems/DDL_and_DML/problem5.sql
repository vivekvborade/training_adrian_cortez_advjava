-- Problem 29.5: insert a product, or update its price if the SKU already exists (ON CONFLICT)
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\DDL_and_DML\problem5.sql
-- Runs on its own: it rebuilds the schema day29 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day29 CASCADE;
CREATE SCHEMA day29;
SET search_path TO day29;

CREATE TABLE categories (
    category_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE products (
    product_id  INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku         VARCHAR(20)    NOT NULL UNIQUE,
    name        VARCHAR(100)   NOT NULL,
    category_id INT            NOT NULL REFERENCES categories (category_id),
    price       NUMERIC(10, 2) NOT NULL CHECK (price > 0),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

INSERT INTO categories (name) VALUES ('Electronics'), ('Books'), ('Stationery');

INSERT INTO products (sku, name, category_id, price) VALUES
    ('EL-001', 'Keyboard',            1,  1200.00),
    ('EL-002', 'Mouse',               1,   450.00),
    ('EL-003', 'Monitor 24"',         1,  9500.00),
    ('BK-001', 'Effective Java',      2,   799.00),
    ('BK-002', 'Clean Code',          2,   650.00),
    ('ST-001', 'Notebook A5',         3,    85.50);

-- ===================================================================================
-- The answer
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
-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(sku || '=' || price, ', ' ORDER BY sku) INTO got FROM products WHERE sku ~ '^(BK|ST)';
    IF got <> 'BK-001=749.00, BK-002=650.00, BK-003=899.00, ST-001=85.50, ST-002=135.00' THEN
        RAISE EXCEPTION '29.5 wrong: %', got;
    END IF;
    RAISE NOTICE '29.5 is correct';
END $$;
