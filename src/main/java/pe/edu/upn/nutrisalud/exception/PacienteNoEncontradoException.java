package pe.edu.upn.nutrisalud.exception;

public class PacienteNoEncontradoException extends RuntimeException {
    public PacienteNoEncontradoException() {
        super("Paciente no encontrado");
    }
}
