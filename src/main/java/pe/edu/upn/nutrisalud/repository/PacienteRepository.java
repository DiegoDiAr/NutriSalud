package pe.edu.upn.nutrisalud.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.upn.nutrisalud.entity.Paciente;

import java.util.List;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    Optional<Paciente> findByDni(String dni);

    @Query("""
            SELECT p
            FROM Paciente p
            WHERE LOWER(p.nombre) LIKE LOWER(CONCAT('%', :texto, '%'))
            """)
    List<Paciente> buscarPorNombre(@Param("texto") String texto);

    @Query(name = "Paciente.buscarPorHemoglobinaMenorA")
    List<Paciente> buscarPorHemoglobinaMenorA(@Param("valor") Double valor);
}
