<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Log in - Leave Management</title>
<style>body { font-family: sans-serif; max-width: 26rem; margin: 3rem auto; } label { display: block; margin-top: 1rem; }
input { width: 100%; padding: .4rem; box-sizing: border-box; } .bad { background: #fdd; padding: .6rem; } .info { background: #def; padding: .6rem; }
button { margin-top: 1rem; padding: .4rem 1.2rem; } td { padding: .1rem .8rem .1rem 0; }</style></head>
<body>
<h1>Leave Management</h1>
<c:if test="${not empty info}"><p class="info"><c:out value="${info}"/></p></c:if>
<c:if test="${not empty error}"><p class="bad"><c:out value="${error}"/></p></c:if>
<form method="post" action="${pageContext.request.contextPath}/login">
    <label>Username <input name="username" value="<c:out value='${username}'/>" required autofocus></label>
    <label>Password <input type="password" name="password" required></label>
    <button type="submit">Log in</button>
</form>
<h3>Practice accounts</h3>
<table>
    <tr><td>meera / manager123</td><td>Manager of Adrian and Ravi</td></tr>
    <tr><td>suresh / manager456</td><td>Manager of Priya</td></tr>
    <tr><td>adrian / java123</td><td>Employee</td></tr>
    <tr><td>ravi / ravi123</td><td>Employee</td></tr>
    <tr><td>priya / priya123</td><td>Employee</td></tr>
</table>
</body>
</html>
