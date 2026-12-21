<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Apply for leave</title></head>
<body>
<%@ include file="header.jspf" %>
<h1>Apply for leave</h1>
<c:if test="${not empty errors}"><p class="bad">Please fix the highlighted field(s).</p></c:if>
<form method="post" action="${pageContext.request.contextPath}/employee/apply" novalidate>
    <label for="type">Type</label>
    <select id="type" name="type">
        <option value="">-- choose --</option>
        <c:forEach var="t" items="${types}">
            <option value="${t}" ${form.type == t.name() ? 'selected' : ''}>${t.label}</option>
        </c:forEach>
    </select>
    <c:if test="${not empty errors.type}"><p class="error"><c:out value="${errors.type}"/></p></c:if>

    <label for="from">From</label>
    <input id="from" name="from" type="date" min="${today}" value="<c:out value='${form.from}'/>">
    <c:if test="${not empty errors.from}"><p class="error"><c:out value="${errors.from}"/></p></c:if>

    <label for="to">To</label>
    <input id="to" name="to" type="date" min="${today}" value="<c:out value='${form.to}'/>">
    <c:if test="${not empty errors.to}"><p class="error"><c:out value="${errors.to}"/></p></c:if>

    <label for="reason">Reason</label>
    <textarea id="reason" name="reason" rows="3" cols="50" maxlength="500"><c:out value="${form.reason}"/></textarea>
    <c:if test="${not empty errors.reason}"><p class="error"><c:out value="${errors.reason}"/></p></c:if>

    <p>Only working days (Monday to Friday) are counted.</p>
    <button type="submit">Send request</button>
</form>
</body>
</html>
