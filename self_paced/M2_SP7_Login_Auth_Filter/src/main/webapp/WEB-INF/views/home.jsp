<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Home</title><style>body { font-family: sans-serif; max-width: 30rem; margin: 2rem auto; } label { display: block; margin-top: 1rem; } input[type=text], input[type=password] { width: 100%; padding: .4rem; box-sizing: border-box; } .error { background: #fdd; padding: .6rem; } .info { background: #def; padding: .6rem; } button { margin-top: 1rem; padding: .4rem 1.2rem; } th { text-align: left; padding-right: 1rem; }</style></head>
<body>
<h1>Welcome, <c:out value="${sessionScope.user.displayName}"/>!</h1>
<table>
    <tr><th>Username</th><td><c:out value="${sessionScope.user.username}"/></td></tr>
    <tr><th>Role</th><td><c:out value="${sessionScope.user.role}"/></td></tr>
    <tr><th>Logged in at</th><td>${sessionScope.loggedInAt}</td></tr>
    <tr><th>Logged in with</th><td>${sessionScope.loginMethod}</td></tr>
    <tr><th>Session timeout</th><td>${timeoutMinutes} minutes without a request</td></tr>
</table>
<p><a href="${pageContext.request.contextPath}/app/profile">Your profile</a></p>
<%-- logout is a POST form, not a link --%>
<form method="post" action="${pageContext.request.contextPath}/logout"><button type="submit">Log out</button></form>
</body>
</html>
