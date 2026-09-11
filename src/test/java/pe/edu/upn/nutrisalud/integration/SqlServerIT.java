package pe.edu.upn.nutrisalud.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upn.nutrisalud.entity.*;
import pe.edu.upn.nutrisalud.repository.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.*;
import javax.sql.DataSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Se ejecuta con -Psqlserver-it. Toda escritura de datos se revierte al finalizar cada prueba.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("sqlserver-test")
class SqlServerIT {
    private static final String SECRET = Encoders.BASE64.encode(Jwts.SIG.HS256.key().build().getEncoded());

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.secret", () -> SECRET);
        registry.add("security.bootstrap.enabled", () -> "false");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UsuarioRepository users;
    @Autowired PacienteRepository pacientes;
    @Autowired PasswordEncoder encoder;
    @Autowired EntityManager entityManager;
    @Autowired DataSource dataSource;

    String login(Rol role) throws Exception {
        String username = "test-" + UUID.randomUUID();
        String password = UUID.randomUUID().toString();
        users.saveAndFlush(new Usuario(username, encoder.encode(password), role));
        entityManager.clear();
        String hash = users.findByUsername(username).orElseThrow().getPasswordHash();
        assertNotEquals(password, hash);
        assertTrue(encoder.matches(password, hash));
        String result = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value(role.name()))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(result).path("data").path("token").asText();
    }

    @Test
    void crudYConsultasPreviasFuncionanEnSqlServer() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            assertEquals("Microsoft SQL Server", connection.getMetaData().getDatabaseProductName());
        }
        String token = login(Rol.PERSONAL_SALUD);
        String dni = "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 19);
        String nombre = "Prueba " + UUID.randomUUID();
        var body = new Paciente(null, dni, nombre, LocalDate.of(2016, 8, 26), 10.5);
        String result = mvc.perform(post("/api/pacientes").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(mapper.writeValueAsString(body)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("success"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(result).path("data").path("id").asLong();
        pacientes.flush();
        entityManager.clear();
        assertEquals(dni, pacientes.findById(id).orElseThrow().getDni());
        mvc.perform(get("/api/pacientes/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.dni").value(dni));
        mvc.perform(get("/api/pacientes/dni/" + dni).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
        mvc.perform(get("/api/pacientes/buscar").param("nombre", nombre.toLowerCase())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(id));
        assertTrue(pacientes.buscarPorHemoglobinaMenorA(11.0).stream().anyMatch(p -> p.getId() == id));
        assertFalse(pacientes.buscarPorHemoglobinaMenorA(10.0).stream().anyMatch(p -> p.getId() == id));
        body.setHemoglobina(12.5);
        mvc.perform(put("/api/pacientes/" + id).header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(mapper.writeValueAsString(body)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.hemoglobina").value(12.5));
        pacientes.flush();
        entityManager.clear();
        assertEquals(12.5, pacientes.findById(id).orElseThrow().getHemoglobina());
        mvc.perform(post("/api/pacientes").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content(mapper.writeValueAsString(body)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value("fail"));
        mvc.perform(delete("/api/pacientes/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success"));
        pacientes.flush();
        entityManager.clear();
        assertFalse(pacientes.existsById(id));
        mvc.perform(get("/api/pacientes/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value("fail"));
    }

    @Test
    void ciudadanoPersistidoSeAutenticaPeroNoConsultaPacientes() throws Exception {
        String token = login(Rol.CIUDADANO);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("CIUDADANO"));
        mvc.perform(get("/api/pacientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value("fail"));
    }
}
