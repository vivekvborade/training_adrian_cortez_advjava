-- Problem 29.4: increase every price in ONE category by 10%
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\DDL_and_DML\problem4.sql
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
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(sku || '=' || price, ', ' ORDER BY sku) INTO got FROM products;
    IF got <> 'BK-001=799.00, BK-002=650.00, EL-001=1320.00, EL-002=495.00, EL-003=10450.00, ST-001=85.50' THEN
        RAISE EXCEPTION '29.4 wrong: %', got;
    END IF;
    RAISE NOTICE '29.4 is correct';
END $$;
