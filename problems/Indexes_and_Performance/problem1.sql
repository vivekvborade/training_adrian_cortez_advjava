-- Problem 33.1: 100,000 rows in an orders table, using generate_series
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Indexes_and_Performance\problem1.sql
-- Runs on its own: it rebuilds the schema day33 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day33 CASCADE;
CREATE SCHEMA day33;
SET search_path TO day33;

CREATE TABLE orders (
    order_id    INT            PRIMARY KEY,
    customer_id INT            NOT NULL,
    status      VARCHAR(10)    NOT NULL,
    order_date  DATE           NOT NULL,
    amount      NUMERIC(10, 2) NOT NULL
);

-- setseed makes random() give the same numbers on every run, so the data is the same each time
SELECT setseed(0.33);

-- generate_series(1, 100000) makes the numbers 1 to 100000, one row each.
-- About 20 orders per customer (5000 customers); most orders are delivered, 3% are pending.
INSERT INTO orders (order_id, customer_id, status, order_date, amount)
SELECT n,
       1 + floor(random() * 5000)::int,
       CASE WHEN r < 0.80 THEN 'DELIVERED'
            WHEN r < 0.90 THEN 'SHIPPED'
            WHEN r < 0.97 THEN 'CANCELLED'
            ELSE 'PENDING' END,
       DATE '2025-01-01' + floor(random() * 730)::int,          -- any day in 2025 or 2026
       round((50 + random() * 9950)::numeric, 2)
FROM (SELECT n, random() AS r FROM generate_series(1, 100000) AS n) AS numbers;   -- r picks the status

-- ANALYZE collects statistics (how many rows, which values are common). The planner uses
-- them to choose between reading the whole table and using an index.
ANALYZE orders;

SELECT count(*) AS orders, count(DISTINCT customer_id) AS customers,
       min(order_date) AS first_day, max(order_date) AS last_day,
       pg_size_pretty(pg_relation_size('orders')) AS table_size
FROM orders;

SELECT status, count(*) AS orders, round(100.0 * count(*) / sum(count(*)) OVER (), 1) AS percent
FROM orders GROUP BY status ORDER BY orders DESC;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    IF (SELECT count(*) FROM orders) <> 100000 THEN RAISE EXCEPTION '33.1 wrong: not 100000 rows'; END IF;
    RAISE NOTICE '33.1 is correct';
END $$;
