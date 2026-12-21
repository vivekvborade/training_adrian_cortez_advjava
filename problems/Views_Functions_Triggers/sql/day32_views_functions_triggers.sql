-- Day 32: views, functions and triggers, in the retail_db database from Day 28.5.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Views_Functions_Triggers\sql\day32_views_functions_triggers.sql
-- Everything goes into its own schema, day32, rebuilt on every run.

DROP SCHEMA IF EXISTS day32 CASCADE;
CREATE SCHEMA day32;
SET search_path TO day32;

-- ===================================================================================
-- Sample data: an order's total is the sum of its items (qty x unit price)
-- ===================================================================================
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
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()        -- 32.4 keeps this up to date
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
-- 32.1  a view showing customer name, order id and order total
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
-- 32.2  a function that returns the total number of orders for a customer id
-- ===================================================================================
-- LANGUAGE sql: the body is a single query. STABLE tells PostgreSQL it only reads data
-- (same answer within one statement), so it can be used in queries efficiently.
CREATE FUNCTION order_count(p_customer_id INT)
RETURNS INT
LANGUAGE sql
STABLE
AS $$
    SELECT COUNT(*)::int FROM orders WHERE customer_id = p_customer_id;
$$;

SELECT customer_id, full_name, order_count(customer_id) AS orders
FROM customers
ORDER BY customer_id;

-- ===================================================================================
-- 32.3  a function that returns the discounted price, given a price and a discount %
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
-- 32.4  a trigger that sets updated_at to the current time on every update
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
-- 32.5  a materialized view of sales per category, and refreshing it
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

-- the normal view from 32.1 needed no refresh: Neha's order is already in it
SELECT * FROM order_summary WHERE customer_name = 'Neha Iyer';

-- ===================================================================================
-- Self-checks
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(order_id || '=' || order_total, ', ' ORDER BY order_id) INTO got FROM order_summary;
    IF got <> '1=2100.00, 2=1141.00, 3=10150.00, 4=1300.00' THEN RAISE EXCEPTION '32.1 wrong: %', got; END IF;

    IF order_count(1) <> 2 OR order_count(2) <> 1 OR order_count(999) <> 0 THEN RAISE EXCEPTION '32.2 wrong'; END IF;

    IF discounted_price(1200, 10) <> 1080.00 OR discounted_price(799, 12.5) <> 699.13
       OR discounted_price(450, 100) <> 0 OR discounted_price(NULL, 10) IS NOT NULL THEN
        RAISE EXCEPTION '32.3 wrong';
    END IF;

    SELECT string_agg(name, ', ' ORDER BY product_id) INTO got FROM products WHERE updated_at > created_at;
    IF got <> 'Keyboard, Mouse' THEN RAISE EXCEPTION '32.4 wrong: %', got; END IF;
    IF (SELECT updated_at FROM products WHERE name = 'Mouse') < now() - INTERVAL '1 hour' THEN
        RAISE EXCEPTION '32.4 wrong: the hand-written updated_at was kept';
    END IF;

    SELECT units_sold || '/' || revenue INTO got FROM category_sales WHERE category = 'Books';
    IF got <> '4/2749.00' THEN RAISE EXCEPTION '32.5 wrong: %', got; END IF;

    RAISE NOTICE 'All 5 answers are correct for the sample data';
END $$;
