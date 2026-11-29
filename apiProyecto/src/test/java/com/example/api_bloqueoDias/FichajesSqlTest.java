package com.example.api_bloqueoDias;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FichajesSqlTest {
    @Test
    void scriptCreaLaTablaSinBorrarDatosYPermiteGuardarEntradaYSalida() throws Exception {
        try (var conexion = DriverManager.getConnection("jdbc:h2:mem:fichajes_sql;MODE=MySQL", "sa", "")) {
            String sql = Files.readString(Path.of("database/gestion_digital_permisos.sql"), StandardCharsets.UTF_8)
                    .replaceAll("(?m)^CREATE DATABASE[^\\r\\n]*;", "")
                    .replaceAll("(?m)^USE[^\\r\\n]*;", "");
            var recurso = new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8));
            ScriptUtils.executeSqlScript(conexion, recurso);
            try (var consulta = conexion.createStatement()) {
                consulta.executeUpdate("""
                    INSERT INTO profesores (id_profesor,nombre,apellidos,dni,cp,localidad,telefono,direccion,cuerpo,especialidad,departamento)
                    VALUES (1,'Profesor','Prueba SQL','FICHAJE-SQL','00000','Ficticia','000000000','Ficticia','Prueba','Prueba','Prueba')
                    """);
                consulta.executeUpdate("INSERT INTO fichajes (id_profesor,entrada) VALUES (1,'2026-12-04 08:00:00')");
                ScriptUtils.executeSqlScript(conexion, recurso);
                try (var resultado = consulta.executeQuery("SELECT id_fichaje,salida FROM fichajes")) {
                    assertThat(resultado.next()).isTrue();
                    assertThat(resultado.getLong("id_fichaje")).isPositive();
                    assertThat(resultado.getTimestamp("salida")).isNull();
                    assertThat(resultado.next()).isFalse();
                }
                assertThat(consulta.executeUpdate("UPDATE fichajes SET salida='2026-12-04 15:00:00' WHERE id_profesor=1")).isEqualTo(1);
                SQLException error = assertThrows(SQLException.class, () -> consulta.executeUpdate(
                        "INSERT INTO fichajes (id_profesor,entrada) VALUES (999,'2026-12-04 08:00:00')"));
                assertThat(error.getSQLState()).startsWith("23");
            }
        }
    }
}
