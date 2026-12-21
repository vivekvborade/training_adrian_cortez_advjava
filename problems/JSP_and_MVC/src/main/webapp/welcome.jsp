<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- 27.1: a JSP that displays a welcome message using EL --%>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Welcome</title></head>
<body>
<%-- ${param.name} is EL: it reads ?name=... from the address. c:out escapes it, so typed HTML can't run. --%>
<c:choose>
    <c:when test="${not empty param.name}">
        <h1>Welcome, <c:out value="${param.name}"/>!</h1>
        <p>Your name has <c:out value="${param.name.length()}"/> characters.</p>
    </c:when>
    <c:otherwise>
        <h1>Welcome, guest!</h1>
    </c:otherwise>
</c:choose>
<form action="welcome.jsp" method="get">
    <label>Your name: <input type="text" name="name" maxlength="50"></label>
    <button type="submit">Say hello</button>
</form>
<p><a href="./">Back to the list</a></p>
</body>
</html>
