-- Problem 34.1: transfer money between two accounts inside BEGIN ... COMMIT
--   psql -U postgres -h localhost -d retail_db -f problems\Transactions_Security_Backup\problem1.sql
-- Runs on its own: it rebuilds the schema day34 with just the tables this problem needs.

-- The ERROR output is on purpose. That is why this file is run WITHOUT -v ON_ERROR_STOP=1,
-- and switches it on and off itself.
\set ON_ERROR_STOP 1

DROP SCHEMA IF EXISTS day34 CASCADE;
CREATE SCHEMA day34;
SET search_path TO day34;

CREATE TABLE accounts (
    account_id INT            PRIMARY KEY,
    holder     VARCHAR(80)    NOT NULL,
    balance    NUMERIC(12, 2) NOT NULL CHECK (balance >= 0)      -- no overdrafts
);

INSERT INTO accounts VALUES (1, 'Asha Patil', 5000.00), (2, 'Rohan Mehta', 1000.00);

-- ===================================================================================
-- The answer
-- ===================================================================================
-- Both UPDATEs happen, or neither does. Nobody else ever sees money that has left one
-- account but not yet arrived in the other.
BEGIN;
UPDATE accounts SET balance = balance - 1500 WHERE account_id = 1;   -- Asha pays
UPDATE accounts SET balance = balance + 1500 WHERE account_id = 2;   -- Rohan receives
COMMIT;

SELECT 'after transferring 1500' AS step, account_id, holder, balance FROM accounts ORDER BY account_id;

-- Changed your mind half way? ROLLBACK undoes everything since BEGIN
BEGIN;
UPDATE accounts SET balance = balance - 999 WHERE account_id = 1;
SELECT 'inside the transaction' AS step, account_id, balance FROM accounts WHERE account_id = 1;
ROLLBACK;
SELECT 'after ROLLBACK' AS step, account_id, balance FROM accounts WHERE account_id = 1;

-- A transfer that breaks a rule: Rohan has 2500, and tries to send 9000.
-- The CHECK (balance >= 0) fails on the first UPDATE, so the transaction can't commit, and
-- the money that was added to Asha's account in the same transaction is undone too.
\set ON_ERROR_STOP 0
BEGIN;
UPDATE accounts SET balance = balance + 9000 WHERE account_id = 1;   -- Asha receives (OK on its own)
UPDATE accounts SET balance = balance - 9000 WHERE account_id = 2;   -- Rohan pays: ERROR, below 0
COMMIT;                                                             -- PostgreSQL turns this into ROLLBACK
\set ON_ERROR_STOP 1

SELECT 'after the failed transfer' AS step, account_id, holder, balance FROM accounts ORDER BY account_id;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
BEGIN
    IF (SELECT string_agg(balance::text, ',' ORDER BY account_id) FROM accounts) <> '3500.00,2500.00' THEN
        RAISE EXCEPTION '34.1 wrong: %', (SELECT string_agg(balance::text, ',' ORDER BY account_id) FROM accounts);
    END IF;
    IF (SELECT sum(balance) FROM accounts) <> 6000 THEN RAISE EXCEPTION '34.1 wrong: money appeared or vanished'; END IF;
    RAISE NOTICE '34.1 is correct';
END $$;
