# M2 SP10: Monitoring with Filters and Listeners

A small web app (a book list) that watches itself:

| Requirement | Class |
|---|---|
| A **LoggingFilter** that records the URL, method and response time of each request to a log file | `LoggingFilter`, `logback.xml` |
| An **HttpSessionListener** that counts active users, shown on an admin page | `ActiveUserListener`, `SessionCounter`, `AdminServlet`, `admin.jsp` |
| A **ServletContextListener** that starts the connection pool at startup and closes it at shutdown | `AppLifecycle` (HikariCP) |
| Custom **404 and 500** error pages | `web.xml`, `404.jsp`, `500.jsp` (and `403.jsp`) |

## Run it

1. Copy `db.properties.example` to `src\main\resources\db.properties` and put in your own
   PostgreSQL settings. The file is ignored by git. On its first start the app creates one
   small table, `monitor_book`, with four books.
2. Build the WAR and copy it into Tomcat:

```powershell
& "$env:USERPROFILE\.vscode\extensions\oracle.oracle-java-27.0.1\nbcode\java\maven\bin\mvn.cmd" -q -f .\self_paced\M2_SP10_Monitoring\pom.xml package
Copy-Item .\self_paced\M2_SP10_Monitoring\target\monitoring.war "$env:USERPROFILE\tools\apache-tomcat-11.0.30\webapps\"
```

3. Open http://localhost:8081/monitoring/ and http://localhost:8081/monitoring/admin

The tests don't need a database (they use Mockito), so `package` runs them safely.

The request log is written to Tomcat's `logs\monitoring-requests.log`, one line per request:

```
2026-12-20 21:40:12.345 GET /monitoring/home -> 200 in 12 ms
2026-12-20 21:40:13.101 GET /monitoring/slow?ms=300 -> 200 in 301 ms
2026-12-20 21:40:14.220 GET /monitoring/boom -> 500 in 3 ms
```

Each day gets a new file, and files older than 14 days are deleted.

## Pages for trying it out

| URL | What it does |
|---|---|
| `/home` | the book list (uses the pool), and starts a session |
| `/slow?ms=300` | waits, so you can see the time in the log (at most 3 s) |
| `/boom` | fails on purpose, to show the 500 page |
| any unknown URL | shows the 404 page |
| `/admin` | active users, request numbers and the pool, reloaded every 10 s. **Only from this computer** (`LocalOnlyFilter`); from anywhere else it gives 403. |
| `/logout` (POST) | ends your session, so the active user count drops |

## How each part works

**LoggingFilter**
- It notes the time, calls `chain.doFilter(...)` (the servlet runs inside that call), then
  logs the time taken.
- The logging is in `finally`, so a failing request is logged too, as 500.
- If a servlet throws, `response.getStatus()` still says 200, because Tomcat writes the 500
  only after the exception leaves the filter. So the filter logs 500 itself, and then
  **throws the exception again**, so Tomcat still shows the 500 page.
- It's the first filter in `web.xml`. Order is guaranteed only for filters mapped in
  `web.xml`; `@WebFilter` gives no order.
- Line breaks in the URL are replaced with `?`, so a crafted URL can't add a fake line to
  the log ("log injection"). Tomcat already refuses a raw line break in a URL, so this is a
  second guard, for example for a header logged later.

**ActiveUserListener**
- Tomcat calls `sessionCreated` when a visitor gets a session, and `sessionDestroyed` when it
  ends: on logout (`invalidate()`), or after 30 minutes with no requests.
- The count is an `AtomicInteger`, because many requests run at the same time on different
  threads. A plain `count++` would lose updates.
- The admin page and the error pages use `session="false"`, so opening them doesn't count as
  a user.

**AppLifecycle**
- `contextInitialized` runs once when Tomcat starts the app. It opens the HikariCP pool and
  stores it in the `ServletContext`, where every servlet can find it.
- `contextDestroyed` runs once when Tomcat stops or removes the app. It closes the pool,
  meaning its connections and its thread, and unregisters the PostgreSQL driver.
  Without that, every redeploy would leave connections open and the old app in memory.
- If the database is down at startup, the app still starts: the book list and admin page
  say the database isn't available.

**Error pages**
- The visitor never sees a stack trace. The 500 page shows a short **error id**, and the
  same id is in the log with the full exception, so a reported problem can be found.
