package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.repository.ConfiguracionRepository;
import com.example.api_bloqueoDias.service.AuthService;
import com.example.api_bloqueoDias.service.ConfiguracionService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class ConfiguracionCapacidadTest {
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired AuthService auth;
    @Autowired ConfiguracionService service;
    @Autowired ConfiguracionRepository repository;
    @Autowired EntityManager entityManager;
    MockMvc mvc;
    String token;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        token = "Bearer " + auth.login(new LoginRequestDto("admin_test", "admin_pass_test")).token();
    }

    @ParameterizedTest
    @ValueSource(strings = {"texto", "1.5", "-1", "2147483648", " 5 "})
    void capacidadInvalidaSeRechazaSinCambiarElValorAnterior(String valor) throws Exception {
        mvc.perform(put("/api/configuracion/capacidad_diaria")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"clave\":\"capacidad_diaria\",\"valor\":\"" + valor + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("capacidad_diaria debe ser un entero mayor o igual que cero."))
                .andExpect(jsonPath("$.path").value("/api/configuracion/capacidad_diaria"));

        comprobarCapacidadGuardada("5");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void capacidadVaciaONulaSigueRechazandose(String valor) throws Exception {
        String cuerpo = valor == null ? "{\"clave\":\"capacidad_diaria\",\"valor\":null}"
                : "{\"clave\":\"capacidad_diaria\",\"valor\":\"" + valor + "\"}";
        mvc.perform(put("/api/configuracion/capacidad_diaria")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));

        comprobarCapacidadGuardada("5");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "8", "2147483647"})
    void capacidadEnteraNoNegativaSeGuarda(String valor) throws Exception {
        mvc.perform(put("/api/configuracion/capacidad_diaria")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"clave\":\"capacidad_diaria\",\"valor\":\"" + valor + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clave").value("capacidad_diaria"))
                .andExpect(jsonPath("$.valor").value(valor));

        comprobarCapacidadGuardada(valor);
    }

    @Test
    void otrasConfiguracionesSiguenAdmitiendoTextoYLaClaveDeLaRutaPrevalece() throws Exception {
        mvc.perform(put("/api/configuracion/aviso_prueba")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"clave\":\"capacidad_diaria\",\"valor\":\"Aviso ficticio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clave").value("aviso_prueba"))
                .andExpect(jsonPath("$.valor").value("Aviso ficticio"));

        repository.flush();
        entityManager.clear();
        assertThat(service.obtener("aviso_prueba").getValor()).isEqualTo("Aviso ficticio");
        assertThat(service.getCapacidadDiaria()).isEqualTo(5);
    }

    @Test
    void capacidadCeroSigueImpidiendoAprobarSolicitudes() throws Exception {
        mvc.perform(put("/api/configuracion/capacidad_diaria")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"clave\":\"capacidad_diaria\",\"valor\":\"0\"}"))
                .andExpect(status().isOk());

        String profesor = "Bearer " + auth.login(new LoginRequestDto("user_test", "userpass_test")).token();
        String cuerpo = mvc.perform(post("/api/moscosos-solicitudes")
                .header("Authorization", profesor).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fecha\":\"2027-05-10\",\"estado\":\"PENDIENTE\",\"tipoLectivo\":\"LECTIVO\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = cuerpo.replaceAll(".*\"idSolicitud\":(\\d+).*", "$1");

        mvc.perform(patch("/api/moscosos-solicitudes/" + id + "/estado")
                .header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }

    private void comprobarCapacidadGuardada(String valor) {
        repository.flush();
        entityManager.clear();
        assertThat(service.obtener("capacidad_diaria").getValor()).isEqualTo(valor);
        assertThat(service.getCapacidadDiaria()).isEqualTo(Integer.parseInt(valor));
    }
}
