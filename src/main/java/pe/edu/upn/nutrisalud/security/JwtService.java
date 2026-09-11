package pe.edu.upn.nutrisalud.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.edu.upn.nutrisalud.entity.Rol;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;
    private final long expirationSeconds;
    private final Clock clock;
    private final JwtParser parser;

    public JwtService(@Value("${security.jwt.secret}") String secret,
                      @Value("${security.jwt.expiration-seconds}") long expirationSeconds, Clock clock) {
        try {
            key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("JWT_SECRET debe ser Base64 de al menos 32 bytes aleatorios");
        }
        if (expirationSeconds < 1 || expirationSeconds > 86400) {
            throw new IllegalArgumentException("JWT_EXPIRATION_SECONDS debe estar entre 1 y 86400");
        }
        this.expirationSeconds = expirationSeconds;
        this.clock = clock;
        parser = Jwts.parser().verifyWith(key).requireIssuer("nutrisalud")
                .clock(() -> Date.from(clock.instant()))
                .sig().clear().add(Jwts.SIG.HS256).and().build();
    }

    public String generar(String username, Rol role) {
        Instant now = clock.instant();
        return Jwts.builder().issuer("nutrisalud").subject(username).claim("role", role.name())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(expirationSeconds)))
                .signWith(key, Jwts.SIG.HS256).compact();
    }

    public Claims validar(String token) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        if (claims.getSubject() == null || claims.getSubject().isBlank()
                || claims.getIssuedAt() == null || claims.getExpiration() == null
                || claims.getIssuedAt().after(Date.from(clock.instant()))
                || !claims.getExpiration().after(Date.from(clock.instant()))
                || !claims.getExpiration().after(claims.getIssuedAt())) {
            throw new JwtException("Token inválido");
        }
        try {
            Rol.valueOf(claims.get("role", String.class));
        } catch (RuntimeException ex) {
            throw new JwtException("Token inválido");
        }
        return claims;
    }

    public long getExpirationSeconds() { return expirationSeconds; }
}
