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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
}
