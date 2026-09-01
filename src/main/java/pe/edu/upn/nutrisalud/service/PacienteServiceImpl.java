package pe.edu.upn.nutrisalud.service;

import org.springframework.stereotype.Service;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.exception.DniDuplicadoException;
import pe.edu.upn.nutrisalud.factory.PacienteFactory;
import pe.edu.upn.nutrisalud.repository.PacienteRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class PacienteServiceImpl implements PacienteService {

    private final PacienteRepository pacienteRepository;
    private final PacienteFactory pacienteFactory;

    public PacienteServiceImpl(PacienteRepository pacienteRepository, PacienteFactory pacienteFactory) {
        this.pacienteRepository = pacienteRepository;
        this.pacienteFactory = pacienteFactory;
    }

    @Override
    public List<Paciente> listarPacientes() {
        return pacienteRepository.findAll();
    }

    @Override
    public Paciente registrarPaciente(Paciente paciente) {
        Paciente nuevoPaciente = pacienteFactory.crearPaciente(
                paciente.getDni(),
                paciente.getNombre(),
                paciente.getFechaNacimiento(),
                paciente.getHemoglobina()
        );

        if (pacienteRepository.findByDni(nuevoPaciente.getDni()).isPresent()) {
            throw new DniDuplicadoException("Ya existe un paciente registrado con ese DNI");
        }

        return pacienteRepository.save(nuevoPaciente);
    }

    @Override
    public Optional<Paciente> buscarPorId(Long id) {
        return pacienteRepository.findById(id);
    }

    @Override
    public Optional<Paciente> actualizarPaciente(Long id, Paciente paciente) {
        return pacienteRepository.findById(id).map(pacienteExistente -> {
            Paciente datosActualizados = pacienteFactory.crearPaciente(
                    paciente.getDni(),
                    paciente.getNombre(),
                    paciente.getFechaNacimiento(),
                    paciente.getHemoglobina()
            );

            pacienteRepository.findByDni(datosActualizados.getDni())
                    .filter(otroPaciente -> !Objects.equals(otroPaciente.getId(), id))
                    .ifPresent(otroPaciente -> {
                        throw new DniDuplicadoException("Ya existe un paciente registrado con ese DNI");
                    });

            pacienteExistente.setDni(datosActualizados.getDni());
            pacienteExistente.setNombre(datosActualizados.getNombre());
            pacienteExistente.setFechaNacimiento(datosActualizados.getFechaNacimiento());
            pacienteExistente.setHemoglobina(datosActualizados.getHemoglobina());
            return pacienteRepository.save(pacienteExistente);
        });
    }

    @Override
    public boolean eliminarPaciente(Long id) {
        if (!pacienteRepository.existsById(id)) {
            return false;
        }
        pacienteRepository.deleteById(id);
        return true;
    }

    @Override
    public Optional<Paciente> buscarPorDni(String dni) {
        return pacienteRepository.findByDni(dni);
    }

    @Override
    public List<Paciente> buscarPorNombre(String texto) {
        return pacienteRepository.buscarPorNombre(texto.trim());
    }

    @Override
    public List<Paciente> buscarPorHemoglobinaMenorA(Double valor) {
        return pacienteRepository.buscarPorHemoglobinaMenorA(valor);
    }
}
