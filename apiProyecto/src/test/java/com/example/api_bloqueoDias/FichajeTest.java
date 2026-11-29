package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.dto.CambioCredencialesDto;
import com.example.api_bloqueoDias.dto.FichajeDto;
import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.exception.ReglaNegocioException;
import com.example.api_bloqueoDias.model.Fichaje;
import com.example.api_bloqueoDias.model.Profesor;
import com.example.api_bloqueoDias.model.Rol;
import com.example.api_bloqueoDias.model.Usuario;
import com.example.api_bloqueoDias.repository.FichajeRepository;
import com.example.api_bloqueoDias.repository.ProfesorRepository;
import com.example.api_bloqueoDias.repository.UsuarioRepository;
import com.example.api_bloqueoDias.service.AuthService;
import com.example.api_bloqueoDias.service.FichajeService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class FichajeTest {
    @Autowired WebApplicationContext ctx;
    @Autowired FilterChainProxy securityFilter;
    @Autowired AuthService auth;
    @Autowired FichajeService service;
    @Autowired FichajeRepository fichajes;
    @Autowired ProfesorRepository profesores;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired EntityManager entityManager;
    MockMvc mvc;
    String token;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(ctx).addFilters(securityFilter).build();
        token = bearer("user_test", "userpass_test");
    }

    @Test
    void exigeTokenEnTodasLasOperaciones() throws Exception {
        mvc.perform(get("/api/fichajes/actual")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/fichajes/entrada")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/fichajes/salida")).andExpect(status().isUnauthorized());
    }

    @Test
    void administradorNoFichaNiConsultaFichajesDeOtros() throws Exception {
        String admin = bearer("admin_test", "admin_pass_test");
        mvc.perform(get("/api/fichajes/actual").header("Authorization", admin)).andExpect(status().isForbidden());
        mvc.perform(post("/api/fichajes/entrada").header("Authorization", admin)).andExpect(status().isForbidden());
        mvc.perform(post("/api/fichajes/salida").header("Authorization", admin)).andExpect(status().isForbidden());
    }

    @Test
    void profesorSinEnlaceRecibeUnErrorClaro() throws Exception {
        Usuario sinProfesor = new Usuario();
        sinProfesor.setUsername("sin_profesor_ficticio");
        sinProfesor.setPassword(encoder.encode("clave_ficticia"));
        sinProfesor.setRol(Rol.PROFESOR);
        usuarios.saveAndFlush(sinProfesor);
        String sinEnlace = bearer("sin_profesor_ficticio", "clave_ficticia");
        mvc.perform(get("/api/fichajes/actual").header("Authorization", sinEnlace))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Tu usuario no tiene ningún profesor enlazado."));
        mvc.perform(post("/api/fichajes/entrada").header("Authorization", sinEnlace)).andExpect(status().isConflict());
    }

    @Test
    void estadoInicialSinFichaje() throws Exception {
        mvc.perform(get("/api/fichajes/actual").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fichado").value(false))
                .andExpect(jsonPath("$.fichaje").doesNotExist());
    }

    @Test
    void entradaGeneradaPorLaApiIgnoraIdProfesorYHoraEnviados() throws Exception {
        Instant antes = Instant.now().minusSeconds(1);
        mvc.perform(post("/api/fichajes/entrada").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idFichaje\":999999,\"idProfesor\":999999,\"entrada\":\"2099-01-01T00:00:00Z\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.idFichaje").isNumber())
                .andExpect(jsonPath("$.entrada").isString()).andExpect(jsonPath("$.salida").doesNotExist())
                .andExpect(jsonPath("$.profesor").doesNotExist());
        Fichaje abierto = abierto();
        assertThat(abierto.getIdFichaje()).isNotEqualTo(999999L);
        assertThat(abierto.getProfesor().getIdProfesor()).isEqualTo(1L);
        assertThat(abierto.getEntrada()).isBetween(antes, Instant.now().plusSeconds(1));
    }

    @Test
    void dosEntradasSeguidasSeRechazanSinDuplicar() throws Exception {
        service.entrar("user_test");
        long total = fichajes.count();
        mvc.perform(post("/api/fichajes/entrada").header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Ya tienes un fichaje abierto. Registra primero la salida."));
        assertThat(fichajes.count()).isEqualTo(total);
    }

    @Test
    void salidaSinEntradaEs409() throws Exception {
        mvc.perform(post("/api/fichajes/salida").header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("No tienes ningún fichaje abierto."));
    }

    @Test
    void salidaCierraElMismoRegistroYConservaLaEntrada() throws Exception {
        FichajeDto entrada = service.entrar("user_test");
        mvc.perform(post("/api/fichajes/salida").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idFichaje").value(entrada.idFichaje()))
                .andExpect(jsonPath("$.salida").isString());
        Fichaje cerrado = fichajes.findById(entrada.idFichaje()).orElseThrow();
        assertThat(cerrado.getEntrada()).isEqualTo(entrada.entrada());
        assertThat(cerrado.getSalida()).isAfterOrEqualTo(cerrado.getEntrada());
        mvc.perform(get("/api/fichajes/actual").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fichado").value(false));
    }

    @Test
    void repetirSalidaNoSobrescribeLaHoraAnterior() throws Exception {
        FichajeDto entrada = service.entrar("user_test");
        FichajeDto salida = service.salir("user_test");
        mvc.perform(post("/api/fichajes/salida").header("Authorization", token)).andExpect(status().isConflict());
        assertThat(fichajes.findById(entrada.idFichaje()).orElseThrow().getSalida()).isEqualTo(salida.salida());
    }

    @Test
    void permiteVariosIntervalosConservandoElHistorial() {
        long total = fichajes.count();
        FichajeDto primero = service.entrar("user_test");
        service.salir("user_test");
        FichajeDto segundo = service.entrar("user_test");
        service.salir("user_test");
        assertThat(segundo.idFichaje()).isNotEqualTo(primero.idFichaje());
        assertThat(fichajes.count()).isEqualTo(total + 2);
        assertThat(fichajes.findById(primero.idFichaje()).orElseThrow().getSalida()).isNotNull();
        assertThat(fichajes.findById(segundo.idFichaje()).orElseThrow().getSalida()).isNotNull();
    }

    @Test
    void nuevaSesionRecuperaElFichajeGuardadoEnLaBase() throws Exception {
        FichajeDto entrada = service.entrar("user_test");
        entityManager.flush();
        entityManager.clear();
        String nuevaSesion = bearer("user_test", "userpass_test");
        mvc.perform(get("/api/fichajes/actual").header("Authorization", nuevaSesion))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fichado").value(true))
                .andExpect(jsonPath("$.fichaje.idFichaje").value(entrada.idFichaje()));
    }

    @Test
    void noPuedeConsultarNiCerrarElFichajeDeOtroProfesor() throws Exception {
        Profesor otro = profesorFicticio();
        Fichaje ajeno = new Fichaje();
        ajeno.setProfesor(otro);
        ajeno.setEntrada(Instant.now().minusSeconds(3600));
        fichajes.saveAndFlush(ajeno);
        mvc.perform(get("/api/fichajes/actual").header("Authorization", token)
                .param("idProfesor", otro.getIdProfesor().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fichado").value(false));
        mvc.perform(post("/api/fichajes/salida").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"idFichaje\":" + ajeno.getIdFichaje() + "}"))
                .andExpect(status().isConflict());
        assertThat(ajeno.getSalida()).isNull();
    }

    @Test
    void cambiarUsernameNoPierdeElFichaje() {
        FichajeDto entrada = service.entrar("user_test");
        auth.cambiarCredenciales("user_test", new CambioCredencialesDto("userpass_test", "docente_fichaje", null));
        assertThat(service.actual("docente_fichaje").fichaje().idFichaje()).isEqualTo(entrada.idFichaje());
        assertThat(service.salir("docente_fichaje").idFichaje()).isEqualTo(entrada.idFichaje());
    }

    @Test
    void unFichajeAbiertoDeUnDiaAnteriorNoSeBorraNiSeCierraSolo() throws Exception {
        Fichaje antiguo = new Fichaje();
        antiguo.setProfesor(usuarios.findByUsername("user_test").orElseThrow().getProfesor());
        antiguo.setEntrada(Instant.now().minusSeconds(172800));
        fichajes.saveAndFlush(antiguo);
        mvc.perform(get("/api/fichajes/actual").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fichado").value(true));
        mvc.perform(post("/api/fichajes/entrada").header("Authorization", token)).andExpect(status().isConflict());
        mvc.perform(post("/api/fichajes/salida").header("Authorization", token)).andExpect(status().isOk());
        assertThat(antiguo.getSalida()).isNotNull();
    }

    @Test
    void noGuardaUnaSalidaAnteriorALaEntradaSiRetrocedeElReloj() {
        FichajeDto entrada = service.entrar("user_test");
        FichajeService relojAtras = new FichajeService(fichajes, profesores, usuarios,
                Clock.fixed(entrada.entrada().minusSeconds(60), ZoneOffset.UTC));
        assertThrows(ReglaNegocioException.class, () -> relojAtras.salir("user_test"));
        assertThat(abierto().getSalida()).isNull();
    }

    private String bearer(String usuario, String password) {
        return "Bearer " + auth.login(new LoginRequestDto(usuario, password)).token();
    }

    private Fichaje abierto() {
        return fichajes.findByProfesorIdProfesorAndSalidaIsNull(1L).orElseThrow();
    }

    private Profesor profesorFicticio() {
        Profesor p = new Profesor();
        p.setNombre("Otro profesor"); p.setApellidos("Ficticio"); p.setDni("FICHAJE-OTRO");
        p.setCp("00000"); p.setLocalidad("Localidad ficticia"); p.setTelefono("000000000");
        p.setDireccion("Direccion ficticia"); p.setCuerpo("Prueba");
        p.setEspecialidad("Prueba"); p.setDepartamento("Prueba");
        return profesores.saveAndFlush(p);
    }
}
