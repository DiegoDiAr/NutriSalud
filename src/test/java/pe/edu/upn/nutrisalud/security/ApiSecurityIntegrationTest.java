package pe.edu.upn.nutrisalud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upn.nutrisalud.entity.*;
import pe.edu.upn.nutrisalud.repository.*;

import java.time.*;
import java.util.*;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Aplicación y cadena reales; solo la frontera de persistencia está simulada.
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration",
        "security.cors.allowed-origins=http://localhost:4200",
        "security.jwt.expiration-seconds=3600"})
@AutoConfigureMockMvc
class ApiSecurityIntegrationTest {
    static final String SECRET = Encoders.BASE64.encode(Jwts.SIG.HS256.key().build().getEncoded());
    static final String PASSWORD = UUID.randomUUID().toString();
    static final Instant NOW = Instant.parse("2030-06-01T12:00:00Z");
    static final String PACIENTE = """
            {"dni":"74859632","nombre":"Maria Lopez","fechaNacimiento":"2016-08-26","hemoglobina":10.5}
            """;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.secret", () -> SECRET);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtService jwt;
    @MockitoBean PacienteRepository pacientes;
    @MockitoBean UsuarioRepository usuarios;
    @MockitoBean Clock clock;

    @BeforeEach
    void cuentas() {
        when(clock.instant()).thenReturn(NOW);
        for (Rol role : Rol.values()) {
            when(usuarios.findByUsername(role.name())).thenReturn(Optional.of(
                    new Usuario(role.name(), encoder.encode(PASSWORD), role)));
        }
    }

    String login(Rol role) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("username", role.name(), "password", PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.type").value("Bearer"))
                .andExpect(jsonPath("$.data.role").value(role.name()))
                .andExpect(jsonPath("$.data.expiresIn").value(3600))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).path("data").path("token").asText();
    }

    Paciente existente() {
        return new Paciente(1L, "74859632", "Maria Lopez", LocalDate.of(2016, 8, 26), 10.5);
    }

    @ParameterizedTest
    @EnumSource(Rol.class)
    void ambosRolesSeAutenticanYConsultanMe(Rol role) throws Exception {
        String token = login(role);
        var claims = jwt.validar(token);
        assertEquals(role.name(), claims.getSubject());
        assertEquals(role.name(), claims.get("role"));
        assertEquals(Date.from(NOW), claims.getIssuedAt());
        assertEquals(Date.from(NOW.plusSeconds(3600)), claims.getExpiration());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.username").value(role.name()))
                .andExpect(jsonPath("$.data.role").value(role.name()))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PERSONAL_SALUD", "no-existe"})
    void credencialesIncorrectasDevuelven401Generico(String username) throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("username", username, "password", "incorrecta"))))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.data.message").value("Credenciales incorrectas"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/pacientes", "/api/pacientes/1", "/api/pacientes/dni/74859632",
            "/api/pacientes/buscar?nombre=Maria", "/api/pacientes/hemoglobina-menor-a?valor=12", "/api/auth/me"})
    void sinTokenNingunaConsultaEstaAbierta(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.data.message").value("Autenticación requerida"));
        verifyNoInteractions(pacientes);
    }

    @ParameterizedTest
    @CsvSource({"POST,/api/pacientes", "PUT,/api/pacientes/1", "DELETE,/api/pacientes/1",
            "GET,/api/pacientes", "GET,/api/pacientes/1", "GET,/api/pacientes/dni/74859632",
            "GET,/api/pacientes/buscar?nombre=Maria", "GET,/api/pacientes/hemoglobina-menor-a?valor=12"})
    void ciudadanoNoAccedeNiModificaClinica(String method, String path) throws Exception {
        String token = login(Rol.CIUDADANO);
        mvc.perform(request(HttpMethod.valueOf(method), path).header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(PACIENTE))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.data.message").value("No tiene permisos para realizar esta operación"));
        verifyNoInteractions(pacientes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bearer token-invalido", "Bearer ", "Basic abc", "Bearer a.b.c"})
    void tokenInvalidoDevuelve401SinDetalles(String headerValue) throws Exception {
        mvc.perform(get("/api/pacientes").header("Authorization", headerValue))
                .andExpect(status().isUnauthorized())
                .andExpect(content().json("""
                        {"status":"fail","data":{"message":"Autenticación requerida"}}
                        """));
        verifyNoInteractions(pacientes);
    }

    @Test
    void jwtExpiraExactamenteAlCumplirSuDuracion() throws Exception {
        String token = login(Rol.PERSONAL_SALUD);
        when(clock.instant()).thenReturn(NOW.plusSeconds(3600));
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value("fail"));
        verifyNoInteractions(pacientes);
    }

    @Test
    void usuarioEliminadoNoPuedeReutilizarToken() throws Exception {
        String token = login(Rol.PERSONAL_SALUD);
        when(usuarios.findByUsername("PERSONAL_SALUD")).thenReturn(Optional.empty());
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cambioDeRolInvalidaTokenAnterior() throws Exception {
        String token = login(Rol.PERSONAL_SALUD);
        when(usuarios.findByUsername("PERSONAL_SALUD")).thenReturn(Optional.of(
                new Usuario("PERSONAL_SALUD", encoder.encode(PASSWORD), Rol.CIUDADANO)));
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crudConLoginRealConservaFactoryValidacionYJSend() throws Exception {
        String token = login(Rol.PERSONAL_SALUD);
        Paciente paciente = existente();
        when(pacientes.save(any())).thenAnswer(invocation -> {
            Paciente saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        mvc.perform(post("/api/pacientes").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(PACIENTE))
                .andExpect(status().isCreated()).andExpect(header().string("Location", "/api/pacientes/1"))
                .andExpect(jsonPath("$.status").value("success")).andExpect(jsonPath("$.data.id").value(1));
        when(pacientes.findById(1L)).thenReturn(Optional.of(paciente));
        mvc.perform(get("/api/pacientes/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.dni").value("74859632"));
        mvc.perform(put("/api/pacientes/1").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(PACIENTE.replace("Maria Lopez", " Maria Actualizada ")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.nombre").value("Maria Actualizada"));
        when(pacientes.existsById(1L)).thenReturn(true);
        mvc.perform(delete("/api/pacientes/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.data.message").value("Paciente eliminado"));
        verify(pacientes).deleteById(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT"})
    void validRechazaCamposAntesDePersistir(String method) throws Exception {
        String token = login(Rol.PERSONAL_SALUD);
        mvc.perform(request(HttpMethod.valueOf(method), method.equals("POST") ? "/api/pacientes" : "/api/pacientes/1")
                        .header("Authorization", "Bearer " + token).contentType("application/json")
                        .content("""
                                {"dni":"","nombre":"","fechaNacimiento":"2999-01-01","hemoglobina":-1}
                                """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.data.dni").exists()).andExpect(jsonPath("$.data.nombre").exists())
                .andExpect(jsonPath("$.data.fechaNacimiento").exists()).andExpect(jsonPath("$.data.hemoglobina").exists());
        verifyNoInteractions(pacientes);
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PUT", "DELETE"})
    void pacienteInexistenteUsa404JSend(String method) throws Exception {
        String token = login(Rol.PERSONAL_SALUD);
        mvc.perform(request(HttpMethod.valueOf(method), "/api/pacientes/999999")
                        .header("Authorization", "Bearer " + token).contentType("application/json").content(PACIENTE))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.data.message").value("Paciente no encontrado"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT"})
    void dniDuplicadoUsa409JSend(String method) throws Exception {
        when(pacientes.findByDni("74859632")).thenReturn(Optional.of(existente()));
        when(pacientes.findById(2L)).thenReturn(Optional.of(
                new Paciente(2L, "74859633", "Otro", LocalDate.of(2015, 1, 1), 11.0)));
        mvc.perform(request(HttpMethod.valueOf(method), method.equals("POST") ? "/api/pacientes" : "/api/pacientes/2")
                        .header("Authorization", "Bearer " + login(Rol.PERSONAL_SALUD))
                        .contentType("application/json").content(PACIENTE))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.data.message").value("Ya existe un paciente con ese DNI"));
        verify(pacientes, never()).save(any());
    }

    @Test
    void conflictoConcurrenteNoExponeSql() throws Exception {
        when(pacientes.save(any())).thenThrow(new DataIntegrityViolationException("SQL secreto"));
        mvc.perform(post("/api/pacientes").header("Authorization", "Bearer " + login(Rol.PERSONAL_SALUD))
                        .contentType("application/json").content(PACIENTE))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("SQL"))));
    }

    @Test
    void errorInesperadoUsa500SinFiltrarDetalles() throws Exception {
        when(pacientes.findAll()).thenThrow(new IllegalStateException("SQL ruta interna secreta"));
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer " + login(Rol.PERSONAL_SALUD)))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("{\"status\":\"error\",\"message\":\"Ocurrió un error interno\"}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/pacientes/no-numero", "/api/pacientes/buscar",
            "/api/pacientes/hemoglobina-menor-a?valor=no-numero"})
    void parametrosIncorrectosUsan400(String path) throws Exception {
        mvc.perform(get(path).header("Authorization", "Bearer " + login(Rol.PERSONAL_SALUD)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value("fail"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{\"fechaNacimiento\":\"no-fecha\"}"})
    void jsonIncorrectoUsa400(String body) throws Exception {
        mvc.perform(post("/api/pacientes").header("Authorization", "Bearer " + login(Rol.PERSONAL_SALUD))
                        .contentType("application/json").content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value("fail"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST", "PUT", "DELETE", "OPTIONS"})
    void corsAceptaPreflightAngularSinToken(String method) throws Exception {
        mvc.perform(options("/api/pacientes").header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", method)
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
                .andExpect(header().string("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    void corsRechazaOrigenAjenoConJSend() throws Exception {
        mvc.perform(options("/api/pacientes").header("Origin", "https://otro.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void corsPermiteLeer401DesdeAngular() throws Exception {
        mvc.perform(get("/api/pacientes").header("Origin", "http://localhost:4200"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value("fail"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void errorDePersistenciaEnLoginEs500YNoCredencialesIncorrectas() throws Exception {
        when(usuarios.findByUsername("PERSONAL_SALUD"))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("SQL privado"));
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("username", "PERSONAL_SALUD", "password", PASSWORD))))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("{\"status\":\"error\",\"message\":\"Ocurrió un error interno\"}"));
    }

    @Test
    void errorDePersistenciaEnFiltroJwtUsaJSendError() throws Exception {
        String token = login(Rol.PERSONAL_SALUD);
        when(usuarios.findByUsername("PERSONAL_SALUD"))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("SQL privado"));
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("{\"status\":\"error\",\"message\":\"Ocurrió un error interno\"}"));
    }

    @ParameterizedTest
    @CsvSource({
            "POST,/api/pacientes/1,application/json,application/json,405",
            "POST,/api/pacientes,text/plain,application/json,415",
            "GET,/api/pacientes,application/json,application/xml,406"
    })
    void erroresDeProtocoloConservanHttpYJSend(String method, String path, String type,
                                             String accept, int statusCode) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)
                        .header("Authorization", "Bearer " + login(Rol.PERSONAL_SALUD))
                        .contentType(type).accept(accept).content(PACIENTE))
                .andExpect(status().is(statusCode))
                .andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.data.message").exists());
    }

    @Test
    void loginNoCreaSesionYLaSiguientePeticionRequiereBearer() throws Exception {
        login(Rol.PERSONAL_SALUD);
        var result = mvc.perform(get("/api/pacientes"))
                .andExpect(status().isUnauthorized()).andReturn();
        assertNull(result.getRequest().getSession(false));
    }
}
