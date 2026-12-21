# M2 SP7: Login, Session and Auth Filter

Login and logout with `HttpSession` (15-minute timeout), a "remember me" cookie, and an
`AuthFilter` that blocks every `/app/*` URL for users who aren't logged in.

## Run it

No database is needed.

```powershell
& "$env:USERPROFILE\.vscode\extensions\oracle.oracle-java-27.0.1\nbcode\java\maven\bin\mvn.cmd" -q -f .\self_paced\M2_SP7_Login_Auth_Filter\pom.xml package
Copy-Item .\self_paced\M2_SP7_Login_Auth_Filter\target\auth.war "$env:USERPROFILE\tools\apache-tomcat-11.0.30\webapps\"
```

Then open http://localhost:8081/auth/ and log in with a practice account:
`adrian` / `java123` or `admin` / `admin123`.

## How it fits together

| URL | Class | Protected? |
|---|---|---|
| `/login` | `LoginServlet`: GET shows the form, POST checks it | no |
| `/logout` | `LogoutServlet`: POST only | no |
| `/app/home` | `HomeServlet` → `home.jsp` | yes |
| `/app/profile` | `ProfileServlet` → `profile.jsp` | yes |

`AuthFilter` runs before every `/app/*` servlet:

1. **The session has a user** → the request goes through.
2. **No user, but a valid remember-me cookie** → a new session is started, the cookie gets a
   new token, and the request goes through.
3. **Neither** → `sendRedirect` to `/login?next=<the page they wanted>`. After logging in, they
   land on that page.

The session times out after **15 minutes** without a request. This is set in `web.xml` and in
`Auth.startSession()`. A request with a timed-out session goes to `/login?expired=1`, which
says so.

## When I used forward and when I used sendRedirect, and why

| Where | Which | Why |
|---|---|---|
| `LoginServlet` GET → `login.jsp` | **forward** | It only shows a page. The JSP is inside `WEB-INF`, so the browser can't open it directly. Only a forward from the server can reach it. |
| `LoginServlet` POST, **wrong** password → `login.jsp` | **forward** | The error message and the typed username are request attributes. A forward stays in the same request, so the JSP can read them. A redirect would start a new request and lose them. |
| `LoginServlet` POST, **right** password → the `next` page | **sendRedirect** | This is the **Post/Redirect/Get** pattern. After a redirect, the browser shows a normal GET page. Pressing Refresh reloads that page instead of sending the password again. The address bar also shows the real page, `/app/home`, not `/login`. |
| `AuthFilter`, not logged in → `/login` | **sendRedirect** | The user must really move to the login page. Its URL appears in the address bar and the form posts to `/login`. A forward would show the login form while the address bar still says `/app/home`. |
| `LogoutServlet` → `/login?loggedOut=1` | **sendRedirect** | The session no longer exists, so a new request is the right start. It's also Post/Redirect/Get: Refresh won't post the logout again. |
| `LoginServlet` GET when already logged in → `/app/home` | **sendRedirect** | There's no reason to show the form. The browser should go to the home page and show its URL. |
| `HomeServlet`, `ProfileServlet` → their JSPs | **forward** | The servlet is the controller, and the JSP inside `WEB-INF` is the view. It's the same request, so the JSP sees the session and any attributes. |

**The short rule:**
- **forward** happens inside the server, in one request. The URL doesn't change, and request
  attributes are kept. Use it to show a view, including a form with errors.
- **sendRedirect** tells the browser to make a new GET request to another URL. The URL changes,
  and request attributes are lost. Use it after a POST succeeds, and when the user should end
  up at a different address.

## Remember me

The cookie never holds the password or the username. It holds `selector.validator`, two random
values:

- The **selector** finds the token on the server.
- The **validator** is the secret part. The server keeps only its SHA-256 hash, so a leaked copy
  of the server's tokens can't be turned into working cookies.
- **Each token works once.** Using it to log in gives a new token, so an old, copied cookie is
  worthless. A wrong validator also deletes the token.
- The token lasts **14 days**. Logout deletes it on the server and in the browser.
- The cookie is `HttpOnly`, so JavaScript can't read it. It's `SameSite=Lax`, so it isn't sent
  with forms posted from other sites. It's `Secure` when the site runs on HTTPS.

The tokens are kept in memory, so restarting Tomcat logs out remembered users. A real app would
keep them in a database table.

## Other safety details

- **Passwords** are stored only as PBKDF2 hashes (`PasswordHasher`, from SP2).
- **A new session id at login.** The old session is invalidated, so an id someone saw or planted
  before login is useless afterwards (session fixation).
- **One error message** for a wrong username and a wrong password, so nobody can find out
  which usernames exist. An unknown username also takes as long to check as a wrong password.
- **`next` is checked.** It must be one of this app's `/app/` pages, so
  `/login?next=https://evil.example` can't send users to another site (an open redirect).
- **Logout is POST only**, so a link or image on another site can't log you out.
- **`Cache-Control: no-store`** on protected pages, so pressing Back after logout doesn't show them.
- **Cookie-only sessions** (`tracking-mode` in `web.xml`): the session id never appears in a URL.
