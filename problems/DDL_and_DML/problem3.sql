-- Problem 29.3: insert 5 customers in ONE insert statement
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\DDL_and_DML\problem3.sql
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

-- ===================================================================================
-- The answer
-- ===================================================================================
-- One statement with several VALUES rows: one trip to the server, and all 5 or none.
INSERT INTO customers (full_name, email, city) VALUES
    ('Asha Patil',    'asha@example.com',   'Pune'),
    ('Rohan Mehta',   'rohan@example.com',  'Mumbai'),
    ('Neha Iyer',     'neha@example.com',   'Chennai'),
    ('Kiran Joshi',   'kiran@example.com',  'Pune'),
    ('Farhan Shaikh', 'farhan@example.com', 'Bengaluru')
RETURNING customer_id, full_name, city;          -- RETURNING shows the ids the database chose

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    IF (SELECT count(*) FROM customers) <> 5 THEN RAISE EXCEPTION '29.3 wrong: not 5 customers'; END IF;
    -- all or nothing: the second row repeats an email, so the first row isn't kept either
    BEGIN
        INSERT INTO customers (full_name, email, city) VALUES
            ('New Person', 'new@example.com',  'Pune'),
            ('Asha Again', 'asha@example.com', 'Pune');
        RAISE EXCEPTION '29.3 wrong: a repeated email was accepted';
    EXCEPTION WHEN unique_violation THEN
        RAISE NOTICE 'Refused, as it should be: two rows in one INSERT, one with a repeated email';
    END;
    IF (SELECT count(*) FROM customers) <> 5 THEN RAISE EXCEPTION '29.3 wrong: half of the INSERT was kept'; END IF;
    RAISE NOTICE '29.3 is correct';
END $$;
