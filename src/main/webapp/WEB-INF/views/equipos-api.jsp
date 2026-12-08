<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="es" data-bs-theme="dark"><head><title>Computadoras</title><meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/vendor/bootstrap/bootstrap.min.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/lapsus.css">
</head><body>
<header class="lapsus-header d-flex justify-content-between align-items-center">
<strong>LapsusUTP · Módulo académico</strong>
<form method="post" action="${pageContext.request.contextPath}/salir"><button class="btn btn-sm btn-outline-light">Salir</button></form>
</header><div class="lapsus-shell">
<%@ include file="menu.jspf" %>
<main class="lapsus-main"><section class="lapsus-card">
<h1>Computadoras</h1>
<c:if test="${empty equipos}"><p>No hay equipos.</p></c:if>
<div class="table-responsive"><table class="table table-sm align-middle"><thead><tr><th>Código</th><th>Descripción</th><th>Estado</th></tr></thead>
<tbody><c:forEach items="${equipos}" var="equipo"><tr>
<td><c:out value="${equipo.codigo}"/></td><td><c:out value="${equipo.descripcion}"/></td>
<td>${equipo.habilitada ? 'Habilitada' : 'Deshabilitada'}</td></tr></c:forEach></tbody></table></div>
</section></main></div>
</body></html>
