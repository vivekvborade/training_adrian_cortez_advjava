-- Problem 33.2: EXPLAIN ANALYZE on a query filtering by customer_id, before any index
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Indexes_and_Performance\problem2.sql
-- Runs on its own: it rebuilds the schema day33 with just the tables this problem needs.

-- Parallel workers add extra lines (Gather, Workers) to the plans. Switching them off for
-- this session keeps the plans short and easy to compare. It changes nothing else.
SET max_parallel_workers_per_gather = 0;

DROP SCHEMA IF EXISTS day33 CASCADE;
CREATE SCHEMA day33;
SET search_path TO day33;

-- ===================================================================================
-- The 100,000 orders from 33.1
-- ===================================================================================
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

-- ===================================================================================
-- The answer
-- ===================================================================================
-- EXPLAIN shows the plan; ANALYZE also RUNS the query and adds the real time and rows.
-- BUFFERS adds how many 8 KB pages were read. COSTS OFF hides the planner's estimates.
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE customer_id = 4242;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    plan_line TEXT;
BEGIN
    EXECUTE 'EXPLAIN (COSTS OFF) SELECT * FROM orders WHERE customer_id = 4242' INTO plan_line;   -- first line
    IF plan_line NOT LIKE 'Seq Scan%' THEN RAISE EXCEPTION '33.2 wrong: with no index it should read the whole table, but: %', plan_line; END IF;
    RAISE NOTICE '33.2 is correct';
END $$;
