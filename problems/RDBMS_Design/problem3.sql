-- Problem 28.3: normalize order(order_id, customer_name, customer_city, product_name, price, qty) to 3NF.
-- The README explains each step. This file builds the flat table, moves its data into the
-- 3NF tables, and proves that nothing was lost. Schema: day28_orders. Safe to run again.

DROP SCHEMA IF EXISTS day28_orders CASCADE;
CREATE SCHEMA day28_orders;
SET search_path TO day28_orders;

-- The starting table: one row per product in an order, so its key is (order_id, product_name)
CREATE TABLE order_flat (
    order_id      INT,
    customer_name VARCHAR(80),
    customer_city VARCHAR(60),
    product_name  VARCHAR(80),
    price         NUMERIC(10, 2),
    qty           INT,
    PRIMARY KEY (order_id, product_name)
);

INSERT INTO order_flat VALUES
    (101, 'Asha Patil',  'Pune',   'Keyboard', 1200.00, 1),
    (101, 'Asha Patil',  'Pune',   'Mouse',     450.00, 2),
    (102, 'Rohan Mehta', 'Mumbai', 'Keyboard', 1200.00, 1),
    (103, 'Asha Patil',  'Pune',   'Monitor',  9500.00, 1),
    (103, 'Asha Patil',  'Pune',   'Mouse',     450.00, 1),
    (104, 'Neha Iyer',   'Chennai','Monitor',  9500.00, 2);

-- The repeats are the problem: Pune is stored 4 times for Asha, the Keyboard price twice.
-- Changing Asha's city means changing 4 rows, and missing one leaves the data contradicting itself.
SELECT customer_name, customer_city, count(*) AS times_stored FROM order_flat GROUP BY 1, 2 ORDER BY 1;

-- ===== The 3NF tables =====
CREATE TABLE customer (
    customer_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(80) NOT NULL,
    city        VARCHAR(60) NOT NULL
);

CREATE TABLE product (
    product_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(80)    NOT NULL UNIQUE,
    price      NUMERIC(10, 2) NOT NULL CHECK (price > 0)
);

CREATE TABLE orders (                                   -- "order" is a reserved word in SQL
    order_id    INT PRIMARY KEY,
    customer_id INT NOT NULL REFERENCES customer (customer_id)
);

CREATE TABLE order_item (
    order_id   INT NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    product_id INT NOT NULL REFERENCES product (product_id),
    qty        INT NOT NULL CHECK (qty > 0),
    PRIMARY KEY (order_id, product_id)
);

-- ===== Move the data =====
-- (In this data a customer is identified by name + city; a real system would have a customer id.)
INSERT INTO customer (name, city)
SELECT DISTINCT customer_name, customer_city FROM order_flat ORDER BY 1;

INSERT INTO product (name, price)            -- fails if one product had two prices: that's the anomaly
SELECT DISTINCT product_name, price FROM order_flat ORDER BY 1;

INSERT INTO orders (order_id, customer_id)
SELECT DISTINCT f.order_id, c.customer_id
FROM order_flat f JOIN customer c ON c.name = f.customer_name AND c.city = f.customer_city;

INSERT INTO order_item (order_id, product_id, qty)
SELECT f.order_id, p.product_id, f.qty
FROM order_flat f JOIN product p ON p.name = f.product_name;

-- ===== Prove that nothing was lost =====
-- Joining the 3NF tables back must give exactly the original rows: no more, no fewer.
CREATE VIEW order_rebuilt AS
SELECT o.order_id, c.name AS customer_name, c.city AS customer_city, p.name AS product_name, p.price, i.qty
FROM orders o
JOIN customer c   ON c.customer_id = o.customer_id
JOIN order_item i ON i.order_id    = o.order_id
JOIN product p    ON p.product_id  = i.product_id;

DO $$
DECLARE
    missing INT;
    extra   INT;
BEGIN
    SELECT count(*) INTO missing FROM (SELECT * FROM order_flat EXCEPT SELECT * FROM order_rebuilt) x;
    SELECT count(*) INTO extra   FROM (SELECT * FROM order_rebuilt EXCEPT SELECT * FROM order_flat) x;
    IF missing + extra > 0 THEN
        RAISE EXCEPTION 'The 3NF tables do not match: % rows missing, % extra', missing, extra;
    END IF;
    RAISE NOTICE 'The 3NF tables hold exactly the same data as order_flat (0 rows missing, 0 extra)';
END $$;

SELECT * FROM order_rebuilt ORDER BY order_id, product_name;

-- Now Asha moving to Nashik is ONE change, and every one of her orders sees it
UPDATE customer SET city = 'Nashik' WHERE name = 'Asha Patil';
SELECT DISTINCT order_id, customer_name, customer_city FROM order_rebuilt WHERE customer_name = 'Asha Patil' ORDER BY 1;
