# Semana 4 — Spring Data JPA y gestión ágil

> Evolución en Semana 5: se conservan las funcionalidades de este documento, ahora protegidas con JWT y respuestas JSend. DELETE devuelve 200 con cuerpo en lugar del 204 de esta entrega histórica. Consulta [SEMANA5.md](SEMANA5.md).

## Product Backlog

| ID | Historia de usuario | Prioridad | Estado |
|---|---|---:|---|
| HU-01 | Como personal de la posta, quiero registrar un paciente para conservar sus datos en el sistema. | Alta | Completada |
| HU-02 | Como personal de la posta, quiero visualizar los pacientes registrados para consultar la información disponible. | Alta | Completada |
| HU-03 | Como personal de la posta, quiero consultar un paciente por su identificador para revisar un registro específico. | Alta | Completada |
| HU-04 | Como personal de la posta, quiero actualizar la información de un paciente para mantener sus datos vigentes. | Alta | Completada |
| HU-05 | Como personal de la posta, quiero eliminar un paciente cuando corresponda para mantener actualizados los registros. | Alta | Completada |
| HU-06 | Como personal de la posta, quiero buscar pacientes por nombre para localizarlos rápidamente. | Media | Completada |
| HU-07 | Como personal de la posta, quiero consultar pacientes según su nivel de hemoglobina para identificar registros que cumplen un criterio determinado. | Media | Completada |
| HU-08 | Como equipo de desarrollo, quiero utilizar parámetros en las consultas para reducir riesgos asociados a inyección SQL. | Alta | Completada |

## Criterios de aceptación

### HU-03 — Consultar por ID

- Dado un paciente existente, cuando se consulta `GET /api/pacientes/{id}`, entonces se devuelve `200 OK` con ese paciente.
- Dado un identificador inexistente, cuando se realiza la consulta, entonces se devuelve `404 Not Found`.

### HU-04 — Actualizar

- Dado un paciente existente y datos válidos, cuando se envía `PUT /api/pacientes/{id}`, entonces se actualizan sus datos, se conserva el ID de la ruta y se devuelve `200 OK`.
- Dado un ID inexistente, cuando se intenta actualizarlo, entonces se devuelve `404 Not Found` y no se crea un registro nuevo.
- Dado un DNI que pertenece a otro paciente, cuando se intenta actualizar, entonces se devuelve `409 Conflict`.

### HU-05 — Eliminar

- Dado un paciente existente, cuando se envía `DELETE /api/pacientes/{id}`, entonces se elimina mediante `deleteById` y se devuelve `204 No Content`.
- Dado un ID inexistente, cuando se intenta eliminar, entonces se devuelve `404 Not Found` y no se ejecuta la eliminación.

### HU-06 — Consulta JPQL

- Dado un texto, cuando se consulta `GET /api/pacientes/buscar?nombre={texto}`, entonces se devuelven las coincidencias parciales por nombre sin distinguir mayúsculas y minúsculas.
- El texto se enlaza con el parámetro `:texto`; no se concatena dentro de la consulta JPQL.

### HU-07 — Named Query

- Dado un valor de hemoglobina, cuando se consulta `GET /api/pacientes/hemoglobina-menor-a?valor={valor}`, entonces se devuelven únicamente pacientes con hemoglobina menor al valor.
- La consulta reutilizable existe como `@NamedQuery` con el nombre `Paciente.buscarPorHemoglobinaMenorA` y enlaza `:valor`.

### HU-08 — Consultas seguras

- Dada cualquier entrada recibida por los endpoints de búsqueda, cuando el repositorio ejecuta JPQL, entonces utiliza `@Param` y parámetros enlazados.
- Ninguna consulta personalizada concatena directamente valores HTTP en JPQL, SQL o consultas nativas.

## Sprint Semana 4

**Objetivo:** Completar la gestión CRUD de Paciente e incorporar consultas personalizadas seguras utilizando Spring Data JPA.

**Historias incluidas:** HU-03, HU-04, HU-05, HU-06, HU-07 y HU-08.

**Tareas técnicas:**

- Incorporar consulta por ID con `findById`.
- Implementar actualización sin alterar el ID ni crear registros para IDs inexistentes.
- Controlar DNI duplicado durante la actualización.
- Implementar eliminación con `existsById` y `deleteById`.
- Añadir una consulta JPQL `@Query` parametrizada para nombre.
- Declarar e invocar una Named Query JPA parametrizada para hemoglobina.
- Mantener el flujo Controller → Decorator → Service → Repository.
- Ampliar pruebas automatizadas y solicitudes del REST Client.

## Implementación JPA

`PacienteRepository` continúa extendiendo `JpaRepository<Paciente, Long>`. El CRUD utiliza `save`, `findAll`, `findById`, `existsById` y `deleteById`; `count` también queda disponible por herencia cuando el sistema necesite contabilizar registros. No se escribió SQL manual para estas operaciones.

La búsqueda por nombre es JPQL sobre la entidad `Paciente`, no SQL nativo. La búsqueda por hemoglobina se declara mediante `@NamedQuery` en la entidad y se referencia por nombre desde el repositorio. Ambas consultas reciben sus valores mediante `@Param`.

`EntityManager` ofrece control de bajo nivel sobre el contexto de persistencia y consultas dinámicas. `JpaRepository` abstrae el CRUD, paginación y consultas de repositorio; por eso se conserva como opción principal y no se introduce `EntityManager` artificialmente.

## Comparación ágil frente a PMI/tradicional

| Semana 3 / enfoque tradicional | Semana 4 / enfoque ágil |
|---|---|
| Define alcance, entregables, cronograma y planificación anticipada. | Organiza necesidades en un backlog priorizado. |
| Busca ejecutar conforme a un plan previamente establecido. | Selecciona historias para un sprint corto. |
| Controla el avance contra hitos y entregables. | Entrega un incremento funcional verificable con criterios de aceptación. |
| Los cambios requieren revisar el plan base. | Permite adaptación iterativa según resultados y retroalimentación. |
