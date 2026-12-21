<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- 27.2: a list of products using c:forEach --%>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Products</title></head>
<body>
<h1>Products</h1>
<table border="1" cellpadding="6">
    <tr><th>#</th><th>Name</th><th>Price (Rs)</th></tr>
    <%-- runs once for each item in ${products}; varStatus gives the position --%>
    <c:forEach var="product" items="${products}" varStatus="row">
        <tr>
            <td>${row.count}</td>
            <td><c:out value="${product.name}"/></td>
            <td>${product.price}</td>
        </tr>
    </c:forEach>
</table>
<p>${products.size()} products</p>
<p><a href="./">Back to the list</a></p>
</body>
</html>
