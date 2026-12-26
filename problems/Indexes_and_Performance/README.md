# Day 33 - Indexes and performance

Each problem has its own file, `problem1.sql` (33.1) to `problem5.sql` (33.5). Each builds the same
100,000 orders. The files for 33.3, 33.4 and 33.5 show the query's
plan before and after its index and time it over 50 runs. Every file checks itself at the end:

```
NOTICE:  33.3 is correct
```

## Run it

It uses `retail_db` from Day 28.5, with its own schema `day33`, which is rebuilt on every run
(a few seconds). psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\problems\Indexes_and_Performance\problem3.sql
```

Change the number to run another problem. Each file runs **on its own**, in any order: it rebuilds
the schema with just the tables that problem needs, so it replaces what the last file made.

**The timings below are from my run** on PostgreSQL 19. Yours will be different, because they
depend on the computer, but the plans and the size of the speed-ups should look alike.

## The results

| Problem | Query | Without the index | With the index | Faster |
|---|---|---|---|---|
| 33.2 / 33.3 | one customer's orders | Seq Scan, **3.343 ms** | Bitmap Index Scan on `orders_customer_id`, **0.028 ms** | ~119× |
| 33.4 | SHIPPED orders in one week | Seq Scan, **4.606 ms** | Bitmap Index Scan on `orders_status_order_date`, **0.079 ms** | ~58× |
| 33.5 | the 20 oldest PENDING orders | Seq Scan + Sort, **4.829 ms** | Index Scan on `orders_pending_by_date`, **0.031 ms** | ~156× |

Each time is the average of 50 runs. A single `EXPLAIN ANALYZE` can be thrown off by whatever
else the computer is doing.

---

## 33.1 100,000 orders with `generate_series`

```sql
SELECT setseed(0.33);

INSERT INTO orders (order_id, customer_id, status, order_date, amount)
SELECT n,
       1 + floor(random() * 5000)::int,
       CASE WHEN r < 0.80 THEN 'DELIVERED'
            WHEN r < 0.90 THEN 'SHIPPED'
            WHEN r < 0.97 THEN 'CANCELLED'
            ELSE 'PENDING' END,
       DATE '2025-01-01' + floor(random() * 730)::int,
       round((50 + random() * 9950)::numeric, 2)
FROM (SELECT n, random() AS r FROM generate_series(1, 100000) AS n) AS numbers;

ANALYZE orders;
```

```
 orders | customers | first_day  |  last_day  | table_size
--------+-----------+------------+------------+------------
 100000 |      5000 | 2025-01-01 | 2026-12-31 | 5888 kB

  status   | orders | percent
-----------+--------+---------
 DELIVERED |  80029 |    80.0
 SHIPPED   |   9949 |     9.9
 CANCELLED |   6979 |     7.0
 PENDING   |   3043 |     3.0
```

- **`generate_series(1, 100000)`** makes the numbers 1 to 100,000, one row each. The `SELECT`
  turns each number into an order.
- **`setseed`** makes `random()` give the same numbers every run, so everyone gets the same data.
- **About 20 orders per customer** (5,000 customers), and only 3% still pending. That matters
  for 33.5.
- **`ANALYZE`** collects statistics (how many rows there are, which values are common). The
  planner uses them to choose between reading the whole table and using an index.

## 33.2 EXPLAIN ANALYZE before any index

```sql
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE customer_id = 4242;
```

```
 Seq Scan on orders (actual time=0.034..3.596 rows=24.00 loops=1)
   Filter: (customer_id = 4242)
   Rows Removed by Filter: 99976
   Buffers: shared hit=736
 Planning Time: 0.056 ms
 Execution Time: 3.611 ms
```

How to read it:
- **`Seq Scan`** (sequential scan) means it read the **whole table**, row by row.
- **`Rows Removed by Filter: 99976`**: it looked at 100,000 rows to keep 24.
- **`Buffers: shared hit=736`**: it read 736 pages of 8 KB, which is the entire table.
- **`Execution Time: 3.611 ms`** is the time noted for 33.2.
- `EXPLAIN` alone only shows the plan. `ANALYZE` also **runs** the query and reports the real
  time. (So never `EXPLAIN ANALYZE` a `DELETE` you don't want to happen!)

## 33.3 An index on `customer_id`

```sql
CREATE INDEX orders_customer_id ON orders (customer_id);
```

```
 Bitmap Heap Scan on orders (actual time=0.012..0.026 rows=24.00 loops=1)
   Recheck Cond: (customer_id = 4242)
   Heap Blocks: exact=22
   Buffers: shared hit=24
   ->  Bitmap Index Scan on orders_customer_id (actual time=0.006..0.006 rows=24.00 loops=1)
         Index Cond: (customer_id = 4242)
         Buffers: shared hit=2
 Execution Time: 0.034 ms
```

| | Before | After |
|---|---|---|
| Plan | Seq Scan (the whole table) | Bitmap Index Scan, then the matching rows only |
| Pages read | 736 | 24 (2 index pages + 22 table pages) |
| Time, one run | 3.611 ms | 0.034 ms |
| Time, average of 50 | 3.343 ms | 0.028 ms |

- **An index is like the index at the back of a book.** It's kept sorted by `customer_id`, so
  PostgreSQL jumps straight to 4242 instead of reading every page.
- **Bitmap scan:** first it collects *where* the 24 rows are (the bitmap), then it reads those
  table pages in order. It uses this when there are a few dozen matches spread around the table.

## 33.4 A composite index on `(status, order_date)`

```sql
CREATE INDEX orders_status_order_date ON orders (status, order_date);

SELECT * FROM orders
WHERE status = 'SHIPPED' AND order_date BETWEEN '2026-03-01' AND '2026-03-07';
```

```
before:  Seq Scan on orders ... Rows Removed by Filter: 99911 ... Execution Time: 4.443 ms

after:   Bitmap Heap Scan on orders (actual time=0.026..0.055 rows=89.00 loops=1)
           ->  Bitmap Index Scan on orders_status_order_date
                 Index Cond: ((status = 'SHIPPED') AND (order_date >= '2026-03-01') AND (order_date <= '2026-03-07'))
         Execution Time: 0.068 ms
```

**Both conditions are in `Index Cond`**, so the index finds exactly the 89 rows. It doesn't find
all 9,949 SHIPPED orders and then throw most of them away.

**Column order matters.** The index is sorted by `status` first, then by `order_date` inside
each status, like a phone book sorted by surname and then first name. So it works best when the
query gives the **first** column:

| Query gives | Can the index be used? |
|---|---|
| `status` and `order_date` | yes, best case (this query) |
| `status` only | yes |
| `order_date` only | only with **skip scan** (see below), otherwise no |

**Skip scan (PostgreSQL 18 and later):** a query on `order_date` alone did use this index here:

```
   ->  Bitmap Index Scan on orders_status_order_date
         Index Cond: (order_date = '2026-03-01'::date)
         Index Searches: 9
```

It made 9 separate searches, about one per status, instead of one. That only pays off because
`status` has just 4 different values. On older PostgreSQL versions, or with a first column that
has thousands of values, the query reads the whole table. **Put the column you always filter
on, usually with `=`, first.**

## 33.5 A partial index for PENDING orders

```sql
CREATE INDEX orders_pending_by_date ON orders (order_date) WHERE status = 'PENDING';

SELECT * FROM orders WHERE status = 'PENDING' ORDER BY order_date LIMIT 20;
```

Before: it read the whole table, kept the 3,043 pending orders, and sorted them to get 20.

```
 Limit (actual time=4.925..4.927 rows=20.00 loops=1)
   ->  Sort (actual time=4.924..4.925 rows=20.00 loops=1)
         Sort Key: order_date
         ->  Seq Scan on orders (actual time=0.008..4.713 rows=3043.00 loops=1)
               Filter: ((status)::text = 'PENDING'::text)
               Rows Removed by Filter: 96957
 Execution Time: 4.939 ms
```

After: the index holds only pending orders, **already sorted by date**. It reads the first 20
entries and stops, with no Sort step at all.

```
 Limit (actual time=0.008..0.020 rows=20.00 loops=1)
   ->  Index Scan using orders_pending_by_date on orders (actual time=0.007..0.018 rows=20.00 loops=1)
 Execution Time: 0.026 ms
```

**Why partial:**

| | Size |
|---|---|
| `orders_pending_by_date` (pending orders only) | **56 kB** |
| the same index over all 100,000 orders | 696 kB |

- It's about **12 times smaller**, because it skips the 97% of orders nobody searches this way.
  And it stays small as delivered orders pile up over the years.
- Inserting or updating a delivered order doesn't touch it, so it costs less to keep up to date.
- **It only helps queries with the same `WHERE`:** a query for `status = 'SHIPPED'` can't use it,
  and reads the whole table (the file shows `Seq Scan on orders`).

**With 33.4's index also there**, the planner picked `orders_status_order_date` for this query.
That index starts with `status`, so it also finds pending orders sorted by date. Both work, and
the planner chooses by estimated cost. That's why `problem5.sql` adds 33.4's index only after it has
measured 33.5, so the comparison is "no index" against "partial index".

## Indexes aren't free

| Index | Size |
|---|---|
| `orders_pkey` (made by `PRIMARY KEY`) | 2208 kB |
| `orders_customer_id` | 792 kB |
| `orders_status_order_date` | 792 kB |
| `orders_pending_by_date` | 56 kB |

Every index uses disk space, and **every INSERT, UPDATE and DELETE has to update every index on
the table**. So add indexes for the queries you actually run, check with `EXPLAIN ANALYZE` that
they're used, and drop the ones that aren't.

## How I checked

- Every file ran on its own without errors.
- The self-checks in 33.3, 33.4 and 33.5 confirm 3 things:
  - it read the whole table before the index
  - it used **the index made for it** afterwards
  - it got faster
- **My first run stopped at that self-check, rightly.** 33.4's index still existed when 33.5 was
  measured, so the planner used that one instead of the partial index. Each file now measures
  its own index right after creating it.
- **One thing I had wrong at first:** I expected a query on `order_date` alone to ignore the
  `(status, order_date)` index. On PostgreSQL 19 it used it, through skip scan, so the
  explanation above now says so.
