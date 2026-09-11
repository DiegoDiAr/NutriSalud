# Semana 5 - Seguridad y respuestas REST

NutriSalud conserva Java 25, Spring Boot 3.5.16, SQL Server y sus capas anteriores. Esta entrega incorpora autenticación, autorización y un contrato HTTP uniforme.

## 1. Métodos REST

| Método | Ruta | Propósito | Éxito |
|---|---|---|---|
| GET | /api/pacientes | Listar | 200 |
| GET | /api/pacientes/{id} | Consultar por ID | 200 |
| POST | /api/pacientes | Registrar | 201 + Location |
| PUT | /api/pacientes/{id} | Actualizar sin cambiar el ID | 200 |
| DELETE | /api/pacientes/{id} | Eliminar | 200 |
| GET | /api/pacientes/dni/{dni} | Buscar por DNI | 200 |
| GET | /api/pacientes/buscar?nombre=Maria | Consulta JPQL | 200 |
| GET | /api/pacientes/hemoglobina-menor-a?valor=12 | NamedQuery | 200 |

Todas estas rutas requieren un JWT de PERSONAL_SALUD. No se eliminó ninguna operación anterior. DELETE pasa de 204 a 200 para incluir JSend; 204 no permite cuerpo. Los consumidores deben leer los resultados dentro de `data`.

## 2. @Valid

Bean Validation comprueba las restricciones de un objeto antes de ejecutar la operación del controlador. `PacienteController.registrarPaciente` y `actualizarPaciente` reciben `@Valid @RequestBody Paciente`.

Las reglas están declaradas una sola vez en `Paciente`:

- `@NotBlank`: DNI y nombre obligatorios.
- `@Size`: DNI hasta 20 caracteres y nombre hasta 120, acordes con las columnas existentes.
- `@NotNull` y `@PastOrPresent`: fecha obligatoria, nunca futura.
- `@NotNull`, `@DecimalMin` y `@DecimalMax`: hemoglobina positiva y finita.

La regla histórica del DNI no exigía ocho dígitos: era obligatorio y único. Se conserva ese contrato; no se inventa una restricción nueva de formato. La fecha de hoy continúa siendo válida y la edad continúa calculándose, sin almacenarse.

`PacienteValidationDecorator.validarPaciente` usa el mismo `Validator` para proteger también llamadas al servicio que no provengan de HTTP. No mantiene otra lista manual de reglas. La unicidad corresponde a `PacienteServiceImpl` y a la restricción UNIQUE de SQL Server, porque necesita consultar datos persistidos.

`LoginRequest` también se valida con `@Valid`. Además, el servicio comprueba el límite de 72 bytes UTF-8 de BCrypt.

## 3. ResponseEntity

`ResponseEntity` permite elegir el código HTTP, los headers y el cuerpo. Por ejemplo, `registrarPaciente` utiliza `ResponseEntity.created(...)`, añade la ubicación `/api/pacientes/{id}` y devuelve el paciente creado dentro de JSend.

El controlador recibe HTTP, valida, delega al servicio y construye la respuesta. No accede directamente al repositorio.

## 4. JSend

El record genérico `dto.JSend<T>` ofrece `success`, `fail`, `failMessage` y `error`. El tipo anidado `Message` evita crear mapas de mensajes repetidamente en los controladores.

Ejemplos de cuerpos producidos por el código:

```json
{"status":"success","data":{"message":"Paciente eliminado"}}
```

```json
{"status":"fail","data":{"message":"Paciente no encontrado"}}
```

```json
{"status":"error","message":"Ocurrió un error interno"}
```

En errores de validación, `data` contiene los campos, por ejemplo `dni`, `nombre` o `fechaNacimiento`. Los campos nulos de la envoltura se omiten.

## 5. Manejo centralizado de errores

`GlobalExceptionHandler` tiene `@RestControllerAdvice`, reutiliza `PacienteInvalidoException` y `DniDuplicadoException`, e incorpora `PacienteNoEncontradoException`, que no existía.

| Situación | HTTP | JSend |
|---|---:|---|
| @Valid, JSON o parámetros incorrectos | 400 | fail |
| Paciente inexistente | 404 | fail |
| DNI duplicado o conflicto de integridad | 409 | fail |
| Credenciales incorrectas | 401 | fail |
| Permisos insuficientes | 403 | fail |
| Método/contenido HTTP no admitido | 405/415 | fail |
| Error inesperado | 500 | error |

El handler extiende `ResponseEntityExceptionHandler` para conservar los códigos y headers de errores MVC. Una colisión concurrente detectada por SQL Server produce 409 con un mensaje genérico de conflicto. No se envían textos SQL ni mensajes internos de las excepciones.

`SecurityResponseHandler` atiende los errores que ocurren antes del controlador. `ApiErrorController` conserva JSend en despachos de error del contenedor. Los rechazos CORS y del firewall HTTP también utilizan JSend.

## 6. Spring Security

**Autenticación:** comprobar quién es el usuario.

**Autorización:** comprobar qué puede hacer ese usuario.

`SecurityConfig.securityFilterChain` configura una API con `SessionCreationPolicy.STATELESS`. No usa sesión HTTP para conservar la identidad, ni formulario de login, HTTP Basic, logout de sesión o caché de peticiones.

CSRF se deshabilita porque la autenticación usa exclusivamente un Bearer enviado explícitamente en el header Authorization; no se autentica mediante cookies que el navegador adjunta automáticamente. Si en el futuro se incorporan cookies de autenticación, debe revisarse esa decisión.

El endpoint público es únicamente POST /api/auth/login. El permiso interno para despachos ERROR permite responder con JSend; no convierte /error ni los datos clínicos en rutas públicas. Las rutas que no se declaran se deniegan.

## 7. JWT

```text
POST /api/auth/login
        ↓
AuthService.login → AuthenticationManager
        ↓
UsuarioDetailsService → UsuarioRepository → SQL Server
        ↓
BCrypt verifica la contraseña contra el hash
        ↓
JwtService.generar emite un JWT firmado
        ↓
El cliente conserva temporalmente el token
        ↓
Authorization: Bearer TOKEN
        ↓
JwtAuthenticationFilter → JwtService.validar
        ↓
Se verifica usuario y rol actuales
        ↓
SecurityContext
        ↓
Autorización por rol → Controller
```

Se utiliza JJWT 0.13.0 y firma HMAC SHA-256 (HS256). El token lleva `sub`, `role`, `iat`, `exp` e `iss=nutrisalud`. No contiene DNI, hemoglobina, contraseña ni otros datos clínicos. Firmar no significa cifrar: el contenido del JWT puede leerse.

`JwtService.validar` exige firma válida, HS256, emisor correcto, claims obligatorios, rol conocido y fechas válidas. El token deja de ser aceptado al alcanzar su expiración. Un token modificado, sin firma o emitido con otra clave se rechaza.

El filtro vuelve a consultar la cuenta: si se eliminó o cambió su rol, el JWT anterior deja de servir. Esta consulta no crea una sesión. Cambiar únicamente la contraseña no revoca JWT ya emitidos; duran hasta su expiración. No se implementan refresh tokens ni listas de revocación para este alcance.

### Configuración local en Windows

SQL Server debe tener `NutriSaludDB` y admitir la autenticación integrada de Windows. Se conserva `NUTRISALUD_DB_URL` y el puerto de API 18080.

La forma más rápida de preparar una exposición es:

```powershell
.\scripts\start-dev.ps1
```

El script genera en memoria un secreto aleatorio si no existe, activa el perfil `dev`, solicita las contraseñas sin mostrarlas y ejecuta Maven Wrapper. No guarda secretos en archivos. Al salir restaura las variables de entorno previas. Si genera otra clave en el siguiente inicio, hay que repetir el login.

Para configurar manualmente un secreto para la sesión actual de PowerShell:

```powershell
$jwtBytes = New-Object byte[] 32
$jwtRng = [Security.Cryptography.RandomNumberGenerator]::Create()
try { $jwtRng.GetBytes($jwtBytes) } finally { $jwtRng.Dispose() }
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
$env:JWT_EXPIRATION_SECONDS = '3600'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:4200'
.\mvnw.cmd spring-boot:run
```

La ejecución manual normal requiere cuentas ya provisionadas. Para crear las cuentas académicas se usa el script, o el perfil dev con `NUTRISALUD_BOOTSTRAP_USERS=true` y las variables `NUTRISALUD_SALUD_PASSWORD` y `NUTRISALUD_CIUDADANO_PASSWORD` definidas de forma privada.

`application.properties` lee `security.jwt.secret=${JWT_SECRET}` sin clave predeterminada. Se necesitan al menos 32 bytes aleatorios codificados en Base64. El inicio falla con una configuración ausente o débil. La duración predeterminada es 3600 segundos; el intervalo permitido es de 1 a 86400 segundos.

Para un despliegue real, el secreto debe inyectarse desde un gestor de secretos, el transporte debe usar HTTPS y el certificado de SQL Server debe validarse. La conexión integrada, `trustServerCertificate=true` y `ddl-auto=update` se conservan como configuración académica local; no constituyen una configuración de producción.

## 8. Roles

`Rol` contiene PERSONAL_SALUD y CIUDADANO. Su método `authority()` añade ROLE_ una sola vez. Las respuestas y el JWT usan el nombre sin prefijo; Spring Security recibe ROLE_PERSONAL_SALUD o ROLE_CIUDADANO.

| Operación | Sin autenticar | PERSONAL_SALUD | CIUDADANO |
|---|---|---|---|
| POST /api/auth/login | Permitido | Permitido | Permitido |
| GET /api/auth/me | 401 | 200 | 200 |
| Consultar pacientes y búsquedas | 401 | Permitido | 403 |
| Registrar/actualizar/eliminar pacientes | 401 | Permitido | 403 |

`Usuario` almacena solamente id, username, passwordHash y role. `passwordHash` se excluye de JSON. El username tiene una restricción UNIQUE en SQL Server.

`DevUserInitializer` crea `salud.demo` (PERSONAL_SALUD) y `ciudadano.demo` (CIUDADANO) solo bajo perfil dev y activación explícita. Cada contraseña la elige el usuario: mínimo 12 caracteres y máximo 72 bytes UTF-8. Antes de guardar, se calcula BCrypt con salt. No hay contraseñas predeterminadas ni endpoint público para crear cuentas o asignarse roles. Si las cuentas ya existen, no se sustituyen ni se cambia su contraseña.

## 9. 401 vs 403

**401: no puedo identificarte.** Falta el token, es inválido, expiró o el login tiene credenciales incorrectas.

**403: sé quién eres, pero no tienes permiso.** Un CIUDADANO puede consultar /api/auth/me, pero recibe 403 al intentar consultar o modificar pacientes.

Los dos códigos llevan JSend fail. Las respuestas 401 incluyen `WWW-Authenticate: Bearer`.

## 10. CORS

El navegador considera orígenes distintos a http://localhost:4200 (Angular) y http://localhost:18080 (API), porque cambia el puerto. CORS permite que Angular reciba las respuestas de la API.

`SecurityConfig.corsConfigurationSource` utiliza `CORS_ALLOWED_ORIGINS`, cuyo valor predeterminado es http://localhost:4200. Acepta varios orígenes explícitos separados por comas. No acepta el comodín *.

Autoriza GET, POST, PUT, DELETE y OPTIONS, y los headers Authorization y Content-Type. Expone Location para que Angular pueda leer la ubicación del recurso creado. No habilita credenciales de cookies.

El único CorsFilter se instala dentro de SecurityFilterChain antes de la autenticación. El preflight OPTIONS permitido no necesita token. El GET/POST real sí debe tener un JWT autorizado: CORS no reemplaza autenticación ni permisos.

## 11. OAuth 2

OAuth 2 es un marco de autorización delegada: permite que una aplicación reciba permiso para acceder a recursos de otro servicio sin que el usuario comparta con esa aplicación la contraseña del proveedor.

Un acceso mediante Google normalmente combina OAuth 2 con OpenID Connect, que añade identidad y autenticación. OAuth 2 por sí solo no es un protocolo de login.

NutriSalud administra sus propias cuentas. En este alcance académico valida directamente username/contraseña y emite su propio JWT. No necesita Google, otro proveedor externo ni un servidor OAuth 2 para implementar ese flujo. JWT es el formato del token y no equivale a OAuth 2. No se agregaron dependencias OAuth.

Referencias: [OAuth 2, RFC 6749](https://www.rfc-editor.org/rfc/rfc6749), [OpenID Connect](https://openid.net/specs/openid-connect-core-1_0.html).

## 12. Protección de datos

El modelo contiene información clínica y fechas de nacimiento de menores. Por eso todas las operaciones de pacientes y sus búsquedas necesitan PERSONAL_SALUD.

En la auditoría no se encontró ninguna relación entre Usuario y Paciente que acredite paternidad, maternidad, tutela o autorización. Permitir a cualquier ciudadano consultar pacientes expondría información ajena. No se inventó una relación para esta semana: CIUDADANO puede autenticarse y ver su identidad, pero no accede a datos clínicos.

Un futuro acceso de tutores necesitaría un vínculo comprobado y una autorización por paciente. Para la exposición deben usarse datos ficticios.

## 13. Ejemplos reales del código del proyecto

Las rutas siguientes se encuentran bajo `src/main/java/pe/edu/upn/nutrisalud/`:

| Clase/método | Responsabilidad |
|---|---|
| controller.PacienteController.registrarPaciente / actualizarPaciente | @Valid y ResponseEntity con JSend |
| decorator.PacienteValidationDecorator.validarPaciente | Reutiliza Bean Validation |
| service.PacienteServiceImpl.registrarPaciente / actualizarPaciente | Unicidad de DNI y operaciones del paciente |
| factory.PacienteFactory.crearPaciente | Construye y normaliza DNI/nombre con trim |
| repository.PacienteRepository.buscarPorNombre | JPQL parametrizada |
| entity.Paciente y repository.PacienteRepository.buscarPorHemoglobinaMenorA | NamedQuery conservada |
| controller.AuthController.login / me | HTTP de autenticación e identidad |
| service.AuthService.login | Verifica credenciales y solicita JWT |
| security.UsuarioDetailsService.loadUserByUsername | Recupera cuentas persistidas |
| security.JwtService.generar / validar | Firma y valida tokens |
| security.JwtAuthenticationFilter.doFilterInternal | Lee Bearer y establece SecurityContext |
| security.SecurityResponseHandler.commence / handle | JSend para 401/403 |
| security.SecurityConfig.securityFilterChain | Reglas de autorización y CORS |
| config.DevUserInitializer.run | Crea cuentas locales con BCrypt si se solicita |
| exception.GlobalExceptionHandler | Traduce errores a HTTP/JSend |
| dto.JSend | Envoltura reutilizable |

Arquitectura del flujo clínico:

```text
Request → CORS / JWT / autorización → PacienteController
→ PacienteValidationDecorator → PacienteServiceImpl
→ PacienteFactory (creación/actualización) → PacienteRepository
→ JPA/Hibernate → SQL Server
→ retorno por Service/Controller → ResponseEntity<JSend<...>>
```

Las consultas y eliminaciones no necesitan la Factory. Las excepciones se traducen mediante el advice; los errores de seguridad se responden desde sus handlers.

### Auditoría y conservación

Antes de modificar se revisaron pom.xml, configuración, todas las clases main/test, documentos, REST Client y el diff local. Ya existían ocho endpoints, CRUD, validación manual en el Decorator, control de DNI duplicado, Optional/boolean para ausencia, Factory, repositorio, JPQL y NamedQuery. Había 37 pruebas exitosas.

Se conservaron las firmas long de los IDs y las mejoras de las pruebas que ya estaban modificadas sin commit. No se alteraron Java 25, la versión de Spring Boot ni el motor SQL Server.

### Pruebas reproducibles

```powershell
# Suite independiente de SQL Server:
.\mvnw.cmd test

# Build completo con la suite habitual:
.\mvnw.cmd clean verify

# Suite anterior + integración con SQL Server local:
.\mvnw.cmd clean verify -Psqlserver-it
```

Las pruebas habituales no necesitan JWT_SECRET externo: generan claves y contraseñas efímeras. `ApiSecurityIntegrationTest` carga la aplicación y filtros reales con repositorios simulados; no desactiva filtros. `PacienteControllerIntegrationTest` usa un usuario simulado de PERSONAL_SALUD para las pruebas MVC anteriores.

`JwtServiceTest` prueba firmas, claims, algoritmo, expiración y configuración insegura. `DevUserInitializerTest` comprueba BCrypt y conservación de cuentas.

`SqlServerIT` se ejecuta mediante Failsafe solo con el perfil sqlserver-it. Utiliza el SQL Server configurado, sin H2 ni otro motor, con repositorios reales y rollback de los datos al terminar cada prueba. El inicio puede crear la tabla usuarios mediante el ddl-auto=update existente; las secuencias IDENTITY pueden avanzar aunque se revierta una transacción. No elimina ni modifica pacientes anteriores.

Los resultados están en target/surefire-reports y target/failsafe-reports. El agente Mockito se configura explícitamente para Java 25; pueden persistir avisos informativos de Jansi o CDS del JDK que no representan errores de compilación.

Referencias técnicas utilizadas: [Spring Security: CORS](https://docs.spring.io/spring-security/reference/6.5/servlet/integrations/cors.html), [Spring Security: sesiones](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html), [JJWT](https://github.com/jwtk/jjwt).

## 14. Demostración para exposición

Preparación: iniciar SQL Server y el backend con scripts/start-dev.ps1, abrir docs/nutrisalud.http y elegir un DNI libre. No proyectar contraseñas ni datos clínicos reales.

| Tiempo | Acción |
|---|---|
| 0:00–0:40 | Ejecutar loginSalud. Mostrar 200, success y Bearer; explicar que las siguientes peticiones reutilizan el token automáticamente. |
| 0:40–1:10 | Ejecutar GET protegido sin token: 401. Ejecutar GET con tokenSalud: 200. |
| 1:10–2:00 | Registrar el paciente ficticio del paso 5. Mostrar 201, Location y data.id. |
| 2:00–2:40 | Ejecutar loginCiudadano y /api/auth/me. Mostrar que autenticarse sí está permitido. |
| 2:40–3:30 | Intentar POST del paso 8 con tokenCiudadano. Mostrar 403 y explicar autorización. |
| 3:30–4:20 | Ejecutar el ejemplo @Valid del paso 9. Mostrar 400 y errores por campo dentro de data. |
| 4:20–5:00 | Comparar JSend success/fail y señalar el error genérico 500 en GlobalExceptionHandler. Cerrar explicando la protección de menores. |

Después puede ejecutarse PUT y DELETE con PERSONAL_SALUD y la secuencia 10a/10b para mostrar DNI duplicado. No se agrega un endpoint que fuerce fallos internos para la exposición; el caso 500 está cubierto por pruebas.

## 15. Conclusiones

Semana 5 extiende la arquitectura existente: conserva el CRUD, la normalización, las consultas JPA y SQL Server, y añade seguridad y respuestas uniformes.

JWT identifica al usuario en cada petición; Spring Security aplica los roles. Bean Validation rechaza datos inválidos, el Service conserva las reglas de negocio y JSend permite a Angular distinguir resultados, errores del cliente y errores internos.

CIUDADANO no tiene acceso clínico hasta que exista un modelo de autorización por tutor. La solución utiliza cuentas propias y JWT directo sin necesitar un proveedor OAuth 2.
