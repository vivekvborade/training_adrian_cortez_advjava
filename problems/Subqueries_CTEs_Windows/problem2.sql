-- Problem 31.2: the second-highest salary, using a subquery
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Subqueries_CTEs_Windows\problem2.sql
-- Runs on its own: it rebuilds the schema day31 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day31 CASCADE;
CREATE SCHEMA day31;
SET search_path TO day31;

CREATE TABLE employees (
    employee_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)    NOT NULL,
    department  VARCHAR(40)    NOT NULL,
    salary      NUMERIC(10, 2) NOT NULL CHECK (salary > 0)
);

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
-- "The highest salary that is lower than the highest salary". Ties at the top don't
-- matter: Meera and Vikram both earn 150000, so the second-highest is 120000.
SELECT MAX(salary) AS second_highest_salary
FROM employees
WHERE salary < (SELECT MAX(salary) FROM employees);

-- ...and who earns it
SELECT full_name, department, salary
FROM employees
WHERE salary = (SELECT MAX(salary) FROM employees
                WHERE salary < (SELECT MAX(salary) FROM employees));

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    IF (SELECT MAX(salary) FROM employees WHERE salary < (SELECT MAX(salary) FROM employees)) <> 120000 THEN
        RAISE EXCEPTION '31.2 wrong';
    END IF;

    RAISE NOTICE '31.2 is correct';
END $$;
