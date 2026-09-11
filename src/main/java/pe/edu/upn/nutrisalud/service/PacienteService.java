package pe.edu.upn.nutrisalud.service;

import pe.edu.upn.nutrisalud.entity.Paciente;

import java.util.List;
import java.util.Optional;

public interface PacienteService {

    List<Paciente> listarPacientes();

    Paciente registrarPaciente(Paciente paciente);

    Optional<Paciente> buscarPorId(long id);

    Optional<Paciente> actualizarPaciente(long id, Paciente paciente);

    boolean eliminarPaciente(long id);

    Optional<Paciente> buscarPorDni(String dni);

    List<Paciente> buscarPorNombre(String texto);

    List<Paciente> buscarPorHemoglobinaMenorA(Double valor);
}
