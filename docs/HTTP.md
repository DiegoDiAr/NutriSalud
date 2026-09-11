# Pruebas HTTP desde VS Code

Instala **REST Client** de Huachao Mao (`humao.rest-client`), recomendada en el workspace.

Desde la raíz de NutriSalud, con Java 25 y SQL Server local disponibles:

```powershell
.\scripts\start-dev.ps1
```

El script genera una clave JWT temporal si no configuraste `JWT_SECRET` y solicita dos contraseñas sin mostrarlas. Se crean las cuentas `salud.demo` y `ciudadano.demo` con BCrypt únicamente si no existen. Cada contraseña debe tener al menos 12 caracteres y como máximo 72 bytes UTF-8. Las cuentas existentes conservan sus contraseñas; escribir una nueva en el script no las cambia.

Abre [nutrisalud.http](nutrisalud.http) y selecciona **Send Request**. Los dos primeros bloques piden las contraseñas mediante `@prompt`; usa las mismas con las que se crearon las cuentas. No escribas claves reales en el archivo. Para contraseñas que contienen comillas o barras invertidas, introduce su representación escapada para JSON.

Los tokens se recuperan automáticamente desde `loginSalud.response.body.$.data.token` y `loginCiudadano.response.body.$.data.token`. Es necesario ejecutar cada login antes de las peticiones que lo utilizan. Si el token expira o reinicias con una clave JWT nueva, repite el login.

Se conservan las variables originales `baseUrl`, `pacienteId` y `dni`. Cambia `dni` por un valor libre antes de comenzar. El registro del paso 5 se usa automáticamente en los pasos 6, 7 y 11; no se elimina el paciente señalado por la variable manual `pacienteId`.

Ejecuta los bloques 1–11 en orden. El bloque 10a vuelve a crear el registro eliminado en el paso 7 para que 10b demuestre realmente el conflicto de DNI. Al terminar, el paso 24 elimina exclusivamente ese registro de demostración. El archivo conserva las búsquedas por DNI, JPQL y NamedQuery y añade pruebas de roles, token inválido y CORS.

Las respuestas exitosas contienen `status: success` y `data`. La creación devuelve 201 con `Location`; la eliminación devuelve 200 con JSend (en Semana 4 era 204 sin cuerpo). Los errores esperados usan `fail`; los inesperados usan `error`.

REST Client es una herramienta de prueba y no aplica CORS como un navegador. El bloque OPTIONS permite inspeccionar los headers que recibirá Angular. En una exposición utiliza solamente datos ficticios y evita mostrar el historial de credenciales/tokens de REST Client.

Más explicación y guion: [SEMANA5.md](SEMANA5.md). La sintaxis de variables está documentada en el [proyecto REST Client](https://github.com/Huachao/vscode-restclient).
