-- Problem 31.3: rewrite a subquery as a CTE
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Subqueries_CTEs_Windows\problem3.sql
-- Runs on its own: it rebuilds the schema day31 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day31 CASCADE;
CREATE SCHEMA day31;
SET search_path TO day31;

CREATE TABLE products (
    product_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100)   NOT NULL,
    category   VARCHAR(40)    NOT NULL,
    price      NUMERIC(10, 2) NOT NULL CHECK (price > 0)
);

CREATE TABLE employees (
    employee_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)    NOT NULL,
    department  VARCHAR(40)    NOT NULL,
    salary      NUMERIC(10, 2) NOT NULL CHECK (salary > 0)
);

INSERT INTO products (name, category, price) VALUES
    ('Keyboard', 'Electronics', 1200), ('Mouse', 'Electronics', 450), ('Monitor', 'Electronics', 9500),
    ('Webcam', 'Electronics', 2400), ('Effective Java', 'Books', 799), ('Clean Code', 'Books', 650),
    ('Notebook A5', 'Stationery', 85.50), ('Gel pen', 'Stationery', 120);
    -- total 15204.50 over 8 products: the average is 1900.5625

INSERT INTO employees (full_name, department, salary) VALUES
    ('Meera Iyer',     'Engineering', 150000),
    ('Vikram Das',     'Engineering', 150000),   -- tied with Meera for the top salary
    ('Adrian Cortez',  'Engineering', 120000),
    ('Ravi Kumar',     'Engineering',  95000),
    ('Suresh Nair',    'Sales',        110000),
    ('Priya Shah',     'Sales',         90000),
    ('Kiran Joshi',    'Sales',         90000),   -- tied with Priya inside Sales
    ('Farhan Shaikh',  'Sales',         70000),
    ('Leela Menon',    'HR',            85000);

-- ===================================================================================
-- The answer
-- ===================================================================================
-- A CTE (Common Table Expression) gives the subquery a name with WITH, then the main
-- query uses that name like a table. Same answer, easier to read from top to bottom.

-- 31.1 (products above the average price) rewritten
WITH average AS (
    SELECT avg(price) AS price FROM products
)
SELECT p.name, p.category, p.price, round(a.price, 2) AS average_price
FROM products p
CROSS JOIN average a                    -- the CTE has one row, so this just adds its column
WHERE p.price > a.price
ORDER BY p.price DESC;

-- 31.2 (the second-highest salary) rewritten: each step gets a name, instead of subqueries inside subqueries
WITH top_salary AS (
    SELECT MAX(salary) AS salary FROM employees
),
second_salary AS (
    SELECT MAX(e.salary) AS salary
    FROM employees e, top_salary t
    WHERE e.salary < t.salary
)
SELECT e.full_name, e.department, e.salary
FROM employees e
JOIN second_salary s ON s.salary = e.salary;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    -- 31.3: the CTE gives exactly the same rows as the subquery
    IF EXISTS (
        (SELECT name FROM products WHERE price > (SELECT avg(price) FROM products))
        EXCEPT
        (WITH average AS (SELECT avg(price) AS price FROM products)
         SELECT p.name FROM products p CROSS JOIN average a WHERE p.price > a.price)
    ) THEN
        RAISE EXCEPTION '31.3 wrong: the CTE and the subquery disagree';
    END IF;

    RAISE NOTICE '31.3 is correct';
END $$;
