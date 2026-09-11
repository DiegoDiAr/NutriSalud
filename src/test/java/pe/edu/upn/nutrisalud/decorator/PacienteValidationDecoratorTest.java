package pe.edu.upn.nutrisalud.decorator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterAll;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.exception.PacienteInvalidoException;
import pe.edu.upn.nutrisalud.service.PacienteService;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PacienteValidationDecoratorTest {

    private static final LocalDate FECHA_NACIMIENTO = LocalDate.of(2016, 8, 26);

    @Mock
    private PacienteService servicioDecorado;

    private PacienteValidationDecorator decorator;
    private static final ValidatorFactory VALIDATORS = Validation.buildDefaultValidatorFactory();

    @AfterAll
    static void cerrarValidator() { VALIDATORS.close(); }

    @BeforeEach
    void setUp() {
        decorator = new PacienteValidationDecorator(servicioDecorado, VALIDATORS.getValidator());
    }

    @Test
    void pacienteInvalidoNoLlegaAlServicioDecorado() {
        Paciente invalido = new Paciente(null, "", "", null, -1.0);

        assertThrows(PacienteInvalidoException.class, () -> decorator.registrarPaciente(invalido));
        verify(servicioDecorado, never()).registrarPaciente(invalido);
    }

    @Test
    void pacienteValidoSeDelegaAlServicioBase() {
        Paciente valido = new Paciente(null, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        Paciente guardado = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(servicioDecorado.registrarPaciente(valido)).thenReturn(guardado);

        assertSame(guardado, decorator.registrarPaciente(valido));
    }

    @Test
    void fechaNacimientoFuturaNoLlegaAlServicioDecorado() {
        Paciente invalido = new Paciente(
                null, "87654321", "Paciente Futuro", LocalDate.now().plusDays(1), 11.5);

        assertThrows(PacienteInvalidoException.class, () -> decorator.registrarPaciente(invalido));
        verify(servicioDecorado, never()).registrarPaciente(invalido);
    }

    @Test
    void busquedaPorDniSeDelegaAlServicioBase() {
        Paciente paciente = new Paciente(1L, "74859632", "Maria Lopez", FECHA_NACIMIENTO, 10.5);
        when(servicioDecorado.buscarPorDni("74859632")).thenReturn(Optional.of(paciente));

        assertEquals(Optional.of(paciente), decorator.buscarPorDni("74859632"));
    }

    @Test
    void actualizacionValidaSeDelegaAlServicioBase() {
        Paciente recibido = new Paciente(null, "74859633", "Maria Actualizada", FECHA_NACIMIENTO, 12.1);
        Paciente actualizado = new Paciente(1L, "74859633", "Maria Actualizada", FECHA_NACIMIENTO, 12.1);
        when(servicioDecorado.actualizarPaciente(1L, recibido)).thenReturn(Optional.of(actualizado));

        assertEquals(Optional.of(actualizado), decorator.actualizarPaciente(1L, recibido));
    }

    @Test
    void actualizacionConFechaFuturaNoLlegaAlServicioDecorado() {
        Paciente invalido = new Paciente(
                null, "87654321", "Paciente Futuro", LocalDate.now().plusDays(1), 11.5);

        assertThrows(PacienteInvalidoException.class, () -> decorator.actualizarPaciente(1L, invalido));
        verify(servicioDecorado, never()).actualizarPaciente(1L, invalido);
    }
}
