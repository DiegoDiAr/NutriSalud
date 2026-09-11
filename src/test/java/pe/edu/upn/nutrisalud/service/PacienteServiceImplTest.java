package pe.edu.upn.nutrisalud.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.exception.DniDuplicadoException;
import pe.edu.upn.nutrisalud.factory.PacienteFactory;
import pe.edu.upn.nutrisalud.repository.PacienteRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PacienteServiceImplTest {

    private static final LocalDate FECHA_NACIMIENTO = LocalDate.of(2016, 8, 26);

    @Mock
    private PacienteRepository pacienteRepository;

    @Mock
    private PacienteFactory pacienteFactory;

    @InjectMocks
    private PacienteServiceImpl pacienteService;

    @Test
    void registrarPacienteUsaFactoryYRepository() {
        Paciente recibido = new Paciente(null, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        Paciente construido = new Paciente(null, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        Paciente guardado = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteFactory.crearPaciente("74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5))
                .thenReturn(construido);
        when(pacienteRepository.findByDni("74859632")).thenReturn(Optional.empty());
        when(pacienteRepository.save(construido)).thenReturn(guardado);

        Paciente resultado = pacienteService.registrarPaciente(recibido);

        assertSame(guardado, resultado);
        verify(pacienteRepository).save(construido);
    }

    @Test
    void registrarPacienteRechazaDniDuplicado() {
        Paciente recibido = new Paciente(null, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        Paciente construido = new Paciente(null, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteFactory.crearPaciente("74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5))
                .thenReturn(construido);
        when(pacienteRepository.findByDni("74859632")).thenReturn(Optional.of(construido));

        assertThrows(DniDuplicadoException.class, () -> pacienteService.registrarPaciente(recibido));
        verify(pacienteRepository, never()).save(construido);
    }

    @Test
    void listarPacientesDelegaEnRepository() {
        List<Paciente> pacientes = List.of(
                new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5));
        when(pacienteRepository.findAll()).thenReturn(pacientes);

        assertSame(pacientes, pacienteService.listarPacientes());
    }

    @Test
    void buscarPorDniUsaConsultaDerivada() {
        Paciente paciente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteRepository.findByDni("74859632")).thenReturn(Optional.of(paciente));

        Optional<Paciente> resultado = pacienteService.buscarPorDni("74859632");

        assertEquals(Optional.of(paciente), resultado);
        verify(pacienteRepository).findByDni("74859632");
    }

    @Test
    void buscarPorIdDevuelvePacienteExistente() {
        Paciente paciente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));

        assertEquals(Optional.of(paciente), pacienteService.buscarPorId(1L));
        verify(pacienteRepository).findById(1L);
    }

    @Test
    void buscarPorIdDevuelveVacioCuandoNoExiste() {
        when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(pacienteService.buscarPorId(99L).isEmpty());
    }

    @Test
    void actualizarPacienteExistenteMantieneIdYUsaFactory() {
        Paciente existente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        Paciente recibido = new Paciente(999L, " 74859633 ", " Maria Actualizada ", FECHA_NACIMIENTO, 12.1);
        Paciente normalizado = new Paciente(null, "74859633", "Maria Actualizada", FECHA_NACIMIENTO, 12.1);
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(pacienteFactory.crearPaciente(" 74859633 ", " Maria Actualizada ", FECHA_NACIMIENTO, 12.1))
                .thenReturn(normalizado);
        when(pacienteRepository.findByDni("74859633")).thenReturn(Optional.empty());
        when(pacienteRepository.save(existente)).thenReturn(existente);

        Optional<Paciente> resultado = pacienteService.actualizarPaciente(1L, recibido);

        assertTrue(resultado.isPresent());
        assertEquals(1L, resultado.orElseThrow().getId());
        assertEquals("74859633", resultado.orElseThrow().getDni());
        assertEquals("Maria Actualizada", resultado.orElseThrow().getNombre());
        verify(pacienteRepository).save(existente);
    }

    @Test
    void actualizarPacienteInexistenteNoGuardaNiCreaRegistro() {
        Paciente recibido = new Paciente(null, "74859633", "Maria Actualizada", FECHA_NACIMIENTO, 12.1);
        when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertTrue(pacienteService.actualizarPaciente(99L, recibido).isEmpty());
        verify(pacienteFactory, never()).crearPaciente(any(), any(), any(), any());
        verify(pacienteRepository).findById(99L);
        verifyNoMoreInteractions(pacienteRepository);
    }

    @Test
    void actualizarPacienteRechazaDniDeOtroRegistro() {
        Paciente existente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        Paciente recibido = new Paciente(null, "87654321", "Maria Actualizada", FECHA_NACIMIENTO, 12.1);
        Paciente normalizado = new Paciente(null, "87654321", "Maria Actualizada", FECHA_NACIMIENTO, 12.1);
        Paciente otroPaciente = new Paciente(2L, "87654321", "Otro Paciente", FECHA_NACIMIENTO, 11.0);
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(pacienteFactory.crearPaciente("87654321", "Maria Actualizada", FECHA_NACIMIENTO, 12.1))
                .thenReturn(normalizado);
        when(pacienteRepository.findByDni("87654321")).thenReturn(Optional.of(otroPaciente));

        assertThrows(DniDuplicadoException.class, () -> pacienteService.actualizarPaciente(1L, recibido));
        verify(pacienteRepository).findById(1L);
        verify(pacienteRepository).findByDni("87654321");
        verifyNoMoreInteractions(pacienteRepository);
    }

    @Test
    void eliminarPacienteExistenteUsaExistsByIdYDeleteById() {
        when(pacienteRepository.existsById(1L)).thenReturn(true);

        assertTrue(pacienteService.eliminarPaciente(1L));
        verify(pacienteRepository).deleteById(1L);
    }

    @Test
    void eliminarPacienteInexistenteNoEjecutaDeleteById() {
        when(pacienteRepository.existsById(99L)).thenReturn(false);

        assertFalse(pacienteService.eliminarPaciente(99L));
        verify(pacienteRepository, never()).deleteById(99L);
    }

    @Test
    void buscarPorNombreUsaConsultaJpqlConTextoNormalizado() {
        List<Paciente> pacientes = List.of(
                new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5));
        when(pacienteRepository.buscarPorNombre("Maria")).thenReturn(pacientes);

        assertSame(pacientes, pacienteService.buscarPorNombre("  Maria  "));
        verify(pacienteRepository).buscarPorNombre("Maria");
    }

    @Test
    void buscarPorHemoglobinaUsaNamedQueryDelRepository() {
        List<Paciente> pacientes = List.of(
                new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5));
        when(pacienteRepository.buscarPorHemoglobinaMenorA(12.0)).thenReturn(pacientes);

        assertSame(pacientes, pacienteService.buscarPorHemoglobinaMenorA(12.0));
        verify(pacienteRepository).buscarPorHemoglobinaMenorA(12.0);
    }
}
