<%@ page contentType="text/html; charset=UTF-8" %>
<!doctype html><html lang="es" data-bs-theme="dark"><head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>LapsusUTP · Acceso académico</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/vendor/bootstrap/bootstrap.min.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/lapsus.css">
</head><body>
<header class="lapsus-header"><strong>LapsusUTP · Módulo académico</strong></header>
<main class="login-card"><h1>Acceso académico</h1>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:if test="${not empty error}"><p role="alert" class="alert alert-danger"><c:out value="${error}"/></p></c:if>
<form class="d-grid gap-3" method="post" action="${pageContext.request.contextPath}/acceso">
<label>Correo <input class="form-control" name="correo" type="email" autocomplete="username" required></label>
<label>Contraseña <input class="form-control" name="clave" type="password" autocomplete="current-password" required></label>
<button class="btn btn-primary">Entrar</button>
</form></main></body></html>
