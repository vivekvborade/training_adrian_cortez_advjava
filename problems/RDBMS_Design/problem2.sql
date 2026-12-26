-- Problem 28.2: the primary and foreign keys of the college design
--   psql -U postgres -h localhost -v ON_ERROR_STOP=1 -f problems\RDBMS_Design\problem2.sql
-- Everything goes into its own schema, day28_college, rebuilt on every run.

DROP SCHEMA IF EXISTS day28_college CASCADE;
CREATE SCHEMA day28_college;
SET search_path TO day28_college;

-- PK = primary key: identifies one row. FK = foreign key: points at another table's PK.
CREATE TABLE department (
    department_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(60)  NOT NULL UNIQUE
);

CREATE TABLE student (
    student_id    INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,   -- surrogate key
    roll_no       VARCHAR(12)  NOT NULL UNIQUE,                            -- natural key (alternate key)
    full_name     VARCHAR(80)  NOT NULL,
    email         VARCHAR(120) NOT NULL UNIQUE,
    department_id INT          NOT NULL REFERENCES department (department_id),
    admitted_on   DATE         NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE teacher (
    teacher_id    INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name     VARCHAR(80)  NOT NULL,
    email         VARCHAR(120) NOT NULL UNIQUE,
    department_id INT          NOT NULL REFERENCES department (department_id)
);

CREATE TABLE course (
    course_id     INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code          VARCHAR(10)  NOT NULL UNIQUE,
    title         VARCHAR(100) NOT NULL,
    credits       SMALLINT     NOT NULL CHECK (credits BETWEEN 1 AND 6),
    department_id INT          NOT NULL REFERENCES department (department_id),
    -- a course has one teacher; if the teacher leaves, the course stays without one
    teacher_id    INT          REFERENCES teacher (teacher_id) ON DELETE SET NULL
);

-- Students and courses are many-to-many, so they need a table in between.
-- Its primary key is COMPOSITE: (student_id, course_id), so nobody enrols twice in one course.
CREATE TABLE enrollment (
    student_id  INT     NOT NULL REFERENCES student (student_id) ON DELETE CASCADE,
    course_id   INT     NOT NULL REFERENCES course (course_id),
    enrolled_on DATE    NOT NULL DEFAULT CURRENT_DATE,
    grade       CHAR(2) CHECK (grade IN ('O', 'A+', 'A', 'B+', 'B', 'C', 'F')),   -- empty until graded
    PRIMARY KEY (student_id, course_id)
);

INSERT INTO department (name) VALUES ('Computer Science'), ('Mathematics');

INSERT INTO teacher (full_name, email, department_id) VALUES
    ('Dr. Anita Rao',   'anita.rao@college.edu',   1),
    ('Prof. Vikram Das', 'vikram.das@college.edu', 1),
    ('Dr. Leela Menon', 'leela.menon@college.edu', 2);

INSERT INTO course (code, title, credits, department_id, teacher_id) VALUES
    ('CS101', 'Programming in Java',   4, 1, 1),
    ('CS102', 'Database Systems',      4, 1, 2),
    ('MA101', 'Discrete Mathematics',  3, 2, 3);

INSERT INTO student (roll_no, full_name, email, department_id, admitted_on) VALUES
    ('CS24-001', 'Adrian Cortez', 'adrian@student.edu', 1, '2024-07-15'),
    ('CS24-002', 'Priya Shah',    'priya@student.edu',  1, '2024-07-15'),
    ('MA24-001', 'Rahul Verma',   'rahul@student.edu',  2, '2024-07-16');

INSERT INTO enrollment (student_id, course_id, grade) VALUES
    (1, 1, 'A+'), (1, 2, NULL), (1, 3, 'A'),
    (2, 1, 'B+'), (2, 2, NULL),
    (3, 3, 'O');

-- ===================================================================================
-- The keys at work
-- ===================================================================================
-- Each block tries something the keys must refuse.
-- If a key is missing, the block fails with "the key did not stop it".
DO $$
BEGIN
    INSERT INTO student (roll_no, full_name, email, department_id) VALUES ('CS24-001', 'Copy', 'copy@student.edu', 1);
    RAISE EXCEPTION 'the key did not stop it';
EXCEPTION WHEN unique_violation THEN
    RAISE NOTICE 'Refused, as it should be: a second student with roll_no CS24-001 (UNIQUE)';
END $$;

DO $$
BEGIN
    INSERT INTO enrollment (student_id, course_id) VALUES (1, 1);
    RAISE EXCEPTION 'the key did not stop it';
EXCEPTION WHEN unique_violation THEN
    RAISE NOTICE 'Refused, as it should be: enrolling student 1 in course 1 twice (composite PRIMARY KEY)';
END $$;

DO $$
BEGIN
    INSERT INTO enrollment (student_id, course_id) VALUES (99, 1);
    RAISE EXCEPTION 'the key did not stop it';
EXCEPTION WHEN foreign_key_violation THEN
    RAISE NOTICE 'Refused, as it should be: enrolling student 99, who does not exist (FOREIGN KEY)';
END $$;

DO $$
BEGIN
    DELETE FROM department WHERE name = 'Mathematics';
    RAISE EXCEPTION 'the key did not stop it';
EXCEPTION WHEN foreign_key_violation THEN
    RAISE NOTICE 'Refused, as it should be: deleting a department that still has students (FOREIGN KEY)';
END $$;

-- A teacher leaves: their course stays, with no teacher (ON DELETE SET NULL)
DELETE FROM teacher WHERE email = 'vikram.das@college.edu';
SELECT code, title, COALESCE(teacher_id::text, 'no teacher yet') AS teacher_id FROM course ORDER BY code;

-- A student leaves: their enrollments go with them (ON DELETE CASCADE)
DELETE FROM student WHERE roll_no = 'CS24-002';
SELECT count(*) AS enrollments_left FROM enrollment;
