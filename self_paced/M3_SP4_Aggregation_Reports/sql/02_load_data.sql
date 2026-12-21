-- M3 SP4 (same data as SP2): load 24 customers, 32 products (with JSONB specs), 7 employees and 100 orders.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP4_Aggregation_Reports\sql\02_load_data.sql
-- Run 01_schema.sql first (it empties everything, so run both together to start again).
-- The data is made the same on every run, so the numbers in the README match yours.
-- Some data is there for the later problems: 3 customers who never order (SP3),
-- 4 products never sold (SP3), a 3-level management chain (SP5), and 12 months of orders (SP4).

SET search_path TO retail_sp4;

INSERT INTO categories (name, description) VALUES
    ('Electronics',    'Computer accessories and gadgets'),
    ('Books',          'Programming books'),
    ('Stationery',     'Office and study supplies'),
    ('Home & Kitchen', 'Things for home and desk'),
    ('Accessories',    'Bags, cases and small add-ons');

-- ===================================================================================
-- 24 customers in ONE insert. RETURNING hands back the ids the database chose, so the
-- program that inserted them doesn't need a second query to find them.
-- ===================================================================================
INSERT INTO customers (full_name, email, phone, city) VALUES
    ('Asha Patil',      'asha@example.com',    '9876543210', 'Pune'),
    ('Rohan Mehta',     'rohan@example.com',   '9820012345', 'Mumbai'),
    ('Neha Iyer',       'neha@example.com',    '9123456780', 'Chennai'),
    ('Kiran Joshi',     'kiran@example.com',   NULL,         'Pune'),
    ('Farhan Shaikh',   'farhan@example.com',  '9988776655', 'Bengaluru'),
    ('Divya Nair',      'divya@example.com',   '9447012345', 'Bengaluru'),
    ('Arjun Reddy',     'arjun@example.com',   '9849012345', 'Hyderabad'),
    ('Meghna Das',      'meghna@example.com',  NULL,         'Kolkata'),
    ('Vikram Singh',    'vikram@example.com',  '9810012345', 'Delhi'),
    ('Pooja Kulkarni',  'pooja@example.com',   '9922012345', 'Pune'),
    ('Sameer Khan',     'sameer@example.com',  '9821098765', 'Mumbai'),
    ('Lakshmi Rao',     'lakshmi@example.com', '9884012345', 'Chennai'),
    ('Tanvi Shah',      'tanvi@example.com',   NULL,         'Ahmedabad'),
    ('Rahul Verma',     'rahul@example.com',   '9811198765', 'Delhi'),
    ('Ananya Ghosh',    'ananya@example.com',  '9830012345', 'Kolkata'),
    ('Karthik Menon',   'karthik@example.com', '9845012345', 'Bengaluru'),
    ('Sneha Pillai',    'sneha@example.com',   '9895012345', 'Kochi'),
    ('Imran Qureshi',   'imran@example.com',   NULL,         'Hyderabad'),
    ('Ritu Agarwal',    'ritu@example.com',    '9829012345', 'Jaipur'),
    ('Nikhil Bhat',     'nikhil@example.com',  '9886012345', 'Mangaluru'),
    ('Zoya Mirza',      'zoya@example.com',    '9819012345', 'Mumbai'),
    ('Gaurav Saxena',   'gaurav@example.com',  '9899012345', 'Delhi'),        -- 22-24: never order
    ('Bhavna Kulkarni', 'bhavna@example.com',  NULL,         'Pune'),
    ('Owen DSouza',     'owen@example.com',    '9890012345', 'Goa')
RETURNING customer_id, full_name, city;

-- ===================================================================================
-- 7 employees: Meera manages everyone except Sana (managed by Ravi) and Imran (by Arjun)
-- ===================================================================================
INSERT INTO employees (full_name, email, department, salary, hired_on) VALUES
    ('Meera Iyer',  'meera@shop.example',  'Management', 150000, '2019-04-01'),
    ('Ravi Kumar',  'ravi@shop.example',   'Sales',       72000, '2022-06-15'),
    ('Priya Shah',  'priya@shop.example',  'Sales',       68000, '2023-01-09'),
    ('Sana Ali',    'sana@shop.example',   'Sales',       64000, '2024-03-18'),
    ('Arjun Pillai','arjun@shop.example',  'Support',     55000, '2021-11-01'),
    ('Deepa Joshi', 'deepa@shop.example',  'Finance',     90000, '2020-08-24'),
    ('Imran Sheikh','imran@shop.example',  'Warehouse',   45000, '2023-07-03');

UPDATE employees e SET manager_id = m.employee_id
FROM employees m
WHERE m.email = CASE e.email WHEN 'sana@shop.example'  THEN 'ravi@shop.example'
                             WHEN 'imran@shop.example' THEN 'arjun@shop.example'
                             WHEN 'meera@shop.example' THEN NULL
                             ELSE 'meera@shop.example' END;

-- ===================================================================================
-- 32 products. specs is JSONB: each kind of product has its own fields, which would be
-- awkward as columns (a book has pages, a speaker has waterproof, a mug has capacity_ml).
-- ===================================================================================
INSERT INTO products (sku, name, category_id, price, stock, specs)
SELECT p.sku, p.name, c.category_id, p.price, p.stock, p.specs::jsonb
FROM (VALUES
    ('EL-001', 'Wireless Keyboard',   'Electronics', 1499.00, 40, '{"brand": "Logitech", "color": "black", "wireless": true}'),
    ('EL-002', 'Wireless Mouse',      'Electronics',  799.00, 60, '{"brand": "Logitech", "color": "black", "wireless": true, "dpi": 1600}'),
    ('EL-003', 'Monitor 24 inch',     'Electronics', 9499.00, 15, '{"brand": "Dell", "color": "black", "size_inch": 24, "panel": "IPS"}'),
    ('EL-004', 'USB-C Hub',           'Electronics', 1899.00, 35, '{"brand": "Anker", "color": "grey", "ports": 7}'),
    ('EL-005', 'Webcam HD',           'Electronics', 2499.00, 25, '{"brand": "Logitech", "color": "black", "resolution": "1080p"}'),
    ('EL-006', 'Bluetooth Speaker',   'Electronics', 3299.00, 20, '{"brand": "JBL", "color": "blue", "waterproof": true}'),
    ('EL-007', 'Headphones',          'Electronics', 4999.00, 18, '{"brand": "Sony", "color": "Black", "noise_cancelling": true}'),
    ('EL-008', 'Power Bank',          'Electronics', 1599.00, 50, '{"brand": "Mi", "color": "white", "capacity_mah": 20000}'),
    ('EL-009', 'Smart Watch',         'Electronics', 5999.00, 12, '{"brand": "Noise", "color": "black", "strap": "silicone"}'),
    ('EL-010', 'Laptop Stand',        'Electronics', 1299.00, 30, '{"brand": "AmazonBasics", "color": "silver", "adjustable": true}'),
    ('BK-001', 'Effective Java',      'Books',        799.00, 25, '{"author": "Joshua Bloch", "pages": 412, "format": "paperback"}'),
    ('BK-002', 'Clean Code',          'Books',        650.00, 30, '{"author": "Robert C. Martin", "pages": 464, "format": "paperback"}'),
    ('BK-003', 'Head First Java',     'Books',        899.00, 20, '{"author": "Kathy Sierra", "pages": 752, "format": "paperback"}'),
    ('BK-004', 'Refactoring',         'Books',       1100.00, 15, '{"author": "Martin Fowler", "pages": 448, "format": "hardcover"}'),
    ('BK-005', 'The Pragmatic Programmer', 'Books',   950.00, 18, '{"author": "Hunt and Thomas", "pages": 352, "format": "paperback"}'),
    ('BK-006', 'Java Concurrency in Practice', 'Books', 1250.00, 10, '{"author": "Brian Goetz", "pages": 424, "format": "hardcover"}'),
    ('ST-001', 'Notebook A5',         'Stationery',    85.50, 200, '{"color": "black", "pages": 200, "ruled": true}'),
    ('ST-002', 'Gel Pen Pack',        'Stationery',   120.00, 150, '{"color": "blue", "count": 5}'),
    ('ST-003', 'Stapler',             'Stationery',   260.00, 40, '{"color": "red"}'),
    ('ST-004', 'Sticky Notes',        'Stationery',    60.00, 300, '{"color": "yellow", "sheets": 100}'),
    ('ST-005', 'Highlighter Set',     'Stationery',   145.00, 120, '{"colors": ["yellow", "green", "pink"]}'),
    ('ST-006', 'Desk Organizer',      'Stationery',   499.00, 35, '{"color": "black", "material": "mesh steel"}'),
    ('HK-001', 'Coffee Mug',          'Home & Kitchen', 299.00, 80, '{"color": "white", "capacity_ml": 350}'),
    ('HK-002', 'Water Bottle',        'Home & Kitchen', 549.00, 70, '{"color": "black", "capacity_ml": 1000, "material": "steel"}'),
    ('HK-003', 'Lunch Box',           'Home & Kitchen', 699.00, 45, '{"color": "green", "capacity_ml": 800}'),
    ('HK-004', 'Desk Lamp',           'Home & Kitchen', 1199.00, 25, '{"color": "black", "led": true}'),
    ('HK-005', 'Cushion',             'Home & Kitchen', 399.00, 40, '{"color": "grey"}'),
    ('AC-001', 'Laptop Backpack',     'Accessories', 2199.00, 30, '{"color": "black", "capacity_l": 25}'),
    ('AC-002', 'Phone Case',          'Accessories',  499.00, 90, '{"color": "clear"}'),          -- AC-002 to AC-005: never sold
    ('AC-003', 'Cable Organizer',     'Accessories',  199.00, 100, '{"color": "black"}'),
    ('AC-004', 'Mouse Pad XL',        'Accessories',  449.00, 60, '{"color": "black", "size": "900x400 mm"}'),
    ('AC-005', 'Screen Cleaner Kit',  'Accessories',  249.00, 75, '{}')
) AS p(sku, name, category, price, stock, specs)
JOIN categories c ON c.name = p.category
ORDER BY p.sku ~ '^AC-00[2-5]$', p.sku;   -- the 4 never-sold products get the last ids (29-32)

-- ===================================================================================
-- 100 orders with their items, in ONE statement.
-- The CTE new_orders INSERTs the orders and RETURNs their new order_ids; the outer
-- INSERT uses those ids straight away for the order_items. This is the usual way to
-- insert a parent row and its children without asking "what id did I just get?".
-- ===================================================================================
WITH numbers AS (
    SELECT g FROM generate_series(1, 100) AS g
),
new_orders AS (
    INSERT INTO orders (customer_id, employee_id, order_date, status)
    SELECT
        (SELECT customer_id FROM customers ORDER BY customer_id OFFSET (g * 13) % 21 LIMIT 1),   -- 21 customers take turns
        CASE WHEN g % 4 = 0 THEN NULL                                                           -- every 4th order is online
             ELSE (SELECT employee_id FROM employees WHERE department = 'Sales'
                   ORDER BY employee_id OFFSET g % 3 LIMIT 1) END,
        TIMESTAMPTZ '2025-12-22 10:00+05:30' + (g * 3.62) * INTERVAL '1 day' + (g % 9) * INTERVAL '1 hour',
        CASE WHEN g % 17 = 0 THEN 'CANCELLED'
             WHEN g > 97      THEN 'PENDING'
             WHEN g > 93      THEN 'SHIPPED'
             ELSE 'DELIVERED' END
    FROM numbers
    ORDER BY g
    RETURNING order_id                                  -- the ids the database chose
),
numbered AS (
    SELECT order_id, row_number() OVER (ORDER BY order_id) AS n FROM new_orders
),
sellable AS (
    SELECT array_agg(product_id ORDER BY product_id) AS ids FROM products WHERE product_id <= 28
)
INSERT INTO order_items (order_id, product_id, qty, unit_price)
SELECT nb.order_id, p.product_id, 1 + (nb.n + k) % 3, p.price      -- the price at the time of the order
FROM numbered nb
CROSS JOIN sellable s
CROSS JOIN generate_series(0, 2) AS k
JOIN products p ON p.product_id = s.ids[1 + (nb.n * 5 + k * 11) % 28]
WHERE k <= nb.n % 3;                                                 -- 1, 2 or 3 items per order

-- Payments for orders that were paid (not PENDING, not CANCELLED). Every 10th one is split
-- into two payments, card and wallet.
WITH totals AS (
    SELECT o.order_id, o.order_date, SUM(i.qty * i.unit_price) AS total
    FROM orders o JOIN order_items i ON i.order_id = o.order_id
    WHERE o.status NOT IN ('PENDING', 'CANCELLED')
    GROUP BY o.order_id, o.order_date
)
INSERT INTO payments (order_id, method, amount, paid_at)
SELECT order_id, (ARRAY['UPI', 'CARD', 'CASH', 'NET_BANKING', 'WALLET'])[1 + order_id % 5], total, order_date
FROM totals WHERE order_id % 10 <> 3
UNION ALL
SELECT order_id, 'CARD', round(total * 0.6, 2), order_date FROM totals WHERE order_id % 10 = 3
UNION ALL
SELECT order_id, 'WALLET', total - round(total * 0.6, 2), order_date FROM totals WHERE order_id % 10 = 3;

-- ===================================================================================
-- What was loaded
-- ===================================================================================
SELECT 'categories' AS table_name, count(*) AS rows FROM categories
UNION ALL SELECT 'customers',   count(*) FROM customers
UNION ALL SELECT 'employees',   count(*) FROM employees
UNION ALL SELECT 'products',    count(*) FROM products
UNION ALL SELECT 'orders',      count(*) FROM orders
UNION ALL SELECT 'order_items', count(*) FROM order_items
UNION ALL SELECT 'payments',    count(*) FROM payments;

SELECT status, count(*) AS orders FROM orders GROUP BY status ORDER BY orders DESC;

SELECT min(order_date)::date AS first_order, max(order_date)::date AS last_order FROM orders;

DO $$
BEGIN
    IF (SELECT count(*) FROM customers) < 20 THEN RAISE EXCEPTION 'fewer than 20 customers'; END IF;
    IF (SELECT count(*) FROM products)  < 30 THEN RAISE EXCEPTION 'fewer than 30 products'; END IF;
    IF (SELECT count(*) FROM orders)    < 100 THEN RAISE EXCEPTION 'fewer than 100 orders'; END IF;
    IF EXISTS (SELECT 1 FROM orders o WHERE NOT EXISTS (SELECT 1 FROM order_items i WHERE i.order_id = o.order_id)) THEN
        RAISE EXCEPTION 'an order has no items';
    END IF;
    IF EXISTS (                                                  -- every paid order is paid in full
        SELECT 1 FROM orders o
        WHERE o.status NOT IN ('PENDING', 'CANCELLED')
          AND (SELECT SUM(qty * unit_price) FROM order_items i WHERE i.order_id = o.order_id)
           <> (SELECT COALESCE(SUM(amount), 0) FROM payments p WHERE p.order_id = o.order_id)) THEN
        RAISE EXCEPTION 'a paid order does not match its payments';
    END IF;
    RAISE NOTICE 'Loaded % customers, % products and % orders; every paid order matches its payments',
        (SELECT count(*) FROM customers), (SELECT count(*) FROM products), (SELECT count(*) FROM orders);
END $$;
