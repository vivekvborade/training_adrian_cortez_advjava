-- M3 SP1: try to break every rule, and check each ON DELETE choice.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP1_Retail_Schema\sql\03_test_constraints.sql
-- Run 01 and 02 first. Everything here is inside one transaction that is ROLLED BACK at
-- the end, so the data is the same afterwards and the file can be run again.

BEGIN;
SET search_path TO retail_sp1;

-- must_fail(name, sql, the error codes that count as "refused correctly")
CREATE FUNCTION pg_temp.must_fail(test TEXT, statement TEXT, codes TEXT[])
RETURNS TEXT LANGUAGE plpgsql AS $$
BEGIN
    BEGIN
        EXECUTE statement;
    EXCEPTION WHEN OTHERS THEN
        IF SQLSTATE = ANY (codes) THEN
            RETURN 'refused  ' || test;
        END IF;
        RAISE EXCEPTION '% failed with the wrong error: % %', test, SQLSTATE, SQLERRM;
    END;
    RAISE EXCEPTION 'NOT refused: % (the rule is missing)', test;
END $$;

-- error codes: 23505 unique, 23514 check, 23503 foreign key, 23001 restrict, 23502 not null
SELECT pg_temp.must_fail(test, statement, codes) AS result FROM (VALUES
  ('a second customer with the same email',
   $q$INSERT INTO customers (full_name, email, city) VALUES ('Copy', 'asha@example.com', 'Pune')$q$, ARRAY['23505']),
  ('an email without @',
   $q$INSERT INTO customers (full_name, email, city) VALUES ('X', 'not-an-email', 'Pune')$q$, ARRAY['23514']),
  ('a phone number with letters',
   $q$INSERT INTO customers (full_name, email, phone, city) VALUES ('X', 'x@example.com', '98765abcde', 'Pune')$q$, ARRAY['23514']),
  ('a customer with a blank name',
   $q$INSERT INTO customers (full_name, email, city) VALUES ('   ', 'y@example.com', 'Pune')$q$, ARRAY['23514']),
  ('a customer with no city',
   $q$INSERT INTO customers (full_name, email) VALUES ('Z', 'z@example.com')$q$, ARRAY['23502']),
  ('a second product with the same SKU',
   $q$INSERT INTO products (sku, name, category_id, price) VALUES ('EL-001', 'Copy', 1, 10)$q$, ARRAY['23505']),
  ('a SKU in the wrong format',
   $q$INSERT INTO products (sku, name, category_id, price) VALUES ('keyboard1', 'X', 1, 10)$q$, ARRAY['23514']),
  ('a price of 0',
   $q$UPDATE products SET price = 0 WHERE sku = 'EL-001'$q$, ARRAY['23514']),
  ('stock below 0',
   $q$UPDATE products SET stock = -1 WHERE sku = 'EL-001'$q$, ARRAY['23514']),
  ('specs that are a list instead of an object',
   $q$UPDATE products SET specs = '["red"]' WHERE sku = 'EL-001'$q$, ARRAY['23514']),
  ('a product in a category that does not exist',
   $q$INSERT INTO products (sku, name, category_id, price) VALUES ('XX-999', 'X', 999, 10)$q$, ARRAY['23503']),
  ('an order for a customer that does not exist',
   $q$INSERT INTO orders (customer_id) VALUES (999)$q$, ARRAY['23503']),
  ('an unknown order status',
   $q$UPDATE orders SET status = 'LOST' WHERE order_id = 1001$q$, ARRAY['23514']),
  ('the same product twice in one order',
   $q$INSERT INTO order_items VALUES (1001, (SELECT product_id FROM products WHERE sku = 'EL-001'), 1, 1200)$q$, ARRAY['23505']),
  ('a quantity of 0',
   $q$UPDATE order_items SET qty = 0 WHERE order_id = 1001$q$, ARRAY['23514']),
  ('an unknown payment method',
   $q$INSERT INTO payments (order_id, method, amount) VALUES (1005, 'BITCOIN', 855)$q$, ARRAY['23514']),
  ('a payment of 0',
   $q$INSERT INTO payments (order_id, method, amount) VALUES (1005, 'UPI', 0)$q$, ARRAY['23514']),
  ('an employee who is their own manager',
   $q$UPDATE employees SET manager_id = employee_id WHERE email = 'ravi@shop.example'$q$, ARRAY['23514']),
  ('a salary of 0',
   $q$UPDATE employees SET salary = 0 WHERE email = 'ravi@shop.example'$q$, ARRAY['23514']),
  ('an unknown department',
   $q$UPDATE employees SET department = 'Marketing' WHERE email = 'ravi@shop.example'$q$, ARRAY['23514']),
  -- ON DELETE RESTRICT
  ('deleting a category that has products  (RESTRICT)',
   $q$DELETE FROM categories WHERE name = 'Books'$q$, ARRAY['23001', '23503']),
  ('deleting a customer who has orders  (RESTRICT)',
   $q$DELETE FROM customers WHERE email = 'asha@example.com'$q$, ARRAY['23001', '23503']),
  ('deleting a product that was sold  (RESTRICT)',
   $q$DELETE FROM products WHERE sku = 'EL-002'$q$, ARRAY['23001', '23503']),
  ('deleting an order that has payments  (RESTRICT)',
   $q$DELETE FROM orders WHERE order_id = 1001$q$, ARRAY['23001', '23503'])
) AS t(test, statement, codes);

-- Many customers may have NO phone: UNIQUE allows several NULLs
INSERT INTO customers (full_name, email, city) VALUES ('No Phone 1', 'np1@example.com', 'Delhi'), ('No Phone 2', 'np2@example.com', 'Delhi');
SELECT count(*) AS customers_without_phone FROM customers WHERE phone IS NULL;

-- ON DELETE CASCADE: order 1005 has no payments, so it can be deleted, and its lines go with it
SELECT count(*) AS lines_of_1005_before FROM order_items WHERE order_id = 1005;
DELETE FROM orders WHERE order_id = 1005;
SELECT count(*) AS lines_of_1005_after FROM order_items WHERE order_id = 1005;

-- ON DELETE SET NULL: the manager leaves. Her team keeps working (no manager yet), and
-- her order stays, with no salesperson
SELECT full_name, manager_id FROM employees ORDER BY employee_id;
DELETE FROM employees WHERE email = 'meera@shop.example';
SELECT full_name, manager_id FROM employees ORDER BY employee_id;
SELECT order_id, employee_id FROM orders WHERE order_id = 1006;

-- the right way to "remove" a product that was sold: hide it
UPDATE products SET is_active = FALSE WHERE sku = 'EL-002';
SELECT sku, name, is_active FROM products WHERE sku = 'EL-002';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM order_items WHERE order_id = 1005) THEN RAISE EXCEPTION 'CASCADE did not delete the lines'; END IF;
    IF EXISTS (SELECT 1 FROM employees WHERE manager_id IS NOT NULL) THEN RAISE EXCEPTION 'SET NULL did not clear the managers'; END IF;
    IF (SELECT employee_id FROM orders WHERE order_id = 1006) IS NOT NULL THEN RAISE EXCEPTION 'SET NULL did not clear the salesperson'; END IF;
    RAISE NOTICE 'All 24 rules refused bad data, and CASCADE, SET NULL and RESTRICT all behaved as designed';
END $$;

ROLLBACK;   -- put everything back
