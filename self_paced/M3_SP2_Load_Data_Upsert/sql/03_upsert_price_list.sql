-- M3 SP2: apply a new supplier price list with INSERT ... ON CONFLICT (sku) DO UPDATE.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP2_Load_Data_Upsert\sql\03_upsert_price_list.sql
-- Run 01 and 02 first. The price list has 12 lines:
--   6 products whose price changed, 2 whose price is the same, and 4 new products.
-- "Upsert" = UPDATE the row if the SKU is already there, otherwise INSERT it, in ONE
-- statement. It only works because products has UNIQUE (sku): ON CONFLICT needs a unique
-- rule to know what "already there" means.

SET search_path TO retail_sp2;

-- The price list arrives as rows (in real life: \copy price_list FROM 'prices.csv' CSV HEADER)
CREATE TEMP TABLE price_list (sku TEXT, name TEXT, category TEXT, price NUMERIC(10, 2), specs JSONB);
INSERT INTO price_list VALUES
    ('EL-001', 'Wireless Keyboard',   'Electronics', 1399.00, NULL),       -- cheaper
    ('EL-003', 'Monitor 24 inch',     'Electronics', 8999.00, NULL),       -- cheaper
    ('EL-007', 'Headphones',          'Electronics', 5299.00, NULL),       -- dearer
    ('BK-004', 'Refactoring',         'Books',       1150.00, NULL),       -- dearer
    ('ST-002', 'Gel Pen Pack',        'Stationery',   110.00, NULL),       -- cheaper
    ('HK-002', 'Water Bottle',        'Home & Kitchen', 599.00, NULL),     -- dearer
    ('EL-002', 'Wireless Mouse',      'Electronics',  799.00, NULL),       -- same price
    ('BK-001', 'Effective Java',      'Books',        799.00, NULL),       -- same price
    ('EL-011', 'Mechanical Keyboard', 'Electronics', 3999.00, '{"brand": "Keychron", "color": "black", "wireless": true, "switches": "brown"}'),
    ('EL-012', 'Portable SSD 1TB',    'Electronics', 6499.00, '{"brand": "Samsung", "color": "black", "capacity_gb": 1000}'),
    ('BK-007', 'Designing Data-Intensive Applications', 'Books', 1599.00, '{"author": "Martin Kleppmann", "pages": 616, "format": "paperback"}'),
    ('ST-007', 'Whiteboard Markers',  'Stationery',   180.00, '{"colors": ["black", "blue", "red", "green"]}');

SELECT count(*) AS products_before FROM products;

-- ===================================================================================
-- The upsert, as a prepared statement so it can be run twice below
--   ON CONFLICT (sku)       the conflict to look for: a SKU that is already there
--   EXCLUDED                the row that was about to be inserted (the price-list line)
--   WHERE ... IS DISTINCT   update only if the price really changed: an unchanged row isn't
--                           touched, so its updated_at stays and no row version is wasted
--   RETURNING old., new.    (PostgreSQL 18+) the row before and after. For an INSERT there is
--                           no old row, so old.product_id is NULL. That tells the two apart.
-- ===================================================================================
PREPARE apply_price_list AS
INSERT INTO products AS p (sku, name, category_id, price, specs)
SELECT pl.sku, pl.name, c.category_id, pl.price, COALESCE(pl.specs, '{}')
FROM price_list pl JOIN categories c ON c.name = pl.category
ON CONFLICT (sku) DO UPDATE
    SET price      = EXCLUDED.price,
        updated_at = now()
    WHERE p.price IS DISTINCT FROM EXCLUDED.price
RETURNING new.product_id,                                      -- the id, new or existing
          new.sku,
          CASE WHEN old.product_id IS NULL THEN 'inserted' ELSE 'updated' END AS action,
          old.price AS old_price,
          new.price AS new_price;

-- First run: 6 updated, 4 inserted. The 2 unchanged ones are skipped by the WHERE, so they
-- don't come back from RETURNING at all.
EXECUTE apply_price_list;

-- Second run of the SAME price list: nothing left to do, 0 rows. That's what makes an
-- upsert safe to repeat: running a load twice doesn't double anything.
EXECUTE apply_price_list;

-- The older trick for "inserted or updated?" is (xmax = 0) in RETURNING. It must be read
-- IN that statement's RETURNING: looked at later, it means something else. EL-011 was
-- inserted by the first run, but the second run LOCKED it (ON CONFLICT locks the row even
-- when the WHERE skips the update), and that lock is recorded in xmax.
SELECT sku, price, (xmax = 0) AS xmax_is_zero_now
FROM products WHERE sku IN ('EL-001', 'EL-011') ORDER BY sku;

-- Identity numbers are used up by EVERY row that tries to insert, even the ones that end
-- as an update or are skipped. So the new products didn't get ids 33-36: there are gaps.
-- That's normal; an id is a name, not a count.
SELECT sku, product_id FROM products WHERE product_id > 32 ORDER BY product_id;

-- ===================================================================================
-- Capturing the new ids in the SAME statement: the upsert runs in a CTE, and its
-- RETURNING rows feed the next step. Here: write each change into a log table.
-- ===================================================================================
CREATE TEMP TABLE price_list_2 (sku TEXT, name TEXT, category TEXT, price NUMERIC(10, 2));
INSERT INTO price_list_2 VALUES
    ('HK-006', 'French Press',      'Home & Kitchen', 1299.00),
    ('HK-007', 'Tea Infuser',       'Home & Kitchen',  249.00),
    ('EL-001', 'Wireless Keyboard', 'Electronics',    1349.00);        -- an existing one

CREATE TEMP TABLE price_change_log (product_id INT, sku TEXT, old_price NUMERIC, new_price NUMERIC,
                                    logged_at TIMESTAMPTZ DEFAULT now());

WITH upserted AS (
    INSERT INTO products AS p (sku, name, category_id, price, stock)
    SELECT pl.sku, pl.name, c.category_id, pl.price, 25                -- new products start with 25
    FROM price_list_2 pl JOIN categories c ON c.name = pl.category
    ON CONFLICT (sku) DO UPDATE SET price = EXCLUDED.price, updated_at = now()   -- stock NOT changed
        WHERE p.price IS DISTINCT FROM EXCLUDED.price
    RETURNING new.product_id, new.sku, old.price AS old_price, new.price AS new_price
)
INSERT INTO price_change_log (product_id, sku, old_price, new_price)
SELECT product_id, sku, old_price, new_price FROM upserted
RETURNING product_id, sku, old_price, new_price;

SELECT sku, price, stock FROM products WHERE sku IN ('EL-001', 'HK-006', 'HK-007') ORDER BY sku;

-- A trap: every part of one WITH statement sees the tables as they were BEFORE the
-- statement. So a second part that UPDATEs the row the first part just inserted finds
-- nothing. (That's why the stock above is given in the INSERT itself.)
-- Inside a transaction that is rolled back, so the Cutting Board doesn't stay.
BEGIN;
WITH added AS (
    INSERT INTO products (sku, name, category_id, price)
    VALUES ('HK-008', 'Cutting Board', (SELECT category_id FROM categories WHERE name = 'Home & Kitchen'), 449.00)
    RETURNING product_id
),
stocked AS (
    UPDATE products SET stock = 25 WHERE product_id IN (SELECT product_id FROM added)
    RETURNING product_id
)
SELECT (SELECT count(*) FROM added) AS rows_inserted, (SELECT count(*) FROM stocked) AS rows_the_update_found;
ROLLBACK;

-- ===================================================================================
-- Two things that go wrong with upserts
-- ===================================================================================
DO $$
BEGIN
    -- 1. The same SKU twice in ONE statement: PostgreSQL refuses, because it would have to
    --    update the same row twice and the order would decide the final price.
    BEGIN
        INSERT INTO retail_sp2.products AS p (sku, name, category_id, price)
        VALUES ('EL-002', 'Wireless Mouse', 1, 749.00), ('EL-002', 'Wireless Mouse', 1, 699.00)
        ON CONFLICT (sku) DO UPDATE SET price = EXCLUDED.price;
        RAISE EXCEPTION 'a duplicate SKU in one upsert was NOT refused';
    EXCEPTION WHEN cardinality_violation THEN
        RAISE NOTICE 'refused, as it should be: %', SQLERRM;
    END;
    -- 2. ON CONFLICT on a column with no unique rule
    BEGIN
        INSERT INTO retail_sp2.products (sku, name, category_id, price)
        VALUES ('EL-099', 'Test', 1, 10) ON CONFLICT (name) DO NOTHING;
        RAISE EXCEPTION 'ON CONFLICT on a non-unique column was NOT refused';
    EXCEPTION WHEN invalid_column_reference THEN
        RAISE NOTICE 'refused, as it should be: %', SQLERRM;
    END;
END $$;

-- ON CONFLICT DO NOTHING: insert only what's new, skip the rest (no update at all).
-- Rolled back, so "Toys" doesn't stay.
BEGIN;
INSERT INTO categories (name) VALUES ('Books'), ('Toys'), ('Electronics')
ON CONFLICT (name) DO NOTHING
RETURNING category_id, name;                                       -- only Toys comes back
ROLLBACK;

-- ===================================================================================
-- Self-check: every price-list line is now in products, at the list's price
-- ===================================================================================
DO $$
DECLARE wrong INT;
BEGIN
    -- (EL-001 is left out: the second price list changed it again)
    SELECT count(*) INTO wrong
    FROM (SELECT sku, price FROM pg_temp.price_list WHERE sku <> 'EL-001'
          EXCEPT SELECT sku, price FROM retail_sp2.products) x;
    IF wrong > 0 THEN RAISE EXCEPTION '% price-list lines are not in products at the right price', wrong; END IF;
    IF (SELECT price FROM retail_sp2.products WHERE sku = 'EL-001') <> 1349.00 THEN
        RAISE EXCEPTION 'the second price list did not update EL-001';
    END IF;
    IF (SELECT count(*) FROM retail_sp2.products WHERE sku IN ('HK-006', 'HK-007') AND stock = 25) <> 2 THEN
        RAISE EXCEPTION 'the new products were not stocked';
    END IF;
    IF EXISTS (SELECT 1 FROM retail_sp2.products WHERE sku IN ('EL-002', 'BK-001') AND updated_at <> created_at) THEN
        RAISE EXCEPTION 'a product whose price did not change was updated anyway';
    END IF;
    IF (SELECT stock FROM retail_sp2.products WHERE sku = 'EL-001') <> 40 THEN
        RAISE EXCEPTION 'the upsert changed the stock of an existing product';
    END IF;
    IF (SELECT count(*) FROM pg_temp.price_change_log) <> 3 THEN
        RAISE EXCEPTION 'the log did not get the 3 changes';
    END IF;
    IF EXISTS (SELECT 1 FROM retail_sp2.products WHERE sku = 'HK-008')
       OR EXISTS (SELECT 1 FROM retail_sp2.categories WHERE name = 'Toys') THEN
        RAISE EXCEPTION 'a rolled-back example stayed';
    END IF;
    RAISE NOTICE 'Every price-list line is in products at the right price; % products now', (SELECT count(*) FROM retail_sp2.products);
END $$;

SELECT sku, name, price, updated_at > created_at AS was_updated
FROM products
WHERE sku IN (SELECT sku FROM price_list UNION SELECT sku FROM price_list_2)
ORDER BY sku;
