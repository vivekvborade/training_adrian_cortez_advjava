-- Problem 30.2: the total number of orders per customer
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Querying_and_Joins\problem2.sql
-- Runs on its own: it rebuilds the schema day30 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day30 CASCADE;
CREATE SCHEMA day30;
SET search_path TO day30;

CREATE TABLE customers (
    customer_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)  NOT NULL,
    city        VARCHAR(60)  NOT NULL
);

CREATE TABLE orders (
    order_id    INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id INT            NOT NULL REFERENCES customers (customer_id),
    order_date  DATE           NOT NULL,
    amount      NUMERIC(10, 2) NOT NULL CHECK (amount >= 0)
);

INSERT INTO customers (full_name, city) VALUES
    ('Kiran Joshi',   'Pune'),        -- 1
    ('Rohan Mehta',   'Mumbai'),      -- 2
    ('Asha Patil',    'Pune'),        -- 3
    ('Neha Iyer',     'Chennai'),     -- 4  never orders
    ('Farhan Shaikh', 'Bengaluru'),   -- 5
    ('Bhavna Kulkarni', 'Pune'),      -- 6  never orders
    ('Zubin Dastur',  'Mumbai');      -- 7  never orders

INSERT INTO orders (customer_id, order_date, amount) VALUES
    (1, '2026-11-02', 1200.00),
    (3, '2026-11-05',  450.00),
    (1, '2026-11-18', 9500.00),
    (2, '2026-11-20',  799.00),
    (3, '2026-12-01',  650.00),
    (1, '2026-12-03',   85.50),
    (5, '2026-12-08', 2400.00),
    (3, '2026-12-12', 1320.00);

-- ===================================================================================
-- The answer
-- ===================================================================================
-- LEFT JOIN keeps customers with no orders. COUNT(o.order_id) counts only real orders,
-- so they get 0. (COUNT(*) would count the empty row and wrongly give them 1.)
SELECT c.customer_id, c.full_name, COUNT(o.order_id) AS orders
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
GROUP BY c.customer_id, c.full_name
ORDER BY orders DESC, c.full_name;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    -- 30.2: all 7 customers are listed, and the 3 without orders have 0
    SELECT string_agg(full_name || '=' || n, ', ' ORDER BY full_name) INTO got
    FROM (SELECT c.full_name, COUNT(o.order_id) AS n
          FROM customers c LEFT JOIN orders o ON o.customer_id = c.customer_id
          GROUP BY c.customer_id, c.full_name) x;
    IF got <> 'Asha Patil=3, Bhavna Kulkarni=0, Farhan Shaikh=1, Kiran Joshi=3, Neha Iyer=0, Rohan Mehta=1, Zubin Dastur=0' THEN
        RAISE EXCEPTION '30.2 wrong: %', got;
    END IF;

    RAISE NOTICE '30.2 is correct';
END $$;
