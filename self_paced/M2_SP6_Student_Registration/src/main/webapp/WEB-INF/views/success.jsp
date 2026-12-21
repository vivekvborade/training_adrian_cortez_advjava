<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Registered</title>
    <style>body { font-family: sans-serif; max-width: 30rem; margin: 2rem auto; } th { text-align: left; padding-right: 1rem; }</style>
</head>
<body>
<h1>Registration successful</h1>
<p>Thank you, <c:out value="${form.name}"/>. Your registration number is <strong>${id}</strong>.</p>
<table>
    <tr><th>Email</th><td><c:out value="${form.email}"/></td></tr>
    <tr><th>Course</th><td><c:out value="${form.course}"/></td></tr>
    <tr><th>Phone</th><td><c:out value="${form.phone}"/></td></tr>
</table>
<p><a href="${pageContext.request.contextPath}/register">Register another student</a></p>
</body>
</html>
