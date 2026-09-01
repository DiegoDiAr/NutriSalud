# NutriSalud

API REST educativa para gestionar pacientes de una posta médica. La fecha de nacimiento se persiste en SQL Server y la edad se calcula dinámicamente.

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
POST   /api/pacientes
GET    /api/pacientes
GET    /api/pacientes/{id}
PUT    /api/pacientes/{id}
DELETE /api/pacientes/{id}
GET    /api/pacientes/dni/{dni}
GET    /api/pacientes/buscar?nombre={texto}
GET    /api/pacientes/hemoglobina-menor-a?valor={valor}
```

Las búsquedas por nombre y hemoglobina usan consultas JPQL parametrizadas; la segunda está declarada como una Named Query JPA. El detalle de la entrega se encuentra en [`docs/SEMANA4.md`](docs/SEMANA4.md).

## Pruebas automatizadas

```powershell
.\mvnw.cmd clean verify
```

Para realizar peticiones manuales desde VS Code, utiliza [`docs/nutrisalud.http`](docs/nutrisalud.http) con la extensión REST Client.
