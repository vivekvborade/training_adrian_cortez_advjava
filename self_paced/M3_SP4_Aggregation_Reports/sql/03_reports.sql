-- M3 SP4: aggregation reports.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP4_Aggregation_Reports\sql\03_reports.sql
-- Run 01 and 02 first. This file changes no data (its views are TEMP and vanish when psql
-- ends), so it can be run as often as you like.
--
-- Each report is a TEMP VIEW: the file shows the view, and the self-check at the end tests
-- that SAME view against a calculation done a different way.
--
-- Two decisions every report shares:
--  * REVENUE counts only orders that were actually sold: not CANCELLED, not PENDING (unpaid).
--    The view "sales" holds that rule in one place.
--  * DATES are read in India time. order_date is a timestamptz (a moment in time); which
--    month or weekday it falls on depends on the time zone. With this data, 21 of the 100
--    orders fall on a different weekday in London time than in India time. So every report
--    says AT TIME ZONE 'Asia/Kolkata' instead of trusting the session's setting.

SET search_path TO retail_sp4;

CREATE OR REPLACE TEMP VIEW sales AS             -- one row per order line that counts as revenue
SELECT o.order_id, o.customer_id,
       (o.order_date AT TIME ZONE 'Asia/Kolkata') AS local_time,
       i.product_id, i.qty * i.unit_price AS amount
FROM retail_sp4.orders o
JOIN retail_sp4.order_items i ON i.order_id = o.order_id
WHERE o.status NOT IN ('CANCELLED', 'PENDING');

SELECT count(DISTINCT order_id) AS orders_counted, SUM(amount) AS total_revenue FROM sales;

-- ===================================================================================
-- 1. Monthly revenue for the last 12 months
--    "Last 12 months" = the month of the newest sale and the 11 before it. Using the newest
--    sale (not today) keeps the answer the same whenever you run it; for a live report use
--    date_trunc('month', now() AT TIME ZONE 'Asia/Kolkata') instead.
--    generate_series makes all 12 months, so a month with no sales shows 0 instead of
--    being missing.
-- ===================================================================================
CREATE OR REPLACE TEMP VIEW report_monthly AS
WITH months AS (
    SELECT generate_series(
               date_trunc('month', (SELECT max(local_time) FROM sales)) - INTERVAL '11 months',
               date_trunc('month', (SELECT max(local_time) FROM sales)),
               INTERVAL '1 month') AS month
)
SELECT m.month,
       count(DISTINCT s.order_id)   AS orders,
       COALESCE(SUM(s.amount), 0)   AS revenue
FROM months m
LEFT JOIN sales s ON date_trunc('month', s.local_time) = m.month
GROUP BY m.month;

SELECT to_char(month, 'YYYY-MM') AS month, orders, revenue FROM report_monthly ORDER BY month;

-- ===================================================================================
-- 2. Average order value per city
--    First the total of EACH order (CTE), then the average of those totals per city.
--    AVG(amount) straight on the order lines would be the average LINE, not the average order.
-- ===================================================================================
CREATE OR REPLACE TEMP VIEW report_city AS
WITH order_totals AS (
    SELECT order_id, customer_id, SUM(amount) AS order_total
    FROM sales
    GROUP BY order_id, customer_id
)
SELECT c.city,
       count(*)                       AS orders,
       round(AVG(t.order_total), 2)   AS avg_order_value,
       SUM(t.order_total)             AS revenue
FROM order_totals t
JOIN customers c ON c.customer_id = t.customer_id
GROUP BY c.city;

SELECT * FROM report_city ORDER BY avg_order_value DESC;

-- ===================================================================================
-- 3. Categories with revenue above 50,000
--    WHERE filters ROWS before grouping; HAVING filters GROUPS after. "Revenue above 50,000"
--    is about a group's SUM, so it must be HAVING.
-- ===================================================================================
CREATE OR REPLACE TEMP VIEW report_big_categories AS
SELECT c.name AS category, SUM(s.amount) AS revenue
FROM sales s
JOIN products p   ON p.product_id  = s.product_id
JOIN categories c ON c.category_id = p.category_id
GROUP BY c.category_id, c.name
HAVING SUM(s.amount) > 50000;

SELECT * FROM report_big_categories ORDER BY revenue DESC;

-- all categories, so you can see which ones HAVING left out
SELECT c.name AS category, COALESCE(SUM(s.amount), 0) AS revenue,
       COALESCE(SUM(s.amount), 0) > 50000 AS above_50000
FROM categories c
LEFT JOIN products p ON p.category_id = c.category_id
LEFT JOIN sales s    ON s.product_id  = p.product_id
GROUP BY c.category_id, c.name
ORDER BY revenue DESC;

-- ===================================================================================
-- 4. The busiest weekday by order count. ALL orders placed count here, cancelled ones
--    included, because the question is when people order, not how much was earned.
--    ISODOW: Monday = 1 ... Sunday = 7, so the days sort in week order.
--    RANK() marks the busiest; if two days tied, both would get rank 1. LIMIT 1 would hide a tie.
-- ===================================================================================
CREATE OR REPLACE TEMP VIEW report_weekday AS
SELECT dow,
       to_char(sample_day, 'FMDay')       AS weekday,
       orders,
       RANK() OVER (ORDER BY orders DESC) AS rank
FROM (
    SELECT EXTRACT(ISODOW FROM o.order_date AT TIME ZONE 'Asia/Kolkata') AS dow,
           min(o.order_date AT TIME ZONE 'Asia/Kolkata')                 AS sample_day,
           count(*)                                                      AS orders
    FROM orders o
    GROUP BY dow
) d;

SELECT weekday, orders, rank FROM report_weekday ORDER BY dow;

-- ===================================================================================
-- 5. Each payment method's share of revenue, as a percentage
--    SUM(amount) per method, divided by the total of ALL methods. The window
--    SUM(SUM(amount)) OVER () is "the total of the per-method totals", computed in the same
--    query without a second pass. 100.0 (not 100) keeps it from being integer division.
-- ===================================================================================
CREATE OR REPLACE TEMP VIEW report_payment_share AS
SELECT method,
       count(*)                                                   AS payments,
       SUM(amount)                                                AS amount,
       round(100.0 * SUM(amount) / SUM(SUM(amount)) OVER (), 2)   AS percent_of_revenue
FROM payments
GROUP BY method;

SELECT * FROM report_payment_share ORDER BY amount DESC;

-- ===================================================================================
-- Self-check: each report view, compared with the same answer worked out another way
-- ===================================================================================
DO $$
DECLARE
    total NUMERIC := (SELECT SUM(amount) FROM sales);
    first_month TIMESTAMP := (SELECT min(month) FROM report_monthly);
    v NUMERIC; n INT; t TEXT;
BEGIN
    -- 1. 12 months in a row, ending with the newest sale's month; each month's revenue equals
    --    the sales whose date is in [month, month + 1 month)
    IF (SELECT count(*) FROM report_monthly) <> 12 THEN RAISE EXCEPTION '1: not 12 months'; END IF;
    IF (SELECT max(month) FROM report_monthly) <> date_trunc('month', (SELECT max(local_time) FROM sales)) THEN
        RAISE EXCEPTION '1: the last month is not the newest sale''s month';
    END IF;
    SELECT count(*) INTO n FROM report_monthly r
    WHERE r.revenue <> (SELECT COALESCE(SUM(amount), 0) FROM sales
                        WHERE local_time >= r.month AND local_time < r.month + INTERVAL '1 month');
    IF n > 0 THEN RAISE EXCEPTION '1: % months have the wrong revenue', n; END IF;
    IF (SELECT SUM(revenue) FROM report_monthly) + (SELECT COALESCE(SUM(amount), 0) FROM sales WHERE local_time < first_month)
       <> total THEN
        RAISE EXCEPTION '1: the months do not fit the total';
    END IF;

    -- 2. each city: its revenue divided by its number of DISTINCT orders
    SELECT count(*) INTO n FROM report_city r
    WHERE r.avg_order_value <> (SELECT round(SUM(s.amount) / count(DISTINCT s.order_id), 2)
                                FROM sales s JOIN retail_sp4.customers c ON c.customer_id = s.customer_id
                                WHERE c.city = r.city);
    IF n > 0 THEN RAISE EXCEPTION '2: % cities have the wrong average order value', n; END IF;
    IF (SELECT SUM(revenue) FROM report_city) <> total THEN RAISE EXCEPTION '2: cities do not add up to the total'; END IF;

    -- 3. exactly the categories whose revenue is over 50,000
    SELECT string_agg(category, ', ' ORDER BY category) INTO t FROM report_big_categories;
    IF t IS DISTINCT FROM (
        SELECT string_agg(c.name, ', ' ORDER BY c.name) FROM retail_sp4.categories c
        WHERE (SELECT COALESCE(SUM(s.amount), 0) FROM sales s JOIN retail_sp4.products p USING (product_id)
               WHERE p.category_id = c.category_id) > 50000) THEN
        RAISE EXCEPTION '3: the report lists %, which is not the list of categories over 50,000', t;
    END IF;

    -- 4. 7 days that add up to every order, and the rank-1 day really has the most orders
    IF (SELECT count(*) FROM report_weekday) <> 7 OR (SELECT SUM(orders) FROM report_weekday) <> (SELECT count(*) FROM retail_sp4.orders) THEN
        RAISE EXCEPTION '4: the weekdays do not cover every order once';
    END IF;
    SELECT weekday INTO t FROM report_weekday WHERE rank = 1;
    IF (SELECT count(*) FROM retail_sp4.orders
        WHERE to_char(order_date AT TIME ZONE 'Asia/Kolkata', 'FMDay') = t)
       <> (SELECT max(cnt) FROM (SELECT count(*) AS cnt FROM retail_sp4.orders
                                 GROUP BY to_char(order_date AT TIME ZONE 'Asia/Kolkata', 'FMDay')) x) THEN
        RAISE EXCEPTION '4: % is not the busiest day', t;
    END IF;

    -- 5. payments equal revenue (every counted order is paid in full), and the shares are
    --    each method's amount out of the total
    IF (SELECT SUM(amount) FROM retail_sp4.payments) <> total THEN
        RAISE EXCEPTION '5: payments % differ from revenue %', (SELECT SUM(amount) FROM retail_sp4.payments), total;
    END IF;
    SELECT count(*) INTO n FROM report_payment_share r
    WHERE r.percent_of_revenue <> round(r.amount * 100 / total, 2);
    IF n > 0 THEN RAISE EXCEPTION '5: % methods have the wrong share', n; END IF;
    SELECT SUM(percent_of_revenue) INTO v FROM report_payment_share;
    IF abs(v - 100) > 0.05 THEN RAISE EXCEPTION '5: shares add up to %', v; END IF;

    RAISE NOTICE 'All 5 reports are correct: revenue %, matched by the months, cities, categories and payments; the shares add up to % percent', total, v;
END $$;
