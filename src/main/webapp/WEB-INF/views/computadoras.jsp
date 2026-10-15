<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="es_PE" />
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Computadoras | LapsusUTP</title>
    <link rel="stylesheet" href="<c:url value='/assets/vendor/bootstrap/bootstrap.min.css' />">
</head>
<body class="bg-body-tertiary">
<header class="bg-dark text-white py-3">
    <div class="container">
        <span class="fs-4 fw-semibold">LapsusUTP</span>
    </div>
</header>
<main class="container py-5">
    <div class="d-flex flex-wrap align-items-center justify-content-between gap-3 mb-4">
        <div>
            <h1 class="h2 mb-2">Computadoras</h1>
            <p class="text-body-secondary mb-0">Equipos registrados y sus tarifas por hora.</p>
        </div>
        <a class="btn btn-outline-primary" href="<c:url value='/computadoras' />">Actualizar listado</a>
    </div>
    <c:choose>
        <c:when test="${not empty error}">
            <div class="alert alert-warning" role="alert"><c:out value="${error}" /></div>
        </c:when>
        <c:when test="${empty computadoras}">
            <div class="alert alert-info" role="status">No hay computadoras registradas.</div>
        </c:when>
        <c:otherwise>
            <div class="card shadow-sm">
                <div class="table-responsive">
                    <table class="table table-hover align-middle mb-0">
                        <caption class="px-3">El estado indica si el equipo está habilitado administrativamente.</caption>
                        <thead class="table-light">
                        <tr>
                            <th scope="col">Código</th>
                            <th scope="col">Categoría</th>
                            <th scope="col" class="text-end">Tarifa por hora</th>
                            <th scope="col">Descripción</th>
                            <th scope="col">Estado</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="computadora" items="${computadoras}">
                            <c:set var="categoria" value="${categorias[computadora.idCategoriaPC]}" />
                            <tr>
                                <th scope="row"><c:out value="${computadora.codigo}" /></th>
                                <td><c:out value="${categoria.nombre}" default="Sin categoría" /></td>
                                <td class="text-end text-nowrap">S/ <fmt:formatNumber value="${categoria.tarifaHora}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                <td><c:out value="${computadora.descripcion}" default="Sin descripción" /></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${computadora.habilitada}">
                                            <span class="badge text-bg-success">Habilitada</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge text-bg-secondary">Deshabilitada</span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</main>
</body>
</html>
