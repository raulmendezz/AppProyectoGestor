package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.model.DiaSemana;
import com.example.api_bloqueoDias.model.GrupoAlumnado;
import com.example.api_bloqueoDias.model.Profesor;
import com.example.api_bloqueoDias.model.SesionHorario;
import com.example.api_bloqueoDias.service.AuthService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
public class SesionHorarioConsultaTest {
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired AuthService auth;
    @Autowired EntityManager entityManager;
    @Autowired DataSource dataSource;
    MockMvc mvc;
    String token;

    @BeforeEach
    void preparar() throws Exception {
        // H2 no incluye FIELD de MySQL; la equivalencia se registra solo en pruebas.
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("H2");
            statement.execute("CREATE ALIAS IF NOT EXISTS FIELD FOR \"com.example.api_bloqueoDias.SesionHorarioConsultaTest.posicionDia\"");
        }
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        token = "Bearer " + auth.login(new LoginRequestDto("admin_test", "admin_pass_test")).token();
    }

    @Test
    void sinSesionesDevuelveUnaListaVacia() throws Exception {
        mvc.perform(get("/api/consultas/sesiones-por-dia").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void resumenConservaAgrupacionOrdenYFormato() throws Exception {
        GrupoAlumnado grupo = new GrupoAlumnado();
        grupo.setCodGrupo("GRUPO-PRUEBA-CONSULTA");
        grupo.setProfesor(entityManager.find(Profesor.class, 1L));
        entityManager.persist(grupo);
        crearSesion(grupo, DiaSemana.VIERNES);
        crearSesion(grupo, DiaSemana.LUNES);
        crearSesion(grupo, DiaSemana.MIERCOLES);
        crearSesion(grupo, DiaSemana.LUNES);
        entityManager.flush();

        mvc.perform(get("/api/consultas/sesiones-por-dia").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].diaSemana").value("LUNES"))
                .andExpect(jsonPath("$[0].totalSesiones").value(2))
                .andExpect(jsonPath("$[1].diaSemana").value("MIERCOLES"))
                .andExpect(jsonPath("$[1].totalSesiones").value(1))
                .andExpect(jsonPath("$[2].diaSemana").value("VIERNES"))
                .andExpect(jsonPath("$[2].totalSesiones").value(1));
    }

    private void crearSesion(GrupoAlumnado grupo, DiaSemana dia) {
        SesionHorario sesion = new SesionHorario();
        sesion.setGrupo(grupo);
        sesion.setProfesor(grupo.getProfesor());
        sesion.setDiaSemana(dia);
        sesion.setHoraInicio(LocalTime.of(8, 0));
        sesion.setHoraFin(LocalTime.of(9, 0));
        entityManager.persist(sesion);
    }

    public static int posicionDia(String dia, String... diasOrdenados) {
        for (int i = 0; i < diasOrdenados.length; i++) {
            if (diasOrdenados[i].equals(dia)) return i + 1;
        }
        return 0;
    }
}
