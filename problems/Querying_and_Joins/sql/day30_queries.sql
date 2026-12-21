-- Day 30: querying and joins, in the retail_db database from Day 28.5.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Querying_and_Joins\sql\day30_queries.sql
-- First it builds small sample tables in their own schema, day30 (dropped and rebuilt on
-- every run). The data has the awkward cases in it on purpose: customers with no orders,
-- and a category with exactly 5 products.

DROP SCHEMA IF EXISTS day30 CASCADE;
CREATE SCHEMA day30;
SET search_path TO day30;

-- ===================================================================================
-- Sample data
-- ===================================================================================
CREATE TABLE customers (
    customer_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)  NOT NULL,
    city        VARCHAR(60)  NOT NULL
);

CREATE TABLE orders (
    order_id    INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id INT            NOT NULL REFERENCES customers (customer_id),
    order_date  DATE           NOT NULL,
    amount      NUMERIC(10, 2) NOT NULL CHECK (amount >= 0)
);

CREATE TABLE categories (
    category_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE products (
    product_id  INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100)   NOT NULL,
    category_id INT            NOT NULL REFERENCES categories (category_id),
    price       NUMERIC(10, 2) NOT NULL CHECK (price > 0)
);

INSERT INTO customers (full_name, city) VALUES
    ('Kiran Joshi',   'Pune'),        -- 1
    ('Rohan Mehta',   'Mumbai'),      -- 2
    ('Asha Patil',    'Pune'),        -- 3
    ('Neha Iyer',     'Chennai'),     -- 4  never orders
    ('Farhan Shaikh', 'Bengaluru'),   -- 5
    ('Bhavna Kulkarni', 'Pune'),      -- 6  never orders
    ('Zubin Dastur',  'Mumbai');      -- 7  never orders

INSERT INTO orders (customer_id, order_date, amount) VALUES
    (1, '2026-11-02', 1200.00),
    (3, '2026-11-05',  450.00),
    (1, '2026-11-18', 9500.00),
    (2, '2026-11-20',  799.00),
    (3, '2026-12-01',  650.00),
    (1, '2026-12-03',   85.50),
    (5, '2026-12-08', 2400.00),
    (3, '2026-12-12', 1320.00);

INSERT INTO categories (name) VALUES ('Electronics'), ('Books'), ('Stationery'), ('Toys');

INSERT INTO products (name, category_id, price) VALUES
    ('Keyboard', 1, 1200), ('Mouse', 1, 450), ('Monitor', 1, 9500), ('Webcam', 1, 2400),
    ('Headphones', 1, 1999), ('USB hub', 1, 899), ('Speaker', 1, 3200),          -- Electronics: 7
    ('Effective Java', 2, 799), ('Clean Code', 2, 650), ('Head First Java', 2, 899),
    ('Refactoring', 2, 1100), ('The Pragmatic Programmer', 2, 950),               -- Books: exactly 5
    ('Notebook A5', 3, 85.50), ('Gel pen', 3, 120), ('Stapler', 3, 260),
    ('Sticky notes', 3, 60), ('Highlighter', 3, 45), ('Ruler', 3, 30);            -- Stationery: 6
                                                                                  -- Toys: none

-- ===================================================================================
-- 30.1  all customers from Pune, sorted by name
-- ===================================================================================
SELECT customer_id, full_name, city
FROM customers
WHERE city = 'Pune'
ORDER BY full_name;

-- ===================================================================================
-- 30.2  the total number of orders per customer
-- ===================================================================================
-- LEFT JOIN keeps customers with no orders. COUNT(o.order_id) counts only real orders,
-- so they get 0. (COUNT(*) would count the empty row and wrongly give them 1.)
SELECT c.customer_id, c.full_name, COUNT(o.order_id) AS orders
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
GROUP BY c.customer_id, c.full_name
ORDER BY orders DESC, c.full_name;

-- ===================================================================================
-- 30.3  each order with the customer's name, using a join
-- ===================================================================================
-- INNER JOIN: only rows that match on both sides. Every order has a customer, so every
-- order is listed.
SELECT o.order_id, o.order_date, c.full_name AS customer, c.city, o.amount
FROM orders o
JOIN customers c ON c.customer_id = o.customer_id
ORDER BY o.order_date, o.order_id;

-- ===================================================================================
-- 30.4  customers who have never placed an order
-- ===================================================================================
-- The clearest way: NOT EXISTS
SELECT c.customer_id, c.full_name, c.city
FROM customers c
WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = c.customer_id)
ORDER BY c.full_name;

-- The same answer with LEFT JOIN: customers whose joined order row is empty
SELECT c.customer_id, c.full_name, c.city
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
WHERE o.order_id IS NULL
ORDER BY c.full_name;

-- ===================================================================================
-- 30.5  categories with more than 5 products, using HAVING
-- ===================================================================================
-- WHERE filters rows BEFORE grouping; HAVING filters the groups AFTER counting.
SELECT c.name AS category, COUNT(*) AS products
FROM categories c
JOIN products p ON p.category_id = c.category_id
GROUP BY c.name
HAVING COUNT(*) > 5
ORDER BY products DESC;

-- ===================================================================================
-- Self-checks: the queries above must give these answers for this sample data
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    -- 30.1: three Pune customers, in name order
    SELECT string_agg(full_name, ', ' ORDER BY full_name) INTO got FROM customers WHERE city = 'Pune';
    IF got <> 'Asha Patil, Bhavna Kulkarni, Kiran Joshi' THEN RAISE EXCEPTION '30.1 wrong: %', got; END IF;

    -- 30.2: all 7 customers are listed, and the 3 without orders have 0
    SELECT string_agg(full_name || '=' || n, ', ' ORDER BY full_name) INTO got
    FROM (SELECT c.full_name, COUNT(o.order_id) AS n
          FROM customers c LEFT JOIN orders o ON o.customer_id = c.customer_id
          GROUP BY c.customer_id, c.full_name) x;
    IF got <> 'Asha Patil=3, Bhavna Kulkarni=0, Farhan Shaikh=1, Kiran Joshi=3, Neha Iyer=0, Rohan Mehta=1, Zubin Dastur=0' THEN
        RAISE EXCEPTION '30.2 wrong: %', got;
    END IF;

    -- 30.3: every order appears exactly once
    IF (SELECT COUNT(*) FROM orders o JOIN customers c ON c.customer_id = o.customer_id) <> (SELECT COUNT(*) FROM orders) THEN
        RAISE EXCEPTION '30.3 wrong: the join lost or repeated orders';
    END IF;

    -- 30.4: the three who never ordered
    SELECT string_agg(full_name, ', ' ORDER BY full_name) INTO got
    FROM customers c WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = c.customer_id);
    IF got <> 'Bhavna Kulkarni, Neha Iyer, Zubin Dastur' THEN RAISE EXCEPTION '30.4 wrong: %', got; END IF;

    -- 30.5: Electronics (7) and Stationery (6), but not Books with exactly 5
    SELECT string_agg(name, ', ' ORDER BY name) INTO got
    FROM (SELECT c.name FROM categories c JOIN products p ON p.category_id = c.category_id
          GROUP BY c.name HAVING COUNT(*) > 5) x;
    IF got <> 'Electronics, Stationery' THEN RAISE EXCEPTION '30.5 wrong: %', got; END IF;

    RAISE NOTICE 'All 5 answers are correct for the sample data';
END $$;
