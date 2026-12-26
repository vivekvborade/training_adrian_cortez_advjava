# Day 32 - Views, functions and triggers

Each problem has its own file, `problem1.sql` (32.1) to `problem5.sql` (32.5). It builds the sample
tables it needs first, from customers, categories, products, orders, and `order_items`, where an order's
total is the sum of quantity × unit price. At the end it checks its own answer:

```
NOTICE:  32.1 is correct
```

## Run it

It uses `retail_db` from Day 28.5, with its own schema `day32`, which is rebuilt on every run.
psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\problems\Views_Functions_Triggers\problem1.sql
```

Change the number to run another problem. Each file runs **on its own**, in any order: it rebuilds
the schema with just the tables that problem needs, so it replaces what the last file made.

---

## 32.1 A view of customer name, order id and order total

```sql
CREATE VIEW order_summary AS
SELECT c.full_name               AS customer_name,
       o.order_id,
       o.order_date,
       SUM(i.qty * i.unit_price) AS order_total
FROM orders o
JOIN customers c   ON c.customer_id = o.customer_id
JOIN order_items i ON i.order_id    = o.order_id
GROUP BY c.full_name, o.order_id, o.order_date;
```

```
 customer_name | order_id | order_date | order_total
---------------+----------+------------+-------------
 Asha Patil    |        1 | 2026-12-01 |     2100.00
 Asha Patil    |        2 | 2026-12-05 |     1141.00
 Rohan Mehta   |        3 | 2026-12-07 |    10150.00
```

- A **view is a saved SELECT**. You read it like a table (`SELECT * FROM order_summary`), but
  it stores no data: the SELECT runs again every time.
- So it's **always up to date**. After Neha's new order in 32.5, the view showed it straight
  away, with no refresh.
- Why use one: the three-table join is written once, and other queries (or a report, or a user
  who may only read the view) don't need to know how it's built.

## 32.2 A function that returns the number of orders for a customer

```sql
CREATE FUNCTION order_count(p_customer_id INT)
RETURNS INT
LANGUAGE sql
STABLE
AS $$
    SELECT COUNT(*)::int FROM orders WHERE customer_id = p_customer_id;
$$;
```

```
SELECT customer_id, full_name, order_count(customer_id) AS orders FROM customers;

 customer_id |  full_name  | orders
-------------+-------------+--------
           1 | Asha Patil  |      2
           2 | Rohan Mehta |      1
           3 | Neha Iyer   |      0
```

- `LANGUAGE sql` means the body is a single query, which is enough here.
- `STABLE` tells PostgreSQL the function only **reads** tables. Within one statement it gives
  the same answer for the same argument.
- `COUNT(*)` returns `bigint`, so `::int` converts it to match `RETURNS INT`.
- An unknown customer id gives 0, not an error.
- The parameter is called `p_customer_id`, not `customer_id`, so it can't be confused with the
  column of the same name.

## 32.3 A function that returns the discounted price

```sql
CREATE FUNCTION discounted_price(p_price NUMERIC, p_discount_percent NUMERIC)
RETURNS NUMERIC
LANGUAGE plpgsql
IMMUTABLE
AS $$
BEGIN
    IF p_price IS NULL OR p_discount_percent IS NULL THEN
        RETURN NULL;
    END IF;
    IF p_price < 0 THEN
        RAISE EXCEPTION 'price can''t be negative: %', p_price;
    END IF;
    IF p_discount_percent < 0 OR p_discount_percent > 100 THEN
        RAISE EXCEPTION 'discount must be between 0 and 100 percent, not %', p_discount_percent;
    END IF;
    RETURN round(p_price * (100 - p_discount_percent) / 100, 2);
END;
$$;
```

```
 1200 less 10% | 799 less 12.5% | 85.50 less 0% | 450 less 100%
---------------+----------------+---------------+---------------
       1080.00 |         699.13 |         85.50 |          0.00

NOTICE:  Refused, as it should be: discount must be between 0 and 100 percent, not 120
```

- `LANGUAGE plpgsql` allows `IF`, variables and `RAISE EXCEPTION`, which plain SQL functions
  don't have.
- `IMMUTABLE` says the answer depends **only on the arguments**, and never on a table. That's
  the strongest promise, and it allows the function to be used in an index.
- `round(..., 2)` keeps 2 decimal places: 799 less 12.5% is 699.125, which rounds to 699.13.
- The file also uses it on a whole table: `SELECT name, price, discounted_price(price, 15) FROM products`.

| Volatility | Promise | Example |
|---|---|---|
| `IMMUTABLE` | same arguments, same answer, forever | `discounted_price` |
| `STABLE` | same answer within one statement; reads tables | `order_count` |
| `VOLATILE` (the default) | anything; may change data | `random()`, a function that inserts |

## 32.4 A trigger that sets `updated_at` on every update

A trigger has two parts: the **function** (what to do) and the **trigger** (when to do it).

```sql
CREATE FUNCTION set_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END;
$$;

CREATE TRIGGER products_set_updated_at
BEFORE UPDATE ON products
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();
```

The file sets every product's `updated_at` to January 2026, then changes two of them:

```
      name      |  price  | changed_today | updated_after_created
----------------+---------+---------------+-----------------------
 Keyboard       | 1250.00 | t             | t
 Mouse          |  475.00 | t             | t
 Monitor        | 9500.00 | f             | f
 ...
```

- **`NEW`** is the version of the row about to be saved. A `BEFORE` trigger may change it.
  `OLD` is the version before the update.
- **`RETURN NEW`** says "save this row". Returning `NULL` would silently skip the update.
- **`BEFORE`, not `AFTER`:** after the row is saved it's too late to change it, short of
  running a second update.
- **`FOR EACH ROW`** runs once per changed row. `FOR EACH STATEMENT` would run once in total,
  with no `NEW`.
- **It can't be bypassed by accident:** the Mouse update also set
  `updated_at = '1999-12-31'` by hand, and the trigger replaced it with the real time.
- The one trigger function can serve every table that has an `updated_at` column. Each table
  only needs its own `CREATE TRIGGER`.

## 32.5 A materialized view of sales per category, and refreshing it

```sql
CREATE MATERIALIZED VIEW category_sales AS
SELECT cat.name                               AS category,
       COALESCE(SUM(i.qty), 0)                AS units_sold,
       COALESCE(SUM(i.qty * i.unit_price), 0) AS revenue
FROM categories cat
LEFT JOIN products p    ON p.category_id = cat.category_id
LEFT JOIN order_items i ON i.product_id  = p.product_id
GROUP BY cat.name;

CREATE UNIQUE INDEX category_sales_category ON category_sales (category);

REFRESH MATERIALIZED VIEW CONCURRENTLY category_sales;
```

After a new order for 2 Clean Code books:

```
     moment     | category | units_sold | revenue
----------------+----------+------------+---------
 before refresh | Books    |          2 | 1449.00
 after refresh  | Books    |          4 | 2749.00
```

**View vs materialized view:**

| | View (32.1) | Materialized view (32.5) |
|---|---|---|
| Stores the result | no, it runs the SELECT on every read | yes, the SELECT ran once and the rows are saved |
| Up to date | always | only as of the last `REFRESH` |
| Reading it | as slow as the query | fast, like a table |
| Can have indexes | no | yes |
| Good for | hiding a join, limiting what users see | slow reports and dashboards that may be a little old |

- **`CONCURRENTLY`** lets other sessions keep reading the old numbers during the refresh. A
  plain `REFRESH MATERIALIZED VIEW` locks readers out until it finishes.
- `CONCURRENTLY` **needs a unique index** on the materialized view. Without it, PostgreSQL
  refuses: `cannot refresh materialized view "day32.category_sales" concurrently`
  (I tried it).
- The `LEFT JOIN`s and `COALESCE` keep a category with no sales in the list, with 0.

## How I checked the self-checks

I broke the files on purpose, three ways, and each time the file stopped with an error:

| Broken how | Stopped with |
|---|---|
| the trigger removed | `32.4 wrong: the hand-written updated_at was kept` |
| the `REFRESH` removed | `32.5 wrong: 2/1449.00` (the stale numbers) |
| the unique index removed | `cannot refresh materialized view ... concurrently` |
