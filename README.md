# NutriSalud

API REST educativa para gestionar pacientes de una posta médica. La fecha de nacimiento se persiste en SQL Server y la edad se calcula dinámicamente.

## Tecnologías

- Java 25
- Spring Boot 3.5.16
- Spring Data JPA e Hibernate
- Microsoft SQL Server
- Maven Wrapper
- REST Client para VS Code
- Spring Security 6.5.11, BCrypt y JWT (JJWT 0.13.0)
- Bean Validation y respuestas JSend

## Ejecución

La aplicación requiere SQL Server con la base de datos `NutriSaludDB` y utiliza autenticación integrada de Windows.

```powershell
.\scripts\start-dev.ps1
```

El servidor se inicia en `http://localhost:18080`. El script solicita contraseñas para `salud.demo` y `ciudadano.demo`, crea las cuentas con BCrypt si no existen y genera una clave JWT temporal. Las cuentas existentes conservan sus contraseñas. No guarda secretos en archivos.

Para iniciar sin el script, configura `JWT_SECRET` en Base64 (al menos 32 bytes aleatorios) y ejecuta `.\mvnw.cmd spring-boot:run`; las cuentas deberán existir previamente. La guía de configuración, roles y exposición está en [`docs/SEMANA5.md`](docs/SEMANA5.md).

## Endpoints

```text
POST   /api/auth/login
GET    /api/auth/me
POST   /api/pacientes
GET    /api/pacientes
GET    /api/pacientes/{id}
PUT    /api/pacientes/{id}
DELETE /api/pacientes/{id}
GET    /api/pacientes/dni/{dni}
GET    /api/pacientes/buscar?nombre={texto}
GET    /api/pacientes/hemoglobina-menor-a?valor={valor}
```

Todos los endpoints de pacientes requieren `Authorization: Bearer <token>` de PERSONAL_SALUD. CIUDADANO puede iniciar sesión y consultar `/api/auth/me`, pero no acceder a datos clínicos. Solo POST `/api/auth/login` es público. CORS permite `http://localhost:4200`, configurable con `CORS_ALLOWED_ORIGINS`.

Las respuestas usan JSend; DELETE devuelve 200 con cuerpo y POST devuelve 201 con Location. Las búsquedas por nombre y hemoglobina usan consultas JPQL parametrizadas; la segunda está declarada como una Named Query JPA. El detalle de la entrega se encuentra en [`docs/SEMANA4.md`](docs/SEMANA4.md).

## Pruebas automatizadas

```powershell
.\mvnw.cmd clean verify
```

Para comprobar además repositorios, autenticación y CRUD contra SQL Server real (datos de prueba con rollback):

```powershell
.\mvnw.cmd clean verify -Psqlserver-it
```

Para realizar peticiones manuales desde VS Code, utiliza [`docs/nutrisalud.http`](docs/nutrisalud.http) con la extensión REST Client.
