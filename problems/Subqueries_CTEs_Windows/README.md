# Day 31 - Subqueries, CTEs and window functions

Each problem has its own file, `problem1.sql` (31.1) to `problem5.sql` (31.5).

The sample data has the awkward cases in it on purpose:
- two people tied for the top salary
- a tie inside the Sales department
- a month (September) with no orders at all

At the end each file checks its own answer, and stops with an error if it is wrong:

```
NOTICE:  31.1 is correct
```

## Run it

It uses `retail_db` from Day 28.5, with its own schema `day31`, which is rebuilt on every run.
psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\problems\Subqueries_CTEs_Windows\problem1.sql
```

Change the number to run another problem. Each file runs **on its own**, in any order: it rebuilds
the schema with just the tables that problem needs, so it replaces what the last file made.

---

## 31.1 Products priced above the average price

```sql
SELECT name, category, price
FROM products
WHERE price > (SELECT avg(price) FROM products)
ORDER BY price DESC;
```

```
  name   |  category   |  price  | average_price
---------+-------------+---------+---------------
 Monitor | Electronics | 9500.00 |       1900.56
 Webcam  | Electronics | 2400.00 |       1900.56
```

- `WHERE price > avg(price)` doesn't work, because `avg` needs all the rows and `WHERE` looks
  at one row at a time. The subquery works out the average first, as one number.
- PostgreSQL runs this subquery **once**, not once per product. `EXPLAIN` shows it as an
  `InitPlan`, which means "run before the main query".

## 31.2 The second-highest salary, using a subquery

```sql
SELECT MAX(salary) AS second_highest_salary
FROM employees
WHERE salary < (SELECT MAX(salary) FROM employees);
```

```
 second_highest_salary
-----------------------
             120000.00
```

Read it as "the highest salary that's **lower than** the highest salary". The file also shows
who earns it (Adrian Cortez).

**The tie trap:** Meera and Vikram both earn 150000. The popular shortcut
`ORDER BY salary DESC LIMIT 1 OFFSET 1` skips one *row*, not one *salary*, so it gives
**150000**, the wrong answer. `SELECT DISTINCT salary ... LIMIT 1 OFFSET 1` gives 120000. The
subquery way is right without having to think about ties.

| Query | Answer |
|---|---|
| the subquery above | 120000 ✔ |
| `ORDER BY salary DESC LIMIT 1 OFFSET 1` | 150000 ✘ |
| `SELECT DISTINCT salary ... LIMIT 1 OFFSET 1` | 120000 ✔ |

## 31.3 Rewriting a subquery as a CTE

A **CTE** (Common Table Expression) moves the subquery to the top and gives it a name, with
`WITH`. The main query then uses that name like a table.

31.1, rewritten:

```sql
WITH average AS (
    SELECT avg(price) AS price FROM products
)
SELECT p.name, p.category, p.price
FROM products p
CROSS JOIN average a
WHERE p.price > a.price
ORDER BY p.price DESC;
```

31.2 is where a CTE really helps. Instead of a subquery inside a subquery, each step gets a name
and reads top to bottom:

```sql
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
```

Both give exactly the same rows as the subquery versions; the self-check compares them with
`EXCEPT`.

| | Subquery | CTE |
|---|---|---|
| Where it's written | inside the query, where it's used | at the top, with a name |
| Several steps | nested, read from the inside out | one after another, read top to bottom |
| Used twice | written twice | written once, named twice |
| Recursion (a tree, like a reporting chain) | not possible | `WITH RECURSIVE` (that's Module 3's SP5) |

## 31.4 Rank employees by salary within each department

```sql
SELECT department, full_name, salary,
       ROW_NUMBER() OVER (PARTITION BY department ORDER BY salary DESC, full_name) AS row_number,
       RANK()       OVER (PARTITION BY department ORDER BY salary DESC)            AS rank,
       DENSE_RANK() OVER (PARTITION BY department ORDER BY salary DESC)            AS dense_rank
FROM employees
ORDER BY department, salary DESC, full_name;
```

```
 department  |   full_name   |  salary   | row_number | rank | dense_rank
-------------+---------------+-----------+------------+------+------------
 Engineering | Meera Iyer    | 150000.00 |          1 |    1 |          1
 Engineering | Vikram Das    | 150000.00 |          2 |    1 |          1
 Engineering | Adrian Cortez | 120000.00 |          3 |    3 |          2
 Engineering | Ravi Kumar    |  95000.00 |          4 |    4 |          3
 HR          | Leela Menon   |  85000.00 |          1 |    1 |          1
 Sales       | Suresh Nair   | 110000.00 |          1 |    1 |          1
 Sales       | Kiran Joshi   |  90000.00 |          2 |    2 |          2
 Sales       | Priya Shah    |  90000.00 |          3 |    2 |          2
 Sales       | Farhan Shaikh |  70000.00 |          4 |    4 |          3
```

- **`OVER (...)`** makes it a **window function**. It works across rows like `GROUP BY` does,
  but every employee **keeps their own row**.
- **`PARTITION BY department`** restarts the numbering for each department.
- **The three functions differ only on ties:**

| Function | Engineering | Rule |
|---|---|---|
| `ROW_NUMBER` | 1, 2, 3, 4 | always different; ties are put in some order |
| `RANK` | 1, 1, 3, 4 | ties share a number, and the next one is **skipped** |
| `DENSE_RANK` | 1, 1, 2, 3 | ties share a number, nothing skipped |

**Top earner(s) per department:** a window function can't go in `WHERE`. PostgreSQL says
`window functions are not allowed in WHERE`, because `WHERE` runs before the window is
worked out. So rank inside a CTE first, then filter:

```sql
WITH ranked AS (
    SELECT department, full_name, salary,
           RANK() OVER (PARTITION BY department ORDER BY salary DESC) AS rank
    FROM employees
)
SELECT department, full_name, salary FROM ranked WHERE rank = 1;
```

This gives both Meera and Vikram for Engineering, because they tie. With `ROW_NUMBER` it would
pick just one of them.

## 31.5 Each month's revenue and the previous month's, using LAG

```sql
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
SELECT to_char(month, 'Mon YYYY') AS month,
       revenue,
       LAG(revenue) OVER (ORDER BY month)                    AS previous_month,
       revenue - LAG(revenue) OVER (ORDER BY month)          AS change,
       round(100.0 * (revenue - LAG(revenue) OVER (ORDER BY month))
             / NULLIF(LAG(revenue) OVER (ORDER BY month), 0), 1) AS change_percent
FROM monthly
ORDER BY monthly.month;
```

```
  month   | revenue  | previous_month |  change   | change_percent
----------+----------+----------------+-----------+----------------
 Jul 2026 | 20000.00 |                |           |
 Aug 2026 | 25000.00 |       20000.00 |   5000.00 |           25.0
 Sep 2026 |        0 |       25000.00 | -25000.00 |         -100.0
 Oct 2026 | 18000.00 |              0 |  18000.00 |
 Nov 2026 | 36000.00 |       18000.00 |  18000.00 |          100.0
 Dec 2026 | 27000.00 |       36000.00 |  -9000.00 |          -25.0
```

- **`LAG(revenue)`** reads `revenue` from the **previous row**, in the order given by
  `OVER (ORDER BY month)`. July has no row before it, so its value is empty (NULL).
  (`LEAD` reads the next row instead.)
- **The empty-month trap:** September has no orders, so a plain `GROUP BY` month has no
  September row at all. Then LAG compares **October with August** and calls it the
  "previous month", which is wrong:

```
 month | revenue  | previous_row
-------+----------+--------------
 Aug   | 25000.00 |     20000.00
 Oct   | 18000.00 |     25000.00     <- that's August, not September
```

  The `months` CTE uses `generate_series` to make a row for **every** month, and the
  `LEFT JOIN` with `COALESCE(..., 0)` gives September a revenue of 0.
- **`NULLIF(..., 0)`** avoids dividing by zero. October's change percent is left empty
  instead of crashing, because "up from 0" has no percentage.
- `100.0` (not `100`) keeps the decimals in the division.
