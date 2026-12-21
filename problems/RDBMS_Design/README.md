# Day 28 - RDBMS concepts and design

| Problem | Answer |
|---|---|
| 28.1 Entities and relationships for a college | [below](#281-a-college-entities-and-relationships), and `sql/28_1_2_college.sql` |
| 28.2 Primary and foreign keys in that design | [below](#282-the-keys), and the key checks at the end of `sql/28_1_2_college.sql` |
| 28.3 Normalize `order(...)` to 3NF | [below](#283-normalizing-order-to-3nf), and `sql/28_3_orders_3nf.sql` |
| 28.4 ER diagram for a library | [below](#284-er-diagram-for-a-library), and `sql/28_4_library.sql` |
| 28.5 Create `retail_db` and connect with psql | [below](#285-create-retail_db-and-connect-with-psql), and `sql/28_5_create_retail_db.sql` |

## Running the SQL files

Each file puts its tables in its own schema (`day28_college`, `day28_orders`, `day28_library`),
so nothing clashes with your own tables. Each one starts by dropping its schema, so you can
run it as often as you like. Run them from the repository's top folder in PowerShell; psql
asks for your password.

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -v ON_ERROR_STOP=1 -f .\problems\RDBMS_Design\sql\28_1_2_college.sql
```

Change the file name for the others. `ON_ERROR_STOP=1` makes psql stop at the first error
instead of carrying on.

---

## 28.1 A college: entities and relationships

**Entities** (each becomes a table):

| Entity | What it is | Main attributes |
|---|---|---|
| Department | Computer Science, Mathematics, ... | name |
| Student | a person studying | roll number, name, email, date admitted |
| Teacher | a person teaching | name, email |
| Course | a subject that is taught | code, title, credits |
| Enrollment | a student taking a course | date enrolled, grade |

**Relationships:**

| Relationship | Kind | Why |
|---|---|---|
| Department has Students | one-to-many | a student belongs to one department; a department has many students |
| Department employs Teachers | one-to-many | same idea |
| Department offers Courses | one-to-many | each course belongs to one department |
| Teacher teaches Courses | one-to-many | here each course has one teacher, and a teacher can teach several courses |
| Student takes Courses | **many-to-many** | a student takes many courses, and a course has many students |

A many-to-many relationship can't be stored with a single foreign key, so it gets a table of
its own in between: **Enrollment**. That table is also the natural place for facts about the
pair itself, like the grade.

```mermaid
erDiagram
    DEPARTMENT ||--o{ STUDENT : "has"
    DEPARTMENT ||--o{ TEACHER : "employs"
    DEPARTMENT ||--o{ COURSE : "offers"
    TEACHER |o--o{ COURSE : "teaches"
    STUDENT ||--o{ ENROLLMENT : "enrols in"
    COURSE ||--o{ ENROLLMENT : "has"

    DEPARTMENT {
        int department_id PK
        varchar name UK
    }
    STUDENT {
        int student_id PK
        varchar roll_no UK
        varchar full_name
        varchar email UK
        int department_id FK
        date admitted_on
    }
    TEACHER {
        int teacher_id PK
        varchar full_name
        varchar email UK
        int department_id FK
    }
    COURSE {
        int course_id PK
        varchar code UK
        varchar title
        smallint credits
        int department_id FK
        int teacher_id FK "empty if no teacher yet"
    }
    ENROLLMENT {
        int student_id PK, FK
        int course_id PK, FK
        date enrolled_on
        char grade "empty until graded"
    }
```

How to read the lines: `||` means exactly one, `|o` means zero or one, and `o{` means zero or
many. So `DEPARTMENT ||--o{ STUDENT` reads "one department has zero or many students".

## 28.2 The keys

| Table | Primary key | Foreign keys | Other keys (UNIQUE) |
|---|---|---|---|
| department | `department_id` | - | `name` |
| student | `student_id` | `department_id` → department | `roll_no`, `email` |
| teacher | `teacher_id` | `department_id` → department | `email` |
| course | `course_id` | `department_id` → department, `teacher_id` → teacher | `code` |
| enrollment | **(`student_id`, `course_id`)**, a composite key | `student_id` → student, `course_id` → course | - |

- **Primary key:** identifies exactly one row. It can't be empty or repeated.
- **Foreign key:** a column that must match a primary key in another table, so an enrollment
  can't point at a student who doesn't exist.
- **Surrogate vs natural key:** `student_id` is a surrogate key, a number with no meaning.
  `roll_no` is a natural key, which people already use. It's kept UNIQUE, but it isn't the
  primary key, because if the college ever changes its roll number format, no foreign keys
  have to change.
- **Composite key:** enrollment's key is the pair, so a student can't enrol in the same course
  twice, while still taking many different courses.

**What happens on delete** is part of the design too:

| Foreign key | On delete | Why |
|---|---|---|
| student → department | refuse (the default) | don't lose track of which department students are in |
| course → teacher | `SET NULL` | a teacher leaving shouldn't delete the course |
| enrollment → student | `CASCADE` | a student's enrollments mean nothing without the student |

The end of `28_1_2_college.sql` tries each mistake, and the keys refuse them:

```
NOTICE:  Refused, as it should be: a second student with roll_no CS24-001 (UNIQUE)
NOTICE:  Refused, as it should be: enrolling student 1 in course 1 twice (composite PRIMARY KEY)
NOTICE:  Refused, as it should be: enrolling student 99, who does not exist (FOREIGN KEY)
NOTICE:  Refused, as it should be: deleting a department that still has students (FOREIGN KEY)
```

---

## 28.3 Normalizing `order` to 3NF

The starting table:

```
order(order_id, customer_name, customer_city, product_name, price, qty)
```

One order can contain several products, so there's one row per product in an order. That
makes the key **(order_id, product_name)**.

| order_id | customer_name | customer_city | product_name | price | qty |
|---|---|---|---|---|---|
| 101 | Asha Patil | Pune | Keyboard | 1200.00 | 1 |
| 101 | Asha Patil | Pune | Mouse | 450.00 | 2 |
| 102 | Rohan Mehta | Mumbai | Keyboard | 1200.00 | 1 |
| 103 | Asha Patil | Pune | Monitor | 9500.00 | 1 |

**The problem:** facts are repeated. Asha's city is stored on every row of every order, and the
Keyboard's price on every row that has a keyboard. That causes three "anomalies":
- **Update:** when Asha moves, every one of her rows must change. Miss one, and the data
  contradicts itself.
- **Insert:** a new product can't be stored until someone orders it.
- **Delete:** deleting order 102 also deletes the only record that Rohan lives in Mumbai.

**The dependencies** (what decides what):
- `order_id` → `customer_name` (an order belongs to one customer)
- `customer_name` → `customer_city`
- `product_name` → `price`
- (`order_id`, `product_name`) → `qty`

### 1NF: one value per cell, and a key

Every cell already holds a single value (not "Keyboard, Mouse" in one cell), and the key is
(order_id, product_name). So the table is already in **1NF**.

### 2NF: no column depends on only part of the key

With a composite key, every other column must need the **whole** key. Two groups don't:
- `customer_name` and `customer_city` need only `order_id`.
- `price` needs only `product_name`.

So split them off:

```
orders(order_id PK, customer_name, customer_city)
product(product_name PK, price)
order_item(order_id, product_name, qty)    PK (order_id, product_name)
```

### 3NF: no column depends on another non-key column

In `orders`, `customer_city` depends on `customer_name`, not directly on `order_id`:
order_id → customer_name → customer_city. That's a **transitive dependency**, so the customer
gets a table of their own. Customer names aren't unique in real life, so each customer gets a
number (`customer_id`), and products get one too.

### The result, in 3NF

```
customer(customer_id PK, name, city)
product(product_id PK, name UNIQUE, price)
orders(order_id PK, customer_id FK → customer)
order_item(order_id FK → orders, product_id FK → product, qty)    PK (order_id, product_id)
```

```mermaid
erDiagram
    CUSTOMER ||--o{ ORDERS : "places"
    ORDERS ||--|{ ORDER_ITEM : "contains"
    PRODUCT ||--o{ ORDER_ITEM : "appears in"

    CUSTOMER {
        int customer_id PK
        varchar name
        varchar city
    }
    PRODUCT {
        int product_id PK
        varchar name UK
        numeric price
    }
    ORDERS {
        int order_id PK
        int customer_id FK
    }
    ORDER_ITEM {
        int order_id PK, FK
        int product_id PK, FK
        int qty
    }
```

Now each fact is stored once: Asha's city in one row, the Keyboard's price in one row.

`28_3_orders_3nf.sql` moves the data from the flat table into these four tables. It then
joins them back and checks that the result has exactly the original rows:

```
NOTICE:  The 3NF tables hold exactly the same data as order_flat (0 rows missing, 0 extra)
```

After that, Asha moving to Nashik is **one** `UPDATE`, and both of her orders show it.
If the flat table had held a mistake, like the Keyboard at two different prices, moving the
data stops with `duplicate key value violates unique constraint "product_name_key"`.
That's the update anomaly showing up.

**A real-world note:** prices change over time, so a real shop also copies the price paid into
`order_item` (`unit_price`). That isn't a 3NF mistake: the price *at the time of the order* is
a different fact from the product's price *today*.

---

## 28.4 ER diagram for a library

Two ideas make a library design work:
- **A book is not a copy.** "Effective Java" (one ISBN) is a **book**. The library may own two
  physical **copies** of it, each with its own barcode. Members borrow copies, not books.
- **A loan is its own entity.** Each time a member borrows a copy there's a loan, with the
  date it went out, the date it's due, and the date it came back.

```mermaid
erDiagram
    PUBLISHER |o--o{ BOOK : "publishes"
    BOOK ||--|{ BOOK_AUTHOR : "written by"
    AUTHOR ||--o{ BOOK_AUTHOR : "writes"
    BOOK ||--o{ BOOK_COPY : "has copies"
    BOOK_COPY ||--o{ LOAN : "lent in"
    MEMBER ||--o{ LOAN : "borrows"

    PUBLISHER {
        int publisher_id PK
        varchar name UK
    }
    AUTHOR {
        int author_id PK
        varchar full_name
    }
    BOOK {
        int book_id PK
        char isbn UK
        varchar title
        smallint published_year
        int publisher_id FK
    }
    BOOK_AUTHOR {
        int book_id PK, FK
        int author_id PK, FK
    }
    BOOK_COPY {
        int copy_id PK
        int book_id FK
        varchar barcode UK
        varchar shelf
    }
    MEMBER {
        int member_id PK
        varchar full_name
        varchar email UK
        date joined_on
    }
    LOAN {
        int loan_id PK
        int copy_id FK
        int member_id FK
        date loaned_on
        date due_on
        date returned_on "empty while out"
    }
```

| Relationship | Kind |
|---|---|
| Publisher publishes Books | one-to-many |
| Books and Authors | many-to-many, through `book_author` (Head First Java has two authors) |
| Book has Copies | one-to-many |
| Copy is lent in Loans | one-to-many over time, but **only one open loan at a time** |
| Member borrows (Loans) | one-to-many |

The rule "a copy can be out only once at a time" can't be a plain UNIQUE, because a copy has
many loans over its life. It's a **partial unique index**, which is unique only among loans
that haven't been returned:

```sql
CREATE UNIQUE INDEX one_open_loan_per_copy ON loan (copy_id) WHERE returned_on IS NULL;
```

The file's queries show each book's authors and how many copies are on the shelf, and the
overdue loans:

```
      title      |         authors          | copies | on_shelf
-----------------+--------------------------+--------+----------
 Clean Code      | Robert C. Martin         |      1 |        1
 Effective Java  | Joshua Bloch             |      2 |        1
 Head First Java | Bert Bates, Kathy Sierra |      1 |        0

 full_name  |     title      | barcode  |   due_on   | days_late
------------+----------------+----------+------------+-----------
 Meera Iyer | Effective Java | LIB-0001 | 2026-12-04 |        16

NOTICE:  Refused, as it should be: lending copy LIB-0001 while it is already out
```

---

## 28.5 Create `retail_db` and connect with psql

**Option 1: run the file.** It creates the database (only if it's missing), connects to it, and
shows the connection:

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -f .\problems\RDBMS_Design\sql\28_5_create_retail_db.sql
```

**Option 2: by hand.** Connect to the default `postgres` database first, then:

```sql
CREATE DATABASE retail_db;
\c retail_db
\conninfo
```

**Then connect straight to it any time:**

```powershell
& "C:\Program Files\PostgreSQL\19\bin\psql.exe" -U postgres -h localhost -d retail_db
```

Output from the file (on a practice server, so the port is 5499; yours is normally 5432):

```
 Database             | retail_db
 Client User          | postgres
 Host                 | localhost

 database  | connected_as
-----------+--------------
 retail_db | postgres
```

Useful psql commands once you're in:

| Command | What it does |
|---|---|
| `\l` | list the databases |
| `\c retail_db` | connect to another database |
| `\conninfo` | show where you're connected |
| `\dt` | list the tables (`\dt day28_college.*` for a schema) |
| `\d day28_college.student` | describe a table: columns, keys, indexes |
| `\q` | quit |

`CREATE DATABASE` has no `IF NOT EXISTS`, so the file builds the command with a `SELECT` only
when the database is missing, and psql's `\gexec` runs it. That's why the file can be run twice
without an error.
