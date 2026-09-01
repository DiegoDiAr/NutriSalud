package pe.edu.upn.nutrisalud.controller;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.exception.PacienteInvalidoException;
import pe.edu.upn.nutrisalud.service.PacienteService;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PacienteController.class)
@AutoConfigureMockMvc
class PacienteControllerIntegrationTest {

    private static final LocalDate FECHA_NACIMIENTO = LocalDate.of(2016, 8, 26);

    private static final String PACIENTE_VALIDO = """
            {
              "dni": "74859632",
              "nombre": "Maria Lopez",
              "fechaNacimiento": "2016-08-26",
              "hemoglobina": 10.5
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PacienteService pacienteService;

    @Test
    void getPacientesDevuelve200YListaVacia() throws Exception {
        when(pacienteService.listarPacientes()).thenReturn(List.of());

        mockMvc.perform(get("/api/pacientes"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void postPacienteValidoDevuelve201() throws Exception {
        Paciente pacienteCreado = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteService.registrarPaciente(any(Paciente.class))).thenReturn(pacienteCreado);

        mockMvc.perform(post("/api/pacientes")
                        .contentType("application/json")
                        .content(PACIENTE_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.dni").value("74859632"))
                .andExpect(jsonPath("$.nombre").value("Maria Lopez"))
                .andExpect(jsonPath("$.fechaNacimiento").value("2016-08-26"))
                .andExpect(jsonPath("$.edad").value(
                        Period.between(FECHA_NACIMIENTO, LocalDate.now()).getYears()))
                .andExpect(jsonPath("$.hemoglobina").value(10.5));
    }

    @Test
    void getDespuesDePostDevuelvePacienteRegistrado() throws Exception {
        Paciente pacienteCreado = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteService.registrarPaciente(any(Paciente.class))).thenReturn(pacienteCreado);
        when(pacienteService.listarPacientes()).thenReturn(List.of(pacienteCreado));

        mockMvc.perform(post("/api/pacientes")
                        .contentType("application/json")
                        .content(PACIENTE_VALIDO))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].dni").value("74859632"))
                .andExpect(jsonPath("$[0].nombre").value("Maria Lopez"));
    }

    @Test
    void postPacienteInvalidoDevuelve400() throws Exception {
        String pacienteInvalido = """
                {
                  "dni": "",
                  "nombre": "",
                  "hemoglobina": -5
                }
                """;

        when(pacienteService.registrarPaciente(any(Paciente.class)))
                .thenThrow(new PacienteInvalidoException("Datos del paciente no válidos"));

        mockMvc.perform(post("/api/pacientes")
                        .contentType("application/json")
                        .content(pacienteInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Datos del paciente no válidos"));
    }

    @Test
    void postFechaNacimientoFuturaDevuelve400() throws Exception {
        String pacienteConFechaFutura = """
                {
                  "dni": "87654321",
                  "nombre": "Paciente Futuro",
                  "fechaNacimiento": "2999-01-01",
                  "hemoglobina": 11.5
                }
                """;

        when(pacienteService.registrarPaciente(any(Paciente.class)))
                .thenThrow(new PacienteInvalidoException("Datos del paciente no válidos"));

        mockMvc.perform(post("/api/pacientes")
                        .contentType("application/json")
                        .content(pacienteConFechaFutura))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Datos del paciente no válidos"));
    }

    @Test
    void getPorDniDevuelve200CuandoExiste() throws Exception {
        Paciente paciente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteService.buscarPorDni("74859632")).thenReturn(Optional.of(paciente));

        mockMvc.perform(get("/api/pacientes/dni/74859632"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dni").value("74859632"))
                .andExpect(jsonPath("$.nombre").value("Maria Lopez"));
    }

    @Test
    void getPorDniDevuelve404CuandoNoExiste() throws Exception {
        when(pacienteService.buscarPorDni("00000000")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/pacientes/dni/00000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getPorIdDevuelve200CuandoExiste() throws Exception {
        Paciente paciente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteService.buscarPorId(1L)).thenReturn(Optional.of(paciente));

        mockMvc.perform(get("/api/pacientes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.dni").value("74859632"));
    }

    @Test
    void getPorIdDevuelve404CuandoNoExiste() throws Exception {
        when(pacienteService.buscarPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/pacientes/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void putPacienteExistenteDevuelve200YConservaIdDeRuta() throws Exception {
        Paciente actualizado = new Paciente(1L, "74859633", "Maria Actualizada", FECHA_NACIMIENTO, 12.1);
        when(pacienteService.actualizarPaciente(org.mockito.ArgumentMatchers.eq(1L), any(Paciente.class)))
                .thenReturn(Optional.of(actualizado));

        mockMvc.perform(put("/api/pacientes/1")
                        .contentType("application/json")
                        .content("""
                                {
                                  "id": 999,
                                  "dni": "74859633",
                                  "nombre": "Maria Actualizada",
                                  "fechaNacimiento": "2016-08-26",
                                  "hemoglobina": 12.1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Maria Actualizada"));
    }

    @Test
    void putPacienteInexistenteDevuelve404() throws Exception {
        when(pacienteService.actualizarPaciente(org.mockito.ArgumentMatchers.eq(99L), any(Paciente.class)))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/pacientes/99")
                        .contentType("application/json")
                        .content(PACIENTE_VALIDO))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletePacienteExistenteDevuelve204() throws Exception {
        when(pacienteService.eliminarPaciente(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/pacientes/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deletePacienteInexistenteDevuelve404() throws Exception {
        when(pacienteService.eliminarPaciente(99L)).thenReturn(false);

        mockMvc.perform(delete("/api/pacientes/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void buscarPorNombreDevuelveResultadoDeConsultaJpql() throws Exception {
        Paciente paciente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteService.buscarPorNombre("Maria")).thenReturn(List.of(paciente));

        mockMvc.perform(get("/api/pacientes/buscar").param("nombre", "Maria"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Maria Lopez"));
    }

    @Test
    void buscarPorHemoglobinaDevuelveResultadoDeNamedQuery() throws Exception {
        Paciente paciente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteService.buscarPorHemoglobinaMenorA(12.0)).thenReturn(List.of(paciente));

        mockMvc.perform(get("/api/pacientes/hemoglobina-menor-a").param("valor", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hemoglobina").value(10.5));
    }
}
