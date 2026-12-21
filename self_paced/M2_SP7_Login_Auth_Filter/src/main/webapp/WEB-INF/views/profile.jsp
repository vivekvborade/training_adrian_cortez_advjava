<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Profile</title><style>body { font-family: sans-serif; max-width: 30rem; margin: 2rem auto; } label { display: block; margin-top: 1rem; } input[type=text], input[type=password] { width: 100%; padding: .4rem; box-sizing: border-box; } .error { background: #fdd; padding: .6rem; } .info { background: #def; padding: .6rem; } button { margin-top: 1rem; padding: .4rem 1.2rem; } th { text-align: left; padding-right: 1rem; }</style></head>
<body>
<h1>Profile of <c:out value="${sessionScope.user.displayName}"/></h1>
<p>Another page under /app/, so AuthFilter protects it too.</p>
<c:if test="${not empty tab}"><p>Tab: <c:out value="${tab}"/></p></c:if>
<p><a href="${pageContext.request.contextPath}/app/home">Back to home</a></p>
</body>
</html>
