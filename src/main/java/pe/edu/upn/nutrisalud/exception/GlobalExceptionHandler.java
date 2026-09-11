package pe.edu.upn.nutrisalud.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pe.edu.upn.nutrisalud.dto.JSend;
import java.util.Map;
import java.util.TreeMap;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> campos = new TreeMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                campos.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(JSend.fail(campos));
    }

    @ExceptionHandler(PacienteInvalidoException.class)
    public ResponseEntity<?> manejarPacienteInvalido() {
        return ResponseEntity.badRequest().body(JSend.failMessage("Datos del paciente no válidos"));
    }

    @ExceptionHandler(PacienteNoEncontradoException.class)
    public ResponseEntity<?> manejarNoEncontrado() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(JSend.failMessage("Paciente no encontrado"));
    }

    @ExceptionHandler(DniDuplicadoException.class)
    public ResponseEntity<?> manejarDniDuplicado() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(JSend.failMessage("Ya existe un paciente con ese DNI"));
    }

    // También cubre conflictos concurrentes detectados por la restricción UNIQUE de SQL Server.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> manejarConflictoPersistencia() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(JSend.failMessage("Los datos entran en conflicto con un registro existente"));
    }

    @ExceptionHandler(AuthenticationServiceException.class)
    public ResponseEntity<?> manejarFalloServicioAutenticacion() {
        return ResponseEntity.internalServerError().body(JSend.error());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<?> manejarAutenticacion() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(JSend.failMessage("Credenciales incorrectas"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> manejarAccesoDenegado() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(JSend.failMessage("No tiene permisos para realizar esta operación"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, @Nullable Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Object respuesta = status.is5xxServerError() ? JSend.error()
                : JSend.failMessage(switch (status.value()) {
                    case 404 -> "Recurso no encontrado";
                    case 405 -> "Método HTTP no permitido";
                    case 415 -> "Tipo de contenido no admitido";
                    case 406 -> "Formato de respuesta no admitido";
                    default -> "Petición incorrecta";
                });
        // Incluso un 406 debe comunicar el error con el contrato JSON de esta API.
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.putAll(headers);
        responseHeaders.setContentType(MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(respuesta, responseHeaders, status);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> manejarErrorInesperado() {
        return ResponseEntity.internalServerError().body(JSend.error());
    }
}
