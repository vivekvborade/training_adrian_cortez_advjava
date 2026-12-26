-- Problem 30.1: all customers from Pune, sorted by name
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Querying_and_Joins\problem1.sql
-- Runs on its own: it rebuilds the schema day30 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day30 CASCADE;
CREATE SCHEMA day30;
SET search_path TO day30;

CREATE TABLE customers (
    customer_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)  NOT NULL,
    city        VARCHAR(60)  NOT NULL
);

INSERT INTO customers (full_name, city) VALUES
    ('Kiran Joshi',   'Pune'),        -- 1
    ('Rohan Mehta',   'Mumbai'),      -- 2
    ('Asha Patil',    'Pune'),        -- 3
    ('Neha Iyer',     'Chennai'),     -- 4  never orders
    ('Farhan Shaikh', 'Bengaluru'),   -- 5
    ('Bhavna Kulkarni', 'Pune'),      -- 6  never orders
    ('Zubin Dastur',  'Mumbai');      -- 7  never orders

-- ===================================================================================
-- The answer
-- ===================================================================================
SELECT customer_id, full_name, city
FROM customers
WHERE city = 'Pune'
ORDER BY full_name;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    -- 30.1: three Pune customers, in name order
    SELECT string_agg(full_name, ', ' ORDER BY full_name) INTO got FROM customers WHERE city = 'Pune';
    IF got <> 'Asha Patil, Bhavna Kulkarni, Kiran Joshi' THEN RAISE EXCEPTION '30.1 wrong: %', got; END IF;

    RAISE NOTICE '30.1 is correct';
END $$;
