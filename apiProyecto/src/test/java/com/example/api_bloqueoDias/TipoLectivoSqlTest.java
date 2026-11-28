package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.model.TipoLectivo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TipoLectivoSqlTest {
    Connection connection;

    @BeforeEach
    void preparar() throws Exception {
        connection = DriverManager.getConnection("jdbc:h2:mem:tipo_lectivo_sql;MODE=MySQL", "sa", "");
        String sql = Files.readString(Path.of("database/gestion_digital_permisos.sql"), StandardCharsets.UTF_8);
        // H2 usa una base en memoria: solo se omiten CREATE DATABASE y USE de MySQL.
        sql = sql.replaceAll("(?m)^CREATE DATABASE[^\\r\\n]*;", "")
                .replaceAll("(?m)^USE[^\\r\\n]*;", "");
        ScriptUtils.executeSqlScript(connection, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
        try (var statement = connection.createStatement()) {
            statement.executeUpdate("""
                INSERT INTO profesores (id_profesor, nombre, apellidos, dni, cp, localidad,
                    telefono, direccion, cuerpo, especialidad, departamento)
                VALUES (1, 'Profesor ficticio', 'Prueba SQL', 'FICTICIO-SQL', '00000',
                    'Localidad ficticia', '000000000', 'Direccion ficticia', 'Prueba', 'Prueba', 'Prueba')
                """);
        }
    }

    @AfterEach
    void cerrar() throws SQLException {
        if (connection != null) connection.close();
    }

    @ParameterizedTest
    @EnumSource(TipoLectivo.class)
    void scriptAdmiteLosValoresDelEnumJava(TipoLectivo tipo) throws SQLException {
        insertar(tipo.name());
        try (var statement = connection.createStatement();
             ResultSet resultado = statement.executeQuery("SELECT tipo_lectivo FROM moscosos_solicitudes")) {
            assertThat(resultado.next()).isTrue();
            assertThat(TipoLectivo.valueOf(resultado.getString(1))).isEqualTo(tipo);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"NO LECTIVO", "OTRO"})
    void scriptRechazaValoresQueNoCorrespondenAlEnum(String tipo) {
        SQLException error = assertThrows(SQLException.class, () -> insertar(tipo));
        assertThat(error.getSQLState()).isEqualTo("23513");
    }

    private void insertar(String tipo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO moscosos_solicitudes (id_profesor, fecha, estado, tipo_lectivo)
                VALUES (1, '2027-07-05', 'PENDIENTE', ?)
                """)) {
            statement.setString(1, tipo);
            statement.executeUpdate();
        }
    }
}
