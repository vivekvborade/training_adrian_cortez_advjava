-- Problem 28.4: the tables behind the library ER diagram in the README. Schema: day28_library.
-- Safe to run again.

DROP SCHEMA IF EXISTS day28_library CASCADE;
CREATE SCHEMA day28_library;
SET search_path TO day28_library;

CREATE TABLE publisher (
    publisher_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE author (
    author_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL
);

-- A BOOK is the title (one ISBN). A COPY is one physical book on the shelf.
CREATE TABLE book (
    book_id        INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    isbn           CHAR(13)     NOT NULL UNIQUE CHECK (isbn ~ '^[0-9]{13}$'),
    title          VARCHAR(200) NOT NULL,
    published_year SMALLINT     CHECK (published_year BETWEEN 1450 AND 2100),
    publisher_id   INT          REFERENCES publisher (publisher_id)
);

-- books and authors are many-to-many
CREATE TABLE book_author (
    book_id   INT NOT NULL REFERENCES book (book_id) ON DELETE CASCADE,
    author_id INT NOT NULL REFERENCES author (author_id),
    PRIMARY KEY (book_id, author_id)
);

CREATE TABLE book_copy (
    copy_id  INT         GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    book_id  INT         NOT NULL REFERENCES book (book_id),
    barcode  VARCHAR(20) NOT NULL UNIQUE,
    shelf    VARCHAR(10) NOT NULL
);

CREATE TABLE member (
    member_id INT          GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email     VARCHAR(120) NOT NULL UNIQUE,
    joined_on DATE         NOT NULL DEFAULT CURRENT_DATE
);

-- One row each time a member borrows a copy. returned_on stays empty until it comes back.
CREATE TABLE loan (
    loan_id     INT  GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    copy_id     INT  NOT NULL REFERENCES book_copy (copy_id),
    member_id   INT  NOT NULL REFERENCES member (member_id),
    loaned_on   DATE NOT NULL DEFAULT CURRENT_DATE,
    due_on      DATE NOT NULL,
    returned_on DATE,
    CHECK (due_on >= loaned_on),
    CHECK (returned_on IS NULL OR returned_on >= loaned_on)
);

-- A copy can be out on only ONE loan at a time: unique among the loans not yet returned
CREATE UNIQUE INDEX one_open_loan_per_copy ON loan (copy_id) WHERE returned_on IS NULL;

INSERT INTO publisher (name) VALUES ('Addison-Wesley'), ('Prentice Hall'), ('O''Reilly Media');
INSERT INTO author (full_name) VALUES ('Joshua Bloch'), ('Robert C. Martin'), ('Kathy Sierra'), ('Bert Bates');

INSERT INTO book (isbn, title, published_year, publisher_id) VALUES
    ('9780134685991', 'Effective Java',  2018, 1),
    ('9780132350884', 'Clean Code',      2008, 2),
    ('9780596009205', 'Head First Java', 2005, 3);

INSERT INTO book_author VALUES (1, 1), (2, 2), (3, 3), (3, 4);       -- Head First Java has two authors

INSERT INTO book_copy (book_id, barcode, shelf) VALUES
    (1, 'LIB-0001', 'A1'), (1, 'LIB-0002', 'A1'), (2, 'LIB-0003', 'A2'), (3, 'LIB-0004', 'B1');

INSERT INTO member (full_name, email, joined_on) VALUES
    ('Adrian Cortez', 'adrian@example.com', '2026-01-10'),
    ('Meera Iyer',    'meera@example.com',  '2026-03-02');

INSERT INTO loan (copy_id, member_id, loaned_on, due_on, returned_on) VALUES
    (1, 1, '2026-11-01', '2026-11-15', '2026-11-12'),   -- returned
    (1, 2, '2026-11-20', '2026-12-04', NULL),           -- still out, and overdue
    (4, 1, '2026-12-15', '2026-12-29', NULL);           -- still out

-- Every book with its authors, and how many copies are on the shelf right now
SELECT b.title,
       string_agg(DISTINCT a.full_name, ', ')                       AS authors,
       count(DISTINCT c.copy_id)                                    AS copies,
       count(DISTINCT c.copy_id) - count(DISTINCT l.copy_id)        AS on_shelf
FROM book b
JOIN book_author ba ON ba.book_id = b.book_id
JOIN author a       ON a.author_id = ba.author_id
LEFT JOIN book_copy c ON c.book_id = b.book_id
LEFT JOIN loan l      ON l.copy_id = c.copy_id AND l.returned_on IS NULL
GROUP BY b.title
ORDER BY b.title;

-- Overdue loans on a given day (a fixed date, so the answer doesn't change when you run it)
SELECT m.full_name, b.title, c.barcode, l.due_on, DATE '2026-12-20' - l.due_on AS days_late
FROM loan l
JOIN member m    ON m.member_id = l.member_id
JOIN book_copy c ON c.copy_id   = l.copy_id
JOIN book b      ON b.book_id   = c.book_id
WHERE l.returned_on IS NULL AND l.due_on < DATE '2026-12-20';

-- The partial unique index at work: copy LIB-0001 is out with Meera, so it can't be lent again
DO $$
BEGIN
    INSERT INTO loan (copy_id, member_id, due_on) VALUES (1, 1, CURRENT_DATE + 14);
    RAISE EXCEPTION 'the index did not stop it';
EXCEPTION WHEN unique_violation THEN
    RAISE NOTICE 'Refused, as it should be: lending copy LIB-0001 while it is already out';
END $$;
