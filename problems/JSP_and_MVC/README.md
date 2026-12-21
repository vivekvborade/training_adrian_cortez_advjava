# Day 27 - JSP and MVC

| Problem | Files |
|---|---|
| 27.1 Welcome message with EL | `src/main/webapp/welcome.jsp` |
| 27.2 Products with `c:forEach` | `ProductServlet.java`, `WEB-INF/views/products.jsp` |
| 27.3 In stock / Out of stock with `c:if` | `ProductServlet.java`, `WEB-INF/views/stock.jsp` |
| 27.4 Employees from the database | `EmployeeServlet.java`, `EmployeeDao.java`, `WEB-INF/views/employees.jsp` |
| 27.5 Package as a WAR and deploy on Tomcat | the steps below |

**MVC here:** the servlets are the Controllers, `Product`, `Employee` and `EmployeeDao` are the Model,
and the JSPs are the Views. The views are inside `WEB-INF`, so a browser can't open them directly:
it has to go through a servlet first.

## 27.5: build the WAR and deploy it on Tomcat

Run these from the repository's top folder in PowerShell.

1. For 27.4, set up the database once:
   - run `sql/employee.sql` in your database (pgAdmin, or `psql -U postgres -f problems\JSP_and_MVC\sql\employee.sql`)
   - copy `db.properties.example` to `src/main/resources/db.properties` and type in your password
     (git ignores that copy, so the password stays off GitHub)
2. Build the WAR:
   ```powershell
   & "$env:USERPROFILE\.vscode\extensions\oracle.oracle-java-27.0.1\nbcode\java\maven\bin\mvn.cmd" -q -f .\problems\JSP_and_MVC\pom.xml package
   ```
   This makes `problems\JSP_and_MVC\target\jsp-mvc.war`.
3. Copy it into Tomcat's `webapps` folder:
   ```powershell
   Copy-Item .\problems\JSP_and_MVC\target\jsp-mvc.war C:\Users\adria\tools\apache-tomcat-11.0.30\webapps\
   ```
4. Start Tomcat:
   ```powershell
   $env:CATALINA_HOME = "C:\Users\adria\tools\apache-tomcat-11.0.30"; & "$env:CATALINA_HOME\bin\startup.bat"
   ```
   Tomcat unpacks the WAR by itself. If Tomcat is already running, copying a new WAR in redeploys it
   after a few seconds.
5. Open http://localhost:8081/jsp-mvc/ (this Tomcat uses port 8081, because 8080 is used by another program).
