# NutriSalud

API REST educativa para registrar y consultar pacientes de una posta médica. La fecha de nacimiento se persiste en SQL Server y la edad se calcula dinámicamente.

## Tecnologías

- Java 25
- Spring Boot 3.5.16
- Spring Data JPA e Hibernate
- Microsoft SQL Server
- Maven Wrapper
- REST Client para VS Code

## Ejecución

La aplicación requiere SQL Server con la base de datos `NutriSaludDB` y utiliza autenticación integrada de Windows.

```powershell
.\mvnw.cmd spring-boot:run
```

El servidor se inicia en `http://localhost:18080`.

## Endpoints

```text
GET  /api/pacientes
POST /api/pacientes
GET  /api/pacientes/dni/{dni}
```

## Pruebas automatizadas

```powershell
.\mvnw.cmd clean verify
```

Para realizar peticiones manuales desde VS Code, utiliza [`docs/nutrisalud.http`](docs/nutrisalud.http) con la extensión REST Client.

