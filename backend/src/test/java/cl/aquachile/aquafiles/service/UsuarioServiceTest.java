package cl.aquachile.aquafiles.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import cl.aquachile.aquafiles.entity.Rol;
import cl.aquachile.aquafiles.entity.Usuario;
import cl.aquachile.aquafiles.exception.ReglaNegocioException;
import cl.aquachile.aquafiles.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioService = new UsuarioService(usuarioRepository, new BCryptPasswordEncoder());
    }

    @Test
    void creaElUsuarioConLaClaveCifrada() {
        when(usuarioRepository.existsByUsuario("analista")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("rosa@aquachile.cl")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        Usuario usuario = usuarioService.crear(
                "  Analista ", "Rosa Martínez", " ROSA@AQUACHILE.CL ", "aqua123", Rol.ANALISTA);

        assertEquals("analista", usuario.getUsuario());
        assertEquals("rosa@aquachile.cl", usuario.getCorreo());
        assertTrue(usuario.getClave().startsWith("$2"));
        assertTrue(usuarioService.claveCorrecta(usuario, "aqua123"));
    }

    @Test
    void noCreaUsuariosRepetidos() {
        when(usuarioRepository.existsByUsuario("analista")).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> usuarioService.crear("analista", "Otra", "otra@aquachile.cl", "clave", Rol.ANALISTA));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noCreaUsuariosConCorreoRepetido() {
        when(usuarioRepository.existsByUsuario("evaluador")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("rosa@aquachile.cl")).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> usuarioService.crear(
                "evaluador", "Luis Herrera", "rosa@aquachile.cl", "clave", Rol.EVALUADOR));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noCreaUsuariosConCorreoFueraDelDominioCorporativo() {
        when(usuarioRepository.existsByUsuario("analista")).thenReturn(false);

        assertThrows(ReglaNegocioException.class, () -> usuarioService.crear(
                "analista", "Rosa Martínez", "rosa@gmail.com", "clave", Rol.ANALISTA));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void listaLosNombresDeLosEvaluadores() {
        when(usuarioRepository.findByRolAndActivoTrueOrderByNombre(Rol.EVALUADOR)).thenReturn(List.of(
                new Usuario("evaluadora", "Andrea Vidal", "andrea@aquachile.cl", "x", Rol.EVALUADOR),
                new Usuario("evaluador", "Luis Herrera", "luis@aquachile.cl", "x", Rol.EVALUADOR)));

        assertEquals(List.of("Andrea Vidal", "Luis Herrera"), usuarioService.nombresDeEvaluadores());
    }
}
