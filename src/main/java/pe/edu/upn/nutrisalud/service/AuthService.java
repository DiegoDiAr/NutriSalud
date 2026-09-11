package pe.edu.upn.nutrisalud.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import pe.edu.upn.nutrisalud.dto.LoginRequest;
import pe.edu.upn.nutrisalud.dto.LoginResponse;
import pe.edu.upn.nutrisalud.dto.UsuarioResponse;
import pe.edu.upn.nutrisalud.entity.Rol;
import pe.edu.upn.nutrisalud.security.JwtService;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {
    private final AuthenticationManager manager;
    private final JwtService jwt;

    public AuthService(AuthenticationManager manager, JwtService jwt) {
        this.manager = manager;
        this.jwt = jwt;
    }

    public LoginResponse login(LoginRequest request) {
        // BCrypt tiene un límite de 72 bytes, distinto al número de caracteres Unicode.
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Credenciales incorrectas");
        }
        Authentication auth = manager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        Rol role = role(auth);
        return new LoginResponse(jwt.generar(auth.getName(), role), "Bearer",
                jwt.getExpirationSeconds(), role.name());
    }

    public UsuarioResponse me(Authentication authentication) {
        return new UsuarioResponse(authentication.getName(), role(authentication).name());
    }

    private Rol role(Authentication auth) {
        return Rol.valueOf(auth.getAuthorities().iterator().next().getAuthority().substring("ROLE_".length()));
    }
}
