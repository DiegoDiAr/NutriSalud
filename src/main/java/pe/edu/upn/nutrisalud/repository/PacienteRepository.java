package pe.edu.upn.nutrisalud.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upn.nutrisalud.entity.Paciente;

import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    Optional<Paciente> findByDni(String dni);
}
