<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- 27.4, View: only shows what EmployeeServlet put in the request. No SQL here. --%>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Employees</title></head>
<body>
<h1>Employees</h1>
<c:choose>
    <c:when test="${not empty error}">
        <p style="color:red">Error: <c:out value="${error}"/></p>
    </c:when>
    <c:when test="${empty employees}">
        <p>There are no employees yet.</p>
    </c:when>
    <c:otherwise>
        <table border="1" cellpadding="6">
            <tr><th>ID</th><th>Name</th><th>Email</th><th>Department</th><th>Salary (Rs)</th><th>Joined</th></tr>
            <c:forEach var="e" items="${employees}">
                <tr>
                    <td>${e.id}</td>
                    <td><c:out value="${e.name}"/></td>
                    <td><c:out value="${e.email}"/></td>
                    <td><c:out value="${e.department}"/></td>
                    <td>${e.salary}</td>
                    <td>${e.joiningDate}</td>
                </tr>
            </c:forEach>
        </table>
        <p>${employees.size()} employee(s)</p>
    </c:otherwise>
</c:choose>
<p><a href="./">Back to the list</a></p>
</body>
</html>
