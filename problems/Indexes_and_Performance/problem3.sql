-- Problem 33.3: an index on customer_id, then the same query again
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Indexes_and_Performance\problem3.sql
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

-- A helper for fair timings: run a query many times and give the average in milliseconds.
-- (One EXPLAIN ANALYZE run can be thrown off by whatever else the computer is doing.)
CREATE FUNCTION average_ms(query TEXT, runs INT DEFAULT 50)
RETURNS NUMERIC
LANGUAGE plpgsql
AS $$
DECLARE
    started TIMESTAMPTZ;
BEGIN
    EXECUTE query;                                   -- one run first, to warm the cache
    started := clock_timestamp();
    FOR i IN 1..runs LOOP
        EXECUTE query;
    END LOOP;
    RETURN round(extract(epoch FROM clock_timestamp() - started) * 1000 / runs, 3);
END;
$$;

-- A helper that says which way PostgreSQL reads the table for a query
CREATE FUNCTION plan_of(query TEXT)
RETURNS TEXT
LANGUAGE plpgsql
AS $$
DECLARE
    plan_line TEXT;
    found     TEXT := '';
BEGIN
    FOR plan_line IN EXECUTE 'EXPLAIN (COSTS OFF) ' || query LOOP
        IF plan_line ~ '(Seq Scan|Index Only Scan|Index Scan|Bitmap Index Scan)' THEN
            found := found || CASE WHEN found = '' THEN '' ELSE ' + ' END
                           || substring(plan_line FROM '(Seq Scan|Index Only Scan|Index Scan|Bitmap Index Scan)')
                           || COALESCE(' ' || substring(plan_line FROM ' ((?:using|on) \w+)'), '');
        END IF;
    END LOOP;
    RETURN found;
END;
$$;

-- The query to speed up, and a table to collect its plan and time before and after
CREATE TABLE timing (
    query TEXT, sql TEXT,
    before_plan TEXT, before_ms NUMERIC,
    after_plan  TEXT, after_ms  NUMERIC
);

INSERT INTO timing (query, sql) VALUES
    ('one customer''s orders',
     'SELECT * FROM orders WHERE customer_id = 4242');

UPDATE timing SET before_plan = plan_of(sql), before_ms = average_ms(sql);

-- ===================================================================================
-- The answer
-- ===================================================================================
-- before the index
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE customer_id = 4242;

CREATE INDEX orders_customer_id ON orders (customer_id);
ANALYZE orders;
UPDATE timing SET after_plan = plan_of(sql), after_ms = average_ms(sql);

EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE customer_id = 4242;

-- ===================================================================================
-- Before and after the index, averaged over 50 runs each
-- ===================================================================================
SELECT query, before_plan, before_ms, after_plan, after_ms,
       round(before_ms / NULLIF(after_ms, 0), 1) AS times_faster
FROM timing;

SELECT indexname, pg_size_pretty(pg_relation_size(format('%I.%I', schemaname, indexname))) AS size
FROM pg_indexes WHERE schemaname = 'day33' ORDER BY indexname;

-- ===================================================================================
-- Self-check: the query used the index made for it, and got faster
-- ===================================================================================
DO $$
DECLARE
    t timing;
BEGIN
    SELECT * INTO t FROM timing;
    IF t.before_plan NOT LIKE 'Seq Scan%' THEN
        RAISE EXCEPTION '33.3 wrong: before the index it should read the whole table, but: %', t.before_plan;
    END IF;
    IF t.after_plan NOT LIKE '%orders_customer_id%' THEN
        RAISE EXCEPTION '33.3 wrong: orders_customer_id is not used: %', t.after_plan;
    END IF;
    IF t.after_ms >= t.before_ms THEN
        RAISE EXCEPTION '33.3 wrong: not faster with the index (% ms vs % ms)', t.after_ms, t.before_ms;
    END IF;
    RAISE NOTICE '33.3 is correct';
END $$;
