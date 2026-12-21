<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Team requests</title></head>
<body>
<%@ include file="header.jspf" %>
<h1>Waiting for your decision</h1>
<c:choose>
    <c:when test="${empty pendingRequests}"><p>Nothing to decide right now.</p></c:when>
    <c:otherwise>
        <table>
            <tr><th>#</th><th>Employee</th><th>Type</th><th>Dates</th><th>Days</th><th>Reason</th><th>Decision</th></tr>
            <c:forEach var="r" items="${pendingRequests}">
                <tr>
                    <td>${r.id}</td>
                    <td><c:out value="${r.employeeName}"/></td>
                    <td>${r.type.label}</td>
                    <td>${r.fromText()}<br>to ${r.toText()}</td>
                    <td>${r.days}</td>
                    <td><c:out value="${r.reason}"/></td>
                    <td>
                        <form method="post" action="${pageContext.request.contextPath}/manager/decide">
                            <input type="hidden" name="id" value="${r.id}">
                            <input name="comment" placeholder="Comment (needed to reject)" maxlength="300" aria-label="Comment for request ${r.id}">
                            <button type="submit" name="decision" value="approve">Approve</button>
                            <button type="submit" name="decision" value="reject">Reject</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
        </table>
    </c:otherwise>
</c:choose>

<h2>Recent decisions</h2>
<c:choose>
    <c:when test="${empty decided}"><p>No decisions yet.</p></c:when>
    <c:otherwise>
        <table>
            <tr><th>#</th><th>Employee</th><th>Dates</th><th>Days</th><th>Status</th><th>Comment</th></tr>
            <c:forEach var="r" items="${decided}">
                <tr>
                    <td>${r.id}</td>
                    <td><c:out value="${r.employeeName}"/></td>
                    <td>${r.fromText()} to ${r.toText()}</td>
                    <td>${r.days}</td>
                    <td><span class="badge ${r.status}">${r.status}</span></td>
                    <td><c:out value="${r.managerComment}"/></td>
                </tr>
            </c:forEach>
        </table>
    </c:otherwise>
</c:choose>
</body>
</html>
