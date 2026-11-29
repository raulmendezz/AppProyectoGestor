package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.repository.ProfesorRepository;
import com.example.api_bloqueoDias.repository.UsuarioRepository;
import com.example.api_bloqueoDias.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class ProfesorImportacionXmlTest {
    static final String RUTA = "/api/profesores/importar-xml";
    @Autowired WebApplicationContext ctx;
    @Autowired FilterChainProxy securityFilter;
    @Autowired AuthService auth;
    @Autowired ProfesorRepository profesores;
    @Autowired UsuarioRepository usuarios;
    @Autowired JdbcTemplate jdbc;
    MockMvc mvc;
    String token;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(ctx).addFilters(securityFilter).build();
        token = bearer("admin_test", "admin_pass_test");
    }

    @Test
    void importarExigeAutenticacion() throws Exception {
        mvc.perform(multipart(RUTA).file(archivo(xml(profesor("XML-PRUEBA-01")))))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void profesorNoPuedeImportar() throws Exception {
        token = bearer("user_test", "userpass_test");
        long total = profesores.count();
        importar(xml(profesor("XML-PRUEBA-01"))).andExpect(status().isForbidden());
        assertThat(profesores.count()).isEqualTo(total);
    }

    @Test
    void importaElEjemploRealSinModificarProfesoresNiCrearCuentas() throws Exception {
        long total = profesores.count();
        long totalUsuarios = usuarios.count();
        var original = profesores.findById(1L).orElseThrow();
        String dniOriginal = original.getDni();
        String nombreOriginal = original.getNombre();
        String ejemplo = Files.readString(Path.of("ejemplos/profesores.xml"), StandardCharsets.UTF_8);
        importar(ejemplo).andExpect(status().isCreated()).andExpect(jsonPath("$.importados").value(2));
        assertThat(profesores.count()).isEqualTo(total + 2);
        assertThat(usuarios.count()).isEqualTo(totalUsuarios);
        assertThat(original.getDni()).isEqualTo(dniOriginal);
        assertThat(original.getNombre()).isEqualTo(nombreOriginal);
        assertThat(usuarios.findByUsername("user_test").orElseThrow().getProfesor().getIdProfesor()).isEqualTo(1L);
        var importado = profesores.findAll().stream().filter(p -> p.getDni().equals("FICTICIO-XML-01")).findFirst().orElseThrow();
        assertThat(importado.getIdProfesor()).isPositive().isNotEqualTo(1L);
        assertThat(importado.getEspecialidad()).isEqualTo("Informática");
    }

    @Test
    void conservaTildesYCaracteresXmlYRecortaEspaciosDeLosExtremos() throws Exception {
        String profesor = profesor("XML-PRUEBA-01")
                .replace("<nombre>Profesor Ficticio</nombre>", "<nombre>  Profesora de Prueba  </nombre>")
                .replace("<apellidos>Ejemplo Ficticio</apellidos>", "<apellidos>Ejemplo &amp; Demostración</apellidos>");
        importar(xml(profesor)).andExpect(status().isCreated());
        var guardado = profesores.findAll().stream().filter(p -> p.getDni().equals("XML-PRUEBA-01")).findFirst().orElseThrow();
        assertThat(guardado.getNombre()).isEqualTo("Profesora de Prueba");
        assertThat(guardado.getApellidos()).isEqualTo("Ejemplo & Demostración");
        assertThat(guardado.getEspecialidad()).isEqualTo("Informática");
    }

    @Test
    void admiteComentariosCdataYCualquierOrdenDeLosCampos() throws Exception {
        String profesor = profesor("XML-PRUEBA-01")
                .replace("<nombre>Profesor Ficticio</nombre>", "<!-- ejemplo --><nombre><![CDATA[Profesor Ficticio]]></nombre>")
                .replace("<departamento>Tecnología</departamento>", "")
                .replace("<profesor>", "<profesor><departamento>Tecnología</departamento>");
        importar(xml(profesor)).andExpect(status().isCreated()).andExpect(jsonPath("$.importados").value(1));
    }

    @Test
    void respetaLaCodificacionDeclaradaEnElXml() throws Exception {
        String contenido = xml(profesor("XML-PRUEBA-01")).replace("UTF-8", "ISO-8859-1");
        mvc.perform(multipart(RUTA).file(new MockMultipartFile("archivo", "profesores.xml", "application/xml",
                contenido.getBytes(StandardCharsets.ISO_8859_1))).header("Authorization", token))
                .andExpect(status().isCreated());
        assertThat(profesores.findAll().stream().filter(p -> p.getDni().equals("XML-PRUEBA-01")).findFirst().orElseThrow()
                .getDepartamento()).isEqualTo("Tecnología");
    }

    @ParameterizedTest
    @ValueSource(strings = {"nombre", "apellidos", "dni", "cp", "localidad", "telefono", "direccion", "cuerpo", "especialidad", "departamento"})
    void todosLosCamposDelModeloSonObligatorios(String campo) throws Exception {
        long total = profesores.count();
        String incompleto = profesor("XML-PRUEBA-02").replaceAll("<" + campo + ">[^<]*</" + campo + ">", "");
        importar(xml(profesor("XML-PRUEBA-01"), incompleto))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString(campo)));
        assertThat(profesores.count()).isEqualTo(total);
    }

    @ParameterizedTest
    @CsvSource({"nombre,80", "apellidos,100", "dni,20", "cp,10", "localidad,100", "telefono,20", "direccion,160", "cuerpo,80", "especialidad,100", "departamento,100"})
    void compruebaLasLongitudesRealesDelModelo(String campo, int limite) throws Exception {
        String base = profesor("XML-PRUEBA-01");
        String valido = base.replaceAll("<" + campo + ">[^<]*</" + campo + ">",
                "<" + campo + ">" + "X".repeat(limite) + "</" + campo + ">");
        importar(xml(valido)).andExpect(status().isCreated());
        long total = profesores.count();
        String invalido = base.replaceAll("<" + campo + ">[^<]*</" + campo + ">",
                "<" + campo + ">" + "X".repeat(limite + 1) + "</" + campo + ">");
        importar(xml(invalido)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString(campo)));
        assertThat(profesores.count()).isEqualTo(total);
    }

    @Test
    void rechazaCamposVaciosAunqueSeUsenCdataOEspacios() throws Exception {
        long total = profesores.count();
        importar(xml(profesor("XML-PRUEBA-01").replace("Profesor Ficticio", "<![CDATA[   ]]>")))
                .andExpect(status().isBadRequest());
        assertThat(profesores.count()).isEqualTo(total);
    }

    @Test
    void dniDuplicadoDentroDelArchivoRechazaTodo() throws Exception {
        long total = profesores.count();
        importar(xml(profesor("XML-PRUEBA-01"), profesor("xml-prueba-01")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("repetido dentro del XML")));
        assertThat(profesores.count()).isEqualTo(total);
    }

    @Test
    void dniExistenteRechazaTodoSinActualizarDatosPrevios() throws Exception {
        long total = profesores.count();
        var original = profesores.findById(1L).orElseThrow();
        String nombre = original.getNombre();
        importar(xml(profesor("XML-PRUEBA-01"), profesor(original.getDni().toLowerCase(java.util.Locale.ROOT))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("ya está registrado")));
        assertThat(profesores.count()).isEqualTo(total);
        assertThat(original.getNombre()).isEqualTo(nombre);
    }

    @Test
    void repetirElMismoArchivoNoDuplicaRegistros() throws Exception {
        String contenido = xml(profesor("XML-PRUEBA-01"), profesor("XML-PRUEBA-02"));
        importar(contenido).andExpect(status().isCreated());
        long total = profesores.count();
        importar(contenido).andExpect(status().isConflict());
        assertThat(profesores.count()).isEqualTo(total);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "<profesores>", "<profesores/>", "<otro/>", "<profesores><otro/></profesores>",
            "<profesores>texto</profesores>", "<profesores atributo='no_admitido'/>"})
    void rechazaArchivoVacioMalformadoOConEstructuraIncorrecta(String contenido) throws Exception {
        long total = profesores.count();
        importar(contenido).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.path").value(RUTA));
        assertThat(profesores.count()).isEqualTo(total);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<idProfesor>999999</idProfesor>", "<extra>dato ficticio</extra>", "<nombre>Otro nombre</nombre>"})
    void rechazaIdsCamposDesconocidosYCamposRepetidos(String campo) throws Exception {
        long total = profesores.count();
        importar(xml(profesor("XML-PRUEBA-01").replace("</profesor>", campo + "</profesor>")))
                .andExpect(status().isBadRequest());
        assertThat(profesores.count()).isEqualTo(total);
    }

    @Test
    void rechazaAtributosYElementosAnidadosDentroDeLosCampos() throws Exception {
        importar(xml(profesor("XML-PRUEBA-01").replace("<profesor>", "<profesor id='999'>")))
                .andExpect(status().isBadRequest());
        importar(xml(profesor("XML-PRUEBA-01").replace("<nombre>", "<nombre atributo='valor'>")))
                .andExpect(status().isBadRequest());
        importar(xml(profesor("XML-PRUEBA-01").replace("Profesor Ficticio", "<dato>Profesor Ficticio</dato>")))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "<!DOCTYPE profesores [<!ENTITY ejemplo SYSTEM 'file:///fichero-ficticio-de-prueba.txt'>]>",
            "<!DOCTYPE profesores [<!ENTITY ejemplo SYSTEM 'https://ejemplo.invalid/datos'>]>",
            "<!DOCTYPE profesores [<!ENTITY ejemplo 'dato ficticio'>]>"
    })
    void rechazaDoctypeYEntidadesExternasSinGuardarDatos(String doctype) throws Exception {
        long total = profesores.count();
        String contenido = doctype + "<profesores>" + profesor("XML-PRUEBA-01").replace("Profesor Ficticio", "&ejemplo;") + "</profesores>";
        importar(contenido).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("DOCTYPE")));
        assertThat(profesores.count()).isEqualTo(total);
    }

    @Test
    void swaggerDescribeLaCargaMultipartConElCampoArchivo() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/profesores/importar-xml'].post.requestBody.content['multipart/form-data'].schema.properties.archivo").exists());
    }

    @Test
    void archivoNoAdjuntoTieneError400ConElFormatoExistente() throws Exception {
        mvc.perform(multipart(RUTA).header("Authorization", token)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Adjunta el archivo XML en el campo archivo."))
                .andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.path").value(RUTA));
    }

    @Test
    void tipoDeContenidoIncorrectoDevuelve415() throws Exception {
        mvc.perform(post(RUTA).header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void respetaElLimiteDeCargaDeSpringSinIntentarLeerUnXmlGrande() throws Exception {
        long total = profesores.count();
        byte[] contenido = new byte[1024 * 1024 + 1];
        mvc.perform(multipart(RUTA).file(new MockMultipartFile("archivo", "profesores.xml", "application/xml", contenido))
                .header("Authorization", token)).andExpect(status().is(413)).andExpect(jsonPath("$.status").value(413));
        assertThat(profesores.count()).isEqualTo(total);
    }

    @Test
    void elCrudJsonExistenteSigueFuncionando() throws Exception {
        mvc.perform(post("/api/profesores").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nombre":"Profesor JSON","apellidos":"Prueba ficticia","dni":"XML-JSON-PRUEBA",
                     "cp":"00000","localidad":"Localidad ficticia","telefono":"000000000",
                     "direccion":"Direccion ficticia","cuerpo":"Prueba","especialidad":"Prueba","departamento":"Prueba"}
                    """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.nombre").value("Profesor JSON"));
        mvc.perform(get("/api/profesores").header("Authorization", token)).andExpect(status().isOk());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void falloDeBaseDeDatosRevierteTambienLasFilasYaInsertadas() throws Exception {
        // Fallo controlado exclusivamente en H2 para comprobar la transacción completa.
        try (var conexion = jdbc.getDataSource().getConnection()) {
            assertThat(conexion.getMetaData().getDatabaseProductName()).isEqualTo("H2");
        }
        long total = profesores.count();
        jdbc.execute("ALTER TABLE profesores ADD CONSTRAINT chk_xml_prueba CHECK (nombre <> 'Nombre rechazado ficticio')");
        try {
            importar(xml(profesor("XML-ROLLBACK-01"), profesor("XML-ROLLBACK-02")
                    .replace("Profesor Ficticio", "Nombre rechazado ficticio")))
                    .andExpect(status().isConflict());
            assertThat(profesores.count()).isEqualTo(total);
            assertThat(profesores.existsByDniIgnoreCase("XML-ROLLBACK-01")).isFalse();
            assertThat(profesores.existsByDniIgnoreCase("XML-ROLLBACK-02")).isFalse();
        } finally {
            jdbc.execute("ALTER TABLE profesores DROP CONSTRAINT chk_xml_prueba");
        }
    }

    private String bearer(String usuario, String password) {
        return "Bearer " + auth.login(new LoginRequestDto(usuario, password)).token();
    }

    private ResultActions importar(String xml) throws Exception {
        return mvc.perform(multipart(RUTA).file(archivo(xml)).header("Authorization", token));
    }

    private MockMultipartFile archivo(String xml) {
        return new MockMultipartFile("archivo", "profesores.xml", "application/xml", xml.getBytes(StandardCharsets.UTF_8));
    }

    private String xml(String... profesores) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><profesores>" + String.join("", profesores) + "</profesores>";
    }

    private String profesor(String dni) {
        return """
            <profesor>
              <nombre>Profesor Ficticio</nombre><apellidos>Ejemplo Ficticio</apellidos>
              <dni>%s</dni><cp>00000</cp><localidad>Localidad ficticia</localidad>
              <telefono>000000000</telefono><direccion>Direccion ficticia</direccion>
              <cuerpo>Prueba</cuerpo><especialidad>Informática</especialidad><departamento>Tecnología</departamento>
            </profesor>
            """.formatted(dni);
    }
}
