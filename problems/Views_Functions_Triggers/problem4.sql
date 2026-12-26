-- Problem 32.4: a trigger that sets updated_at to the current time on every update
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Views_Functions_Triggers\problem4.sql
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
-- Two parts: a trigger FUNCTION (what to do) and the TRIGGER (when to do it).
-- BEFORE UPDATE ... FOR EACH ROW runs once per changed row, before it is saved, and may
-- change NEW, the version of the row about to be saved.
CREATE FUNCTION set_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;                 -- return the row to save (returning NULL would skip the update)
END;
$$;

CREATE TRIGGER products_set_updated_at
BEFORE UPDATE ON products
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();

-- Pretend the products were last changed long ago (this UPDATE fires the trigger too,
-- so switch it off just for this setup step)
ALTER TABLE products DISABLE TRIGGER products_set_updated_at;
UPDATE products SET created_at = '2026-01-01 09:00+05:30', updated_at = '2026-01-01 09:00+05:30';
ALTER TABLE products ENABLE TRIGGER products_set_updated_at;

UPDATE products SET price = 1250 WHERE name = 'Keyboard';

-- Even someone who sets updated_at by hand gets the real time instead
UPDATE products SET price = 475, updated_at = '1999-12-31 00:00+00' WHERE name = 'Mouse';

SELECT name, price,
       updated_at::date = CURRENT_DATE AS changed_today,
       updated_at > created_at        AS updated_after_created
FROM products
ORDER BY product_id;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(name, ', ' ORDER BY product_id) INTO got FROM products WHERE updated_at > created_at;
    IF got <> 'Keyboard, Mouse' THEN RAISE EXCEPTION '32.4 wrong: %', got; END IF;
    IF (SELECT updated_at FROM products WHERE name = 'Mouse') < now() - INTERVAL '1 hour' THEN
        RAISE EXCEPTION '32.4 wrong: the hand-written updated_at was kept';
    END IF;

    RAISE NOTICE '32.4 is correct';
END $$;
