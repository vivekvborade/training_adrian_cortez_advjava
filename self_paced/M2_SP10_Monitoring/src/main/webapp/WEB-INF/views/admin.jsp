<%@ page contentType="text/html; charset=UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>Admin - Monitoring</title></head>
<body>
<%@ include file="style.jspf" %>
<h1>Admin</h1>
<p>Up for ${uptime}. This page reloads itself every 10 seconds.</p>

<h2>Users</h2>
<div class="cards">
    <div class="card">Active users<div class="big" id="active">${sessions.active}</div></div>
    <div class="card">Most at once<div class="big">${sessions.peak}</div></div>
    <div class="card">Sessions since start<div class="big">${sessions.total}</div></div>
</div>

<h2>Requests</h2>
<div class="cards">
    <div class="card">Requests<div class="big">${stats.requests}</div></div>
    <div class="card">Average time<div class="big">${stats.averageMillis} ms</div></div>
    <div class="card">Slowest<div class="big">${stats.slowestMillis} ms</div></div>
    <div class="card">Server errors (5xx)<div class="big">${stats.serverErrors}</div></div>
</div>

<h2>Connection pool</h2>
<c:choose>
    <c:when test="${empty poolName}"><p class="bad">The connection pool is not running: the database could not be reached at startup.</p></c:when>
    <c:otherwise>
        <table>
            <tr><th>Pool</th><td><c:out value="${poolName}"/></td></tr>
            <tr><th>Connections in use</th><td>${poolActive}</td></tr>
            <tr><th>Idle connections</th><td>${poolIdle}</td></tr>
            <tr><th>Open connections</th><td>${poolTotal} of at most ${poolMax}</td></tr>
            <tr><th>Requests waiting for one</th><td>${poolWaiting}</td></tr>
        </table>
    </c:otherwise>
</c:choose>

<h2>Latest requests</h2>
<p>The full list is in Tomcat's <code>logs\monitoring-requests.log</code>.</p>
<pre><c:forEach var="line" items="${stats.recent}"><c:out value="${line}"/>
</c:forEach></pre>
</body>
</html>
