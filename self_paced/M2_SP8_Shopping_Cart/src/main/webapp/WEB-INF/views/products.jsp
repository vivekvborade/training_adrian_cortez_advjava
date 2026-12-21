<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Products</title></head>
<body>
<%@ include file="header.jspf" %>
<h1>Products</h1>
<table>
    <tr><th>Product</th><th class="num">Price</th><th class="num">In stock</th><th></th></tr>
    <c:forEach var="p" items="${products}">
        <tr>
            <td><c:out value="${p.name}"/></td>
            <td class="num">Rs <fmt:formatNumber value="${p.price}" minFractionDigits="2" maxFractionDigits="2"/></td>
            <td class="num">${p.stock}</td>
            <td>
                <c:choose>
                    <c:when test="${p.stock > 0}">
                        <form class="inline" method="post" action="${pageContext.request.contextPath}/cart">
                            <input type="hidden" name="action" value="add">
                            <input type="hidden" name="productId" value="${p.id}">
                            <input type="number" name="quantity" value="1" min="1" max="${p.stock}" aria-label="Quantity of ${p.name}">
                            <button type="submit">Add to cart</button>
                        </form>
                    </c:when>
                    <c:otherwise>Out of stock</c:otherwise>
                </c:choose>
            </td>
        </tr>
    </c:forEach>
</table>
</body>
</html>
