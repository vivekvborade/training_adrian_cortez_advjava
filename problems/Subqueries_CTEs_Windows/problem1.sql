-- Problem 31.1: products priced above the average product price
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Subqueries_CTEs_Windows\problem1.sql
-- Runs on its own: it rebuilds the schema day31 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day31 CASCADE;
CREATE SCHEMA day31;
SET search_path TO day31;

CREATE TABLE products (
    product_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100)   NOT NULL,
    category   VARCHAR(40)    NOT NULL,
    price      NUMERIC(10, 2) NOT NULL CHECK (price > 0)
);

INSERT INTO products (name, category, price) VALUES
    ('Keyboard', 'Electronics', 1200), ('Mouse', 'Electronics', 450), ('Monitor', 'Electronics', 9500),
    ('Webcam', 'Electronics', 2400), ('Effective Java', 'Books', 799), ('Clean Code', 'Books', 650),
    ('Notebook A5', 'Stationery', 85.50), ('Gel pen', 'Stationery', 120);
    -- total 15204.50 over 8 products: the average is 1900.5625

-- ===================================================================================
-- The answer
-- ===================================================================================
-- The subquery in brackets runs once and gives one number, the average.
SELECT name, category, price,
       round((SELECT avg(price) FROM products), 2) AS average_price
FROM products
WHERE price > (SELECT avg(price) FROM products)
ORDER BY price DESC;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(name, ', ' ORDER BY price DESC) INTO got
    FROM products WHERE price > (SELECT avg(price) FROM products);
    IF got <> 'Monitor, Webcam' THEN RAISE EXCEPTION '31.1 wrong: %', got; END IF;

    RAISE NOTICE '31.1 is correct';
END $$;
