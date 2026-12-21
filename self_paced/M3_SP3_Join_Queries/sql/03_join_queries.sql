-- M3 SP3: join queries.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP3_Join_Queries\sql\03_join_queries.sql
-- Run 01 and 02 first. This file changes nothing except adding one empty category, "Toys"
-- (only if it isn't there), so query 5 has an empty category to show. It can be run again.
--
-- INNER JOIN  keeps only rows that have a match on BOTH sides.
-- LEFT JOIN   keeps EVERY row of the left table; where the right side has no match, its
--             columns are NULL. "Find what has no match" = LEFT JOIN ... WHERE right.id IS NULL.

SET search_path TO retail_sp3;

INSERT INTO categories (name, description) VALUES ('Toys', 'Not stocked yet')
ON CONFLICT (name) DO NOTHING;

-- ===================================================================================
-- 1. Each order with the customer's name, its item count and its total
--    orders -> customers: every order has a customer, so INNER JOIN.
--    order_items gives one row per line, so GROUP BY the order to get one row per order.
-- ===================================================================================
SELECT o.order_id,
       o.order_date::date     AS order_date,
       c.full_name            AS customer,
       o.status,
       COUNT(*)               AS lines,          -- different products in the order
       SUM(i.qty)             AS items,          -- units, counting quantity
       SUM(i.qty * i.unit_price) AS total
FROM orders o
JOIN customers   c ON c.customer_id = o.customer_id
JOIN order_items i ON i.order_id    = o.order_id
GROUP BY o.order_id, c.full_name                 -- o.order_id is the key, so o.* may be used
ORDER BY o.order_id
LIMIT 10;                                        -- 100 rows in all; the first 10 shown

-- ===================================================================================
-- 2. Customers who have never ordered
-- ===================================================================================
SELECT c.customer_id, c.full_name, c.city
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
WHERE o.order_id IS NULL                         -- no order matched
ORDER BY c.customer_id;

-- ===================================================================================
-- 3. Products that have never been sold
-- ===================================================================================
SELECT p.sku, p.name, p.price, p.stock
FROM products p
LEFT JOIN order_items i ON i.product_id = p.product_id
WHERE i.product_id IS NULL
ORDER BY p.sku;

-- ===================================================================================
-- 4. Each employee with their manager: a SELF JOIN, the employees table twice under two
--    names. LEFT JOIN, so Meera, who has no manager, is still listed.
-- ===================================================================================
SELECT e.full_name                      AS employee,
       e.department,
       COALESCE(m.full_name, '(none)')  AS manager,
       m.department                     AS manager_department
FROM employees e
LEFT JOIN employees m ON m.employee_id = e.manager_id
ORDER BY e.employee_id;

-- ===================================================================================
-- 5. Every category with its product count, including empty categories.
--    COUNT(p.product_id) counts only real matches; COUNT(*) would count the NULL row
--    that LEFT JOIN makes for an empty category and say 1.
-- ===================================================================================
SELECT c.name                 AS category,
       COUNT(p.product_id)    AS products,
       COUNT(*)               AS "count(*) would say"
FROM categories c
LEFT JOIN products p ON p.category_id = c.category_id
GROUP BY c.category_id, c.name
ORDER BY products DESC, c.name;

-- ===================================================================================
-- Three join mistakes, shown with real numbers
-- ===================================================================================

-- a) An INNER self join loses the employee with no manager: 6 rows, not 7
SELECT count(*) AS inner_join_rows, (SELECT count(*) FROM employees) AS employees
FROM employees e JOIN employees m ON m.employee_id = e.manager_id;

-- b) A condition on the RIGHT table in WHERE turns a LEFT JOIN back into an inner one.
--    "Every category with its count of products over 1000": put the condition in ON.
SELECT 'condition in WHERE' AS version, count(*) AS categories_listed
FROM (SELECT c.category_id FROM categories c
      LEFT JOIN products p ON p.category_id = c.category_id
      WHERE p.price > 1000
      GROUP BY c.category_id) x
UNION ALL
SELECT 'condition in ON', count(*)
FROM (SELECT c.category_id FROM categories c
      LEFT JOIN products p ON p.category_id = c.category_id AND p.price > 1000
      GROUP BY c.category_id) x;

-- c) Joining TWO "many" tables at once multiplies rows. Order totals joined to payments:
--    an order paid in 2 parts gets every line twice, so its total doubles.
SELECT o.order_id,
       SUM(i.qty * i.unit_price)                                    AS wrong_total,
       (SELECT SUM(qty * unit_price) FROM order_items WHERE order_id = o.order_id) AS right_total,
       (SELECT count(*) FROM payments WHERE order_id = o.order_id)  AS payments
FROM orders o
JOIN order_items i ON i.order_id = o.order_id
JOIN payments    p ON p.order_id = o.order_id
WHERE o.order_id IN (3, 13)
GROUP BY o.order_id
ORDER BY o.order_id;
-- The fix: total each "many" table on its own first (a subquery or CTE), then join the totals.

-- ===================================================================================
-- Self-check: each answer compared with a second way of getting it
-- ===================================================================================
DO $$
DECLARE
    q1_rows INT; q1_total NUMERIC; never_ordered TEXT; never_sold TEXT; q4 TEXT; toys INT; q5_rows INT;
BEGIN
    SET LOCAL search_path TO retail_sp3;

    SELECT count(*), SUM(total) INTO q1_rows, q1_total FROM (
        SELECT o.order_id, SUM(i.qty * i.unit_price) AS total
        FROM orders o JOIN customers c ON c.customer_id = o.customer_id
                      JOIN order_items i ON i.order_id = o.order_id
        GROUP BY o.order_id) x;
    IF q1_rows <> (SELECT count(*) FROM orders) THEN RAISE EXCEPTION '1: % rows, but there are % orders', q1_rows, (SELECT count(*) FROM orders); END IF;
    IF q1_total <> (SELECT SUM(qty * unit_price) FROM order_items) THEN RAISE EXCEPTION '1: the totals do not add up'; END IF;

    SELECT string_agg(c.full_name, ', ' ORDER BY c.customer_id) INTO never_ordered
    FROM customers c LEFT JOIN orders o ON o.customer_id = c.customer_id WHERE o.order_id IS NULL;
    IF never_ordered IS DISTINCT FROM (SELECT string_agg(full_name, ', ' ORDER BY customer_id) FROM customers c
                                       WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = c.customer_id)) THEN
        RAISE EXCEPTION '2: LEFT JOIN and NOT EXISTS disagree';
    END IF;
    IF never_ordered <> 'Gaurav Saxena, Bhavna Kulkarni, Owen DSouza' THEN RAISE EXCEPTION '2: got %', never_ordered; END IF;

    SELECT string_agg(p.sku, ', ' ORDER BY p.sku) INTO never_sold
    FROM products p LEFT JOIN order_items i ON i.product_id = p.product_id WHERE i.product_id IS NULL;
    IF never_sold IS DISTINCT FROM (SELECT string_agg(sku, ', ' ORDER BY sku) FROM products
                                    WHERE product_id NOT IN (SELECT product_id FROM order_items)) THEN
        RAISE EXCEPTION '3: LEFT JOIN and NOT IN disagree';
    END IF;
    IF never_sold <> 'AC-002, AC-003, AC-004, AC-005' THEN RAISE EXCEPTION '3: got %', never_sold; END IF;

    SELECT string_agg(e.full_name || '>' || COALESCE(m.full_name, '-'), ', ' ORDER BY e.employee_id) INTO q4
    FROM employees e LEFT JOIN employees m ON m.employee_id = e.manager_id;
    IF q4 <> 'Meera Iyer>-, Ravi Kumar>Meera Iyer, Priya Shah>Meera Iyer, Sana Ali>Ravi Kumar, '
              'Arjun Pillai>Meera Iyer, Deepa Joshi>Meera Iyer, Imran Sheikh>Arjun Pillai' THEN
        RAISE EXCEPTION '4: got %', q4;
    END IF;

    SELECT count(*), SUM(CASE WHEN name = 'Toys' THEN n END) INTO q5_rows, toys FROM (
        SELECT c.name, COUNT(p.product_id) AS n
        FROM categories c LEFT JOIN products p ON p.category_id = c.category_id GROUP BY c.category_id, c.name) x;
    IF q5_rows <> (SELECT count(*) FROM categories) OR toys <> 0 THEN
        RAISE EXCEPTION '5: % categories listed, Toys has %', q5_rows, toys;
    END IF;

    RAISE NOTICE 'All 5 answers are correct: % orders, 3 customers and 4 products with no match, 7 employees, % categories (Toys with 0)',
        q1_rows, q5_rows;
END $$;
