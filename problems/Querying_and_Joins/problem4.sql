-- Problem 30.4: customers who have never placed an order
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Querying_and_Joins\problem4.sql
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
-- The clearest way: NOT EXISTS
SELECT c.customer_id, c.full_name, c.city
FROM customers c
WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = c.customer_id)
ORDER BY c.full_name;

-- The same answer with LEFT JOIN: customers whose joined order row is empty
SELECT c.customer_id, c.full_name, c.city
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
WHERE o.order_id IS NULL
ORDER BY c.full_name;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    -- 30.4: the three who never ordered
    SELECT string_agg(full_name, ', ' ORDER BY full_name) INTO got
    FROM customers c WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = c.customer_id);
    IF got <> 'Bhavna Kulkarni, Neha Iyer, Zubin Dastur' THEN RAISE EXCEPTION '30.4 wrong: %', got; END IF;

    RAISE NOTICE '30.4 is correct';
END $$;
