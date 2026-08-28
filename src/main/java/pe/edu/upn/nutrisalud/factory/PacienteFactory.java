package pe.edu.upn.nutrisalud.factory;

import org.springframework.stereotype.Component;
import pe.edu.upn.nutrisalud.entity.Paciente;

import java.time.LocalDate;

@Component
public class PacienteFactory {

    public Paciente crearPaciente(String dni, String nombre, LocalDate fechaNacimiento, Double hemoglobina) {
        return new Paciente(null, dni.trim(), nombre.trim(), fechaNacimiento, hemoglobina);
    }
}
