<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- 27.3: "In stock" or "Out of stock" using c:if --%>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Stock</title></head>
<body>
<h1>Stock</h1>
<table border="1" cellpadding="6">
    <tr><th>Name</th><th>Quantity</th><th>Status</th></tr>
    <c:forEach var="product" items="${products}">
        <tr>
            <td><c:out value="${product.name}"/></td>
            <td>${product.stock}</td>
            <td>
                <%-- c:if has no "else", so there is one c:if for each case --%>
                <c:if test="${product.stock > 0}"><span style="color:green">In stock</span></c:if>
                <c:if test="${product.stock == 0}"><span style="color:red">Out of stock</span></c:if>
            </td>
        </tr>
    </c:forEach>
</table>
<p><a href="./">Back to the list</a></p>
</body>
</html>
