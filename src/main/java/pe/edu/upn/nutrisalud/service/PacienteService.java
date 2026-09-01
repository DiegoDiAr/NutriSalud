package pe.edu.upn.nutrisalud.service;

import pe.edu.upn.nutrisalud.entity.Paciente;

import java.util.List;
import java.util.Optional;

public interface PacienteService {

    List<Paciente> listarPacientes();

    Paciente registrarPaciente(Paciente paciente);

    Optional<Paciente> buscarPorId(Long id);

    Optional<Paciente> actualizarPaciente(Long id, Paciente paciente);

    boolean eliminarPaciente(Long id);

    Optional<Paciente> buscarPorDni(String dni);

    List<Paciente> buscarPorNombre(String texto);

    List<Paciente> buscarPorHemoglobinaMenorA(Double valor);
}
