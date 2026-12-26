# Day 29 - DDL and DML

Each problem has its own file.

| Problem | File | The answer |
|---|---|---|
| 29.1 customers and orders tables with a foreign key | `problem1.sql` | `orders.customer_id REFERENCES customers` |
| 29.2 a CHECK so a product's price must be greater than 0 | `problem2.sql` | `ALTER TABLE products ADD CONSTRAINT price_must_be_positive CHECK (price > 0)` |
| 29.3 5 customers in one INSERT | `problem3.sql` | one `INSERT ... VALUES (...), (...), ...` |
| 29.4 raise every price in one category by 10% | `problem4.sql` | one `UPDATE ... WHERE category_id = (...)` |
| 29.5 insert a product, or update its price if the SKU exists | `problem5.sql` | `INSERT ... ON CONFLICT (sku) DO UPDATE` |

- **DDL** (Data Definition Language) defines the tables: `CREATE`, `ALTER`, `DROP`.
- **DML** (Data Manipulation Language) changes the rows: `INSERT`, `UPDATE`, `DELETE`.

## Run it

It uses `retail_db`, the database from Day 28.5. The tables go into their own schema, `day29`,
so they can't clash with yours.
psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\problems\DDL_and_DML\problem1.sql
```

Change the number to run another problem. Each file runs **on its own**, in any order: it rebuilds
the schema with just the tables that problem needs, so it replaces what the last file made.

To look at the tables afterwards, connect with `-d retail_db` and run
`SET search_path TO day29;` then `\d products`.

The files also test themselves: each rule gets a `DO` block that tries to break it. If the rule is
missing, that file stops with "the CHECK did not stop it" (I tried that by deleting the CHECK).

---

## 29.1 customers and orders, with a foreign key

```sql
CREATE TABLE orders (
    order_id    INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id INT NOT NULL REFERENCES customers (customer_id) ON DELETE RESTRICT,
    ...
);
```

- `REFERENCES customers (customer_id)` is the foreign key: every order must belong to a
  customer that exists.
- `NOT NULL` makes the customer required. Without it, an order could have no customer at all.
- `ON DELETE RESTRICT` refuses to delete a customer who still has orders.
- `GENERATED ALWAYS AS IDENTITY` is the standard way to number rows; `SERIAL` is the older one.

```
NOTICE:  Refused, as it should be: an order for customer 999, who does not exist
NOTICE:  Refused, as it should be: deleting Asha, who still has orders (ON DELETE RESTRICT)
```

**A detail I hit while testing:** `ON DELETE RESTRICT` reports error code `23001`
(`restrict_violation`). The default, `NO ACTION`, reports `23503` (`foreign_key_violation`).
Java code that checks `getSQLState()` must expect both.

## 29.2 A CHECK so the price must be greater than 0

```sql
ALTER TABLE products ADD CONSTRAINT price_must_be_positive CHECK (price > 0);
```

`ALTER TABLE ... ADD CONSTRAINT` adds the rule to a table that already exists. In a new table
you can write it straight after the column: `price NUMERIC(10, 2) NOT NULL CHECK (price > 0)`.
Giving it a name makes the error message say which rule failed:

```
NOTICE:  Refused, as it should be: a price of 0 (new row for relation "products" violates check constraint "price_must_be_positive")
NOTICE:  Refused, as it should be: changing a price to -10
```

The CHECK also covers `UPDATE`, not only `INSERT`.

**Adding a CHECK to a table that already holds a bad row** fails, because PostgreSQL checks
the old rows first:

```
ERROR:  check constraint "positive" of relation "old_prices" is violated by some row
```

You either fix the old rows first, or add it with `NOT VALID`. That checks only new and changed
rows from now on, and leaves the old rows as they are.

## 29.3 5 customers in one INSERT

```sql
INSERT INTO customers (full_name, email, city) VALUES
    ('Asha Patil',    'asha@example.com',   'Pune'),
    ('Rohan Mehta',   'rohan@example.com',  'Mumbai'),
    ('Neha Iyer',     'neha@example.com',   'Chennai'),
    ('Kiran Joshi',   'kiran@example.com',  'Pune'),
    ('Farhan Shaikh', 'farhan@example.com', 'Bengaluru')
RETURNING customer_id, full_name, city;
```

```
 customer_id |   full_name   |   city
-------------+---------------+-----------
           1 | Asha Patil    | Pune
           2 | Rohan Mehta   | Mumbai
           3 | Neha Iyer     | Chennai
           4 | Kiran Joshi   | Pune
           5 | Farhan Shaikh | Bengaluru
```

- One statement is **one trip** to the server instead of five.
- It's **all or nothing**: if one row breaks a rule (say, a duplicate email), none of the five
  is inserted.
- `RETURNING` sends back the new rows, so you see the ids the database chose without a
  second query.

## 29.4 Raise every price in one category by 10%

```sql
UPDATE products
SET price      = round(price * 1.10, 2),
    updated_at = now()
WHERE category_id = (SELECT category_id FROM categories WHERE name = 'Electronics')
RETURNING sku, name, price AS price_after;
```

| SKU | Product | Before | After |
|---|---|---|---|
| EL-001 | Keyboard | 1200.00 | 1320.00 |
| EL-002 | Mouse | 450.00 | 495.00 |
| EL-003 | Monitor 24" | 9500.00 | 10450.00 |

Books and Stationery kept their prices.

- **The `WHERE` is what makes it one category.** Without it, every product's price would go up.
  A safe habit: run the same `WHERE` in a `SELECT` first, to see which rows will change.
- `round(..., 2)` keeps the price to 2 decimal places. `NUMERIC` is exact, unlike `double`, which
  is why prices use it.
- The category is found **by name** with a subquery, rather than writing its id (1) into the
  update.

## 29.5 Insert a product, or update its price if the SKU exists

This is called an **upsert** (update or insert):

```sql
INSERT INTO products (sku, name, category_id, price)
VALUES ('ST-002', 'Gel pen (pack of 5)', 3, 135.00)
ON CONFLICT (sku) DO UPDATE
    SET price = EXCLUDED.price, updated_at = now()
RETURNING sku, name, price, (xmax = 0) AS inserted;
```

| Run | What happened | `inserted` |
|---|---|---|
| first, SKU ST-002 is new | a new row at 120.00 | `t` |
| second, same SKU, price 135.00 | the same row, now 135.00 | `f` |

- `ON CONFLICT (sku)` needs a **UNIQUE** constraint (or primary key) on `sku`. That's how
  PostgreSQL knows what counts as "already exists".
- `EXCLUDED` is the row you tried to insert, so `EXCLUDED.price` is the new price.
- `(xmax = 0)` is a PostgreSQL trick that shows whether a row was inserted (`t`) or updated
  (`f`). It's only for the demo.
- It's **one statement**, so it's safe when two sessions run it at the same time. A `SELECT`
  followed by an `INSERT` or `UPDATE` isn't: both sessions could see "not there" and both
  insert.
- `ON CONFLICT (sku) DO NOTHING` is the other choice: keep the existing row and skip the new one.

The file also loads a small **price list** in one upsert, with a `WHERE` that skips rows whose
price didn't change:

```
  sku   |      name       | price  | inserted
--------+-----------------+--------+----------
 BK-001 | Effective Java  | 749.00 | f        <- price changed
 BK-003 | Head First Java | 899.00 | t        <- new product
```

BK-002 isn't listed: its price was already 650.00, so it was left alone.

A CHECK like the one in 29.2 still applies inside an upsert:

```
NOTICE:  Refused, as it should be: an upsert that would set the price to -1
```

At the end there are 8 products with 8 different SKUs, so nothing was duplicated.
