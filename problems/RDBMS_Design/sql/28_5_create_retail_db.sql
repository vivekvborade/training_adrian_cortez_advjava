-- Day 28.5: create the database retail_db and connect to it with psql.
--   psql -U postgres -h localhost -f problems\RDBMS_Design\sql\28_5_create_retail_db.sql
-- Lines starting with a backslash are psql commands, not SQL.

-- CREATE DATABASE has no IF NOT EXISTS, so build the command only when it's missing,
-- and let \gexec run it. That way this file can be run twice without an error.
SELECT 'CREATE DATABASE retail_db ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'retail_db')
\gexec

\c retail_db

\conninfo
SELECT current_database() AS database, current_user AS connected_as;
