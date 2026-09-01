package pe.edu.upn.nutrisalud.decorator;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.exception.PacienteInvalidoException;
import pe.edu.upn.nutrisalud.service.PacienteService;

import java.time.LocalDate;
import java.util.Optional;

@Primary
@Service
public class PacienteValidationDecorator extends PacienteServiceDecorator {

    public PacienteValidationDecorator(
            @Qualifier("pacienteServiceImpl") PacienteService servicioDecorado) {
        super(servicioDecorado);
    }

    @Override
    public Paciente registrarPaciente(Paciente paciente) {
        validarPaciente(paciente);
        return super.registrarPaciente(paciente);
    }

    @Override
    public Optional<Paciente> actualizarPaciente(Long id, Paciente paciente) {
        validarPaciente(paciente);
        return super.actualizarPaciente(id, paciente);
    }

    private void validarPaciente(Paciente paciente) {
        if (paciente == null
                || paciente.getDni() == null
                || paciente.getDni().isBlank()
                || paciente.getNombre() == null
                || paciente.getNombre().isBlank()
                || paciente.getFechaNacimiento() == null
                || paciente.getFechaNacimiento().isAfter(LocalDate.now())
                || paciente.getHemoglobina() == null
                || paciente.getHemoglobina() <= 0) {
            throw new PacienteInvalidoException("Datos del paciente no válidos");
        }
    }
}
