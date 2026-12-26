-- Problem 31.5: each month's revenue and the previous month's revenue, using LAG
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Subqueries_CTEs_Windows\problem5.sql
-- Runs on its own: it rebuilds the schema day31 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day31 CASCADE;
CREATE SCHEMA day31;
SET search_path TO day31;

CREATE TABLE orders (
    order_id   INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_date DATE           NOT NULL,
    amount     NUMERIC(10, 2) NOT NULL CHECK (amount >= 0)
);

INSERT INTO orders (order_date, amount) VALUES
    ('2026-07-04', 12000), ('2026-07-19',  8000),               -- July: 20000
    ('2026-08-02', 15000), ('2026-08-27', 10000),               -- August: 25000
                                                                -- September: no orders
    ('2026-10-11', 18000),                                      -- October: 18000
    ('2026-11-05', 30000), ('2026-11-21', 6000),                -- November: 36000
    ('2026-12-03', 27000);                                      -- December: 27000

-- ===================================================================================
-- The answer
-- ===================================================================================
-- LAG(x) reads x from the previous row in the window's order.
-- Months with no orders would simply be missing, and LAG would then compare October with
-- August. So first make a row for EVERY month (generate_series) and give empty months 0.
WITH months AS (
    SELECT generate_series(date_trunc('month', MIN(order_date)),
                           date_trunc('month', MAX(order_date)),
                           INTERVAL '1 month')::date AS month
    FROM orders
),
monthly AS (
    SELECT m.month, COALESCE(SUM(o.amount), 0) AS revenue
    FROM months m
    LEFT JOIN orders o ON date_trunc('month', o.order_date) = m.month
    GROUP BY m.month
)
SELECT to_char(month, 'Mon YYYY')                        AS month,
       revenue,
       LAG(revenue) OVER (ORDER BY month)                AS previous_month,
       revenue - LAG(revenue) OVER (ORDER BY month)      AS change,
       round(100.0 * (revenue - LAG(revenue) OVER (ORDER BY month))
             / NULLIF(LAG(revenue) OVER (ORDER BY month), 0), 1) AS change_percent
FROM monthly
ORDER BY monthly.month;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(to_char(month, 'Mon') || '=' || revenue || '<' || COALESCE(prev::text, '-'), ', ' ORDER BY month) INTO got
    FROM (SELECT month, revenue, LAG(revenue) OVER (ORDER BY month) AS prev
          FROM (SELECT m.month, COALESCE(SUM(o.amount), 0) AS revenue
                FROM generate_series(DATE '2026-07-01', DATE '2026-12-01', INTERVAL '1 month') m(month)
                LEFT JOIN orders o ON date_trunc('month', o.order_date) = m.month
                GROUP BY m.month) monthly) x;
    IF got <> 'Jul=20000.00<-, Aug=25000.00<20000.00, Sep=0<25000.00, Oct=18000.00<0, Nov=36000.00<18000.00, Dec=27000.00<36000.00' THEN
        RAISE EXCEPTION '31.5 wrong: %', got;
    END IF;

    RAISE NOTICE '31.5 is correct';
END $$;
