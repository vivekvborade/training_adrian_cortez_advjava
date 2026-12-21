<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Log in</title><style>body { font-family: sans-serif; max-width: 30rem; margin: 2rem auto; } label { display: block; margin-top: 1rem; } input[type=text], input[type=password] { width: 100%; padding: .4rem; box-sizing: border-box; } .error { background: #fdd; padding: .6rem; } .info { background: #def; padding: .6rem; } button { margin-top: 1rem; padding: .4rem 1.2rem; } th { text-align: left; padding-right: 1rem; }</style></head>
<body>
<h1>Log in</h1>
<c:if test="${not empty info}"><p class="info"><c:out value="${info}"/></p></c:if>
<c:if test="${not empty error}"><p class="error"><c:out value="${error}"/></p></c:if>

<form method="post" action="${pageContext.request.contextPath}/login">
    <%-- where to go after login; LoginServlet checks it is one of our own /app/ pages --%>
    <input type="hidden" name="next" value="<c:out value='${next}'/>">
    <label>Username <input type="text" name="username" value="<c:out value='${username}'/>" required autofocus></label>
    <label>Password <input type="password" name="password" required></label>
    <label><input type="checkbox" name="remember" ${remember ? 'checked' : ''}> Remember me for 14 days</label>
    <button type="submit">Log in</button>
</form>
<p>Practice accounts: adrian / java123, admin / admin123</p>
</body>
</html>
