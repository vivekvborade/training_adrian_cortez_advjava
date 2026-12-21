-- M3 SP2: query the product specs stored in the JSONB column.
--   psql -U postgres -h localhost -d retail_db -v ON_ERROR_STOP=1 -f self_paced\M3_SP2_Load_Data_Upsert\sql\04_jsonb_specs.sql
-- Run 01, 02 and 03 first.
--   ->   gives a JSON value       specs->'pages'   is the JSON number 412
--   ->>  gives TEXT               specs->>'color'  is the text 'black'
--   @>   "contains"               specs @> '{"color": "black"}'
--   ?    "has this key"           specs ? 'wireless'

SET search_path TO retail_sp2;

-- 1. The problem's query: black products
SELECT sku, name, specs->>'color' AS color
FROM products
WHERE specs->>'color' = 'black'
ORDER BY sku;

-- JSON text is compared exactly: the headphones say "Black", so the query above misses them.
SELECT sku, name, specs->>'color' AS color
FROM products
WHERE lower(specs->>'color') = 'black' AND specs->>'color' <> 'black';

-- 2. The same with "contains" (@>). The result is the same, but @> can use a GIN index (below).
SELECT count(*) AS black_by_arrow, (SELECT count(*) FROM products WHERE specs @> '{"color": "black"}') AS black_by_contains
FROM products WHERE specs->>'color' = 'black';

-- 3. More than one condition at once: black AND wireless
SELECT sku, name FROM products
WHERE specs @> '{"color": "black", "wireless": true}'
ORDER BY sku;

-- 4. Has a key at all: which products say anything about being wireless?
SELECT sku, name, specs->'wireless' AS wireless FROM products WHERE specs ? 'wireless' ORDER BY sku;

-- 5. Numbers: ->> gives text, so cast it. Books with more than 450 pages:
SELECT sku, name, (specs->>'pages')::int AS pages
FROM products
WHERE category_id = (SELECT category_id FROM categories WHERE name = 'Books')
  AND (specs->>'pages')::int > 450
ORDER BY pages DESC;

-- 6. Arrays inside JSON: a set that includes a green highlighter or marker
SELECT sku, name, specs->'colors' AS colors FROM products WHERE specs->'colors' ? 'green' ORDER BY sku;

-- 7. Which keys are used, and how often (handy for a column that has no fixed shape)
SELECT key, count(*) AS products
FROM products, jsonb_object_keys(specs) AS key
GROUP BY key
ORDER BY products DESC, key
LIMIT 8;

-- 8. Products with nothing in specs
SELECT sku, name FROM products WHERE specs = '{}';

-- 9. Changing ONE field inside the JSON: jsonb_set for one key, || to add or replace keys,
--    - to remove a key. The rest of the JSON stays as it was.
UPDATE products SET specs = jsonb_set(specs, '{color}', '"black"') WHERE sku = 'EL-007';   -- fix "Black"
UPDATE products SET specs = specs || '{"warranty_years": 2}'       WHERE sku = 'EL-003';
UPDATE products SET specs = specs - 'dpi'                          WHERE sku = 'EL-002';
SELECT sku, specs FROM products WHERE sku IN ('EL-002', 'EL-003', 'EL-007') ORDER BY sku;

-- ===================================================================================
-- 10. Indexes for JSONB
--   A GIN index on the whole column helps @> and ? for ANY key.
--   A normal B-tree index on one expression helps that one key with ->> and =.
-- The table is small, so PostgreSQL prefers to read it all; enable_seqscan = off makes it
-- show the plan it WOULD use on a big table.
-- ===================================================================================
CREATE INDEX IF NOT EXISTS products_specs_gin ON products USING GIN (specs);
CREATE INDEX IF NOT EXISTS products_specs_color ON products ((specs->>'color'));
ANALYZE products;

SET enable_seqscan = off;
EXPLAIN (COSTS OFF) SELECT sku FROM products WHERE specs @> '{"color": "black"}';
EXPLAIN (COSTS OFF) SELECT sku FROM products WHERE specs->>'color' = 'black';
EXPLAIN (COSTS OFF) SELECT sku FROM products WHERE specs ? 'wireless';
RESET enable_seqscan;

-- ===================================================================================
-- Self-check
-- ===================================================================================
DO $$
DECLARE
    black_arrow INT := (SELECT count(*) FROM retail_sp2.products WHERE specs->>'color' = 'black');
    black_contains INT := (SELECT count(*) FROM retail_sp2.products WHERE specs @> '{"color": "black"}');
BEGIN
    IF black_arrow <> black_contains THEN RAISE EXCEPTION '->> found % but @> found %', black_arrow, black_contains; END IF;
    IF NOT EXISTS (SELECT 1 FROM retail_sp2.products WHERE sku = 'EL-007' AND specs->>'color' = 'black') THEN
        RAISE EXCEPTION 'the headphones were not fixed to black';
    END IF;
    IF EXISTS (SELECT 1 FROM retail_sp2.products WHERE sku = 'EL-002' AND specs ? 'dpi') THEN
        RAISE EXCEPTION 'dpi was not removed';
    END IF;
    IF (SELECT specs->>'brand' FROM retail_sp2.products WHERE sku = 'EL-002') <> 'Logitech' THEN
        RAISE EXCEPTION 'removing dpi changed the other keys';
    END IF;
    RAISE NOTICE 'The JSONB queries agree: % black products, found the same way by ->> and by @>', black_arrow;
END $$;
