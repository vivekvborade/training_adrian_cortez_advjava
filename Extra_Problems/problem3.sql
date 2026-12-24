-- Extra problem 3: create the course's sample tables and fill them with the sample rows.
--
-- Run it from the training_adrian_cortez_advjava folder:
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f Extra_Problems\problem3.sql
--
-- The tables go in their own schema, extra_problem3, so they don't touch any other tables.
-- The schema is dropped and created again each time, so the file can be run again.

\pset null 'NULL'

DROP SCHEMA IF EXISTS extra_problem3 CASCADE;
CREATE SCHEMA extra_problem3;
SET search_path TO extra_problem3;

-- ---------------------------------------------------------------------------
-- 1. Create the tables
-- ---------------------------------------------------------------------------
CREATE TABLE customers (
    customer_id INT         PRIMARY KEY,
    name        VARCHAR(50) NOT NULL,
    city        VARCHAR(50)                          -- may be NULL: Kiran has no city
);

CREATE TABLE categories (
    category_id INT         PRIMARY KEY,
    name        VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE products (
    product_id  INT            PRIMARY KEY,
    sku         VARCHAR(20)    NOT NULL UNIQUE,
    name        VARCHAR(100)   NOT NULL,
    category_id INT            NOT NULL REFERENCES categories (category_id),
    price       NUMERIC(10, 2) NOT NULL CHECK (price > 0)
);

CREATE TABLE orders (
    order_id    INT         PRIMARY KEY,
    customer_id INT         NOT NULL REFERENCES customers (customer_id),
    order_date  DATE        NOT NULL,
    status      VARCHAR(20) NOT NULL
);

-- The sheet shows "Laptop x 1, Java Book x 2" in one cell. In SQL, each product in an
-- order gets its own row here.
CREATE TABLE order_items (
    order_id   INT NOT NULL REFERENCES orders (order_id),
    product_id INT NOT NULL REFERENCES products (product_id),
    qty        INT NOT NULL CHECK (qty > 0),
    PRIMARY KEY (order_id, product_id)
);

-- ---------------------------------------------------------------------------
-- 2. Insert the rows
-- ---------------------------------------------------------------------------
INSERT INTO customers (customer_id, name, city) VALUES
    (1, 'Asha',  'Pune'),
    (2, 'Ravi',  'Mumbai'),
    (3, 'Vivek', 'Pune'),
    (4, 'Neha',  'Delhi'),
    (5, 'Kiran', NULL);

INSERT INTO categories (category_id, name) VALUES
    (1, 'Electronics'),
    (2, 'Books'),
    (3, 'Clothing');

INSERT INTO products (product_id, sku, name, category_id, price) VALUES
    (1, 'E-100', 'Laptop',     1, 55000.00),
    (2, 'E-200', 'Headphones', 1,  2500.00),
    (3, 'B-100', 'Java Book',  2,   650.00),
    (4, 'B-200', 'SQL Book',   2,   550.00),
    (5, 'C-100', 'T-Shirt',    3,   499.00),
    (6, 'E-300', 'Phone',      1, 25000.00);

INSERT INTO orders (order_id, customer_id, order_date, status) VALUES
    (101, 1, '2026-11-01', 'DELIVERED'),   -- Asha
    (102, 2, '2026-11-03', 'SHIPPED'),     -- Ravi
    (103, 1, '2026-11-10', 'PLACED'),      -- Asha
    (104, 3, '2026-11-12', 'DELIVERED');   -- Vivek

INSERT INTO order_items (order_id, product_id, qty) VALUES
    (101, 1, 1),   -- Laptop x 1
    (101, 3, 2),   -- Java Book x 2
    (102, 2, 1),   -- Headphones x 1
    (103, 5, 3),   -- T-Shirt x 3
    (104, 6, 1),   -- Phone x 1
    (104, 4, 1);   -- SQL Book x 1

-- ---------------------------------------------------------------------------
-- 3. Show the three tables the way the course shows them
-- ---------------------------------------------------------------------------
SELECT customer_id, name, city
FROM customers
ORDER BY customer_id;

SELECT p.product_id, p.sku, p.name, p.category_id, c.name AS category, p.price
FROM products p
JOIN categories c ON c.category_id = p.category_id
ORDER BY p.product_id;

-- STRING_AGG joins the item rows of each order back into one cell (dearest item first)
SELECT o.order_id, c.name AS customer, o.order_date, o.status,
       STRING_AGG(p.name || ' x ' || i.qty, ', ' ORDER BY p.price DESC) AS items
FROM orders o
JOIN customers   c ON c.customer_id = o.customer_id
JOIN order_items i ON i.order_id    = o.order_id
JOIN products    p ON p.product_id  = i.product_id
GROUP BY o.order_id, c.name
ORDER BY o.order_id;
