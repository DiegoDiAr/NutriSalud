package pe.edu.upn.nutrisalud.service;

import org.springframework.stereotype.Service;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.exception.DniDuplicadoException;
import pe.edu.upn.nutrisalud.factory.PacienteFactory;
import pe.edu.upn.nutrisalud.repository.PacienteRepository;

import java.util.List;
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
    public Optional<Paciente> buscarPorDni(String dni) {
        return pacienteRepository.findByDni(dni);
    }
}
