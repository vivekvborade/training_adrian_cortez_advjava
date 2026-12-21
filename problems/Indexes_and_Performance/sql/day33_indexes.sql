-- Day 33: indexes and performance, in the retail_db database from Day 28.5.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Indexes_and_Performance\sql\day33_indexes.sql
-- Everything goes into its own schema, day33, rebuilt on every run (it takes a few seconds).
-- Your timings will differ from the README's: they depend on the computer.

DROP SCHEMA IF EXISTS day33 CASCADE;
CREATE SCHEMA day33;
SET search_path TO day33;

-- Parallel workers add extra lines (Gather, Workers) to the plans. Switching them off for
-- this session keeps the plans short and easy to compare. It changes nothing else.
SET max_parallel_workers_per_gather = 0;

-- ===================================================================================
-- 33.1  100,000 rows in an orders table, using generate_series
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

SELECT count(*) AS orders, count(DISTINCT customer_id) AS customers,
       min(order_date) AS first_day, max(order_date) AS last_day,
       pg_size_pretty(pg_relation_size('orders')) AS table_size
FROM orders;

SELECT status, count(*) AS orders, round(100.0 * count(*) / sum(count(*)) OVER (), 1) AS percent
FROM orders GROUP BY status ORDER BY orders DESC;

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

-- The queries we're going to speed up, and a table to collect the results
CREATE TABLE timing (
    problem TEXT, query TEXT, sql TEXT,
    before_plan TEXT, before_ms NUMERIC,
    after_plan  TEXT, after_ms  NUMERIC
);

INSERT INTO timing (problem, query, sql) VALUES
    ('33.2/33.3', 'one customer''s orders',
     'SELECT * FROM orders WHERE customer_id = 4242'),
    ('33.4', 'SHIPPED orders in one week',
     'SELECT * FROM orders WHERE status = ''SHIPPED'' AND order_date BETWEEN ''2026-03-01'' AND ''2026-03-07'''),
    ('33.5', 'the 20 oldest PENDING orders',
     'SELECT * FROM orders WHERE status = ''PENDING'' ORDER BY order_date LIMIT 20');

UPDATE timing SET before_plan = plan_of(sql), before_ms = average_ms(sql);

-- ===================================================================================
-- 33.2  EXPLAIN ANALYZE on a query filtering by customer_id, before any index
-- ===================================================================================
-- EXPLAIN shows the plan; ANALYZE also RUNS the query and adds the real time and rows.
-- BUFFERS adds how many 8 KB pages were read. COSTS OFF hides the planner's estimates.
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE customer_id = 4242;

-- ===================================================================================
-- 33.3  an index on customer_id, then the same query again
-- ===================================================================================
CREATE INDEX orders_customer_id ON orders (customer_id);
ANALYZE orders;
UPDATE timing SET after_plan = plan_of(sql), after_ms = average_ms(sql) WHERE problem = '33.2/33.3';

EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE customer_id = 4242;

-- ===================================================================================
-- 33.4  a composite index on (status, order_date), and a query that uses both columns
-- ===================================================================================
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE status = 'SHIPPED' AND order_date BETWEEN '2026-03-01' AND '2026-03-07';

CREATE INDEX orders_status_order_date ON orders (status, order_date);
ANALYZE orders;
UPDATE timing SET after_plan = plan_of(sql), after_ms = average_ms(sql) WHERE problem = '33.4';

EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE status = 'SHIPPED' AND order_date BETWEEN '2026-03-01' AND '2026-03-07';

-- Column ORDER matters: the index is sorted by status first, then by date inside each
-- status, like a phone book sorted by surname, then first name.
-- A query on order_date ALONE has no status to start from. PostgreSQL 18 and later can
-- still use the index with a "skip scan": a few separate searches, about one per status
-- (EXPLAIN ANALYZE shows them as "Index Searches"; 9 here),
-- which works here only because status has just 4 different values. Older versions, or a
-- first column with thousands of values, would read the whole table instead.
EXPLAIN (ANALYZE, COSTS OFF)
SELECT * FROM orders WHERE order_date = '2026-03-01';

-- ===================================================================================
-- 33.5  a partial index on orders WHERE status = 'PENDING'
-- ===================================================================================
-- A partial index holds ONLY the rows that match its WHERE: here the 3% of orders that are
-- still pending. It's small, and it stays small as delivered orders pile up.

-- set 33.4's index aside for a moment, so this compares "no index" with "partial index"
-- (33.4's index would also help this query, because it starts with status)
DROP INDEX orders_status_order_date;

EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE status = 'PENDING' ORDER BY order_date LIMIT 20;

CREATE INDEX orders_pending_by_date ON orders (order_date) WHERE status = 'PENDING';
ANALYZE orders;
UPDATE timing SET after_plan = plan_of(sql), after_ms = average_ms(sql) WHERE problem = '33.5';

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

-- put 33.4's index back. Both now suit the PENDING query; the planner picks one by cost.
CREATE INDEX orders_status_order_date ON orders (status, order_date);
ANALYZE orders;
SELECT plan_of('SELECT * FROM orders WHERE status = ''PENDING'' ORDER BY order_date LIMIT 20') AS pending_query_with_both_indexes;

-- ===================================================================================
-- Before and after each index, averaged over 50 runs each
-- ===================================================================================
SELECT problem, query, before_plan, before_ms, after_plan, after_ms,
       round(before_ms / NULLIF(after_ms, 0), 1) AS times_faster
FROM timing ORDER BY problem;

SELECT indexname, pg_size_pretty(pg_relation_size(format('%I.%I', schemaname, indexname))) AS size
FROM pg_indexes WHERE schemaname = 'day33' ORDER BY indexname;

-- ===================================================================================
-- Self-checks: each query used the index made for it, and got faster
-- ===================================================================================
DO $$
DECLARE
    t RECORD;
    expected TEXT;
BEGIN
    IF (SELECT count(*) FROM orders) <> 100000 THEN RAISE EXCEPTION '33.1 wrong: not 100000 rows'; END IF;
    FOR t IN SELECT * FROM timing LOOP
        expected := CASE t.problem WHEN '33.2/33.3' THEN 'orders_customer_id'
                                   WHEN '33.4'      THEN 'orders_status_order_date'
                                   ELSE                  'orders_pending_by_date' END;
        IF t.before_plan NOT LIKE 'Seq Scan%' THEN
            RAISE EXCEPTION '% wrong: before the index it should read the whole table, but: %', t.problem, t.before_plan;
        END IF;
        IF t.after_plan NOT LIKE '%' || expected || '%' THEN
            RAISE EXCEPTION '% wrong: % is not used: %', t.problem, expected, t.after_plan;
        END IF;
        IF t.after_ms >= t.before_ms THEN
            RAISE EXCEPTION '% wrong: not faster with the index (% ms vs % ms)', t.problem, t.after_ms, t.before_ms;
        END IF;
    END LOOP;
    RAISE NOTICE 'All 5 answers check out: every query used its index and got faster';
END $$;
