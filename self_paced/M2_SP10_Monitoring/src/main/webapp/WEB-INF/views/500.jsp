<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Something went wrong</title></head>
<body>
<%@ include file="style.jspf" %>
<h1>Something went wrong</h1>
<p>Sorry, this page failed on our side. It isn't your fault, and trying again later may work.</p>
<%-- The details (the exception and its stack trace) go only to the log, never to the visitor.
     The error id links this page to the right line in the log. --%>
<c:if test="${not empty errorId}"><p>If you report it, please mention error id <strong><c:out value="${errorId}"/></strong>.</p></c:if>
<p><a href="${pageContext.request.contextPath}/home">Go to the home page</a></p>
</body>
</html>
