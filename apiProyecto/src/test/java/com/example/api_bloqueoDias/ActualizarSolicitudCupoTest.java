package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.model.*;
import com.example.api_bloqueoDias.repository.BloqueoCalendarioRepository;
import com.example.api_bloqueoDias.repository.MoscosoSolicitudRepository;
import com.example.api_bloqueoDias.repository.ProfesorRepository;
import com.example.api_bloqueoDias.service.AuthService;
import com.example.api_bloqueoDias.service.ConfiguracionService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class ActualizarSolicitudCupoTest {
    static final LocalDate ORIGEN = LocalDate.of(2027, 8, 2);
    static final LocalDate DESTINO = LocalDate.of(2027, 8, 3);
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired AuthService auth;
    @Autowired ConfiguracionService configuracion;
    @Autowired MoscosoSolicitudRepository repository;
    @Autowired ProfesorRepository profesores;
    @Autowired BloqueoCalendarioRepository bloqueos;
    @Autowired EntityManager entityManager;
    MockMvc mvc;
    String tokenAdmin;
    int numeroProfesor;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        tokenAdmin = "Bearer " + auth.login(new LoginRequestDto("admin_test", "admin_pass_test")).token();
        capacidad(1);
    }

    @Test
    void aprobadaNoPuedeMoverseAUnDiaLlenoYConservaSusDatos() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        crear(DESTINO, EstadoSolicitud.APROBADA);

        actualizar(original, DESTINO, "Cambio ficticio", tokenAdmin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Se ha alcanzado la capacidad diaria máxima para el día " + DESTINO + "."))
                .andExpect(jsonPath("$.path").value("/api/moscosos-solicitudes/" + original.getIdSolicitud()));

        repository.flush();
        entityManager.clear();
        MoscosoSolicitud guardada = repository.findById(original.getIdSolicitud()).orElseThrow();
        assertThat(guardada.getFecha()).isEqualTo(ORIGEN);
        assertThat(guardada.getEstado()).isEqualTo(EstadoSolicitud.APROBADA);
        assertThat(guardada.getTipoLectivo()).isEqualTo(TipoLectivo.LECTIVO);
        assertThat(guardada.getMotivo()).isEqualTo("Motivo ficticio original");
        assertThat(repository.countByFechaAndEstado(DESTINO, EstadoSolicitud.APROBADA)).isEqualTo(1);
    }

    @Test
    void aprobadaPuedeOcuparLaUltimaPlazaSinPerderEstadoNiMotivo() throws Exception {
        capacidad(2);
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        crear(DESTINO, EstadoSolicitud.APROBADA);

        actualizar(original, DESTINO, null, tokenAdmin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.fecha").value(DESTINO.toString()))
                .andExpect(jsonPath("$.estado").value("APROBADA"))
                .andExpect(jsonPath("$.motivo").value("Motivo ficticio original"));

        repository.flush();
        entityManager.clear();
        assertThat(repository.findById(original.getIdSolicitud()).orElseThrow().getFecha()).isEqualTo(DESTINO);
        assertThat(repository.countByFechaAndEstado(DESTINO, EstadoSolicitud.APROBADA)).isEqualTo(2);
        assertThat(repository.countByFechaAndEstado(ORIGEN, EstadoSolicitud.APROBADA)).isZero();
    }

    @Test
    void sinCambiarLaFechaSePuedeEditarConElDiaLleno() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        actualizar(original, ORIGEN, "Otro motivo ficticio", tokenAdmin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROBADA"))
                .andExpect(jsonPath("$.motivo").value("Otro motivo ficticio"));
    }

    @Test
    void sinCambiarLaFechaSePuedeEditarAunqueSeHayaReducidoElCupo() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        capacidad(0);
        actualizar(original, ORIGEN, "Otro motivo ficticio", tokenAdmin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.fecha").value(ORIGEN.toString()))
                .andExpect(jsonPath("$.estado").value("APROBADA"));
    }

    @Test
    void capacidadCeroImpideMoverUnaAprobadaInclusoAUnDiaVacio() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        capacidad(0);
        actualizar(original, DESTINO, null, tokenAdmin)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoSolicitud.class, names = {"PENDIENTE", "RECHAZADA"})
    void solicitudesNoAprobadasSiguenPudiendoCambiarAUnDiaLleno(EstadoSolicitud estado) throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, estado);
        crear(DESTINO, EstadoSolicitud.APROBADA);
        actualizar(original, DESTINO, null, tokenAdmin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.fecha").value(DESTINO.toString()))
                .andExpect(jsonPath("$.estado").value(estado.name()));
    }

    @Test
    void pendientesYRechazadasDelNuevoDiaNoOcupanCupo() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        crear(DESTINO, EstadoSolicitud.PENDIENTE);
        crear(DESTINO, EstadoSolicitud.RECHAZADA);
        actualizar(original, DESTINO, null, tokenAdmin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROBADA"));
        assertThat(repository.countByFechaAndEstado(DESTINO, EstadoSolicitud.APROBADA)).isEqualTo(1);
    }

    @Test
    void recuentoExcluyeLaSolicitudEditadaYLasQueNoEstanAprobadas() {
        MoscosoSolicitud propia = crear(DESTINO, EstadoSolicitud.APROBADA);
        crear(DESTINO, EstadoSolicitud.APROBADA);
        crear(DESTINO, EstadoSolicitud.PENDIENTE);
        crear(DESTINO, EstadoSolicitud.RECHAZADA);
        assertThat(repository.countByFechaAndEstadoAndIdSolicitudNot(
                DESTINO, EstadoSolicitud.APROBADA, propia.getIdSolicitud())).isEqualTo(1);
    }

    @Test
    void fechaBloqueadaSigueRechazandoseAunqueHayaCupo() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        BloqueoCalendario bloqueo = new BloqueoCalendario();
        bloqueo.setFechaInicio(DESTINO);
        bloqueo.setFechaFin(DESTINO);
        bloqueo.setTipo("Bloqueo ficticio");
        bloqueos.saveAndFlush(bloqueo);
        actualizar(original, DESTINO, null, tokenAdmin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("La fecha " + DESTINO + " está bloqueada en el calendario."));
    }

    @Test
    void solicitudDuplicadaDelMismoProfesorSigueRechazandose() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        MoscosoSolicitud duplicada = crear(DESTINO, EstadoSolicitud.PENDIENTE);
        duplicada.setProfesor(original.getProfesor());
        repository.saveAndFlush(duplicada);
        actualizar(original, DESTINO, null, tokenAdmin)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("El profesor ya tiene una solicitud para la fecha " + DESTINO + "."));
    }

    @Test
    void profesorSigueSinPoderEditarSuSolicitudAprobada() throws Exception {
        MoscosoSolicitud original = crear(ORIGEN, EstadoSolicitud.APROBADA);
        original.setProfesor(profesores.findById(1L).orElseThrow());
        repository.saveAndFlush(original);
        String tokenProfesor = "Bearer " + auth.login(new LoginRequestDto("user_test", "userpass_test")).token();
        actualizar(original, DESTINO, null, tokenProfesor)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Solo se pueden modificar o eliminar solicitudes en estado PENDIENTE."));
    }

    private ResultActions actualizar(MoscosoSolicitud solicitud, LocalDate fecha, String motivo, String token) throws Exception {
        String motivoJson = motivo == null ? "" : ",\"motivo\":\"" + motivo + "\"";
        return mvc.perform(put("/api/moscosos-solicitudes/" + solicitud.getIdSolicitud())
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fecha\":\"" + fecha + "\",\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"NO_LECTIVO\"" + motivoJson + "}"));
    }

    private void capacidad(int valor) {
        Configuracion entidad = new Configuracion();
        entidad.setClave("capacidad_diaria");
        entidad.setValor(Integer.toString(valor));
        configuracion.guardar(entidad);
    }

    private MoscosoSolicitud crear(LocalDate fecha, EstadoSolicitud estado) {
        Profesor profesor = new Profesor();
        profesor.setNombre("Profesor ficticio");
        profesor.setApellidos("Prueba de cupo");
        profesor.setDni("FICTICIO-CUPO-" + ++numeroProfesor);
        profesor.setCp("00000");
        profesor.setLocalidad("Localidad ficticia");
        profesor.setTelefono("000000000");
        profesor.setDireccion("Direccion ficticia");
        profesor.setCuerpo("Prueba");
        profesor.setEspecialidad("Prueba");
        profesor.setDepartamento("Prueba");
        profesores.saveAndFlush(profesor);
        MoscosoSolicitud solicitud = new MoscosoSolicitud();
        solicitud.setProfesor(profesor);
        solicitud.setFecha(fecha);
        solicitud.setEstado(estado);
        solicitud.setTipoLectivo(TipoLectivo.LECTIVO);
        solicitud.setMotivo("Motivo ficticio original");
        return repository.saveAndFlush(solicitud);
    }
}
