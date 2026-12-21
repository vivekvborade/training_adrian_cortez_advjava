# M3 SP1: Design the Retail Schema

> Draw an ER diagram and write the DDL for the 7 tables in 3NF. Use identity primary keys,
> foreign keys with sensible ON DELETE rules, and CHECK, UNIQUE, NOT NULL and DEFAULT
> constraints. Explain each normalization step from a single flat "sales" sheet.

**A note on the starting point:** the problem refers to "the 7 tables above" and a "sales"
sheet, but neither is in the progress tracker. So I designed the 7 tables myself, choosing
ones that the later problems (SP2 to SP10) will need:
- customers with a city
- products with a SKU and JSONB specs
- employees with managers
- payment methods
- order totals

I also wrote a realistic flat sales sheet to normalize. If the course material has its own
list, the same method applies.

| File | What it does |
|---|---|
| `sql/01_schema.sql` | creates the 7 tables (schema `retail_sp1`) |
| `sql/02_normalize_sales_sheet.sql` | the flat sheet, the 1NF step, the move into the 7 tables, and a proof that nothing was lost |
| `sql/03_test_constraints.sql` | tries 24 kinds of bad data, and every ON DELETE choice (then rolls back) |

## Run it

They use `retail_db` from Day 28.5. Run them in order; psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP1_Retail_Schema\sql\01_schema.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP1_Retail_Schema\sql\02_normalize_sales_sheet.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\self_paced\M3_SP1_Retail_Schema\sql\03_test_constraints.sql
```

Each one ends with its own check:

```
NOTICE:  The 7 tables hold exactly the sheet's data: 10 item lines and 6 payments, 0 missing, 0 extra
NOTICE:  All 24 rules refused bad data, and CASCADE, SET NULL and RESTRICT all behaved as designed
```

---

## The ER diagram

```mermaid
erDiagram
    CATEGORIES ||--o{ PRODUCTS : "groups"
    CUSTOMERS ||--o{ ORDERS : "places"
    EMPLOYEES |o--o{ ORDERS : "takes"
    EMPLOYEES |o--o{ EMPLOYEES : "manages"
    ORDERS ||--|{ ORDER_ITEMS : "contains"
    PRODUCTS ||--o{ ORDER_ITEMS : "appears in"
    ORDERS ||--o{ PAYMENTS : "is paid by"

    CATEGORIES {
        int category_id PK
        varchar name UK
        varchar description
    }
    CUSTOMERS {
        int customer_id PK
        varchar full_name
        varchar email UK
        varchar phone UK "optional"
        varchar city
        timestamptz created_at
    }
    EMPLOYEES {
        int employee_id PK
        varchar full_name
        varchar email UK
        varchar department
        numeric salary
        date hired_on
        int manager_id FK "another employee"
    }
    PRODUCTS {
        int product_id PK
        varchar sku UK
        varchar name
        int category_id FK
        numeric price
        int stock
        boolean is_active
        jsonb specs
        timestamptz created_at
        timestamptz updated_at
    }
    ORDERS {
        int order_id PK
        int customer_id FK
        int employee_id FK "empty for online orders"
        timestamptz order_date
        varchar status
    }
    ORDER_ITEMS {
        int order_id PK, FK
        int product_id PK, FK
        int qty
        numeric unit_price "price paid"
    }
    PAYMENTS {
        int payment_id PK
        int order_id FK
        varchar method
        numeric amount
        timestamptz paid_at
    }
```

| Relationship | Kind | Notes |
|---|---|---|
| a category groups products | one-to-many | every product has a category |
| a customer places orders | one-to-many | |
| an employee takes orders | zero-or-one to many | online orders have no salesperson |
| an employee manages employees | one-to-many, **self-reference** | the top boss has no manager |
| an order contains products | **many-to-many**, through `order_items` | an order has at least one line |
| an order is paid by payments | one-to-many | it can be split, e.g. card + wallet |

## The rules, table by table

**Every table has an identity primary key** (`GENERATED ALWAYS AS IDENTITY`). The one exception
is `order_items`, whose key is the pair `(order_id, product_id)`, so a product appears only once
per order.

| Table | NOT NULL | UNIQUE | CHECK | DEFAULT |
|---|---|---|---|---|
| categories | name | name | name not blank | |
| customers | name, email, city | email, phone | email format, phone format (10-14 digits), name not blank | `created_at = now()` |
| employees | everything but manager | email | salary > 0, not their own manager, department from a fixed list | `hired_on = today` |
| products | sku, name, category, price, stock, specs | sku | SKU format like `EL-001`, price > 0, stock ≥ 0, specs is a JSON object | stock 0, active, specs `{}`, timestamps |
| orders | customer, date, status | | status from a fixed list | `order_date = now()`, status `PENDING` |
| order_items | everything | (order_id, product_id) | qty > 0, unit_price > 0 | |
| payments | everything | | amount > 0, method from a fixed list | `paid_at = now()` |

Every constraint has a **name** (`products_price_positive`, ...), so an error message says
which rule failed.

**Two values are deliberately NOT stored:**
- **The order total.** It's worked out from `order_items`, so it can never disagree with them.
  A stored total is a *derived* value, which 3NF leaves out.
- **Today's price in `order_items`.** Instead, `unit_price` is the price **paid**. When the
  keyboard went from 1200 to 1150, the old order still shows 1200. That's a different fact
  from today's price, not a repeat of it.

**Indexes on every foreign key:** PostgreSQL indexes primary keys and UNIQUE columns by
itself, but **not** foreign keys. Without these indexes, "this customer's orders" reads the
whole orders table, and deleting a customer has to scan the orders table to check the
RESTRICT rule.

## The ON DELETE rules, and why

| Foreign key | On delete | Why |
|---|---|---|
| products → categories | **RESTRICT** | don't lose products by deleting their category; move them first |
| orders → customers | **RESTRICT** | orders are business records; a customer with orders stays |
| orders → employees | **SET NULL** | a salesperson leaving doesn't delete their sales |
| employees → employees (manager) | **SET NULL** | a manager leaving doesn't delete their team |
| order_items → orders | **CASCADE** | an order's lines mean nothing without the order |
| order_items → products | **RESTRICT** | a product that was ever sold stays; set `is_active = false` to hide it |
| payments → orders | **RESTRICT** | money records must never disappear with an order |

So an order **with** a payment can't be deleted (cancel it with `status = 'CANCELLED'`), but
an unpaid order can, and its lines go with it.

What `03_test_constraints.sql` showed:

```
 refused  deleting a category that has products  (RESTRICT)
 refused  deleting a customer who has orders  (RESTRICT)
 refused  deleting a product that was sold  (RESTRICT)
 refused  deleting an order that has payments  (RESTRICT)

 lines_of_1005_before = 1,  lines_of_1005_after = 0          <- CASCADE

 before Meera leaves:  Priya -> manager 1,  Ravi -> manager 1
 after:                Priya -> (none),     Ravi -> (none)    <- SET NULL
                       order 1006 -> no salesperson           <- SET NULL
```

The other 20 refusals cover every NOT NULL, UNIQUE and CHECK in the table above: a duplicate
email, an email without @, a SKU like `keyboard1`, a price of 0, stock below 0, specs that are
a list, an unknown status or payment method, a quantity of 0, an employee managing themselves,
and so on. Two customers with **no** phone are allowed, because UNIQUE ignores NULLs.

---

## Normalization, step by step, from the flat sales sheet

### Step 0: the flat sheet (not even 1NF)

This is how a shop might keep sales in one spreadsheet: one row per invoice.

| invoice | customer | email | city | rep | department | items | payments |
|---|---|---|---|---|---|---|---|
| 1001 | Asha Patil | asha@… | Pune | Ravi Kumar | Sales | `EL-001:Keyboard:Electronics:1:1200.00; EL-002:Mouse:Electronics:2:450.00` | `UPI:2100.00` |
| 1003 | Asha Patil | asha@… | Pune | Ravi Kumar | Sales | `EL-003:Monitor 24 inch:Electronics:1:9500.00; ST-001:Notebook A5:Stationery:4:85.50` | `CARD:6000.00; WALLET:3842.00` |
| 1005 | Kiran Joshi | kiran@… | Pune | Priya Shah | Sales | `ST-001:Notebook A5:Stationery:10:85.50` | *(not paid yet)* |

(6 invoices in the file.) **The problems:**
- **The `items` and `payments` cells hold several values each.** You can't ask "how many mice
  were sold?" without taking text apart.
- **Facts are repeated on every invoice:** Asha's email and city, Ravi's department.

### Step 1: 1NF, one value per cell

Each `items` cell is split into **one row per product**, and each `payments` cell into one row
per payment. The file does this with `string_to_table(items, '; ')` and `split_part(...)`.

```
 invoice_no |  sku   |  product_name   | qty | unit_price | customer_city
------------+--------+-----------------+-----+------------+---------------
       1001 | EL-001 | Keyboard        |   1 |    1200.00 | Pune
       1001 | EL-002 | Mouse           |   2 |     450.00 | Pune
       1003 | EL-003 | Monitor 24 inch |   1 |    9500.00 | Pune
       1003 | ST-001 | Notebook A5     |   4 |      85.50 | Pune
       ...                                             (10 rows)
```

The key is now **(invoice_no, sku)**.

**Items and payments go into separate tables.** In one table, invoice 1003's 2 items and
2 payments would make 4 rows, each pairing an item with a payment it has nothing to do with.

### Step 2: 2NF, no column depends on only part of the key

With the key (invoice_no, sku), every other column must need **both** parts. Most don't:

| Depends on | Columns | Moved to |
|---|---|---|
| `invoice_no` only | date, status, customer…, rep… | **orders** |
| `sku` only | product name, category | **products** |
| both | qty, unit_price | **order_items** |
| `invoice_no` (payments) | method, amount | **payments** |

### Step 3: 3NF, no column depends on another non-key column

Inside "orders" there are still chains:
- `invoice_no → customer_email → customer name, phone, city`, so the customer gets their own
  table: **customers**.
- `invoice_no → rep_email → rep name, department`, so the employee gets their own table:
  **employees**. Salaries and managers come from a small HR list, because a sales sheet
  wouldn't hold them.

Inside "products": `sku → category name → category details`, so **categories** gets its own
table.

That gives **7 tables**: categories, customers, employees, products, orders, order_items,
payments.

### The proof

After moving the data, the file joins the 7 tables back together and compares the result with
the 1NF rows using `EXCEPT` in both directions:

```
NOTICE:  The 7 tables hold exactly the sheet's data: 10 item lines and 6 payments, 0 missing, 0 extra
```

Each fact is now stored once:

```
       fact        | times_in_1nf_sheet | times_in_3nf
-------------------+--------------------+--------------
 Asha's city       |                  4 |            1
 the Mouse's name  |                  2 |            1
 Ravi's department |                  4 |            1
```

The totals, worked out and never stored, match the payments:

```
 order_id |  customer   |  status   | order_total |  paid
----------+-------------+-----------+-------------+---------
     1001 | Asha Patil  | DELIVERED |     2100.00 | 2100.00
     1003 | Asha Patil  | SHIPPED   |     9842.00 | 9842.00     <- card 6000 + wallet 3842
     1005 | Kiran Joshi | PENDING   |      855.00 |       0     <- not paid yet
     ...
```

**The update anomaly, caught:** I changed the sheet so Asha's second invoice said "Nashik"
instead of "Pune". Moving it into the tables then stopped with
`duplicate key value violates unique constraint "customers_email_unique"`. The flat sheet
allowed the contradiction; the 3NF design refuses it.

## How I checked

- **All three files ran twice** without errors, and their checks passed.
- **I broke the schema on purpose, and the tests noticed:**

| Broken how | Stopped with |
|---|---|
| no CHECK on payment methods | `NOT refused: an unknown payment method (the rule is missing)` |
| `order_items` without `ON DELETE CASCADE` | the CASCADE test: `violates foreign key constraint "order_items_order_id_fkey"` |
| the sheet with two cities for Asha | `duplicate key value violates unique constraint "customers_email_unique"` |
