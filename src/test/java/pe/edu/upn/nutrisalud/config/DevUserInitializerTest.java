package pe.edu.upn.nutrisalud.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.edu.upn.nutrisalud.entity.*;
import pe.edu.upn.nutrisalud.repository.UsuarioRepository;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DevUserInitializerTest {
    private final UsuarioRepository users = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final MockEnvironment env = new MockEnvironment();

    @Test
    void creaAmbosRolesGuardandoSoloHashesBcrypt() throws Exception {
        String password = UUID.randomUUID().toString();
        env.setProperty("NUTRISALUD_SALUD_PASSWORD", password);
        env.setProperty("NUTRISALUD_CIUDADANO_PASSWORD", password);
        new DevUserInitializer(users, encoder, env).run(new DefaultApplicationArguments());
        var captor = ArgumentCaptor.forClass(Usuario.class);
        verify(users, times(2)).save(captor.capture());
        assertEquals(List.of(Rol.PERSONAL_SALUD, Rol.CIUDADANO),
                captor.getAllValues().stream().map(Usuario::getRole).toList());
        for (Usuario user : captor.getAllValues()) {
            assertNotEquals(password, user.getPasswordHash());
            assertTrue(encoder.matches(password, user.getPasswordHash()));
            String json = new ObjectMapper().writeValueAsString(user);
            assertFalse(json.contains("password"));
            assertFalse(json.contains(user.getPasswordHash()));
        }
    }

    @Test
    void noReemplazaUsuariosExistentesNiSusClaves() {
        when(users.findByUsername(anyString())).thenReturn(Optional.of(
                new Usuario("existente", "hash-no-usado", Rol.CIUDADANO)));
        new DevUserInitializer(users, encoder, env).run(new DefaultApplicationArguments());
        verify(users, never()).save(any());
    }

    @Test
    void sinPasswordNoCreaCuenta() {
        assertThrows(IllegalArgumentException.class, () ->
                new DevUserInitializer(users, encoder, env).run(new DefaultApplicationArguments()));
        verify(users, never()).save(any());
    }

    @Test
    void claveDebilNoCreaCuenta() {
        env.setProperty("NUTRISALUD_SALUD_PASSWORD", "corta");
        assertThrows(IllegalArgumentException.class, () ->
                new DevUserInitializer(users, encoder, env).run(new DefaultApplicationArguments()));
        verify(users, never()).save(any());
    }
}
