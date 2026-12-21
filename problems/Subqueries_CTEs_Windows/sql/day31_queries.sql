-- Day 31: subqueries, CTEs and window functions, in the retail_db database from Day 28.5.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Subqueries_CTEs_Windows\sql\day31_queries.sql
-- Sample tables go into their own schema, day31, rebuilt on every run. The data has the
-- awkward cases on purpose: two people tied for the top salary, ties inside a department,
-- and a month with no orders at all.

DROP SCHEMA IF EXISTS day31 CASCADE;
CREATE SCHEMA day31;
SET search_path TO day31;

-- ===================================================================================
-- Sample data
-- ===================================================================================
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

CREATE TABLE orders (
    order_id   INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_date DATE           NOT NULL,
    amount     NUMERIC(10, 2) NOT NULL CHECK (amount >= 0)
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

INSERT INTO orders (order_date, amount) VALUES
    ('2026-07-04', 12000), ('2026-07-19',  8000),               -- July: 20000
    ('2026-08-02', 15000), ('2026-08-27', 10000),               -- August: 25000
                                                                -- September: no orders
    ('2026-10-11', 18000),                                      -- October: 18000
    ('2026-11-05', 30000), ('2026-11-21', 6000),                -- November: 36000
    ('2026-12-03', 27000);                                      -- December: 27000

-- ===================================================================================
-- 31.1  products priced above the average product price
-- ===================================================================================
-- The subquery in brackets runs once and gives one number, the average.
SELECT name, category, price,
       round((SELECT avg(price) FROM products), 2) AS average_price
FROM products
WHERE price > (SELECT avg(price) FROM products)
ORDER BY price DESC;

-- ===================================================================================
-- 31.2  the second-highest salary, using a subquery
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
-- 31.3  rewrite a subquery as a CTE
-- ===================================================================================
-- A CTE (Common Table Expression) gives the subquery a name with WITH, then the main
-- query uses that name like a table. Same answer, easier to read from top to bottom.

-- 31.1 rewritten
WITH average AS (
    SELECT avg(price) AS price FROM products
)
SELECT p.name, p.category, p.price, round(a.price, 2) AS average_price
FROM products p
CROSS JOIN average a                    -- the CTE has one row, so this just adds its column
WHERE p.price > a.price
ORDER BY p.price DESC;

-- 31.2 rewritten: each step gets a name, instead of subqueries inside subqueries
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
-- 31.4  rank employees by salary within each department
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
-- 31.5  each month's revenue and the previous month's revenue, using LAG
-- ===================================================================================
-- LAG(x) reads x from the previous row in the window's order.
-- Months with no orders would simply be missing, and LAG would then compare October with
-- August. So first make a row for EVERY month (generate_series) and give empty months 0.
WITH months AS (
    SELECT generate_series(date_trunc('month', MIN(order_date)),
                           date_trunc('month', MAX(order_date)),
                           INTERVAL '1 month')::date AS month
    FROM orders
),
monthly AS (
    SELECT m.month, COALESCE(SUM(o.amount), 0) AS revenue
    FROM months m
    LEFT JOIN orders o ON date_trunc('month', o.order_date) = m.month
    GROUP BY m.month
)
SELECT to_char(month, 'Mon YYYY')                        AS month,
       revenue,
       LAG(revenue) OVER (ORDER BY month)                AS previous_month,
       revenue - LAG(revenue) OVER (ORDER BY month)      AS change,
       round(100.0 * (revenue - LAG(revenue) OVER (ORDER BY month))
             / NULLIF(LAG(revenue) OVER (ORDER BY month), 0), 1) AS change_percent
FROM monthly
ORDER BY monthly.month;

-- ===================================================================================
-- Self-checks: the answers above must be these for this sample data
-- ===================================================================================
DO $$
DECLARE
    got TEXT;
BEGIN
    SELECT string_agg(name, ', ' ORDER BY price DESC) INTO got
    FROM products WHERE price > (SELECT avg(price) FROM products);
    IF got <> 'Monitor, Webcam' THEN RAISE EXCEPTION '31.1 wrong: %', got; END IF;

    IF (SELECT MAX(salary) FROM employees WHERE salary < (SELECT MAX(salary) FROM employees)) <> 120000 THEN
        RAISE EXCEPTION '31.2 wrong';
    END IF;

    -- 31.3: the CTE gives exactly the same rows as the subquery
    IF EXISTS (
        (SELECT name FROM products WHERE price > (SELECT avg(price) FROM products))
        EXCEPT
        (WITH average AS (SELECT avg(price) AS price FROM products)
         SELECT p.name FROM products p CROSS JOIN average a WHERE p.price > a.price)
    ) THEN
        RAISE EXCEPTION '31.3 wrong: the CTE and the subquery disagree';
    END IF;

    SELECT string_agg(full_name || ':' || r || '/' || d, ', ' ORDER BY full_name) INTO got
    FROM (SELECT full_name, RANK() OVER w AS r, DENSE_RANK() OVER w AS d
          FROM employees WHERE department = 'Sales'
          WINDOW w AS (ORDER BY salary DESC)) x;
    IF got <> 'Farhan Shaikh:4/3, Kiran Joshi:2/2, Priya Shah:2/2, Suresh Nair:1/1' THEN
        RAISE EXCEPTION '31.4 wrong: %', got;
    END IF;

    SELECT string_agg(to_char(month, 'Mon') || '=' || revenue || '<' || COALESCE(prev::text, '-'), ', ' ORDER BY month) INTO got
    FROM (SELECT month, revenue, LAG(revenue) OVER (ORDER BY month) AS prev
          FROM (SELECT m.month, COALESCE(SUM(o.amount), 0) AS revenue
                FROM generate_series(DATE '2026-07-01', DATE '2026-12-01', INTERVAL '1 month') m(month)
                LEFT JOIN orders o ON date_trunc('month', o.order_date) = m.month
                GROUP BY m.month) monthly) x;
    IF got <> 'Jul=20000.00<-, Aug=25000.00<20000.00, Sep=0<25000.00, Oct=18000.00<0, Nov=36000.00<18000.00, Dec=27000.00<36000.00' THEN
        RAISE EXCEPTION '31.5 wrong: %', got;
    END IF;

    RAISE NOTICE 'All 5 answers are correct for the sample data';
END $$;
