# M3 SP3: Join Queries

> Write queries to list each order with the customer name, item count and total; customers
> who have never ordered (LEFT JOIN); products never sold; each employee with their manager
> (self join); and every category with its product count, including empty categories.

This uses the same tables and data as **SP2**, in their own schema `retail_sp3`:
- 24 customers, 32 products, 100 orders and 7 employees.
- 3 customers who never ordered, 4 products never sold, and a chain of managers.
- One empty category, "Toys", added by the query file so query 5 has one to show.

| File | What it does |
|---|---|
| `sql/01_schema.sql` | the 7 tables from SP1 (drops and recreates `retail_sp3`) |
| `sql/02_load_data.sql` | the data from SP2 |
| `sql/03_join_queries.sql` | the 5 queries, 3 common join mistakes, and a self-check |

## Run it

They use `retail_db` from Day 28.5. psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP3_Join_Queries\sql\01_schema.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP3_Join_Queries\sql\02_load_data.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP3_Join_Queries\sql\03_join_queries.sql
```

The last file can be run again as often as you like. It ends with:

```
NOTICE:  All 5 answers are correct: 100 orders, 3 customers and 4 products with no match, 7 employees, 6 categories (Toys with 0)
```

**The two joins:**
- **`INNER JOIN`** (or just `JOIN`) keeps only rows that have a match on **both** sides.
- **`LEFT JOIN`** keeps **every** row of the left table. Where the right side has no match,
  its columns are NULL.

So "find what has no match" is `LEFT JOIN … WHERE right_table.id IS NULL`.

---

## 1. Each order with the customer, item count and total

```sql
SELECT o.order_id, o.order_date::date AS order_date, c.full_name AS customer, o.status,
       COUNT(*)                  AS lines,      -- different products in the order
       SUM(i.qty)                AS items,      -- units, counting quantity
       SUM(i.qty * i.unit_price) AS total
FROM orders o
JOIN customers   c ON c.customer_id = o.customer_id
JOIN order_items i ON i.order_id    = o.order_id
GROUP BY o.order_id, c.full_name
ORDER BY o.order_id;
```

```
 order_id | order_date |   customer    |  status   | lines | items |  total
----------+------------+---------------+-----------+-------+-------+----------
        1 | 2025-12-25 | Rahul Verma   | DELIVERED |     2 |     5 |  5797.00
        2 | 2025-12-29 | Divya Nair    | DELIVERED |     3 |     6 |  8296.00
        3 | 2026-01-01 | Ritu Agarwal  | DELIVERED |     1 |     1 |  5999.00
        ...                                                    (100 rows; the file shows 10)
```

- **INNER JOIN is safe here,** because every order has a customer and at least one line.
- **`order_items` has one row per line,** so `GROUP BY` the order turns it back into one row
  per order.
- **"Item count" can mean two things:** the number of different products (`lines`) or the
  number of units (`items`, the sum of `qty`). Both are shown.
- **`o.order_date` and `o.status` can be selected without being in `GROUP BY`,** because
  `o.order_id` is the primary key, and PostgreSQL knows they depend on it.

## 2. Customers who have never ordered

```sql
SELECT c.customer_id, c.full_name, c.city
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
WHERE o.order_id IS NULL;
```

```
 customer_id |    full_name    | city
-------------+-----------------+-------
          22 | Gaurav Saxena   | Delhi
          23 | Bhavna Kulkarni | Pune
          24 | Owen DSouza     | Goa
```

**Test a column that can't be NULL in a real match**, such as the primary key `o.order_id`.
`o.employee_id` would also be NULL for every online order, which would wrongly add
customers who did order.

## 3. Products that have never been sold

```sql
SELECT p.sku, p.name, p.price, p.stock
FROM products p
LEFT JOIN order_items i ON i.product_id = p.product_id
WHERE i.product_id IS NULL;
```

```
  sku   |        name        | price  | stock
--------+--------------------+--------+-------
 AC-002 | Phone Case         | 499.00 |    90
 AC-003 | Cable Organizer    | 199.00 |   100
 AC-004 | Mouse Pad XL       | 449.00 |    60
 AC-005 | Screen Cleaner Kit | 249.00 |    75
```

## 4. Each employee with their manager (self join)

The `employees` table is used twice, under two names: `e` for the employee and `m` for their
manager.

```sql
SELECT e.full_name AS employee, e.department,
       COALESCE(m.full_name, '(none)') AS manager, m.department AS manager_department
FROM employees e
LEFT JOIN employees m ON m.employee_id = e.manager_id;
```

```
   employee   | department |   manager    | manager_department
--------------+------------+--------------+--------------------
 Meera Iyer   | Management | (none)       |
 Ravi Kumar   | Sales      | Meera Iyer   | Management
 Priya Shah   | Sales      | Meera Iyer   | Management
 Sana Ali     | Sales      | Ravi Kumar   | Sales
 Arjun Pillai | Support    | Meera Iyer   | Management
 Deepa Joshi  | Finance    | Meera Iyer   | Management
 Imran Sheikh | Warehouse  | Arjun Pillai | Support
```

**It's a LEFT JOIN so the top boss, who has no manager, is still listed.** An inner join
gives 6 rows for 7 employees.

## 5. Every category with its product count, including empty ones

```sql
SELECT c.name AS category, COUNT(p.product_id) AS products
FROM categories c
LEFT JOIN products p ON p.category_id = c.category_id
GROUP BY c.category_id, c.name;
```

```
    category    | products | count(*) would say
----------------+----------+--------------------
 Electronics    |       10 |                 10
 Books          |        6 |                  6
 Stationery     |        6 |                  6
 Accessories    |        5 |                  5
 Home & Kitchen |        5 |                  5
 Toys           |        0 |                  1
```

**Count `p.product_id`, not `*`.** For an empty category, the LEFT JOIN still makes one
row, with NULLs on the products side:
- `COUNT(*)` counts that row and says **1**.
- `COUNT(p.product_id)` skips NULLs and says **0**.

---

## Three join mistakes, with real numbers

**a) An INNER self join loses the employee with no manager:** 6 rows for 7 employees.

**b) A condition on the right table in `WHERE` turns a LEFT JOIN back into an inner one.**
Take "every category, counting its products over ₹1000":

```
      version       | categories_listed
--------------------+-------------------
 condition in WHERE |                 4      <- Stationery and Toys disappear
 condition in ON    |                 6
```

In `WHERE`, `p.price > 1000` is false for the NULL rows of a category with no match, so
those categories are thrown away. In `ON`, it only decides which products match.

**c) Joining two "many" tables at once multiplies rows.** Here, order lines and payments are
joined together, and the orders paid in two parts (card + wallet) get every line twice:

```
 order_id | wrong_total | right_total | payments
----------+-------------+-------------+----------
        3 |    11998.00 |     5999.00 |        2
       13 |    45190.00 |    22595.00 |        2
```

The fix: total each "many" table on its own first, in a subquery or CTE, then join the
totals.

## How I checked

- **The self-check gets each answer a second way:**
  - Query 1 has one row per order, and its totals add up to all the order lines.
  - Query 2 agrees with `NOT EXISTS`, and query 3 agrees with `NOT IN`.
  - It also compares against the expected names, SKUs, manager pairs and "Toys = 0".
- **The file ran twice.** The second run didn't add another "Toys", because of
  `ON CONFLICT DO NOTHING`.
- **I broke the queries on purpose, and the self-check stopped each one:**

| Broken how | Stopped with |
|---|---|
| the self join as INNER | `4: got Ravi Kumar>Meera Iyer, …` (Meera missing) |
| categories joined with INNER | `5: 5 categories listed, Toys has <NULL>` |
| `COUNT(*)` instead of `COUNT(p.product_id)` | `5: 6 categories listed, Toys has 1` |
| "never ordered" tested on `o.employee_id` | `2: LEFT JOIN and NOT EXISTS disagree` |
