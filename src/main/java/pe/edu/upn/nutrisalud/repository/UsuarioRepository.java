package pe.edu.upn.nutrisalud.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.upn.nutrisalud.entity.Usuario;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsername(String username);
}
