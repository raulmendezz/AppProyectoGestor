package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.exception.ReglaNegocioException;
import com.example.api_bloqueoDias.model.Profesor;
import com.example.api_bloqueoDias.model.Rol;
import com.example.api_bloqueoDias.model.Usuario;
import com.example.api_bloqueoDias.repository.FichajeRepository;
import com.example.api_bloqueoDias.repository.ProfesorRepository;
import com.example.api_bloqueoDias.repository.UsuarioRepository;
import com.example.api_bloqueoDias.service.FichajeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FichajeConcurrenciaTest {
    @Autowired FichajeService service;
    @Autowired FichajeRepository fichajes;
    @Autowired ProfesorRepository profesores;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    Long idProfesor;
    Long idUsuario;
    static final String USERNAME = "fichaje_concurrente_ficticio";

    @BeforeEach
    void prepararDatosConfirmadosParaAmbasPeticiones() {
        Profesor p = new Profesor();
        p.setNombre("Profesor"); p.setApellidos("Concurrencia ficticia"); p.setDni("FICHAJE-CONC");
        p.setCp("00000"); p.setLocalidad("Localidad ficticia"); p.setTelefono("000000000");
        p.setDireccion("Direccion ficticia"); p.setCuerpo("Prueba");
        p.setEspecialidad("Prueba"); p.setDepartamento("Prueba");
        p = profesores.saveAndFlush(p);
        idProfesor = p.getIdProfesor();
        Usuario u = new Usuario();
        u.setUsername(USERNAME); u.setPassword(encoder.encode("clave_ficticia"));
        u.setRol(Rol.PROFESOR); u.setProfesor(p);
        idUsuario = usuarios.saveAndFlush(u).getIdUsuario();
    }

    @AfterEach
    void borrarSoloLosDatosDeEstaPrueba() {
        if (idProfesor != null) {
            fichajes.deleteAll(fichajes.findAll().stream()
                    .filter(f -> idProfesor.equals(f.getProfesor().getIdProfesor())).toList());
        }
        if (idUsuario != null) usuarios.deleteById(idUsuario);
        if (idProfesor != null) profesores.deleteById(idProfesor);
    }

    @Test
    void dosEntradasSimultaneasDejanUnSoloFichajeAbierto() throws Exception {
        assertThat(dosPeticiones(() -> service.entrar(USERNAME))).containsExactlyInAnyOrder(true, false);
        assertThat(fichajes.findAll().stream()
                .filter(f -> idProfesor.equals(f.getProfesor().getIdProfesor()))).hasSize(1);
        assertThat(fichajes.findByProfesorIdProfesorAndSalidaIsNull(idProfesor)).isPresent();
    }

    @Test
    void dosSalidasSimultaneasCierranUnaSolaVez() throws Exception {
        var entrada = service.entrar(USERNAME);
        assertThat(dosPeticiones(() -> service.salir(USERNAME))).containsExactlyInAnyOrder(true, false);
        assertThat(fichajes.findById(entrada.idFichaje()).orElseThrow().getSalida()).isNotNull();
        assertThat(fichajes.findByProfesorIdProfesorAndSalidaIsNull(idProfesor)).isEmpty();
    }

    private List<Boolean> dosPeticiones(Callable<?> operacion) throws Exception {
        var preparados = new CountDownLatch(2);
        var salida = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        Callable<Boolean> peticion = () -> {
            preparados.countDown();
            if (!salida.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("No se liberó la petición.");
            try {
                operacion.call();
                return true;
            } catch (ReglaNegocioException esperado) {
                return false;
            }
        };
        try {
            var primera = executor.submit(peticion);
            var segunda = executor.submit(peticion);
            assertThat(preparados.await(5, TimeUnit.SECONDS)).isTrue();
            salida.countDown();
            return List.of(primera.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS));
        } finally {
            salida.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
