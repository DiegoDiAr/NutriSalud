package pe.edu.upn.nutrisalud.service;

import pe.edu.upn.nutrisalud.entity.Paciente;

import java.util.List;
import java.util.Optional;

public interface PacienteService {

    List<Paciente> listarPacientes();

    Paciente registrarPaciente(Paciente paciente);

    Optional<Paciente> buscarPorDni(String dni);
}
