package pe.edu.upn.nutrisalud.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upn.nutrisalud.entity.Rol;
import pe.edu.upn.nutrisalud.entity.Usuario;
import pe.edu.upn.nutrisalud.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;

@Component
@Profile("dev")
@ConditionalOnProperty(name = "security.bootstrap.enabled", havingValue = "true")
public class DevUserInitializer implements ApplicationRunner {
    private final UsuarioRepository users;
    private final PasswordEncoder encoder;
    private final Environment env;

    public DevUserInitializer(UsuarioRepository users, PasswordEncoder encoder, Environment env) {
        this.users = users;
        this.encoder = encoder;
        this.env = env;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        crearSiFalta("salud.demo", "NUTRISALUD_SALUD_PASSWORD", Rol.PERSONAL_SALUD);
        crearSiFalta("ciudadano.demo", "NUTRISALUD_CIUDADANO_PASSWORD", Rol.CIUDADANO);
    }

    private void crearSiFalta(String username, String variable, Rol role) {
        if (users.findByUsername(username).isPresent()) {
            return; // No altera cuentas ni contraseñas ya existentes.
        }
        String password = env.getProperty(variable);
        if (password == null || password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(variable + " requiere 12 caracteres como mínimo y hasta 72 bytes UTF-8");
        }
        users.save(new Usuario(username, encoder.encode(password), role));
    }
}
