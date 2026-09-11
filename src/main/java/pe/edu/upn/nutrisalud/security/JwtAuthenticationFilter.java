package pe.edu.upn.nutrisalud.security;

import io.jsonwebtoken.JwtException;
import org.springframework.dao.DataAccessException;
import pe.edu.upn.nutrisalud.dto.JSend;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import pe.edu.upn.nutrisalud.entity.Rol;
import java.io.IOException;

// Se instala únicamente en SecurityFilterChain, sin registro servlet duplicado.
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UsuarioDetailsService users;
    private final SecurityResponseHandler errors;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioDetailsService users,
                                   SecurityResponseHandler errors) {
        this.jwtService = jwtService;
        this.users = users;
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null) {
            try {
                if (!header.regionMatches(true, 0, "Bearer ", 0, 7) || header.substring(7).isBlank()) {
                    throw new BadCredentialsException("Token inválido");
                }
                var claims = jwtService.validar(header.substring(7));
                var user = users.loadUserByUsername(claims.getSubject());
                String authority = Rol.valueOf(claims.get("role", String.class)).authority();
                if (user.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals(authority))) {
                    throw new BadCredentialsException("Token inválido");
                }
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new UsernamePasswordAuthenticationToken(
                        user, null, user.getAuthorities()));
                SecurityContextHolder.setContext(context);
            } catch (JwtException | IllegalArgumentException | AuthenticationException ex) {
                SecurityContextHolder.clearContext();
                errors.commence(request, response, new BadCredentialsException("Token inválido"));
                return;
            } catch (DataAccessException ex) {
                SecurityContextHolder.clearContext();
                errors.write(response, 500, JSend.error());
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
