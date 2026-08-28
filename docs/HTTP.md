# Pruebas HTTP desde VS Code

Instala la extensión **REST Client** de Huachao Mao (`humao.rest-client`). El proyecto también la incluye como recomendación del workspace.

Inicia el backend desde la raíz del proyecto:

```powershell
cd C:\Users\USER\Documents\NutriSalud
.\mvnw.cmd spring-boot:run
```

Abre [`nutrisalud.http`](nutrisalud.http) y selecciona **Send Request** sobre la petición que quieras ejecutar. La respuesta HTTP aparecerá directamente dentro de VS Code.

El archivo incluye ejemplos de registro, consulta y respuestas `400`, `404` y `409`. Los registros envían `fechaNacimiento` en formato `yyyy-MM-dd`; la edad se calcula automáticamente y no se persiste.
