package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.repository.MoscosoSolicitudRepository;
import com.example.api_bloqueoDias.service.AuthService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class MotivoSolicitudTest {
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired AuthService auth;
    @Autowired MoscosoSolicitudRepository repository;
    @Autowired EntityManager entityManager;
    MockMvc mvc;
    String token;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        token = "Bearer " + auth.login(new LoginRequestDto("user_test", "userpass_test")).token();
    }

    @Test
    void motivoSeGuardaYSeConservaSiUnaActualizacionLoOmite() throws Exception {
        String cuerpo = mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fecha":"2027-04-12","estado":"PENDIENTE","tipoLectivo":"LECTIVO",
                     "motivo":"Gestión personal"}
                    """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.motivo").value("Gestión personal"))
                .andReturn().getResponse().getContentAsString();
        String id = cuerpo.replaceAll(".*\"idSolicitud\":(\\d+).*", "$1");
        repository.flush();
        entityManager.clear();

        mvc.perform(get("/api/moscosos-solicitudes/" + id).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.motivo").value("Gestión personal"));
        mvc.perform(put("/api/moscosos-solicitudes/" + id)
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fecha\":\"2027-04-12\",\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"NO_LECTIVO\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.motivo").value("Gestión personal"));
        repository.flush();
        entityManager.clear();
        mvc.perform(get("/api/moscosos-solicitudes/" + id).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.motivo").value("Gestión personal"))
                .andExpect(jsonPath("$.tipoLectivo").value("NO_LECTIVO"));
    }

    @Test
    void clienteSinMotivoSiguePudiendoCrearSolicitudes() throws Exception {
        mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fecha\":\"2027-04-13\",\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"LECTIVO\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.motivo").doesNotExist());
    }

    @Test
    void motivoDemasiadoLargoSeRechaza() throws Exception {
        mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fecha\":\"2027-04-14\",\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"LECTIVO\",\"motivo\":\""
                        + "x".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
