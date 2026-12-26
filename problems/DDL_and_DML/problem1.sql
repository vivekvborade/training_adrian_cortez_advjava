-- Problem 29.1: customers and orders, with a foreign key between them
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\DDL_and_DML\problem1.sql
-- Runs on its own: it rebuilds the schema day29 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day29 CASCADE;
CREATE SCHEMA day29;
SET search_path TO day29;

CREATE TABLE customers (
    customer_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)  NOT NULL,
    email       VARCHAR(120) NOT NULL UNIQUE,
    city        VARCHAR(60)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE orders (
    order_id    INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- the foreign key: every order must belong to a customer that exists
    customer_id INT            NOT NULL REFERENCES customers (customer_id) ON DELETE RESTRICT,
    order_date  DATE           NOT NULL DEFAULT CURRENT_DATE,
    status      VARCHAR(10)    NOT NULL DEFAULT 'PENDING'
                CHECK (status IN ('PENDING', 'SHIPPED', 'DELIVERED', 'CANCELLED')),
    amount      NUMERIC(10, 2) NOT NULL CHECK (amount >= 0)
);

-- ===================================================================================
-- Sample rows, then the foreign key at work
-- ===================================================================================
INSERT INTO customers (full_name, email, city) VALUES
    ('Asha Patil',  'asha@example.com',  'Pune'),
    ('Rohan Mehta', 'rohan@example.com', 'Mumbai');

INSERT INTO orders (customer_id, order_date, status, amount) VALUES
    (1, '2026-12-01', 'DELIVERED', 2400.00),
    (1, '2026-12-10', 'PENDING',    450.00),
    (2, '2026-12-05', 'SHIPPED',   9500.00);

DO $$
BEGIN
    INSERT INTO orders (customer_id, amount) VALUES (999, 100);
    RAISE EXCEPTION 'the foreign key did not stop it';
EXCEPTION WHEN foreign_key_violation THEN
    RAISE NOTICE 'Refused, as it should be: an order for customer 999, who does not exist';
END $$;

DO $$
BEGIN
    DELETE FROM customers WHERE email = 'asha@example.com';
    RAISE EXCEPTION 'the foreign key did not stop it';
-- RESTRICT has its own error code (23001), the default NO ACTION gives foreign_key_violation (23503)
EXCEPTION WHEN restrict_violation OR foreign_key_violation THEN
    RAISE NOTICE 'Refused, as it should be: deleting Asha, who still has orders (ON DELETE RESTRICT)';
END $$;

SELECT o.order_id, c.full_name, o.order_date, o.status, o.amount
FROM orders o JOIN customers c ON c.customer_id = o.customer_id
ORDER BY o.order_id;
