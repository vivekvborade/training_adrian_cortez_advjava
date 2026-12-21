# M3 SP4: Aggregation Reports

> Report monthly revenue for the last 12 months, the average order value per city, and
> categories with revenue above ₹50,000. Also find the busiest weekday by order count and each
> payment method's share of revenue as a percentage.

This uses the same tables and data as **SP2** (100 orders from December 2025 to December
2026), in their own schema `retail_sp4`.

| File | What it does |
|---|---|
| `sql/01_schema.sql` | the 7 tables from SP1 (drops and recreates `retail_sp4`) |
| `sql/02_load_data.sql` | the data from SP2 |
| `sql/03_reports.sql` | the 5 reports, each as a temporary view, and a self-check that tests those views |

## Run it

They use `retail_db` from Day 28.5. psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP4_Aggregation_Reports\sql\01_schema.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP4_Aggregation_Reports\sql\02_load_data.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP4_Aggregation_Reports\sql\03_reports.sql
```

The reports file changes no data, so it can be run as often as you like. It ends with:

```
NOTICE:  All 5 reports are correct: revenue 584685.00, matched by the months, cities, categories and payments; the shares add up to 100.00 percent
```

## Two decisions every report shares

**1. What counts as revenue.** Only orders that were really sold count: not `CANCELLED`, and
not `PENDING` (unpaid). That's 92 of the 100 orders, for ₹5,84,685. The rule is written once,
in a view called `sales`, so all the reports use the same definition:

```sql
CREATE TEMP VIEW sales AS
SELECT o.order_id, o.customer_id, (o.order_date AT TIME ZONE 'Asia/Kolkata') AS local_time,
       i.product_id, i.qty * i.unit_price AS amount
FROM orders o JOIN order_items i ON i.order_id = o.order_id
WHERE o.status NOT IN ('CANCELLED', 'PENDING');
```

**2. Which time zone a date is in.** `order_date` is a `timestamptz`, a moment in time.
Which **month** or **weekday** that moment falls on depends on the time zone. With this data,
**21 of the 100 orders fall on a different weekday in London time than in India time.** So
every report says `AT TIME ZONE 'Asia/Kolkata'` instead of relying on the session's setting.
To check, I ran the whole file in a session set to London time, and the output was identical.

---

## 1. Monthly revenue for the last 12 months

```sql
WITH months AS (
    SELECT generate_series(date_trunc('month', (SELECT max(local_time) FROM sales)) - INTERVAL '11 months',
                           date_trunc('month', (SELECT max(local_time) FROM sales)),
                           INTERVAL '1 month') AS month
)
SELECT m.month, count(DISTINCT s.order_id) AS orders, COALESCE(SUM(s.amount), 0) AS revenue
FROM months m
LEFT JOIN sales s ON date_trunc('month', s.local_time) = m.month
GROUP BY m.month;
```

```
  month  | orders | revenue
---------+--------+----------
 2026-01 |      9 | 38797.00
 2026-02 |      6 | 37116.00
 2026-03 |      9 | 67791.50
 2026-04 |      7 | 45772.00
 2026-05 |      9 | 74812.50
 2026-06 |      7 | 35102.50
 2026-07 |      9 | 78862.00
 2026-08 |      7 | 40299.50
 2026-09 |      9 | 57359.00
 2026-10 |      7 | 32188.00
 2026-11 |      8 | 34603.00
 2026-12 |      3 | 27889.00
```

- **`date_trunc('month', …)`** turns every date into the first day of its month, so each
  month becomes one group.
- **Months come from `generate_series`, joined with LEFT JOIN.** A month with no sales still
  shows 0. Grouping only the sales would make that month disappear.
- **"The last 12 months" ends at the newest sale, not at today.** So the answer is the same
  whenever you run it. For a live report, use `date_trunc('month', now() AT TIME ZONE 'Asia/Kolkata')`.
  December 2025 is the 13th month back, so it's outside the window.

## 2. Average order value per city

```sql
WITH order_totals AS (
    SELECT order_id, customer_id, SUM(amount) AS order_total
    FROM sales GROUP BY order_id, customer_id
)
SELECT c.city, count(*) AS orders, round(AVG(t.order_total), 2) AS avg_order_value, SUM(t.order_total) AS revenue
FROM order_totals t JOIN customers c ON c.customer_id = t.customer_id
GROUP BY c.city;
```

```
   city    | orders | avg_order_value |  revenue
-----------+--------+-----------------+-----------
 Delhi     |      8 |        11781.88 |  94255.00
 Mumbai    |     14 |         9970.93 | 139593.00
 Chennai   |      7 |         9803.00 |  68621.00
 Kochi     |      4 |         7865.88 |  31463.50
 Kolkata   |      9 |         7258.00 |  65322.00
 Mangaluru |      4 |         5950.50 |  23802.00
 Hyderabad |      9 |         5319.67 |  47877.00
 Bengaluru |     15 |         5224.13 |  78362.00
 Jaipur    |      5 |         2736.30 |  13681.50
 Pune      |     13 |         1457.77 |  18951.00
 Ahmedabad |      4 |          689.25 |   2757.00
```

**Two steps, on purpose.** First each order's total, then the average of those totals.
`AVG(amount)` taken straight on the order lines would give the average **line**, not the
average **order**. I tried that, and 8 of the 11 cities came out wrong.

Mumbai has the most revenue, but Delhi has the highest average order. Those are different
questions.

## 3. Categories with revenue above ₹50,000

```sql
SELECT c.name AS category, SUM(s.amount) AS revenue
FROM sales s
JOIN products p   ON p.product_id  = s.product_id
JOIN categories c ON c.category_id = p.category_id
GROUP BY c.category_id, c.name
HAVING SUM(s.amount) > 50000;
```

```
  category   |  revenue           all categories:  Electronics    422672.00  above
-------------+-----------                           Books           71877.00  above
 Electronics | 422672.00                            Home & Kitchen  48276.00  below
 Books       |  71877.00                            Accessories     26388.00  below
                                                    Stationery      15472.00  below
```

**WHERE vs HAVING:**
- **`WHERE`** filters **rows**, before they are grouped. It can't see `SUM(...)`, because the
  sum doesn't exist yet.
- **`HAVING`** filters **groups**, after `GROUP BY`. "Revenue above 50,000" is about a group's
  total, so it goes in HAVING.

## 4. The busiest weekday by order count

```sql
SELECT to_char(sample_day, 'FMDay') AS weekday, orders, RANK() OVER (ORDER BY orders DESC) AS rank
FROM (SELECT EXTRACT(ISODOW FROM o.order_date AT TIME ZONE 'Asia/Kolkata') AS dow,
             min(o.order_date AT TIME ZONE 'Asia/Kolkata') AS sample_day, count(*) AS orders
      FROM orders o GROUP BY dow) d
ORDER BY dow;
```

```
  weekday  | orders | rank
-----------+--------+------
 Monday    |     12 |    6
 Tuesday   |     17 |    1       <- the busiest
 Wednesday |     14 |    4
 Thursday  |     12 |    6
 Friday    |     16 |    2
 Saturday  |     16 |    2
 Sunday    |     13 |    5
```

- **This counts all 100 orders,** cancelled ones included. The question is when people
  order, not how much was earned.
- **`ISODOW`** numbers the days Monday = 1 to Sunday = 7, so they sort in week order.
  Sorting by the day's **name** would give Friday, Monday, Saturday, …
- **`RANK()` instead of `ORDER BY … LIMIT 1`:** if two days tied for the most orders, both
  would get rank 1. LIMIT 1 would silently pick one. Friday and Saturday show what a tie looks
  like: both are rank 2, and the next rank is 4.

## 5. Each payment method's share of revenue

```sql
SELECT method, count(*) AS payments, SUM(amount) AS amount,
       round(100.0 * SUM(amount) / SUM(SUM(amount)) OVER (), 2) AS percent_of_revenue
FROM payments
GROUP BY method;
```

```
   method    | payments |  amount   | percent_of_revenue
-------------+----------+-----------+--------------------
 CARD        |       29 | 165577.90 |              28.32
 CASH        |       19 | 146888.50 |              25.12
 WALLET      |       28 | 135878.10 |              23.24
 UPI         |       18 |  95340.00 |              16.31
 NET_BANKING |        8 |  41000.50 |               7.01
                                       total 100.00
```

- **`SUM(SUM(amount)) OVER ()`** is a window function over the grouped rows. The inner `SUM`
  is each method's total; the outer `SUM … OVER ()` adds those up across **all** rows. So each
  row can be divided by the grand total in one query.
- **`100.0`, not `100`:** if both sides were whole numbers, `/` would be integer division and
  cut off the decimals.
- **Payments add up to exactly the revenue in section 1 (₹5,84,685).** Every sold order is
  paid in full, and card and wallet together cover the split payments.

---

## How I checked

**Each report is a temporary view.** The file prints the view, and the self-check tests that
**same** view against a calculation done a different way:
- **Monthly:** each month is compared with the sales dated from the 1st of that month to the
  1st of the next.
- **City:** each average is the city's revenue divided by its number of **distinct** orders.
- **Categories:** checked against every category's revenue filtered at 50,000.
- **Weekday:** the 7 days must add up to every order, and the rank-1 day must really have the
  most orders.
- **Payment share:** each share is the method's amount out of the total, and the shares add up
  to 100%.

My first version checked copies of the queries instead of the views. So when I deleted the
HAVING from the query that was shown, the check still passed. Making the reports into views
fixed that.

**I broke each report on purpose, and the self-check stopped every one:**

| Broken how | Stopped with |
|---|---|
| HAVING removed | `3: the report lists Accessories, Books, Electronics, Home & Kitchen, Stationery, which is not the list of categories over 50,000` |
| city average taken over lines, not orders | `2: 8 cities have the wrong average order value` |
| cancelled orders counted as revenue | `5: payments 584685.00 differ from revenue 623203.00` |
| months cut by a different time zone (6 hours off) | `1: 2 months have the wrong revenue` |
| whole-number division in the share | `5: 5 methods have the wrong share` |
| ranking the days the wrong way round | `4: Monday is not the busiest day` |

**Also checked:**
- The whole file gives identical output in a session set to London time.
- It ran twice without problems.
