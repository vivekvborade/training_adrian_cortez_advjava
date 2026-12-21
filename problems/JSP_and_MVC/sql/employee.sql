-- 27.4: run this once in your database (for example in pgAdmin, or with psql -f sql/employee.sql).
-- The columns match the employee table used in Module 2's SP1.
CREATE TABLE IF NOT EXISTS employee (
    id           SERIAL        PRIMARY KEY,
    name         VARCHAR(100)  NOT NULL,
    email        VARCHAR(100)  NOT NULL UNIQUE,
    department   VARCHAR(50)   NOT NULL,
    salary       NUMERIC(12,2) NOT NULL CHECK (salary >= 0),
    joining_date DATE          NOT NULL
);

-- sample rows; ON CONFLICT means running the file twice doesn't add them twice
INSERT INTO employee (name, email, department, salary, joining_date) VALUES
    ('Asha Rao',     'asha.rao@example.com',     'Engineering', 85000, '2023-04-10'),
    ('Vikram Singh', 'vikram.singh@example.com', 'Sales',       52000, '2022-11-01'),
    ('Meera Iyer',   'meera.iyer@example.com',   'HR',          61000, '2024-01-15'),
    ('Rahul Verma',  'rahul.verma@example.com',  'Engineering', 92000, '2021-07-19')
ON CONFLICT (email) DO NOTHING;
