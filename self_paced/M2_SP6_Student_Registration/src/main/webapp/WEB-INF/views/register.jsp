<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Student Registration</title>
    <style>
        body { font-family: sans-serif; max-width: 30rem; margin: 2rem auto; }
        label { display: block; margin-top: 1rem; font-weight: bold; }
        input, select { width: 100%; padding: .4rem; box-sizing: border-box; }
        .bad { border: 2px solid #c00; }
        .error { color: #c00; margin: .2rem 0 0; }
        .problem { background: #fdd; padding: .6rem; }
        button { margin-top: 1.5rem; padding: .5rem 1.5rem; }
    </style>
</head>
<body>
<h1>Student Registration</h1>

<c:if test="${not empty problem}">
    <p class="problem"><c:out value="${problem}"/></p>
</c:if>
<c:if test="${not empty errors}">
    <p class="problem">Please fix the ${errors.size()} highlighted field(s).</p>
</c:if>

<%-- novalidate turns off the browser's own checks, so every check is done by the servlet --%>
<form method="post" action="${pageContext.request.contextPath}/register" novalidate>
    <label for="name">Name</label>
    <%-- c:out escapes the value, so typed HTML is shown as text instead of running --%>
    <input id="name" name="name" value="<c:out value='${form.name}'/>" class="${empty errors.name ? '' : 'bad'}">
    <c:if test="${not empty errors.name}"><p class="error"><c:out value="${errors.name}"/></p></c:if>

    <label for="email">Email</label>
    <input id="email" name="email" type="email" value="<c:out value='${form.email}'/>" class="${empty errors.email ? '' : 'bad'}">
    <c:if test="${not empty errors.email}"><p class="error"><c:out value="${errors.email}"/></p></c:if>

    <label for="course">Course</label>
    <select id="course" name="course" class="${empty errors.course ? '' : 'bad'}">
        <option value="">-- choose a course --</option>
        <c:forEach var="course" items="${courses}">
            <option value="<c:out value='${course}'/>" ${course == form.course ? 'selected' : ''}><c:out value="${course}"/></option>
        </c:forEach>
    </select>
    <c:if test="${not empty errors.course}"><p class="error"><c:out value="${errors.course}"/></p></c:if>

    <label for="phone">Phone</label>
    <input id="phone" name="phone" type="tel" value="<c:out value='${form.phone}'/>" class="${empty errors.phone ? '' : 'bad'}">
    <c:if test="${not empty errors.phone}"><p class="error"><c:out value="${errors.phone}"/></p></c:if>

    <button type="submit">Register</button>
</form>
</body>
</html>
