# M3 SP2: Load Data and UPSERT

> Insert at least 20 customers, 30 products and 100 orders. Apply a new price list with
> `INSERT … ON CONFLICT (sku) DO UPDATE`, and capture the new ids with `RETURNING`. Store
> product specs in a JSONB column and query them with `specs->>'color' = 'black'`.

This builds on the 7-table schema from **SP1** (`m3-sp1-retail-schema`), copied into its own
schema, `retail_sp2`, so the two problems don't interfere.

| File | What it does |
|---|---|
| `sql/01_schema.sql` | SP1's 7 tables, in schema `retail_sp2` (drops and recreates it) |
| `sql/02_load_data.sql` | 24 customers, 7 employees, 32 products with JSONB specs, 100 orders, 200 order lines and 102 payments |
| `sql/03_upsert_price_list.sql` | the price-list upsert, `RETURNING` old and new prices, capturing ids in a CTE, and two upsert mistakes |
| `sql/04_jsonb_specs.sql` | `->>`, `@>`, `?`, numbers and arrays inside JSON, changing one key, and JSONB indexes |

## Run it

They use `retail_db` from Day 28.5. Run them in order; psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP2_Load_Data_Upsert\sql\01_schema.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP2_Load_Data_Upsert\sql\02_load_data.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP2_Load_Data_Upsert\sql\03_upsert_price_list.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP2_Load_Data_Upsert\sql\04_jsonb_specs.sql
```

To start again, run all four from `01`: it empties everything. The data comes out the same
every time, so your numbers will match the ones below.

Each file ends with its own check:

```
NOTICE:  Loaded 24 customers, 32 products and 100 orders; every paid order matches its payments
NOTICE:  Every price-list line is in products at the right price; 38 products now
NOTICE:  The JSONB queries agree: 15 black products, found the same way by ->> and by @>
```

---

## 1. Loading the data

```
 table_name  | rows            status   | orders
-------------+------         -----------+--------
 categories  |    5           DELIVERED |     88
 customers   |   24           CANCELLED |      5
 employees   |    7           SHIPPED   |      4
 products    |   32           PENDING   |      3
 orders      |  100
 order_items |  200           first order 2025-12-25, last 2026-12-18
 payments    |  102
```

**How the 100 orders are made.** One statement creates them, with `generate_series(1, 100)`
and simple arithmetic to choose the customer, salesperson, date and status. So the result is
the same on every run, unlike `random()`.

**Orders and their lines in one statement.** The orders are inserted inside a CTE, and its
`RETURNING order_id` feeds the INSERT of the lines:

```sql
WITH new_orders AS (
    INSERT INTO orders (...) SELECT ... FROM generate_series(1, 100) ...
    RETURNING order_id                          -- the ids the database just chose
)
INSERT INTO order_items (order_id, product_id, qty, unit_price)
SELECT ... FROM new_orders ...;
```

This is the usual way to insert a parent and its children without asking "which id did I
just get?" after each order.

**Payments** match each paid order's total exactly. Every 10th one is split into card and
wallet, which is why there are 102 payments for 92 paid orders.

**Data for the later problems:**
- 3 customers who never ordered, and 4 products never sold (SP3).
- Orders in every month of a year (SP4).
- A 3-level chain of managers: Meera → Ravi → Sana (SP5).
- 25 online orders with no salesperson.

## 2. The price-list upsert

**The price list has 12 lines:**
- 6 products whose price changed
- 2 products at the same price
- 4 new products

```sql
INSERT INTO products AS p (sku, name, category_id, price, specs)
SELECT pl.sku, pl.name, c.category_id, pl.price, COALESCE(pl.specs, '{}')
FROM price_list pl JOIN categories c ON c.name = pl.category
ON CONFLICT (sku) DO UPDATE
    SET price      = EXCLUDED.price,
        updated_at = now()
    WHERE p.price IS DISTINCT FROM EXCLUDED.price
RETURNING new.product_id, new.sku,
          CASE WHEN old.product_id IS NULL THEN 'inserted' ELSE 'updated' END AS action,
          old.price AS old_price, new.price AS new_price;
```

| Part | Meaning |
|---|---|
| `ON CONFLICT (sku)` | if a product with this SKU is already there… It needs a **unique rule** on `sku`. Without one, PostgreSQL refuses the statement. |
| `DO UPDATE SET price = EXCLUDED.price` | …update it instead. `EXCLUDED` is the row that was about to be inserted: the price-list line. |
| `WHERE p.price IS DISTINCT FROM …` | only if the price really changed, so unchanged rows aren't touched. `IS DISTINCT FROM` also handles NULLs, unlike `<>`. |
| `RETURNING old.…, new.…` | PostgreSQL 18+: the row before and after. An inserted row has no "before", so `old.product_id` is NULL. |

Only the price is updated. The name, stock and specs of an existing product are left alone,
because a supplier's list shouldn't overwrite your stock count.

**The first run:**

```
 product_id |  sku   |  action  | old_price | new_price
------------+--------+----------+-----------+-----------
          8 | EL-001 | updated  |   1499.00 |   1399.00
         10 | EL-003 | updated  |   9499.00 |   8999.00
         14 | EL-007 | updated  |   4999.00 |   5299.00
          5 | BK-004 | updated  |   1100.00 |   1150.00
         24 | ST-002 | updated  |    120.00 |    110.00
         19 | HK-002 | updated  |    549.00 |    599.00
         41 | EL-011 | inserted |           |   3999.00
         42 | EL-012 | inserted |           |   6499.00
         43 | BK-007 | inserted |           |   1599.00
         44 | ST-007 | inserted |           |    180.00
(10 rows)
```

The 2 unchanged products don't appear, because the WHERE skipped them.

**The second run of the same list returns `(0 rows)`.** That's what makes an upsert safe to
repeat: loading the same file twice changes nothing.

### Things worth knowing, all shown in the file

- **Gaps in the ids.** The new products got ids 41 to 44, not 33 to 36. Every row that
  *tries* to insert uses up an identity number, even when it ends as an update. That's
  normal: an id is a name, not a count.
- **The older `xmax = 0` trick** tells inserted from updated, but only inside that
  statement's `RETURNING`. Read later, EL-011 (inserted) showed `f`. The second run had
  **locked** it: `ON CONFLICT` locks the row even when the WHERE skips the update, and the
  lock is recorded in `xmax`. `old`/`new` in RETURNING (PostgreSQL 18+) is clearer.
- **The same SKU twice in one upsert is refused:** `ON CONFLICT DO UPDATE command cannot affect
  row a second time`. Otherwise the row order would decide the final price.
- **`ON CONFLICT DO NOTHING`** inserts only what's new and skips the rest. Of
  `('Books'), ('Toys'), ('Electronics')`, only Toys came back. (That example is rolled back.)

### Capturing the new ids for the next step

A second price list, with 2 new products and a new price for EL-001, goes through an upsert in
a CTE. Its `RETURNING` rows are written straight into a log table:

```
 product_id |  sku   | old_price | new_price
------------+--------+-----------+-----------
         57 | HK-006 |           |   1299.00
         58 | HK-007 |           |    249.00
          8 | EL-001 |   1399.00 |   1349.00
```

New products start with 25 in stock (given in the INSERT). EL-001 kept its stock of 40.

**A trap I show on purpose:** every part of one `WITH` statement sees the tables as they were
**before** the statement. So a second part that tries to `UPDATE` the row the first part just
inserted finds nothing:

```
 rows_inserted | rows_the_update_found
---------------+-----------------------
             1 |                     0
```

That's why the stock is set in the INSERT itself. (This example is rolled back.)

## 3. JSONB specs

Each kind of product has its own fields: a book has `pages` and `author`, a speaker has
`waterproof`, a mug has `capacity_ml`. As columns, most would be empty for most products.
In one `specs JSONB` column, each product stores only what applies to it. SP1's CHECK makes
sure it's always a JSON object.

| Operator | Gives | Example |
|---|---|---|
| `->` | a JSON value | `specs->'pages'` is the JSON number `412` |
| `->>` | text | `specs->>'color'` is the text `black` |
| `@>` | "contains" | `specs @> '{"color": "black", "wireless": true}'` |
| `?` | "has this key" | `specs ? 'wireless'` |

**The problem's query:**

```sql
SELECT sku, name FROM products WHERE specs->>'color' = 'black';
```

It found 14 products. The headphones were missed, because their specs say `"Black"`: JSON
text is compared exactly. `lower(specs->>'color')` finds them, and the file then fixes the
value. After the fix it's 15, and `@>` finds the same 15.

**Other queries in the file:**
- **Black and wireless:** `@>` with two keys. 3 keyboards and mice.
- **Books over 450 pages:** `(specs->>'pages')::int > 450`. Cast it, because `->>` gives text,
  and as text `'9'` counts as bigger than `'450'`.
- **A colour inside an array:** `specs->'colors' ? 'green'`. Highlighters and markers.
- **Which keys are used, and how often:** `jsonb_object_keys`. `color` 26, `brand` 12, ...
- **Changing one key** without rewriting the rest:
  - `jsonb_set(specs, '{color}', '"black"')` replaces one value.
  - `specs || '{"warranty_years": 2}'` adds or replaces keys.
  - `specs - 'dpi'` removes a key.

**Indexes.** The table is small, so PostgreSQL reads it all anyway. With
`enable_seqscan = off`, it shows the plan it would use on a big table:

```
 Bitmap Index Scan on products_specs_gin                      <- specs @> '{"color": "black"}'
 Index Scan using products_specs_color on products            <- specs->>'color' = 'black'
 Bitmap Index Scan on products_specs_gin                      <- specs ? 'wireless'
```

- A **GIN** index on the whole column (`USING GIN (specs)`) helps `@>` and `?` for **any** key.
- A **B-tree** index on one expression (`((specs->>'color'))`) helps only `->>` on that key.

So prefer `@>` when the key you search on varies.

## How I checked

- **All four files ran twice from an empty schema,** and every check passed. The second run's
  output matched the first, apart from timestamps.
- **Checked the loaded data:**
  - The 3 never-ordering customers and the 4 never-sold products.
  - The manager chain.
  - 1 to 3 lines per order.
  - Orders in every month from December 2025 to December 2026.
- **I broke things on purpose, and the checks stopped each one:**

| Broken how | Stopped with |
|---|---|
| upsert without the `WHERE … IS DISTINCT FROM` | `a product whose price did not change was updated anyway` |
| no `UNIQUE (sku)` in the schema | `there is no unique or exclusion constraint matching the ON CONFLICT specification` |
| an upsert that also overwrites stock | `the upsert changed the stock of an existing product` |
| `jsonb_set` on the wrong key (`colour`) | `the headphones were not fixed to black` |
