# LapsusUTP

Aplicación académica para administrar computadoras y sesiones de un cibercafé.

En Windows instala Java 21, Maven, Node.js 24 LTS y Docker Desktop. Configura `WILDFLY_HOME` con la distribución WildFly EE 10. Inicia Docker Desktop y ejecuta en PowerShell:

```powershell
.\setup.ps1
```

Angular y la API se sirven en [localhost:8585](http://localhost:8585). El módulo académico está en [localhost:8080/lapsusutp/acceso.jsp](http://localhost:8080/lapsusutp/acceso.jsp). La primera ejecución crea el archivo privado `.env` si falta e inicializa MySQL desde los scripts de `database`. Compose conserva el volumen en ejecuciones posteriores.

Cuentas de demostración: `admin@ejemplo.utp`, `operador@ejemplo.utp`, `ana@ejemplo.utp` y `luis@ejemplo.utp`. Contraseña de demostración: `LapsusDemo2026!`.

`./setup.ps1 Build` compila sin arrancar los servicios. `./setup.ps1 Stop` detiene el backend iniciado por el script y el contenedor de MySQL. WildFly se puede detener con `jboss-cli.bat --connect --command=:shutdown`.

```mermaid
flowchart LR
  Angular --> API[Spring MVC y REST]
  WildFly[JSP y Faces en WildFly] --> API
  API --> Servicios
  Servicios --> Fachada[LapsusFacade]
  Fachada --> DAO[JDBC y fábrica DAO]
  Servicios --> JPA[Repositorio de promociones]
  DAO --> MySQL
  JPA --> MySQL
```

La API usa sesiones HTTP y el token CSRF obtenido en `GET /api/v1/auth/csrf`. Spring comparte un DataSource entre JDBC y JPA. WildFly consulta la API mediante un cliente HTTP asociado a la sesión académica.

El panel Administración de Angular permite gestionar usuarios, categorías, equipos y promociones. El reporte agrupa por fecha registrada en la base y por concepto. Incluye pagos en efectivo y por transferencia, incluso recargas, y excluye el consumo de billetera para evitar contar dos veces el mismo ingreso.

En el módulo académico, inicia sesión como administrador y abre **Categorías** para registrar, editar, buscar o desactivar categorías mediante PrimeFaces. El Servlet de computadoras muestra el listado con JSP, JSTL y EL. Faces usa CDI, una plantilla Facelets y mensajes localizados. La misma API valida los permisos y persiste los cambios de Angular y WildFly.

El backend comprueba periódicamente el vencimiento de sesiones activas con límite. Si la sesión tiene cliente registrado, guarda un aviso que puede consultarse desde el panel de notificaciones.
