package pe.edu.upn.nutrisalud.decorator;

import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.service.PacienteService;

import java.util.List;
import java.util.Optional;

public abstract class PacienteServiceDecorator implements PacienteService {

    protected final PacienteService servicioDecorado;

    protected PacienteServiceDecorator(PacienteService servicioDecorado) {
        this.servicioDecorado = servicioDecorado;
    }

    @Override
    public List<Paciente> listarPacientes() {
        return servicioDecorado.listarPacientes();
    }

    @Override
    public Paciente registrarPaciente(Paciente paciente) {
        return servicioDecorado.registrarPaciente(paciente);
    }

    @Override
    public Optional<Paciente> buscarPorId(Long id) {
        return servicioDecorado.buscarPorId(id);
    }

    @Override
    public Optional<Paciente> actualizarPaciente(Long id, Paciente paciente) {
        return servicioDecorado.actualizarPaciente(id, paciente);
    }

    @Override
    public boolean eliminarPaciente(Long id) {
        return servicioDecorado.eliminarPaciente(id);
    }

    @Override
    public Optional<Paciente> buscarPorDni(String dni) {
        return servicioDecorado.buscarPorDni(dni);
    }

    @Override
    public List<Paciente> buscarPorNombre(String texto) {
        return servicioDecorado.buscarPorNombre(texto);
    }

    @Override
    public List<Paciente> buscarPorHemoglobinaMenorA(Double valor) {
        return servicioDecorado.buscarPorHemoglobinaMenorA(valor);
    }
}
