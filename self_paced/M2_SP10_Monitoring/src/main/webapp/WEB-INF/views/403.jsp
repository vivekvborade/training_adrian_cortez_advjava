<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Not allowed</title></head>
<body>
<%@ include file="style.jspf" %>
<h1>Not allowed</h1>
<p><c:out value="${requestScope['jakarta.servlet.error.message']}"/></p>
</body>
</html>
