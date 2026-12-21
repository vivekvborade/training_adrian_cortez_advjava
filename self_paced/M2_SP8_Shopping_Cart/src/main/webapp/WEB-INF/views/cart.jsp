<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Your cart</title></head>
<body>
<%@ include file="header.jspf" %>
<h1>Your cart</h1>
<c:choose>
    <c:when test="${empty sessionScope.cart.lines}">
        <p>Your cart is empty. <a href="${pageContext.request.contextPath}/products">See the products</a>.</p>
    </c:when>
    <c:otherwise>
        <table>
            <tr><th>Product</th><th class="num">Price</th><th>Quantity</th><th class="num">Subtotal</th><th></th></tr>
            <c:forEach var="line" items="${sessionScope.cart.lines}">
                <tr>
                    <td><c:out value="${line.name}"/></td>
                    <td class="num">Rs <fmt:formatNumber value="${line.unitPrice}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td>
                        <%-- changing the number sends the form at once, so the total is always up to date --%>
                        <form class="inline" method="post" action="${pageContext.request.contextPath}/cart">
                            <input type="hidden" name="action" value="update">
                            <input type="hidden" name="productId" value="${line.productId}">
                            <input type="number" name="quantity" value="${line.quantity}" min="0" max="99"
                                   onchange="this.form.submit()" aria-label="Quantity of ${line.name}">
                            <noscript><button type="submit">Update</button></noscript>
                        </form>
                    </td>
                    <td class="num">Rs <fmt:formatNumber value="${line.subtotal()}" minFractionDigits="2" maxFractionDigits="2"/></td>
                    <td>
                        <form class="inline" method="post" action="${pageContext.request.contextPath}/cart">
                            <input type="hidden" name="action" value="remove">
                            <input type="hidden" name="productId" value="${line.productId}">
                            <button type="submit">Remove</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <tr>
                <td colspan="3" class="total">Total (${sessionScope.cart.itemCount} items)</td>
                <td class="num total">Rs <fmt:formatNumber value="${sessionScope.cart.total}" minFractionDigits="2" maxFractionDigits="2"/></td>
                <td></td>
            </tr>
        </table>
        <div style="margin-top: 1rem">
            <form class="inline" method="post" action="${pageContext.request.contextPath}/checkout">
                <button type="submit">Checkout</button>
            </form>
            <form class="inline" method="post" action="${pageContext.request.contextPath}/cart">
                <input type="hidden" name="action" value="clear">
                <button type="submit">Empty the cart</button>
            </form>
        </div>
    </c:otherwise>
</c:choose>
</body>
</html>
