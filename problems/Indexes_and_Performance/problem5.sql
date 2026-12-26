-- Problem 33.5: a partial index on orders WHERE status = 'PENDING'
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Indexes_and_Performance\problem5.sql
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
    ('the 20 oldest PENDING orders',
     'SELECT * FROM orders WHERE status = ''PENDING'' ORDER BY order_date LIMIT 20');

UPDATE timing SET before_plan = plan_of(sql), before_ms = average_ms(sql);

-- ===================================================================================
-- The answer
-- ===================================================================================
-- A partial index holds ONLY the rows that match its WHERE: here the 3% of orders that are
-- still pending. It's small, and it stays small as delivered orders pile up.

EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE status = 'PENDING' ORDER BY order_date LIMIT 20;

CREATE INDEX orders_pending_by_date ON orders (order_date) WHERE status = 'PENDING';
ANALYZE orders;
UPDATE timing SET after_plan = plan_of(sql), after_ms = average_ms(sql);

EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE status = 'PENDING' ORDER BY order_date LIMIT 20;

-- The partial index is only for PENDING: a query for another status can't use it
SELECT plan_of('SELECT * FROM orders WHERE status = ''PENDING'' ORDER BY order_date LIMIT 20') AS pending_query,
       plan_of('SELECT * FROM orders WHERE status = ''SHIPPED'' ORDER BY order_date LIMIT 20') AS shipped_query;

-- Size: the partial index against the same index over every row
CREATE INDEX orders_all_by_date ON orders (order_date);
SELECT pg_size_pretty(pg_relation_size('orders_pending_by_date')) AS partial_index_pending_only,
       pg_size_pretty(pg_relation_size('orders_all_by_date'))     AS same_index_on_all_rows;
DROP INDEX orders_all_by_date;

-- Now add 33.4's index as well. Both suit the PENDING query; the planner picks one by cost.
CREATE INDEX orders_status_order_date ON orders (status, order_date);
ANALYZE orders;
SELECT plan_of('SELECT * FROM orders WHERE status = ''PENDING'' ORDER BY order_date LIMIT 20') AS pending_query_with_both_indexes;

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
        RAISE EXCEPTION '33.5 wrong: before the index it should read the whole table, but: %', t.before_plan;
    END IF;
    IF t.after_plan NOT LIKE '%orders_pending_by_date%' THEN
        RAISE EXCEPTION '33.5 wrong: orders_pending_by_date is not used: %', t.after_plan;
    END IF;
    IF t.after_ms >= t.before_ms THEN
        RAISE EXCEPTION '33.5 wrong: not faster with the index (% ms vs % ms)', t.after_ms, t.before_ms;
    END IF;
    RAISE NOTICE '33.5 is correct';
END $$;
