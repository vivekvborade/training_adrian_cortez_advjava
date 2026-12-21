-- Day 34.4: a read-only role that can only SELECT from products.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f problems\Transactions_Security_Backup\sql\34_4_readonly_role.sql
-- Run 34_1_2_transactions.sql first: it creates the day34 tables.
-- Roles belong to the whole PostgreSQL server, not one database, so the name is specific:
-- day34_products_reader. The file removes it first if it exists, so it can be run again.

SET search_path TO day34;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'day34_products_reader') THEN
        EXECUTE format('REVOKE ALL ON DATABASE %I FROM day34_products_reader', current_database());
        DROP OWNED BY day34_products_reader;          -- removes its privileges in this database
        DROP ROLE day34_products_reader;
    END IF;
END $$;

-- NOLOGIN: this role is a set of permissions. To log in with it, see the README
-- (ALTER ROLE ... LOGIN, then \password to type a password, which is never stored in a file).
CREATE ROLE day34_products_reader NOLOGIN;

-- A role starts with almost nothing. Give exactly what it needs, step by step:
GRANT CONNECT ON DATABASE retail_db TO day34_products_reader;  -- 1. may connect to the database
GRANT USAGE   ON SCHEMA day34        TO day34_products_reader;  -- 2. may look inside the schema
GRANT SELECT  ON day34.products      TO day34_products_reader;  -- 3. may read this one table

-- What it may do, as PostgreSQL sees it
SELECT t.table_name,
       has_table_privilege('day34_products_reader', 'day34.' || t.table_name, 'SELECT') AS can_select,
       has_table_privilege('day34_products_reader', 'day34.' || t.table_name, 'INSERT') AS can_insert,
       has_table_privilege('day34_products_reader', 'day34.' || t.table_name, 'UPDATE') AS can_update,
       has_table_privilege('day34_products_reader', 'day34.' || t.table_name, 'DELETE') AS can_delete
FROM information_schema.tables t
WHERE t.table_schema = 'day34'
ORDER BY t.table_name;

-- Now BECOME the role and try things. SET ROLE switches to its permissions until RESET ROLE.
SET ROLE day34_products_reader;
SELECT current_user AS acting_as;

SELECT name, price, stock FROM products ORDER BY product_id;     -- allowed

DO $$
BEGIN
    BEGIN
        UPDATE day34.products SET price = 1 WHERE product_id = 1;
        RAISE EXCEPTION 'the UPDATE was allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        RAISE NOTICE 'Refused, as it should be: UPDATE products (%)', SQLERRM;
    END;
    BEGIN
        INSERT INTO day34.products (name, price, stock) VALUES ('Fake', 1, 1);
        RAISE EXCEPTION 'the INSERT was allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        RAISE NOTICE 'Refused, as it should be: INSERT into products';
    END;
    BEGIN
        DELETE FROM day34.products;
        RAISE EXCEPTION 'the DELETE was allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        RAISE NOTICE 'Refused, as it should be: DELETE from products';
    END;
    BEGIN
        PERFORM * FROM day34.accounts;
        RAISE EXCEPTION 'reading accounts was allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        RAISE NOTICE 'Refused, as it should be: SELECT from accounts (%)', SQLERRM;
    END;
    BEGIN
        CREATE TABLE day34.sneaky (x INT);
        RAISE EXCEPTION 'CREATE TABLE was allowed';
    EXCEPTION WHEN insufficient_privilege THEN
        RAISE NOTICE 'Refused, as it should be: CREATE TABLE in day34';
    END;
END $$;

RESET ROLE;
SELECT current_user AS back_to;
