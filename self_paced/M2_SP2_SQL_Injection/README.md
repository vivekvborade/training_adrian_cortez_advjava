# SP2 - SQL Injection: Break and Fix

This project shows a login that SQL injection can break, and then the fixed version.
It creates its own practice tables (`insecure_user` and `secure_user`) with made-up users,
and drops and recreates them each time it starts. Run it against a practice database.

## Run it

1. Copy `db.properties.example` to `src/main/resources/db.properties` and put in your settings.
   Git ignores that copy, so your password stays off GitHub.
2. From the repository's top folder:
   ```powershell
   & "$env:USERPROFILE\.vscode\extensions\oracle.oracle-java-27.0.1\nbcode\java\maven\bin\mvn.cmd" -q -f .\self_paced\M2_SP2_SQL_Injection\pom.xml compile exec:java
   ```
3. Choose **3** to run the attacks against both logins, or **1** and **2** to try them yourself.

Practice accounts: `admin / Adm1n!Secret`, `alice / wonderland42`, `bob / builder#99`.

## 1. The broken login (`InsecureLogin.java`)

The SQL is built by joining strings:

```java
String sql = "SELECT username FROM insecure_user WHERE username = '" + username
        + "' AND password = '" + password + "'";
```

Whatever the user types becomes part of the SQL. With the username `admin` and the password
`' OR '1'='1`, the database receives:

```sql
SELECT username FROM insecure_user WHERE username = 'admin' AND password = '' OR '1'='1'
```

The quote typed into the password closes the string early, and the rest is read as SQL.
`AND` is done before `OR`, so this means:

```sql
(username = 'admin' AND password = '')  OR  ('1' = '1')
```

`'1'='1'` is true for every row, so every user comes back and the login succeeds without the password.

Another attack doesn't need the password field at all. The username `admin'--` gives:

```sql
SELECT username FROM insecure_user WHERE username = 'admin'--' AND password = 'anything'
```

`--` starts a comment in SQL, so the password check is ignored.

The passwords are also stored as plain text, so anyone who can read the table can read every password.

## 2. The fixed login (`SecureLogin.java` and `PasswordHasher.java`)

```java
PreparedStatement select = connection.prepareStatement(
        "SELECT password_hash FROM secure_user WHERE username = ?");
select.setString(1, username);
```

### Why the fix works

- **The SQL and the data travel separately.** With a `PreparedStatement`, the SQL text is fixed
  before the user's input is added. The `?` is filled in as a *value*, never as SQL. If the
  username is `admin'--`, the database looks for a user whose name is literally `admin'--`,
  finds none, and the login fails. Quotes, `OR` and `--` have no special meaning inside a value.
- **The password is never in the SQL.** The query only loads the stored hash for that username.
  The typed password is checked against the hash in Java, so there is nothing in the password
  field for an attacker to inject into.
- **Passwords are hashed, not stored.** `PasswordHasher` uses PBKDF2 with SHA-256, which is built
  into Java:
  - **A random salt for each user**, so two people with the same password get different hashes,
    and ready-made tables of hashed passwords are useless.
  - **600,000 rounds**, so checking one guess takes a noticeable fraction of a second. An attacker
    who steals the table can't try billions of passwords quickly.
  - **`MessageDigest.isEqual`** compares hashes in the same time whether they differ in the first
    byte or the last, so the time taken gives no clues.
  - **An unknown username does the same work as a wrong password**, and both give the same message,
    so nobody can find out which usernames exist.

### What doesn't fix it

- **Escaping quotes by hand**, for example `replace("'", "''")`: it's easy to miss a case, and it
  only protects the places where you remember to do it.
- **Checking the input for bad words** such as `OR` or `--`: there are endless ways around a block list,
  and it rejects real names like O'Brien.

`PreparedStatement` handles every case, because the input is never treated as SQL in the first place.
