<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Error ${code}</title></head>
<body style="font-family: sans-serif; max-width: 52rem; margin: 1.5rem auto;">
<h1>${code == 403 ? 'Not allowed' : (code == 404 ? 'Page not found' : 'Not possible')}</h1>
<p><c:out value="${requestScope['jakarta.servlet.error.message']}"/></p>
<p><a href="${pageContext.request.contextPath}/home">Back to the home page</a></p>
</body>
</html>
