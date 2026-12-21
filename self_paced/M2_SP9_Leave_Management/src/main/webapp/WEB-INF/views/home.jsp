<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Home - Leave Management</title></head>
<body>
<%@ include file="header.jspf" %>
<h1>Hello, <c:out value="${sessionScope.user.fullName}"/></h1>
<c:choose>
    <c:when test="${sessionScope.user.manager}">
        <p>Requests waiting for your decision: <strong>${pending}</strong></p>
        <p><a href="${pageContext.request.contextPath}/manager/requests">See your team's requests</a></p>
    </c:when>
    <c:otherwise>
        <p>Your pending leave requests: <strong>${pending}</strong></p>
        <p><a href="${pageContext.request.contextPath}/employee/apply">Apply for leave</a> or
           <a href="${pageContext.request.contextPath}/employee/requests">see your requests</a>.</p>
    </c:otherwise>
</c:choose>
</body>
</html>
