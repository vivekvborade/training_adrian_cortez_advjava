-- Problem 34.2: a SAVEPOINT: roll back only PART of a transaction
--   psql -U postgres -h localhost -d retail_db -f problems\Transactions_Security_Backup\problem2.sql
-- Runs on its own: it rebuilds the schema day34 with just the tables this problem needs.

-- The ERROR output is on purpose. That is why this file is run WITHOUT -v ON_ERROR_STOP=1,
-- and switches it on and off itself.
\set ON_ERROR_STOP 1

DROP SCHEMA IF EXISTS day34 CASCADE;
CREATE SCHEMA day34;
SET search_path TO day34;

CREATE TABLE products (
    product_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100)   NOT NULL,
    price      NUMERIC(10, 2) NOT NULL CHECK (price > 0),
    stock      INT            NOT NULL CHECK (stock >= 0)
);

CREATE TABLE orders (
    order_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer VARCHAR(80) NOT NULL
);

CREATE TABLE order_items (
    order_id   INT NOT NULL REFERENCES orders (order_id),
    product_id INT NOT NULL REFERENCES products (product_id),
    qty        INT NOT NULL CHECK (qty > 0),
    PRIMARY KEY (order_id, product_id)
);

INSERT INTO products (name, price, stock) VALUES
    ('Keyboard', 1200, 10), ('Mouse', 450, 25), ('Gift mug', 199, 0);   -- no mugs left

-- ===================================================================================
-- The answer
-- ===================================================================================
-- An order for Kiran: a keyboard and a mouse, and a free gift mug if there's one in stock.
-- The mug is out of stock, but that shouldn't cancel the whole order: only the mug part.
BEGIN;

INSERT INTO orders (customer) VALUES ('Kiran Joshi');
INSERT INTO order_items VALUES (currval('orders_order_id_seq'), 1, 1);       -- keyboard
UPDATE products SET stock = stock - 1 WHERE product_id = 1;
INSERT INTO order_items VALUES (currval('orders_order_id_seq'), 2, 1);       -- mouse
UPDATE products SET stock = stock - 1 WHERE product_id = 2;

SAVEPOINT before_gift;                                       -- a point we can go back to

INSERT INTO order_items VALUES (currval('orders_order_id_seq'), 3, 1);       -- gift mug
\set ON_ERROR_STOP 0
UPDATE products SET stock = stock - 1 WHERE product_id = 3;  -- ERROR: stock can't go below 0
SELECT 1;                                                    -- ERROR: the transaction is now "aborted"
\set ON_ERROR_STOP 1

ROLLBACK TO SAVEPOINT before_gift;  -- undo only the mug: the keyboard and mouse stay

SELECT 'inside, after ROLLBACK TO SAVEPOINT' AS step, product_id, qty FROM order_items ORDER BY product_id;

COMMIT;

SELECT 'committed order' AS step, o.order_id, o.customer, p.name, i.qty
FROM orders o JOIN order_items i ON i.order_id = o.order_id JOIN products p ON p.product_id = i.product_id
ORDER BY p.product_id;

SELECT 'stock now' AS step, name, stock FROM products ORDER BY product_id;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    IF (SELECT string_agg(product_id::text, ',' ORDER BY product_id) FROM order_items) <> '1,2' THEN
        RAISE EXCEPTION '34.2 wrong: the order should keep the keyboard and mouse only';
    END IF;
    IF (SELECT string_agg(stock::text, ',' ORDER BY product_id) FROM products) <> '9,24,0' THEN
        RAISE EXCEPTION '34.2 wrong: stock is %', (SELECT string_agg(stock::text, ',' ORDER BY product_id) FROM products);
    END IF;
    RAISE NOTICE '34.2 is correct';
END $$;
