package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.model.EstadoSolicitud;
import com.example.api_bloqueoDias.model.MoscosoSolicitud;
import com.example.api_bloqueoDias.repository.MoscosoSolicitudRepository;
import com.example.api_bloqueoDias.service.AuthService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class CrearSolicitudTest {
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired AuthService auth;
    @Autowired MoscosoSolicitudRepository repository;
    @Autowired EntityManager entityManager;
    MockMvc mvc;
    String tokenProfesor;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        tokenProfesor = bearer("user_test");
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, 999999})
    void identificadorNoNuloSeRechazaSinInsertar(long id) throws Exception {
        long anteriores = repository.count();
        mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", tokenProfesor).contentType(MediaType.APPLICATION_JSON)
                .content("{\"idSolicitud\":" + id + ",\"fecha\":\"2027-06-07\","
                        + "\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"LECTIVO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("No se puede enviar idSolicitud al crear una solicitud; lo genera la base de datos."))
                .andExpect(jsonPath("$.path").value("/api/moscosos-solicitudes"));

        repository.flush();
        entityManager.clear();
        assertThat(repository.count()).isEqualTo(anteriores);
    }

    @ParameterizedTest
    @ValueSource(strings = {"user_test", "admin_test"})
    void identificadorExistenteSeRechazaSinSobrescribirLaSolicitud(String usuario) throws Exception {
        String cuerpo = mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", tokenProfesor).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fecha":"2027-06-08","estado":"PENDIENTE","tipoLectivo":"LECTIVO",
                     "motivo":"Motivo ficticio original"}
                    """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Long id = Long.valueOf(cuerpo.replaceAll(".*\"idSolicitud\":(\\d+).*", "$1"));
        repository.flush();
        entityManager.clear();
        long anteriores = repository.count();

        mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", bearer(usuario)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"idSolicitud\":" + id + ",\"profesor\":{\"idProfesor\":1},"
                        + "\"fecha\":\"2027-06-09\",\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"LECTIVO\","
                        + "\"motivo\":\"Intento ficticio de reemplazo\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));

        repository.flush();
        entityManager.clear();
        assertThat(repository.count()).isEqualTo(anteriores);
        MoscosoSolicitud original = repository.findById(id).orElseThrow();
        assertThat(original.getFecha()).isEqualTo(LocalDate.of(2027, 6, 8));
        assertThat(original.getEstado()).isEqualTo(EstadoSolicitud.PENDIENTE);
        assertThat(original.getMotivo()).isEqualTo("Motivo ficticio original");
    }

    @ParameterizedTest
    @ValueSource(strings = {"user_test", "admin_test"})
    void sinIdentificadorLaBaseLoGeneraYAdmiteMotivoDe200Caracteres(String usuario) throws Exception {
        long anteriores = repository.count();
        String motivo = "x".repeat(200);
        String cuerpo = mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", bearer(usuario)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"profesor\":{\"idProfesor\":1},\"fecha\":\"2027-06-10\","
                        + "\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"LECTIVO\",\"motivo\":\"" + motivo + "\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.idSolicitud").isNumber())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.motivo").value(motivo))
                .andReturn().getResponse().getContentAsString();
        Long id = Long.valueOf(cuerpo.replaceAll(".*\"idSolicitud\":(\\d+).*", "$1"));

        repository.flush();
        entityManager.clear();
        assertThat(id).isPositive();
        assertThat(repository.count()).isEqualTo(anteriores + 1);
        assertThat(repository.findById(id).orElseThrow().getMotivo()).isEqualTo(motivo);
    }

    @Test
    void identificadorNuloExplicitoTambienPermiteCrearSinMotivo() throws Exception {
        mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", tokenProfesor).contentType(MediaType.APPLICATION_JSON)
                .content("{\"idSolicitud\":null,\"fecha\":\"2027-06-11\","
                        + "\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"LECTIVO\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.idSolicitud").isNumber())
                .andExpect(jsonPath("$.motivo").doesNotExist());
    }

    private String bearer(String usuario) {
        String password = usuario.equals("admin_test") ? "admin_pass_test" : "userpass_test";
        return "Bearer " + auth.login(new LoginRequestDto(usuario, password)).token();
    }
}
