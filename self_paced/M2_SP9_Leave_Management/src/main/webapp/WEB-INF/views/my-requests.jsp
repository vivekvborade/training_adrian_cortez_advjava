<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>My requests</title></head>
<body>
<%@ include file="header.jspf" %>
<h1>My leave requests</h1>
<c:choose>
    <c:when test="${empty requests}"><p>You haven't applied for leave yet.</p></c:when>
    <c:otherwise>
        <table>
            <tr><th>#</th><th>Type</th><th>Dates</th><th>Days</th><th>Reason</th><th>Status</th><th></th></tr>
            <c:forEach var="r" items="${requests}">
                <tr>
                    <td>${r.id}</td>
                    <td>${r.type.label}</td>
                    <td>${r.fromText()}<br>to ${r.toText()}</td>
                    <td>${r.days}</td>
                    <td><c:out value="${r.reason}"/></td>
                    <td>
                        <span class="badge ${r.status}">${r.status}</span>
                        <c:if test="${not empty r.decidedByName}"><br><small>by <c:out value="${r.decidedByName}"/></small></c:if>
                        <c:if test="${not empty r.managerComment}"><br><small>"<c:out value="${r.managerComment}"/>"</small></c:if>
                    </td>
                    <td>
                        <c:if test="${r.status == 'PENDING'}">
                            <form class="inline" method="post" action="${pageContext.request.contextPath}/employee/requests">
                                <input type="hidden" name="id" value="${r.id}">
                                <button type="submit">Cancel</button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
        </table>
    </c:otherwise>
</c:choose>
</body>
</html>
