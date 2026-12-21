-- Day 34.3: the row to lock. Run 34_1_2_transactions.sql first: it creates day34.accounts.
-- Then follow the two-window steps in the README.
SELECT account_id, holder, balance FROM day34.accounts WHERE account_id = 1;
