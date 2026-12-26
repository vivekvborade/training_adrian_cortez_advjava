-- Problem 32.3: a function that returns the discounted price, given a price and a discount %
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Views_Functions_Triggers\problem3.sql
-- Runs on its own: it rebuilds the schema day32 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day32 CASCADE;
CREATE SCHEMA day32;
SET search_path TO day32;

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

INSERT INTO categories (name) VALUES ('Electronics'), ('Books'), ('Stationery');

INSERT INTO products (name, category_id, price) VALUES
    ('Keyboard', 1, 1200), ('Mouse', 1, 450), ('Monitor', 1, 9500),
    ('Effective Java', 2, 799), ('Clean Code', 2, 650),
    ('Notebook A5', 3, 85.50);

-- ===================================================================================
-- The answer
-- ===================================================================================
-- LANGUAGE plpgsql: can have IF and RAISE. IMMUTABLE: the answer depends only on the
-- arguments (no tables), so PostgreSQL may work it out once and reuse it.
CREATE FUNCTION discounted_price(p_price NUMERIC, p_discount_percent NUMERIC)
RETURNS NUMERIC
LANGUAGE plpgsql
IMMUTABLE
AS $$
BEGIN
    IF p_price IS NULL OR p_discount_percent IS NULL THEN
        RETURN NULL;                                  -- nothing known in, nothing known out
    END IF;
    IF p_price < 0 THEN
        RAISE EXCEPTION 'price can''t be negative: %', p_price;
    END IF;
    IF p_discount_percent < 0 OR p_discount_percent > 100 THEN
        RAISE EXCEPTION 'discount must be between 0 and 100 percent, not %', p_discount_percent;
    END IF;
    RETURN round(p_price * (100 - p_discount_percent) / 100, 2);
END;
$$;

SELECT discounted_price(1200, 10)   AS "1200 less 10%",
       discounted_price(799, 12.5)  AS "799 less 12.5%",
       discounted_price(85.50, 0)   AS "85.50 less 0%",
       discounted_price(450, 100)   AS "450 less 100%";

-- used on a table: every product at 15% off
SELECT name, price, discounted_price(price, 15) AS sale_price FROM products ORDER BY product_id;

DO $$
BEGIN
    PERFORM discounted_price(1000, 120);
    RAISE EXCEPTION 'the function accepted 120%%';
EXCEPTION WHEN raise_exception THEN
    IF SQLERRM LIKE 'the function accepted%' THEN RAISE; END IF;
    RAISE NOTICE 'Refused, as it should be: %', SQLERRM;
END $$;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    IF discounted_price(1200, 10) <> 1080.00 OR discounted_price(799, 12.5) <> 699.13
       OR discounted_price(450, 100) <> 0 OR discounted_price(NULL, 10) IS NOT NULL THEN
        RAISE EXCEPTION '32.3 wrong';
    END IF;

    RAISE NOTICE '32.3 is correct';
END $$;
