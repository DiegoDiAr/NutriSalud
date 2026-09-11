package pe.edu.upn.nutrisalud.security;

import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import pe.edu.upn.nutrisalud.entity.Rol;
import javax.crypto.SecretKey;
import java.time.*;
import java.util.Date;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private final SecretKey key = Jwts.SIG.HS256.key().build();
    private final String secret = Encoders.BASE64.encode(key.getEncoded());
    private final Instant now = Instant.parse("2030-06-01T12:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final JwtService jwt = new JwtService(secret, 3600, clock);

    JwtBuilder claims() {
        return Jwts.builder().issuer("nutrisalud").subject("salud")
                .claim("role", "PERSONAL_SALUD")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(3600)));
    }

    @Test
    void firmaDistintaSeRechaza() {
        String token = claims().signWith(Jwts.SIG.HS256.key().build()).compact();
        assertThrows(JwtException.class, () -> jwt.validar(token));
    }

    @Test
    void tokenSinFirmaSeRechaza() {
        assertThrows(JwtException.class, () -> jwt.validar(claims().compact()));
    }

    @Test
    void otroAlgoritmoSeRechazaAunqueLaClaveSeaCompartida() {
        SecretKey longKey = Jwts.SIG.HS512.key().build();
        JwtService service = new JwtService(Encoders.BASE64.encode(longKey.getEncoded()), 3600, clock);
        String token = claims().signWith(longKey, Jwts.SIG.HS512).compact();
        assertThrows(JwtException.class, () -> service.validar(token));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sub", "iat", "exp", "role", "iss"})
    void claimsObligatoriosNoPuedenFaltar(String claim) {
        String token = claims().claim(claim, null).signWith(key).compact();
        assertThrows(JwtException.class, () -> jwt.validar(token));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "ROLE_PERSONAL_SALUD", ""})
    void rolNoReconocidoSeRechaza(String role) {
        String token = claims().claim("role", role).signWith(key).compact();
        assertThrows(JwtException.class, () -> jwt.validar(token));
    }

    @Test
    void emisionFuturaSeRechaza() {
        String token = claims().issuedAt(Date.from(now.plusSeconds(60))).signWith(key).compact();
        assertThrows(JwtException.class, () -> jwt.validar(token));
    }

    @Test
    void aunEsValidoUnSegundoAntesDeExpirar() {
        String token = jwt.generar("salud", Rol.PERSONAL_SALUD);
        JwtService nearExpiry = new JwtService(secret, 3600,
                Clock.fixed(now.plusSeconds(3599), ZoneOffset.UTC));
        assertEquals("salud", nearExpiry.validar(token).getSubject());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "no es base64", "Y2xhdmU="})
    void secretoAusenteOMuyCortoImpideInicio(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> new JwtService(invalid, 3600, clock));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, 86401})
    void duracionInvalidaImpideInicio(long duration) {
        assertThrows(IllegalArgumentException.class, () -> new JwtService(secret, duration, clock));
    }
}
