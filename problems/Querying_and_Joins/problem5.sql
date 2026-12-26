-- Problem 30.5: categories with more than 5 products, using HAVING
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Querying_and_Joins\problem5.sql
-- Runs on its own: it rebuilds the schema day30 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day30 CASCADE;
CREATE SCHEMA day30;
SET search_path TO day30;

CREATE TABLE categories (
    category_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE products (
    product_id  INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100)   NOT NULL,
    category_id INT            NOT NULL REFERENCES categories (category_id),
    price       NUMERIC(10, 2) NOT NULL CHECK (price > 0)
);

INSERT INTO categories (name) VALUES ('Electronics'), ('Books'), ('Stationery'), ('Toys');

INSERT INTO products (name, category_id, price) VALUES
    ('Keyboard', 1, 1200), ('Mouse', 1, 450), ('Monitor', 1, 9500), ('Webcam', 1, 2400),
    ('Headphones', 1, 1999), ('USB hub', 1, 899), ('Speaker', 1, 3200),          -- Electronics: 7
    ('Effective Java', 2, 799), ('Clean Code', 2, 650), ('Head First Java', 2, 899),
    ('Refactoring', 2, 1100), ('The Pragmatic Programmer', 2, 950),               -- Books: exactly 5
    ('Notebook A5', 3, 85.50), ('Gel pen', 3, 120), ('Stapler', 3, 260),
    ('Sticky notes', 3, 60), ('Highlighter', 3, 45), ('Ruler', 3, 30);            -- Stationery: 6
                                                                                  -- Toys: none

-- ===================================================================================
-- The answer
-- ===================================================================================
-- WHERE filters rows BEFORE grouping; HAVING filters the groups AFTER counting.
SELECT c.name AS category, COUNT(*) AS products
FROM categories c
JOIN products p ON p.category_id = c.category_id
GROUP BY c.name
HAVING COUNT(*) > 5
ORDER BY products DESC;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    -- 30.5: Electronics (7) and Stationery (6), but not Books with exactly 5
    SELECT string_agg(name, ', ' ORDER BY name) INTO got
    FROM (SELECT c.name FROM categories c JOIN products p ON p.category_id = c.category_id
          GROUP BY c.name HAVING COUNT(*) > 5) x;
    IF got <> 'Electronics, Stationery' THEN RAISE EXCEPTION '30.5 wrong: %', got; END IF;

    RAISE NOTICE '30.5 is correct';
END $$;
