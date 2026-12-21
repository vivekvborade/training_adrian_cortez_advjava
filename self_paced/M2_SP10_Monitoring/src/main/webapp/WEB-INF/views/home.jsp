<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Home - Monitoring</title></head>
<body>
<%@ include file="style.jspf" %>
<h1>Book list</h1>
<c:if test="${param.ended == '1'}"><p>Your session has ended, and a new one started with this page.</p></c:if>
<p>You have opened this page ${sessionScope.visits} time(s) in this session.</p>
<c:choose>
    <c:when test="${not empty problem}"><p class="bad"><c:out value="${problem}"/></p></c:when>
    <c:otherwise>
        <table>
            <tr><th>Title</th><th>Author</th></tr>
            <c:forEach var="b" items="${books}">
                <tr><td><c:out value="${b.title}"/></td><td><c:out value="${b.author}"/></td></tr>
            </c:forEach>
        </table>
    </c:otherwise>
</c:choose>
<form method="post" action="${pageContext.request.contextPath}/logout">
    <button type="submit">End my session</button>
</form>
</body>
</html>
