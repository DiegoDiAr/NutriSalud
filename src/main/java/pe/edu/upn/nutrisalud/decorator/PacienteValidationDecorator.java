package pe.edu.upn.nutrisalud.decorator;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.exception.PacienteInvalidoException;
import pe.edu.upn.nutrisalud.service.PacienteService;

import jakarta.validation.Validator;
import java.util.Optional;

@Primary
@Service
public class PacienteValidationDecorator extends PacienteServiceDecorator {

    private final Validator validator;

    public PacienteValidationDecorator(
            @Qualifier("pacienteServiceImpl") PacienteService servicioDecorado, Validator validator) {
        super(servicioDecorado);
        this.validator = validator;
    }

    @Override
    public Paciente registrarPaciente(Paciente paciente) {
        validarPaciente(paciente);
        return super.registrarPaciente(paciente);
    }

    @Override
    public Optional<Paciente> actualizarPaciente(long id, Paciente paciente) {
        validarPaciente(paciente);
        return super.actualizarPaciente(id, paciente);
    }

    private void validarPaciente(Paciente paciente) {
        // Reutiliza las reglas de @Valid para llamadas al servicio fuera de HTTP.
        if (paciente == null || !validator.validate(paciente).isEmpty()) {
            throw new PacienteInvalidoException("Datos del paciente no válidos");
        }
    }
}
