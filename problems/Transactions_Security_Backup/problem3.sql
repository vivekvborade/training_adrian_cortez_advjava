-- Problem 34.3: SELECT ... FOR UPDATE in one session, UPDATE from another
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Transactions_Security_Backup\problem3.sql
-- Runs on its own: it rebuilds the schema day34 with just the tables this problem needs.

DROP SCHEMA IF EXISTS day34 CASCADE;
CREATE SCHEMA day34;
SET search_path TO day34;

CREATE TABLE accounts (
    account_id INT            PRIMARY KEY,
    holder     VARCHAR(80)    NOT NULL,
    balance    NUMERIC(12, 2) NOT NULL CHECK (balance >= 0)      -- no overdrafts
);

INSERT INTO accounts VALUES (1, 'Asha Patil', 3500.00), (2, 'Rohan Mehta', 2500.00);

SELECT account_id, holder, balance FROM accounts ORDER BY account_id;

-- One file is one session, and a lock only shows with two. So this file makes the table, and
-- you type these steps into two psql windows, A and B, one line at a time:
--
--   A:  BEGIN;
--   A:  SELECT * FROM day34.accounts WHERE account_id = 1 FOR UPDATE;             locks the row
--   B:  UPDATE day34.accounts SET balance = balance + 50 WHERE account_id = 1;    hangs: it waits for A
--   A:  UPDATE day34.accounts SET balance = balance - 100 WHERE account_id = 1;
--   A:  COMMIT;                                                                   B finishes now
--   B:  SELECT balance FROM day34.accounts WHERE account_id = 1;                  3450.00
