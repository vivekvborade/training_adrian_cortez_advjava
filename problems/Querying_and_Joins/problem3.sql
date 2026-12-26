-- Problem 30.3: each order with the customer's name, using a join
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Querying_and_Joins\problem3.sql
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
-- INNER JOIN: only rows that match on both sides. Every order has a customer, so every
-- order is listed.
SELECT o.order_id, o.order_date, c.full_name AS customer, c.city, o.amount
FROM orders o
JOIN customers c ON c.customer_id = o.customer_id
ORDER BY o.order_date, o.order_id;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    -- 30.3: every order appears exactly once
    IF (SELECT COUNT(*) FROM orders o JOIN customers c ON c.customer_id = o.customer_id) <> (SELECT COUNT(*) FROM orders) THEN
        RAISE EXCEPTION '30.3 wrong: the join lost or repeated orders';
    END IF;

    RAISE NOTICE '30.3 is correct';
END $$;
