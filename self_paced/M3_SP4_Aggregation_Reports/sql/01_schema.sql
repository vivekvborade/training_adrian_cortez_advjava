-- M3 SP4: the retail schema from SP1 (7 tables in 3NF), in its own schema retail_sp4.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP4_Aggregation_Reports\sql\01_schema.sql
-- Everything goes into its own schema, retail_sp4. This file DROPS and recreates it, so
-- it starts empty every time.
--
-- The 7 tables, in the order they must be created (a table can only point at tables that
-- already exist):
--   categories, customers, employees  ->  products  ->  orders  ->  order_items, payments

DROP SCHEMA IF EXISTS retail_sp4 CASCADE;
CREATE SCHEMA retail_sp4;
SET search_path TO retail_sp4;

-- -----------------------------------------------------------------------------------
-- categories: Electronics, Books, ...
-- -----------------------------------------------------------------------------------
CREATE TABLE categories (
    category_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60)  NOT NULL,
    description VARCHAR(300),
    CONSTRAINT categories_name_unique  UNIQUE (name),
    CONSTRAINT categories_name_not_blank CHECK (btrim(name) <> '')
);

-- -----------------------------------------------------------------------------------
-- customers
-- -----------------------------------------------------------------------------------
CREATE TABLE customers (
    customer_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)  NOT NULL,
    email       VARCHAR(120) NOT NULL,
    phone       VARCHAR(15),                                   -- optional
    city        VARCHAR(60)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT customers_email_unique UNIQUE (email),
    CONSTRAINT customers_phone_unique UNIQUE (phone),          -- many NULLs are allowed
    CONSTRAINT customers_email_format CHECK (email ~ '^[^@\s]+@[^@\s]+\.[^@\s]+$'),
    CONSTRAINT customers_phone_format CHECK (phone ~ '^\+?[0-9]{10,14}$'),
    CONSTRAINT customers_name_not_blank CHECK (btrim(full_name) <> '')
);

-- -----------------------------------------------------------------------------------
-- employees: staff, with a manager who is also an employee (a "self-reference")
-- -----------------------------------------------------------------------------------
CREATE TABLE employees (
    employee_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name   VARCHAR(80)    NOT NULL,
    email       VARCHAR(120)   NOT NULL,
    department  VARCHAR(40)    NOT NULL,
    salary      NUMERIC(10, 2) NOT NULL,
    hired_on    DATE           NOT NULL DEFAULT CURRENT_DATE,
    -- the top boss has no manager (NULL). If a manager leaves, their team stays, with no
    -- manager until a new one is set.
    manager_id  INT            REFERENCES employees (employee_id) ON DELETE SET NULL,
    CONSTRAINT employees_email_unique   UNIQUE (email),
    CONSTRAINT employees_salary_positive CHECK (salary > 0),
    CONSTRAINT employees_not_own_manager CHECK (manager_id <> employee_id),
    CONSTRAINT employees_department_known
        CHECK (department IN ('Sales', 'Support', 'Warehouse', 'Finance', 'Management'))
);

-- -----------------------------------------------------------------------------------
-- products
-- -----------------------------------------------------------------------------------
CREATE TABLE products (
    product_id  INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku         VARCHAR(20)    NOT NULL,                        -- the shop's own product code
    name        VARCHAR(100)   NOT NULL,
    -- a category with products in it can't be deleted (RESTRICT)
    category_id INT            NOT NULL REFERENCES categories (category_id) ON DELETE RESTRICT,
    price       NUMERIC(10, 2) NOT NULL,
    stock       INT            NOT NULL DEFAULT 0,
    is_active   BOOLEAN        NOT NULL DEFAULT TRUE,           -- hide a product instead of deleting it
    specs       JSONB          NOT NULL DEFAULT '{}',           -- colour, size, ... (used in SP2)
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT products_sku_unique    UNIQUE (sku),
    CONSTRAINT products_sku_format    CHECK (sku ~ '^[A-Z]{2,4}-[0-9]{3,6}$'),
    CONSTRAINT products_price_positive CHECK (price > 0),
    CONSTRAINT products_stock_not_negative CHECK (stock >= 0),
    CONSTRAINT products_specs_is_object CHECK (jsonb_typeof(specs) = 'object')
);

-- -----------------------------------------------------------------------------------
-- orders
-- -----------------------------------------------------------------------------------
CREATE TABLE orders (
    order_id    INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- a customer with orders can't be deleted: the orders are business records
    customer_id INT          NOT NULL REFERENCES customers (customer_id) ON DELETE RESTRICT,
    -- the salesperson who took the order; empty for online orders. If they leave, the
    -- order stays (SET NULL)
    employee_id INT          REFERENCES employees (employee_id) ON DELETE SET NULL,
    order_date  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    status      VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    CONSTRAINT orders_status_known
        CHECK (status IN ('PENDING', 'PAID', 'SHIPPED', 'DELIVERED', 'CANCELLED'))
    -- No total column: the total is worked out from order_items, so it can never disagree
    -- with them (storing it would be a derived value, which 3NF leaves out).
);

-- -----------------------------------------------------------------------------------
-- order_items: the lines of an order. One row per product in the order.
-- -----------------------------------------------------------------------------------
CREATE TABLE order_items (
    -- deleting an order deletes its lines: they mean nothing without it (CASCADE)
    order_id   INT            NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    -- a product that was ever sold can't be deleted (RESTRICT): set is_active = false instead
    product_id INT            NOT NULL REFERENCES products (product_id) ON DELETE RESTRICT,
    qty        INT            NOT NULL,
    -- the price PAID, copied from products when the order was placed. Prices change later;
    -- this is a different fact from today's price, so it isn't a 3NF problem.
    unit_price NUMERIC(10, 2) NOT NULL,
    CONSTRAINT order_items_pk PRIMARY KEY (order_id, product_id),   -- one line per product
    CONSTRAINT order_items_qty_positive  CHECK (qty > 0),
    CONSTRAINT order_items_price_positive CHECK (unit_price > 0)
);

-- -----------------------------------------------------------------------------------
-- payments: an order can be paid in more than one part (say, card + wallet)
-- -----------------------------------------------------------------------------------
CREATE TABLE payments (
    payment_id INT            GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- an order that has payments can't be deleted (RESTRICT): money records must stay
    order_id   INT            NOT NULL REFERENCES orders (order_id) ON DELETE RESTRICT,
    method     VARCHAR(12)    NOT NULL,
    amount     NUMERIC(10, 2) NOT NULL,
    paid_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT payments_amount_positive CHECK (amount > 0),
    CONSTRAINT payments_method_known
        CHECK (method IN ('UPI', 'CARD', 'CASH', 'NET_BANKING', 'WALLET'))
);

-- Indexes for the foreign keys. PostgreSQL indexes primary keys and UNIQUE columns by
-- itself, but NOT foreign key columns. Without these, "this customer's orders" reads the
-- whole orders table, and deleting a customer has to scan orders to check RESTRICT.
CREATE INDEX products_category_id ON products (category_id);
CREATE INDEX orders_customer_id   ON orders (customer_id);
CREATE INDEX orders_employee_id   ON orders (employee_id);
CREATE INDEX order_items_product  ON order_items (product_id);   -- order_id is first in the PK already
CREATE INDEX payments_order_id    ON payments (order_id);
CREATE INDEX employees_manager_id ON employees (manager_id);

-- A summary of what was created
SELECT c.relname AS table_name,
       (SELECT count(*) FROM pg_attribute a WHERE a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped) AS columns,
       (SELECT count(*) FROM pg_constraint k WHERE k.conrelid = c.oid AND k.contype = 'p') AS primary_key,
       (SELECT count(*) FROM pg_constraint k WHERE k.conrelid = c.oid AND k.contype = 'f') AS foreign_keys,
       (SELECT count(*) FROM pg_constraint k WHERE k.conrelid = c.oid AND k.contype = 'u') AS unique_rules,
       (SELECT count(*) FROM pg_constraint k WHERE k.conrelid = c.oid AND k.contype = 'c') AS check_rules
FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'retail_sp4' AND c.relkind = 'r'
ORDER BY c.relname;
