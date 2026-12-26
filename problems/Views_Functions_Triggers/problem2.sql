-- Problem 32.2: a function that returns the total number of orders for a customer id
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Views_Functions_Triggers\problem2.sql
-- Runs on its own: it rebuilds the schema day32 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day32 CASCADE;
CREATE SCHEMA day32;
SET search_path TO day32;

CREATE TABLE customers (
    customer_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80) NOT NULL,
    city        VARCHAR(60) NOT NULL
);

CREATE TABLE orders (
    order_id    INT  GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id INT  NOT NULL REFERENCES customers (customer_id),
    order_date  DATE NOT NULL
);

INSERT INTO customers (full_name, city) VALUES
    ('Asha Patil', 'Pune'), ('Rohan Mehta', 'Mumbai'), ('Neha Iyer', 'Chennai');   -- Neha never orders

INSERT INTO orders (customer_id, order_date) VALUES
    (1, '2026-12-01'), (1, '2026-12-05'), (2, '2026-12-07');

-- ===================================================================================
-- The answer
-- ===================================================================================
-- LANGUAGE sql: the body is a single query. STABLE tells PostgreSQL it only reads data
-- (same answer within one statement), so it can be used in queries efficiently.
CREATE FUNCTION order_count(p_customer_id INT)
RETURNS INT
LANGUAGE sql
STABLE
AS $$
    SELECT COUNT(*)::int FROM orders WHERE customer_id = p_customer_id;
$$;

SELECT customer_id, full_name, order_count(customer_id) AS orders
FROM customers
ORDER BY customer_id;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    IF order_count(1) <> 2 OR order_count(2) <> 1 OR order_count(999) <> 0 THEN RAISE EXCEPTION '32.2 wrong'; END IF;

    RAISE NOTICE '32.2 is correct';
END $$;
