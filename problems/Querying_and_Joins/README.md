# Day 30 - Querying and joins

Each problem has its own file, `problem1.sql` (30.1) to `problem5.sql` (30.5).

Each file first builds the small sample tables it needs, and the data includes the awkward cases on purpose:
3 customers who never ordered, a category with **exactly** 5 products, and a category with
none. At the end the file checks its own answer and stops with an error if it is wrong:

```
NOTICE:  30.1 is correct
```

## Run it

It uses `retail_db` from Day 28.5, with its own schema `day30`, which is rebuilt on every run.
psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\problems\Querying_and_Joins\problem1.sql
```

Change the number to run another problem. Each file runs **on its own**, in any order: it rebuilds
the schema with just the tables that problem needs, so it replaces what the last file made.

---

## 30.1 All customers from Pune, sorted by name

```sql
SELECT customer_id, full_name, city
FROM customers
WHERE city = 'Pune'
ORDER BY full_name;
```

```
 customer_id |    full_name    | city
-------------+-----------------+------
           3 | Asha Patil      | Pune
           6 | Bhavna Kulkarni | Pune
           1 | Kiran Joshi     | Pune
```

- `WHERE` picks the rows, and `ORDER BY` sorts them. Without `ORDER BY`, the order of the rows
  is **not guaranteed**, even if it looks sorted.
- `=` is case-sensitive: a row saved as `'pune'` isn't found. `WHERE city ILIKE 'pune'` ignores
  case. (I tested it: with one city typed as `pune`, `=` found 2 rows instead of 3, and the
  file's self-check stopped with `30.1 wrong`.)

## 30.2 The number of orders per customer

```sql
SELECT c.customer_id, c.full_name, COUNT(o.order_id) AS orders
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
GROUP BY c.customer_id, c.full_name
ORDER BY orders DESC, c.full_name;
```

```
 customer_id |    full_name    | orders
-------------+-----------------+--------
           3 | Asha Patil      |      3
           1 | Kiran Joshi     |      3
           5 | Farhan Shaikh   |      1
           2 | Rohan Mehta     |      1
           6 | Bhavna Kulkarni |      0
           4 | Neha Iyer       |      0
           7 | Zubin Dastur    |      0
```

Two details decide whether this is right:

| Written as | What goes wrong |
|---|---|
| `JOIN` instead of `LEFT JOIN` | customers with no orders disappear: only 4 of the 7 are listed |
| `COUNT(*)` instead of `COUNT(o.order_id)` | customers with no orders show **1**, not 0 |

`LEFT JOIN` keeps every customer, and fills the order columns with NULL when there's no
match. `COUNT(*)` counts rows, including that empty one. `COUNT(o.order_id)` counts only
values that aren't NULL, so it gives 0.

`GROUP BY c.customer_id` (not just the name) keeps two customers who share a name apart.

## 30.3 Each order with the customer's name, using a join

```sql
SELECT o.order_id, o.order_date, c.full_name AS customer, c.city, o.amount
FROM orders o
JOIN customers c ON c.customer_id = o.customer_id
ORDER BY o.order_date, o.order_id;
```

```
 order_id | order_date |   customer    |   city    | amount
----------+------------+---------------+-----------+---------
        1 | 2026-11-02 | Kiran Joshi   | Pune      | 1200.00
        2 | 2026-11-05 | Asha Patil    | Pune      |  450.00
        3 | 2026-11-18 | Kiran Joshi   | Pune      | 9500.00
        4 | 2026-11-20 | Rohan Mehta   | Mumbai    |  799.00
        5 | 2026-12-01 | Asha Patil    | Pune      |  650.00
        6 | 2026-12-03 | Kiran Joshi   | Pune      |   85.50
        7 | 2026-12-08 | Farhan Shaikh | Bengaluru | 2400.00
        8 | 2026-12-12 | Asha Patil    | Pune      | 1320.00
```

- `JOIN` (an **inner** join) keeps only rows that match on both sides. Every order has a
  customer (the foreign key makes sure), so all 8 orders are listed, each once.
- The `ON` says how the rows match: the order's `customer_id` equals the customer's
  `customer_id`. Forgetting the `ON` condition pairs every order with every customer
  (8 × 7 = 56 rows).
- `o` and `c` are **aliases**, short names for the tables.

## 30.4 Customers who have never placed an order

```sql
SELECT c.customer_id, c.full_name, c.city
FROM customers c
WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.customer_id = c.customer_id)
ORDER BY c.full_name;
```

```
 customer_id |    full_name    |  city
-------------+-----------------+---------
           6 | Bhavna Kulkarni | Pune
           4 | Neha Iyer       | Chennai
           7 | Zubin Dastur    | Mumbai
```

The file also has the **LEFT JOIN way**, which gives the same 3 customers:

```sql
SELECT c.customer_id, c.full_name, c.city
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.customer_id
WHERE o.order_id IS NULL;
```

**Why not `NOT IN`?** `WHERE customer_id NOT IN (SELECT customer_id FROM orders)` works until
the list holds a single NULL. Then it returns **nothing at all**, because "is 4 different from
NULL?" is unknown in SQL, not true. I tested it:

| Query | Customers found |
|---|---|
| `NOT IN`, list without NULL | 3 |
| `NOT IN`, the same list plus one NULL | **0** |
| `NOT EXISTS`, the same list plus one NULL | 3 |

That's why `NOT EXISTS` is the safe habit.

## 30.5 Categories with more than 5 products, using HAVING

```sql
SELECT c.name AS category, COUNT(*) AS products
FROM categories c
JOIN products p ON p.category_id = c.category_id
GROUP BY c.name
HAVING COUNT(*) > 5
ORDER BY products DESC;
```

```
  category   | products
-------------+----------
 Electronics |        7
 Stationery  |        6
```

Books has **exactly 5**, so "more than 5" leaves it out. `>= 5` would include it.

**WHERE vs HAVING:**
- `WHERE` filters **rows**, before they're grouped.
- `HAVING` filters **groups**, after `COUNT` has been worked out.

So a count can't go in `WHERE`. PostgreSQL refuses it:

```
ERROR:  aggregate functions are not allowed in WHERE
```

The order PostgreSQL works in explains it:

```
FROM / JOIN  ->  WHERE  ->  GROUP BY  ->  HAVING  ->  SELECT  ->  ORDER BY
```
