-- M3 SP1: from one flat "sales" sheet to the 7 tables, step by step.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP1_Retail_Schema\sql\02_normalize_sales_sheet.sql
-- Run 01_schema.sql first. The sheet and the in-between steps live in their own schema,
-- retail_sp1_sheet, so you can look at each step afterwards.

DROP SCHEMA IF EXISTS retail_sp1_sheet CASCADE;
CREATE SCHEMA retail_sp1_sheet;
SET search_path TO retail_sp1_sheet;

-- ===================================================================================
-- Step 0: the flat sheet, the way a shop might keep it in a spreadsheet. NOT in 1NF:
-- the items and payments cells hold SEVERAL values each.
--   items:    sku:product:category:qty:unit_price; ...
--   payments: method:amount; ...
-- ===================================================================================
CREATE TABLE sales_sheet (
    invoice_no     INT PRIMARY KEY,
    invoice_date   TIMESTAMPTZ,
    status         TEXT,
    customer_name  TEXT,
    customer_email TEXT,
    customer_phone TEXT,
    customer_city  TEXT,
    rep_name       TEXT,
    rep_email      TEXT,
    rep_department TEXT,
    items          TEXT,
    payments       TEXT
);

INSERT INTO sales_sheet VALUES
 (1001, '2026-11-02 10:15+05:30', 'DELIVERED', 'Asha Patil',  'asha@example.com',  '9876543210', 'Pune',
  'Ravi Kumar',   'ravi@shop.example',  'Sales',
  'EL-001:Keyboard:Electronics:1:1200.00; EL-002:Mouse:Electronics:2:450.00', 'UPI:2100.00'),
 (1002, '2026-11-05 16:40+05:30', 'DELIVERED', 'Rohan Mehta', 'rohan@example.com', NULL,         'Mumbai',
  'Priya Shah',   'priya@shop.example', 'Sales',
  'BK-001:Effective Java:Books:1:799.00', 'CARD:799.00'),
 (1003, '2026-11-18 11:05+05:30', 'SHIPPED',   'Asha Patil',  'asha@example.com',  '9876543210', 'Pune',
  'Ravi Kumar',   'ravi@shop.example',  'Sales',
  'EL-003:Monitor 24 inch:Electronics:1:9500.00; ST-001:Notebook A5:Stationery:4:85.50', 'CARD:6000.00; WALLET:3842.00'),
 (1004, '2026-12-01 09:30+05:30', 'PAID',      'Neha Iyer',   'neha@example.com',  '9123456780', 'Chennai',
  NULL, NULL, NULL,                                                              -- an online order: no salesperson
  'BK-002:Clean Code:Books:2:650.00; EL-002:Mouse:Electronics:1:450.00', 'NET_BANKING:1750.00'),
 (1005, '2026-12-03 14:20+05:30', 'PENDING',   'Kiran Joshi', 'kiran@example.com', NULL,         'Pune',
  'Priya Shah',   'priya@shop.example', 'Sales',
  'ST-001:Notebook A5:Stationery:10:85.50', NULL),                               -- not paid yet
 (1006, '2026-12-08 18:45+05:30', 'DELIVERED', 'Rohan Mehta', 'rohan@example.com', NULL,         'Mumbai',
  'Meera Iyer',   'meera@shop.example', 'Management',
  'EL-001:Keyboard:Electronics:1:1150.00; BK-001:Effective Java:Books:1:799.00', 'CASH:1949.00');

SELECT invoice_no, customer_name, customer_city, items, payments FROM sales_sheet ORDER BY invoice_no;

-- ===================================================================================
-- Step 1: 1NF. One value per cell: split each items cell into one row per product, and
-- each payments cell into one row per payment.
-- Items and payments go into SEPARATE tables. Putting them in one table would pair every
-- item with every payment of the same invoice (2 items x 2 payments = 4 rows of nonsense).
-- ===================================================================================
CREATE TABLE sales_lines_1nf AS
SELECT s.invoice_no, s.invoice_date, s.status,
       s.customer_name, s.customer_email, s.customer_phone, s.customer_city,
       s.rep_name, s.rep_email, s.rep_department,
       split_part(item, ':', 1)                AS sku,
       split_part(item, ':', 2)                AS product_name,
       split_part(item, ':', 3)                AS category,
       split_part(item, ':', 4)::int           AS qty,
       split_part(item, ':', 5)::numeric(10,2) AS unit_price
FROM sales_sheet s
CROSS JOIN LATERAL string_to_table(s.items, '; ') AS item;
ALTER TABLE sales_lines_1nf ADD PRIMARY KEY (invoice_no, sku);          -- the 1NF key

CREATE TABLE sales_payments_1nf AS
SELECT s.invoice_no, s.invoice_date,
       split_part(p, ':', 1)                AS method,
       split_part(p, ':', 2)::numeric(10,2) AS amount
FROM sales_sheet s
CROSS JOIN LATERAL string_to_table(s.payments, '; ') AS p;              -- no payments: no rows

SELECT invoice_no, sku, product_name, qty, unit_price, customer_city FROM sales_lines_1nf ORDER BY invoice_no, sku;

-- ===================================================================================
-- Step 2 and 3 happen in how the data is moved into the 7 tables (see the README):
--   2NF: columns that depend on only PART of the key (invoice_no, sku) move out:
--        invoice facts -> orders, product facts -> products
--   3NF: columns that depend on another non-key column move out:
--        customer_email -> name, phone, city      -> customers
--        rep_email      -> name, department       -> employees
--        category name  -> category               -> categories
-- ===================================================================================
SET search_path TO retail_sp1, retail_sp1_sheet;

INSERT INTO categories (name)
SELECT DISTINCT category FROM sales_lines_1nf ORDER BY 1;

-- one row per email. (If the sheet had two different cities for one email, this would
-- give two rows and the UNIQUE email rule would stop it: that's the update anomaly showing.)
INSERT INTO customers (full_name, email, phone, city)
SELECT DISTINCT customer_name, customer_email, customer_phone, customer_city
FROM sales_lines_1nf ORDER BY customer_email;

-- The sheet doesn't hold salaries or who manages whom. They come from a small HR list,
-- which is how a real shop would have them too.
INSERT INTO employees (full_name, email, department, salary, hired_on)
SELECT DISTINCT l.rep_name, l.rep_email, l.rep_department, hr.salary, hr.hired_on
FROM sales_lines_1nf l
JOIN (VALUES ('meera@shop.example', 150000, DATE '2019-04-01'),
             ('ravi@shop.example',   72000, DATE '2022-06-15'),
             ('priya@shop.example',  68000, DATE '2023-01-09')) AS hr(email, salary, hired_on)
  ON hr.email = l.rep_email;

UPDATE employees e SET manager_id = m.employee_id
FROM employees m
WHERE m.email = 'meera@shop.example' AND e.email IN ('ravi@shop.example', 'priya@shop.example');

-- one row per sku. A product sold at two prices (EL-001: 1200 and later 1150) gets today's
-- price from the LATEST sale; the price paid each time stays in order_items.
INSERT INTO products (sku, name, category_id, price, stock)
SELECT DISTINCT ON (l.sku) l.sku, l.product_name, c.category_id, l.unit_price, 50
FROM sales_lines_1nf l
JOIN categories c ON c.name = l.category
ORDER BY l.sku, l.invoice_date DESC;

-- the invoice number becomes the order id (OVERRIDING SYSTEM VALUE lets us set it)
INSERT INTO orders (order_id, customer_id, employee_id, order_date, status)
OVERRIDING SYSTEM VALUE
SELECT DISTINCT l.invoice_no, cu.customer_id, e.employee_id, l.invoice_date, l.status
FROM sales_lines_1nf l
JOIN customers cu     ON cu.email = l.customer_email
LEFT JOIN employees e ON e.email  = l.rep_email;
-- make new orders continue after the highest invoice number
SELECT setval(pg_get_serial_sequence('retail_sp1.orders', 'order_id'), (SELECT max(order_id) FROM orders));

INSERT INTO order_items (order_id, product_id, qty, unit_price)
SELECT l.invoice_no, p.product_id, l.qty, l.unit_price
FROM sales_lines_1nf l JOIN products p ON p.sku = l.sku;

INSERT INTO payments (order_id, method, amount, paid_at)
SELECT invoice_no, method, amount, invoice_date FROM sales_payments_1nf;

-- ===================================================================================
-- Proof: joining the 7 tables back gives EXACTLY the 1NF rows, and payments add up
-- ===================================================================================
CREATE VIEW retail_sp1_sheet.lines_rebuilt AS
SELECT o.order_id AS invoice_no, o.order_date AS invoice_date, o.status,
       cu.full_name AS customer_name, cu.email AS customer_email, cu.phone AS customer_phone, cu.city AS customer_city,
       e.full_name AS rep_name, e.email AS rep_email, e.department AS rep_department,
       p.sku, p.name AS product_name, c.name AS category, i.qty, i.unit_price
FROM orders o
JOIN customers cu    ON cu.customer_id = o.customer_id
LEFT JOIN employees e ON e.employee_id = o.employee_id
JOIN order_items i   ON i.order_id     = o.order_id
JOIN products p      ON p.product_id   = i.product_id
JOIN categories c    ON c.category_id  = p.category_id;

DO $$
DECLARE
    missing INT; extra INT; wrong_pay INT;
BEGIN
    SELECT count(*) INTO missing FROM (TABLE retail_sp1_sheet.sales_lines_1nf EXCEPT TABLE retail_sp1_sheet.lines_rebuilt) x;
    SELECT count(*) INTO extra   FROM (TABLE retail_sp1_sheet.lines_rebuilt EXCEPT TABLE retail_sp1_sheet.sales_lines_1nf) x;
    SELECT count(*) INTO wrong_pay FROM (
        SELECT invoice_no, method, amount FROM retail_sp1_sheet.sales_payments_1nf
        EXCEPT SELECT order_id, method, amount FROM retail_sp1.payments) x;
    IF missing + extra + wrong_pay > 0 THEN
        RAISE EXCEPTION 'The 7 tables do not match the sheet: % missing, % extra, % payments wrong', missing, extra, wrong_pay;
    END IF;
    RAISE NOTICE 'The 7 tables hold exactly the sheet''s data: % item lines and % payments, 0 missing, 0 extra',
        (SELECT count(*) FROM retail_sp1.order_items), (SELECT count(*) FROM retail_sp1.payments);
END $$;

-- How many times each fact was stored, before and after
SELECT 'Asha''s city'             AS fact, (SELECT count(*) FROM retail_sp1_sheet.sales_lines_1nf WHERE customer_email = 'asha@example.com') AS times_in_1nf_sheet,
                                           (SELECT count(*) FROM customers WHERE email = 'asha@example.com')                                  AS times_in_3nf
UNION ALL
SELECT 'the Mouse''s name',                (SELECT count(*) FROM retail_sp1_sheet.sales_lines_1nf WHERE sku = 'EL-002'),
                                           (SELECT count(*) FROM products WHERE sku = 'EL-002')
UNION ALL
SELECT 'Ravi''s department',               (SELECT count(*) FROM retail_sp1_sheet.sales_lines_1nf WHERE rep_email = 'ravi@shop.example'),
                                           (SELECT count(*) FROM employees WHERE email = 'ravi@shop.example');

-- Order totals are worked out, never stored, and payments are checked against them
SELECT o.order_id, cu.full_name AS customer, o.status,
       SUM(i.qty * i.unit_price)                                               AS order_total,
       COALESCE((SELECT SUM(amount) FROM payments p WHERE p.order_id = o.order_id), 0) AS paid
FROM orders o
JOIN customers cu  ON cu.customer_id = o.customer_id
JOIN order_items i ON i.order_id     = o.order_id
GROUP BY o.order_id, cu.full_name, o.status
ORDER BY o.order_id;

SELECT 'categories' AS table_name, count(*) AS rows FROM categories
UNION ALL SELECT 'customers', count(*) FROM customers
UNION ALL SELECT 'employees', count(*) FROM employees
UNION ALL SELECT 'products', count(*) FROM products
UNION ALL SELECT 'orders', count(*) FROM orders
UNION ALL SELECT 'order_items', count(*) FROM order_items
UNION ALL SELECT 'payments', count(*) FROM payments;
