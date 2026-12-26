-- Problem 29.2: a CHECK so a product's price must be greater than 0
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\DDL_and_DML\problem2.sql
-- Runs on its own: it rebuilds the schema day29 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day29 CASCADE;
CREATE SCHEMA day29;
SET search_path TO day29;

CREATE TABLE categories (
    category_id INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE products (
    product_id  INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku         VARCHAR(20)    NOT NULL UNIQUE,
    name        VARCHAR(100)   NOT NULL,
    category_id INT            NOT NULL REFERENCES categories (category_id),
    price       NUMERIC(10, 2) NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

-- "Add" a CHECK to a table that already exists. (Written inside CREATE TABLE, it would be
-- CHECK (price > 0) after the column.) Naming it makes the error message easy to read.
ALTER TABLE products ADD CONSTRAINT price_must_be_positive CHECK (price > 0);

INSERT INTO categories (name) VALUES ('Electronics'), ('Books'), ('Stationery');

INSERT INTO products (sku, name, category_id, price) VALUES
    ('EL-001', 'Keyboard',            1,  1200.00),
    ('EL-002', 'Mouse',               1,   450.00),
    ('EL-003', 'Monitor 24"',         1,  9500.00),
    ('BK-001', 'Effective Java',      2,   799.00),
    ('BK-002', 'Clean Code',          2,   650.00),
    ('ST-001', 'Notebook A5',         3,    85.50);

DO $$
BEGIN
    INSERT INTO products (sku, name, category_id, price) VALUES ('ST-009', 'Free pen', 3, 0);
    RAISE EXCEPTION 'the CHECK did not stop it';
EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'Refused, as it should be: a price of 0 (%)', SQLERRM;
END $$;

DO $$
BEGIN
    UPDATE products SET price = -10 WHERE sku = 'BK-001';
    RAISE EXCEPTION 'the CHECK did not stop it';
EXCEPTION WHEN check_violation THEN
    RAISE NOTICE 'Refused, as it should be: changing a price to -10';
END $$;

