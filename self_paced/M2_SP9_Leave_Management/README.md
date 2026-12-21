# M2 SP9: Leave Management App (MVC)

Employees apply for leave (type, from, to, reason), and their manager approves or rejects
the request. Servlets are the controllers, JSP + EL + JSTL the views, and a DAO layer the
model. It's packaged as a WAR and deployed on Tomcat.

## Run it

1. Copy `db.properties.example` to `src\main\resources\db.properties` and put in your own
   PostgreSQL settings. The file is ignored by git.
2. Build the WAR and copy it into Tomcat:

```powershell
& "$env:USERPROFILE\.vscode\extensions\oracle.oracle-java-27.0.1\nbcode\java\maven\bin\mvn.cmd" -q -f .\self_paced\M2_SP9_Leave_Management\pom.xml package -DskipTests
Copy-Item .\self_paced\M2_SP9_Leave_Management\target\leave.war "$env:USERPROFILE\tools\apache-tomcat-11.0.30\webapps\"
```

3. Open http://localhost:8081/leave/

On its first start, the app creates its two tables (`leave_employee`, `leave_request`) and
these practice accounts:

| Username / password | Role | Team |
|---|---|---|
| meera / manager123 | Manager | Adrian, Ravi |
| suresh / manager456 | Manager | Priya |
| adrian / java123 | Employee | reports to Meera |
| ravi / ravi123 | Employee | reports to Meera |
| priya / priya123 | Employee | reports to Suresh |

`-DskipTests` matters: the tests **empty the `leave_` tables**, so run them only against a
practice database:

```powershell
& "$env:USERPROFILE\.vscode\extensions\oracle.oracle-java-27.0.1\nbcode\java\maven\bin\mvn.cmd" -f .\self_paced\M2_SP9_Leave_Management\pom.xml test
```

## The MVC parts

| Part | Classes / files | Job |
|---|---|---|
| **Model** | `LeaveDao`, `EmployeeDao`, `LeaveRequest`, `User`, `LeaveType`, `LeaveStatus`, `LeaveValidator` | The data and the rules. Knows nothing about HTTP. |
| **View** | `WEB-INF/views/*.jsp`, `header.jspf` | Shows what the controller gives it, using EL (`${r.days}`) and JSTL (`<c:forEach>`, `<c:if>`, `<c:choose>`, `<c:out>`). No Java code. |
| **Controller** | `ApplyServlet`, `MyRequestsServlet`, `TeamRequestsServlet`, `DecideServlet`, `HomeServlet`, `LoginServlet`, `LogoutServlet` | Reads the request, calls the model, then forwards to a view or redirects. |
| Filters | `AuthFilter`, `EmployeeOnlyFilter`, `ManagerOnlyFilter` | A login is needed for every page, and each role has its own URLs. |

The views are inside `WEB-INF`, so a browser can't open them directly. Only a controller can
forward to them.

## Pages

| URL | Who | What |
|---|---|---|
| `/login`, `/logout` | everyone | log in, and log out (POST only) |
| `/home` | both roles | a different summary for each role |
| `/employee/apply` | employees | the leave form |
| `/employee/requests` | employees | their own requests, and cancelling a pending one |
| `/manager/requests` | managers | the team's pending requests, and recent decisions |
| `/manager/decide` | managers | approve or reject (POST only) |

## Different menus by role

`header.jspf` uses `<c:choose>` on `sessionScope.user.manager`:
- An **employee** sees "Apply for leave" and "My requests".
- A **manager** sees "Team requests".

Hiding a link is not security, though. Anyone can type `/manager/requests` into the address
bar, so `ManagerOnlyFilter` and `EmployeeOnlyFilter` refuse the wrong role with **403**.

## The rules

- **Dates:**
  - The start date can't be in the past or more than a year ahead.
  - The end date can't be before the start date.
  - One request covers at most 30 days.
- **Only working days count** (Monday to Friday). Dates that are all on a weekend are refused.
- **Reason:** 5 to 500 characters.
- **No overlap** with your own pending or approved leave. Cancelled and rejected requests
  free their dates again.
- **Cancelling:** an employee can cancel only their own request, and only while it's pending.
- **Deciding:** a manager can decide only **pending** requests from **their own team**.
  Rejecting needs a comment.
- **Managers don't apply** in this version: only employees do.

The "who may change what" rules are written into the SQL, for example
`WHERE id = ? AND status = 'PENDING' AND employee_id IN (SELECT id FROM leave_employee WHERE manager_id = ?)`.
So even a hand-made POST can't touch another team's request, and two clicks can't both decide
the same request.

## Safety details

- **Passwords** are stored only as PBKDF2 hashes (`PasswordHasher`, from SP2).
- **A new session id at login** (session fixation). Login gives the same message for a wrong
  username and a wrong password.
- **Logout, cancel and decide are POST**, and the session cookie is `SameSite=Lax`
  (`META-INF/context.xml`), so another site can't trigger them.
- **Every typed value is shown with `<c:out>`**, so typed HTML appears as text.
- **Post/Redirect/Get** after every successful change, so Refresh doesn't repeat it.
- **A database outage** shows a friendly 503 page. The details go only to Tomcat's log.
