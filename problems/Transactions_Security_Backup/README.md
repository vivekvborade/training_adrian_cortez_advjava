# Day 34 - Transactions, security and backup

| Problem | Where |
|---|---|
| 34.1 Transfer money inside BEGIN … COMMIT | `problem1.sql` |
| 34.2 A SAVEPOINT that rolls back only part of a transaction | `problem2.sql` |
| 34.3 SELECT … FOR UPDATE in one session, UPDATE from another | the two-window steps below (`problem3.sql` makes the table) |
| 34.4 A read-only role that can only SELECT from products | `problem4.sql` |
| 34.5 Back up `retail_db` with pg_dump and restore it into a new database | `problem5.ps1`, and the commands below |

Everything uses `retail_db` from Day 28.5 and the schema `day34`. Each file runs **on its own** and
rebuilds the schema with just the tables it needs. psql asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -f .\problems\Transactions_Security_Backup\problem1.sql
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f .\problems\Transactions_Security_Backup\problem4.sql
```

`problem1.sql` and `problem2.sql` print `ERROR` lines **on purpose**: the failed transfer in 34.1 and the
out-of-stock gift in 34.2. So run those two without `-v ON_ERROR_STOP=1`. Each ends with its own check:

```
NOTICE:  34.1 is correct
```

---

## 34.1 A money transfer inside BEGIN … COMMIT

```sql
BEGIN;
UPDATE accounts SET balance = balance - 1500 WHERE account_id = 1;   -- Asha pays
UPDATE accounts SET balance = balance + 1500 WHERE account_id = 2;   -- Rohan receives
COMMIT;
```

```
 account_id |   holder    | balance
------------+-------------+---------
          1 | Asha Patil  | 3500.00     (was 5000.00)
          2 | Rohan Mehta | 2500.00     (was 1000.00)
```

**Without a transaction**, a crash between the two UPDATEs would leave 1500 taken from Asha
and never given to Rohan. Inside `BEGIN … COMMIT`, both happen or neither does. Other sessions
never see the half-way state.

The file shows the other two endings too:

| Ending | What happened | Balances afterwards |
|---|---|---|
| `ROLLBACK` | 999 taken from Asha inside the transaction (she saw 2501.00), then `ROLLBACK` | 3500.00, unchanged |
| a rule breaks | Rohan tries to send 9000 but has 2500. `CHECK (balance >= 0)` fails, so the `COMMIT` becomes a rollback, and the 9000 already added to Asha is undone too | 3500.00 / 2500.00, unchanged |

```
ERROR:  new row for relation "accounts" violates check constraint "accounts_balance_check"
DETAIL:  Failing row contains (2, Rohan Mehta, -6500.00).
```

The total is 6000.00 before and after everything, so no money appeared or vanished.

These four properties are called **ACID**:
- **Atomic:** all or nothing.
- **Consistent:** the rules, like the CHECK, always hold.
- **Isolated:** others don't see the half-way state.
- **Durable:** once committed, it survives a crash.

## 34.2 A SAVEPOINT: roll back only part of a transaction

Kiran orders a keyboard and a mouse, plus a free gift mug if there's one in stock. There are
no mugs left. That should cancel the mug, not the whole order.

```sql
BEGIN;
INSERT INTO orders (customer) VALUES ('Kiran Joshi');
-- add the keyboard and the mouse, and take them out of stock
...
SAVEPOINT before_gift;                                   -- a point to come back to

INSERT INTO order_items VALUES (..., 3, 1);              -- the gift mug
UPDATE products SET stock = stock - 1 WHERE product_id = 3;
    -- ERROR: new row for relation "products" violates check constraint "products_stock_check"

ROLLBACK TO SAVEPOINT before_gift;                       -- undo only the mug
COMMIT;                                                  -- the keyboard and mouse are kept
```

```
  customer   |   name   | qty
-------------+----------+-----
 Kiran Joshi | Keyboard |   1
 Kiran Joshi | Mouse    |   1

   name   | stock
----------+-------
 Keyboard |     9      (was 10)
 Mouse    |    24      (was 25)
 Gift mug |     0      (unchanged)
```

**Why the savepoint is needed:** after an error, PostgreSQL refuses everything else in the
transaction. The file tries one more statement to show it:

```
ERROR:  current transaction is aborted, commands ignored until end of transaction block
```

Without a savepoint, the only way out is `ROLLBACK`, which loses the whole order.
`ROLLBACK TO SAVEPOINT` undoes everything since the savepoint, including the mug's
`order_items` row, and the transaction can carry on.

(A PL/pgSQL `BEGIN … EXCEPTION … END` block, like the ones in the self-checks, uses a savepoint
behind the scenes.)

## 34.3 SELECT … FOR UPDATE in one session, UPDATE from another

`FOR UPDATE` locks the rows it reads until the transaction ends. Another session that wants to
change those rows has to **wait**.

**Try it:** run `problem3.sql`, then open two psql windows, each connected with
`psql -U postgres -h localhost -d retail_db`:

| Step | Window A | Window B |
|---|---|---|
| 1 | `BEGIN;` | |
| 2 | `SELECT * FROM day34.accounts WHERE account_id = 1 FOR UPDATE;` | |
| 3 | | `UPDATE day34.accounts SET balance = balance + 50 WHERE account_id = 1;` → **it hangs** |
| 4 | `UPDATE day34.accounts SET balance = balance - 100 WHERE account_id = 1;` | still waiting |
| 5 | `COMMIT;` | finishes at once: `UPDATE 1` |
| 6 | | `SELECT balance FROM day34.accounts WHERE account_id = 1;` → 3450.00 |

**What I saw, running both sessions at the same time** (session A held the lock for 6 seconds):

```
Session A:  SELECT ... FOR UPDATE           ->  3500.00        Time: 2.151 ms
            SELECT pg_sleep(6);                                Time: 6007.825 ms
            UPDATE ... balance - 100        ->  UPDATE 1
            COMMIT

Session B:  UPDATE ... balance + 50         ->  UPDATE 1       Time: 4445.092 ms   <- waited for A
```

A third session looked at `pg_stat_activity` **while B was waiting**:

```
  pid  | wait_event_type |  wait_event   | blocked_by | query
-------+-----------------+---------------+------------+---------------------------------------
 26796 | Lock            | transactionid | {15476}    | UPDATE day34.accounts SET balance = balance + 50 ...
```

`pg_blocking_pids()` names the session that holds the lock. That's how you find out who is
blocking whom on a real server.

The final balance is **3500 − 100 + 50 = 3450.00**, so neither change was lost. Without the
lock, both sessions could read 3500 and write their own result, and one change would be
overwritten. That's called a **lost update**.

**If waiting isn't acceptable:**

| Session B runs | What happened |
|---|---|
| `SELECT ... FOR UPDATE NOWAIT` | an error at once (10.866 ms): `could not obtain lock on row in relation "accounts"` |
| `SET lock_timeout = '2s';` then the UPDATE | gave up after 2009.497 ms: `canceling statement due to lock timeout` |
| an UPDATE of a **different** row (account 2) | not blocked at all (2.716 ms): the lock is on one **row**, not the table |

This is the same `FOR UPDATE` that Module 2's leave app (SP9) used, so that two leave requests
sent at once are checked one after the other.

## 34.4 A read-only role that can only SELECT from products

```sql
CREATE ROLE day34_products_reader NOLOGIN;

GRANT CONNECT ON DATABASE retail_db TO day34_products_reader;   -- 1. may connect
GRANT USAGE   ON SCHEMA day34        TO day34_products_reader;   -- 2. may look inside the schema
GRANT SELECT  ON day34.products      TO day34_products_reader;   -- 3. may read this one table
```

A new role can do almost nothing, so it takes **three** grants to read one table. Leave out
any one of them and the SELECT is refused. The other tables get nothing, so they stay closed.

```
 table_name  | can_select | can_insert | can_update | can_delete
-------------+------------+------------+------------+------------
 accounts    | f          | f          | f          | f
 order_items | f          | f          | f          | f
 orders      | f          | f          | f          | f
 products    | t          | f          | f          | f
```

The file then **becomes** the role with `SET ROLE day34_products_reader` and tries everything:

```
   name   |  price  | stock          <- SELECT products: allowed
----------+---------+-------
 Keyboard | 1200.00 |    10
 ...
NOTICE:  Refused, as it should be: UPDATE products (permission denied for table products)
NOTICE:  Refused, as it should be: INSERT into products
NOTICE:  Refused, as it should be: DELETE from products
NOTICE:  Refused, as it should be: SELECT from accounts (permission denied for table accounts)
NOTICE:  Refused, as it should be: CREATE TABLE in day34
```

I also logged in **as** the role (on the practice server), and got the same result:

```
     current_user      | products
-----------------------+----------
 day34_products_reader |        3
ERROR:  permission denied for table products
ERROR:  permission denied for table accounts
```

**To let someone log in with it** on your server, run this in psql as `postgres`:

```sql
ALTER ROLE day34_products_reader LOGIN;
\password day34_products_reader
```

`\password` asks you to type the password twice and sends it already encrypted, so the
password is never written in a file or in psql's history.

Roles belong to the **whole server**, not one database. That's why the name says `day34`.

## 34.5 Back up `retail_db` and restore it into a new database

`problem5.ps1` runs the three commands below in order:

```powershell
powershell -ExecutionPolicy Bypass -File .\problems\Transactions_Security_Backup\problem5.ps1
```

Or run them yourself in PowerShell. Each one asks for your password. The backup file goes in your user
folder, **not** in this repository: a backup holds real data and doesn't belong on GitHub.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\pg_dump.exe" -U postgres -h localhost -d retail_db -Fc -f "$env:USERPROFILE\retail_db.dump"
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\createdb.exe" -U postgres -h localhost retail_db_restored
```

```powershell
& "C:\Program Files\PostgreSQL\19\bin\pg_restore.exe" -U postgres -h localhost -d retail_db_restored "$env:USERPROFILE\retail_db.dump"
```

- `pg_dump -Fc` writes the **custom format**: compressed, and `pg_restore` can restore all of
  it or pick single tables.
- `createdb` makes the empty database to restore into.
- `pg_restore` rebuilds everything inside it: schemas, tables, data, constraints, indexes and
  table grants.

**What I got on the practice server:**

```
pg_dump: 0.3 s, a 7463-byte file
pg_restore -l shows:  SCHEMA day34, TABLE DATA accounts / order_items / orders / products,
                      ACL (the grant) on products

                    original                restored
accounts     2 rows  ef83577f568e22e7...    2 rows  ef83577f568e22e7...
products     3 rows  c5a32b3610dc100f...    3 rows  c5a32b3610dc100f...
orders       1 row   9f87bf3cd61bf103...    1 row   9f87bf3cd61bf103...
order_items  2 rows  dae5217d6d177821...    2 rows  dae5217d6d177821...
IDENTICAL: same rows and same fingerprints in every table
```

The fingerprint is an `md5` of every row in each table, so even one changed value would show.
The restored copy also kept the `CHECK` (a balance of −1 was refused) and the grant to the
read-only role.

**The other format, plain SQL**, is a readable script that you restore with psql:

```powershell
& "C:\Program Files\PostgreSQL\19\bin\pg_dump.exe" -U postgres -h localhost -d retail_db -Fp -f "$env:USERPROFILE\retail_db.sql"
```

It was 240 lines here: `CREATE TABLE day34.accounts (...)`, then `COPY day34.accounts ... FROM stdin`
with the rows. Restoring it into another new database with `psql -f` worked too.

| | Custom (`-Fc`) | Plain (`-Fp`) |
|---|---|---|
| File | compressed, binary | a readable SQL script |
| Restore with | `pg_restore` | `psql -f` |
| Restore just one table | yes (`pg_restore -t`) | no, it's all or nothing |

**What pg_dump does NOT include:**
- **Roles** like `day34_products_reader`, because they belong to the server, not the
  database. Back them up with `pg_dumpall --globals-only`.
- **Database-level grants**, like `GRANT CONNECT ON DATABASE`, unless you dump with `--create`.

So restoring onto a **different** server needs the roles created first, or the grants can't be
restored.
