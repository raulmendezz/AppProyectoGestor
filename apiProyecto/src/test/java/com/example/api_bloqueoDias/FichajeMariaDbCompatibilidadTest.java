package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.service.FichajeService;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

// Usa el dialecto configurado en producción, pero únicamente contra H2 en memoria.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:fichaje_compatibilidad;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-only",
    "spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect",
    "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.example.api_bloqueoDias.FichajeMariaDbCompatibilidadTest$InspectorSql"
})
@Transactional
class FichajeMariaDbCompatibilidadTest {
    @Autowired FichajeService service;

    @BeforeEach
    void limpiarConsultasCapturadas() {
        InspectorSql.consultas.clear();
    }

    @Test
    void entradaYSalidaUsanBloqueoSinLaClausulaOfIncompatibleConMariaDb() {
        var entrada = service.entrar("user_test");
        var salida = service.salir("user_test");
        assertThat(salida.idFichaje()).isEqualTo(entrada.idFichaje());
        assertThat(salida.salida()).isNotNull();

        List<String> bloqueos = InspectorSql.consultas.stream()
                .map(sql -> sql.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim())
                .filter(sql -> sql.contains("for update")).toList();
        assertThat(bloqueos).hasSize(2).allSatisfy(sql -> {
            assertThat(sql).contains("from profesores").endsWith("for update")
                    .doesNotContain("for update of");
        });
    }

    public static class InspectorSql implements StatementInspector {
        static final List<String> consultas = new CopyOnWriteArrayList<>();

        @Override
        public String inspect(String sql) {
            consultas.add(sql);
            return sql;
        }
    }
}
