-- Day 34.1 and 34.2: transactions and savepoints, in the retail_db database from Day 28.5.
--   psql -U postgres -h localhost -d retail_db -f problems\Transactions_Security_Backup\sql\34_1_2_transactions.sql
-- It also creates the tables 34.3 and 34.4 use. Schema day34, rebuilt on every run.
-- Two ERROR lines in the output are on purpose: see 34.2. That's why this file is run
-- WITHOUT -v ON_ERROR_STOP=1, and switches it on and off itself.

\set ON_ERROR_STOP 1

DROP SCHEMA IF EXISTS day34 CASCADE;
CREATE SCHEMA day34;
SET search_path TO day34;

CREATE TABLE accounts (
    account_id INT            PRIMARY KEY,
    holder     VARCHAR(80)    NOT NULL,
    balance    NUMERIC(12, 2) NOT NULL CHECK (balance >= 0)      -- no overdrafts
);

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

INSERT INTO accounts VALUES (1, 'Asha Patil', 5000.00), (2, 'Rohan Mehta', 1000.00);
INSERT INTO products (name, price, stock) VALUES
    ('Keyboard', 1200, 10), ('Mouse', 450, 25), ('Gift mug', 199, 0);   -- no mugs left

-- ===================================================================================
-- 34.1  transfer money between two accounts inside BEGIN ... COMMIT
-- ===================================================================================
-- Both UPDATEs happen, or neither does. Nobody else ever sees money that has left one
-- account but not yet arrived in the other.
BEGIN;
UPDATE accounts SET balance = balance - 1500 WHERE account_id = 1;   -- Asha pays
UPDATE accounts SET balance = balance + 1500 WHERE account_id = 2;   -- Rohan receives
COMMIT;

SELECT 'after transferring 1500' AS step, account_id, holder, balance FROM accounts ORDER BY account_id;

-- Changed your mind half way? ROLLBACK undoes everything since BEGIN
BEGIN;
UPDATE accounts SET balance = balance - 999 WHERE account_id = 1;
SELECT 'inside the transaction' AS step, account_id, balance FROM accounts WHERE account_id = 1;
ROLLBACK;
SELECT 'after ROLLBACK' AS step, account_id, balance FROM accounts WHERE account_id = 1;

-- A transfer that breaks a rule: Rohan has 2500, and tries to send 9000.
-- The CHECK (balance >= 0) fails on the first UPDATE, so the transaction can't commit, and
-- the money that was added to Asha's account in the same transaction is undone too.
\set ON_ERROR_STOP 0
BEGIN;
UPDATE accounts SET balance = balance + 9000 WHERE account_id = 1;   -- Asha receives (OK on its own)
UPDATE accounts SET balance = balance - 9000 WHERE account_id = 2;   -- Rohan pays: ERROR, below 0
COMMIT;                                                             -- PostgreSQL turns this into ROLLBACK
\set ON_ERROR_STOP 1

SELECT 'after the failed transfer' AS step, account_id, holder, balance FROM accounts ORDER BY account_id;

-- ===================================================================================
-- 34.2  a SAVEPOINT: roll back only PART of a transaction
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
-- Self-checks
-- ===================================================================================
DO $$
BEGIN
    IF (SELECT string_agg(balance::text, ',' ORDER BY account_id) FROM accounts) <> '3500.00,2500.00' THEN
        RAISE EXCEPTION '34.1 wrong: %', (SELECT string_agg(balance::text, ',' ORDER BY account_id) FROM accounts);
    END IF;
    IF (SELECT sum(balance) FROM accounts) <> 6000 THEN RAISE EXCEPTION '34.1 wrong: money appeared or vanished'; END IF;
    IF (SELECT string_agg(product_id::text, ',' ORDER BY product_id) FROM order_items) <> '1,2' THEN
        RAISE EXCEPTION '34.2 wrong: the order should keep the keyboard and mouse only';
    END IF;
    IF (SELECT string_agg(stock::text, ',' ORDER BY product_id) FROM products) <> '9,24,0' THEN
        RAISE EXCEPTION '34.2 wrong: stock is %', (SELECT string_agg(stock::text, ',' ORDER BY product_id) FROM products);
    END IF;
    RAISE NOTICE '34.1 and 34.2 are correct: 6000.00 in total before and after, and the order kept 2 of its 3 items';
END $$;
