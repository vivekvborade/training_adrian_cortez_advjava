-- Problem 31.4: rank employees by salary within each department
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Subqueries_CTEs_Windows\problem4.sql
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
-- PARTITION BY restarts the numbering for each department. Unlike GROUP BY, every
-- employee keeps their own row. The three functions differ only on ties:
--   ROW_NUMBER  1, 2, 3, 4   always different, ties broken in any order (here: by name)
--   RANK        1, 2, 2, 4   ties share a number, and the next number is skipped
--   DENSE_RANK  1, 2, 2, 3   ties share a number, nothing skipped
SELECT department, full_name, salary,
       ROW_NUMBER() OVER (PARTITION BY department ORDER BY salary DESC, full_name) AS row_number,
       RANK()       OVER (PARTITION BY department ORDER BY salary DESC)            AS rank,
       DENSE_RANK() OVER (PARTITION BY department ORDER BY salary DESC)            AS dense_rank
FROM employees
ORDER BY department, salary DESC, full_name;

-- The top earner(s) of each department: a window function can't go in WHERE,
-- so rank in a CTE first, then filter
WITH ranked AS (
    SELECT department, full_name, salary,
           RANK() OVER (PARTITION BY department ORDER BY salary DESC) AS rank
    FROM employees
)
SELECT department, full_name, salary
FROM ranked
WHERE rank = 1
ORDER BY department, full_name;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(full_name || ':' || r || '/' || d, ', ' ORDER BY full_name) INTO got
    FROM (SELECT full_name, RANK() OVER w AS r, DENSE_RANK() OVER w AS d
          FROM employees WHERE department = 'Sales'
          WINDOW w AS (ORDER BY salary DESC)) x;
    IF got <> 'Farhan Shaikh:4/3, Kiran Joshi:2/2, Priya Shah:2/2, Suresh Nair:1/1' THEN
        RAISE EXCEPTION '31.4 wrong: %', got;
    END IF;

    RAISE NOTICE '31.4 is correct';
END $$;
