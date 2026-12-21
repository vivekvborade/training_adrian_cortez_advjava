<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Order ${order.id}</title></head>
<body>
<%@ include file="header.jspf" %>
<h1>Thank you! Order #${order.id} is placed.</h1>
<p>Placed on ${order.createdAtText()}</p>
<table>
    <tr><th>Product</th><th class="num">Price</th><th class="num">Quantity</th><th class="num">Subtotal</th></tr>
    <c:forEach var="item" items="${order.items}">
        <tr>
            <td><c:out value="${item.name}"/></td>
            <td class="num">Rs <fmt:formatNumber value="${item.unitPrice}" minFractionDigits="2" maxFractionDigits="2"/></td>
            <td class="num">${item.quantity}</td>
            <td class="num">Rs <fmt:formatNumber value="${item.subtotal()}" minFractionDigits="2" maxFractionDigits="2"/></td>
        </tr>
    </c:forEach>
    <tr><td colspan="3" class="total">Total</td>
        <td class="num total">Rs <fmt:formatNumber value="${order.total}" minFractionDigits="2" maxFractionDigits="2"/></td></tr>
</table>
<p><a href="${pageContext.request.contextPath}/products">Keep shopping</a></p>
</body>
</html>
