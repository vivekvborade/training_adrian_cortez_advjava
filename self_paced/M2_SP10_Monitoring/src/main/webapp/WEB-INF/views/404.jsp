<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Page not found</title></head>
<body>
<%@ include file="style.jspf" %>
<h1>Page not found</h1>
<p>There is no page at <code><c:out value="${requestScope['jakarta.servlet.error.request_uri']}"/></code>.</p>
<p><a href="${pageContext.request.contextPath}/home">Go to the home page</a></p>
</body>
</html>
