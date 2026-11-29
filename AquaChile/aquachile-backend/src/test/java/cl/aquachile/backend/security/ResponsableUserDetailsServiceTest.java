package cl.aquachile.backend.security;

import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.Rol;
import cl.aquachile.backend.repository.ResponsableRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResponsableUserDetailsServiceTest {

    @Test
    void cargaUsuarioConRolPasswordYEstado() {
        ResponsableRepository repository = mock(ResponsableRepository.class);
        Responsable responsable = new Responsable();
        responsable.setCorreo("analista@prueba.cl");
        responsable.setPasswordHash("hash");
        responsable.setActivo(false);
        Rol rol = new Rol();
        rol.setNombre("ANALISTA");
        responsable.setRol(rol);
        when(repository.findByCorreoIgnoreCase("analista@prueba.cl"))
                .thenReturn(Optional.of(responsable));

        var user = new ResponsableUserDetailsService(repository).loadUserByUsername("analista@prueba.cl");

        assertEquals("analista@prueba.cl", user.getUsername());
        assertEquals("hash", user.getPassword());
        assertFalse(user.isEnabled());
        assertTrue(user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ANALISTA")));
    }

    @Test
    void usuarioNoEncontradoLanzaErrorDeAutenticacion() {
        ResponsableRepository repository = mock(ResponsableRepository.class);
        when(repository.findByCorreoIgnoreCase("nadie@prueba.cl")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class,
                () -> new ResponsableUserDetailsService(repository).loadUserByUsername("nadie@prueba.cl"));
    }
}
