package com.example.api_bloqueoDias;

import com.example.api_bloqueoDias.config.DataSeeder;
import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.model.Rol;
import com.example.api_bloqueoDias.model.Usuario;
import com.example.api_bloqueoDias.repository.UsuarioRepository;
import com.example.api_bloqueoDias.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class CambioCredencialesTest {
    @Autowired WebApplicationContext ctx;
    @Autowired FilterChainProxy securityFilter;
    @Autowired AuthService auth;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtDecoder decoder;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired DataSeeder seeder;
    MockMvc mvc;
    String token;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(ctx).addFilters(securityFilter).build();
        token = bearer("user_test", "userpass_test");
    }

    @Test
    void exigeAutenticacion() throws Exception {
        mvc.perform(put("/api/auth/credenciales").contentType(MediaType.APPLICATION_JSON)
                .content("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"docente_prueba\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void passwordActualIncorrectaNoModificaLaCuentaNiInvalidaElToken() throws Exception {
        String hash = usuario().getPassword();
        cambiar("{\"passwordActual\":\"incorrecta\",\"nuevoUsername\":\"docente_prueba\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("La contraseña actual no es correcta."));
        assertThat(usuario().getPassword()).isEqualTo(hash);
        assertThat(usuarios.existsByUsername("docente_prueba")).isFalse();
        me(token).andExpect(status().isOk());
    }

    @Test
    void exigePasswordActualNoVacia() throws Exception {
        cambiar("{\"nuevoUsername\":\"docente_prueba\"}").andExpect(status().isBadRequest());
        cambiar("{\"passwordActual\":\"  \",\"nuevoUsername\":\"docente_prueba\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void passwordActualDemasiadoLargaSeRechazaSinErrorInterno() throws Exception {
        cambiar("{\"passwordActual\":\"" + "a".repeat(73) + "\",\"nuevoUsername\":\"docente_prueba\"}")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void exigeAlgunCambio() throws Exception {
        cambiar("{\"passwordActual\":\"userpass_test\"}").andExpect(status().isBadRequest());
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"user_test\"}")
                .andExpect(status().isBadRequest());
        me(token).andExpect(status().isOk());
    }

    @Test
    void rechazaUsernameVacioOConMasDe50Caracteres() throws Exception {
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"  \",\"nuevaPassword\":\"otra_clave\"}")
                .andExpect(status().isBadRequest());
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"" + "a".repeat(51) + "\"}")
                .andExpect(status().isBadRequest());
        assertThat(encoder.matches("userpass_test", usuario().getPassword())).isTrue();
    }

    @Test
    void rechazaPasswordVaciaOConMasDe72BytesSinCambiosParciales() throws Exception {
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"docente_prueba\",\"nuevaPassword\":\"  \"}")
                .andExpect(status().isBadRequest());
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevaPassword\":\"" + "é".repeat(37) + "\"}")
                .andExpect(status().isBadRequest());
        assertThat(usuarios.existsByUsername("docente_prueba")).isFalse();
        assertThat(encoder.matches("userpass_test", usuario().getPassword())).isTrue();
        me(token).andExpect(status().isOk());
    }

    @Test
    void usernameOcupadoDevuelve409YConservaAmbasCuentas() throws Exception {
        String hashUsuario = usuario().getPassword();
        String hashAdmin = usuarios.findByUsername("admin_test").orElseThrow().getPassword();
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"admin_test\",\"nuevaPassword\":\"otra_clave\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ese nombre de usuario ya está en uso."));
        assertThat(usuario().getPassword()).isEqualTo(hashUsuario);
        assertThat(usuarios.findByUsername("admin_test").orElseThrow().getPassword()).isEqualTo(hashAdmin);
        me(token).andExpect(status().isOk());
    }

    @Test
    void cambiaSoloPasswordYRevocaTodosLosTokensAnteriores() throws Exception {
        String otroToken = bearer("user_test", "userpass_test");
        String tokenAdmin = bearer("admin_test", "admin_pass_test");
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevaPassword\":\"clave_nueva_prueba\"}")
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        assertThat(usuario().getPassword()).startsWith("$2").isNotEqualTo("clave_nueva_prueba");
        assertThat(encoder.matches("clave_nueva_prueba", usuario().getPassword())).isTrue();
        loginIncorrecto("user_test", "userpass_test");
        me(token).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/configuracion").header("Authorization", otroToken))
                .andExpect(status().isUnauthorized());
        me(bearer("user_test", "clave_nueva_prueba")).andExpect(status().isOk());
        me(tokenAdmin).andExpect(status().isOk());
    }

    @Test
    void cambiaSoloUsernameConservandoIdRolProfesorYPassword() throws Exception {
        Long id = usuario().getIdUsuario();
        Long profesor = usuario().getProfesor().getIdProfesor();
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"  docente_prueba  \"}")
                .andExpect(status().isNoContent());
        Usuario nuevo = usuarios.findByUsername("docente_prueba").orElseThrow();
        assertThat(nuevo.getIdUsuario()).isEqualTo(id);
        assertThat(nuevo.getRol()).isEqualTo(Rol.PROFESOR);
        assertThat(nuevo.getProfesor().getIdProfesor()).isEqualTo(profesor);
        assertThat(usuarios.existsByUsername("user_test")).isFalse();
        loginIncorrecto("user_test", "userpass_test");
        me(token).andExpect(status().isUnauthorized());
        String nuevoToken = bearer("docente_prueba", "userpass_test");
        me(nuevoToken).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("docente_prueba"));
        mvc.perform(get("/api/profesores").header("Authorization", nuevoToken)).andExpect(status().isForbidden());
    }

    @Test
    void administradorPuedeCambiarAmbasCredencialesSinProfesor() throws Exception {
        token = bearer("admin_test", "admin_pass_test");
        Long id = usuarios.findByUsername("admin_test").orElseThrow().getIdUsuario();
        cambiar("{\"passwordActual\":\"admin_pass_test\",\"nuevoUsername\":\"direccion_prueba\",\"nuevaPassword\":\"clave_direccion_prueba\"}")
                .andExpect(status().isNoContent());
        Usuario nuevo = usuarios.findByUsername("direccion_prueba").orElseThrow();
        assertThat(nuevo.getIdUsuario()).isEqualTo(id);
        assertThat(nuevo.getRol()).isEqualTo(Rol.ADMIN);
        assertThat(nuevo.getProfesor()).isNull();
        me(token).andExpect(status().isUnauthorized());
        String nuevoToken = bearer("direccion_prueba", "clave_direccion_prueba");
        mvc.perform(get("/api/profesores").header("Authorization", nuevoToken)).andExpect(status().isOk());
    }

    @Test
    void camposAjenosNoPermitenEditarOtroUsuarioNiElevarElRol() throws Exception {
        Usuario admin = usuarios.findByUsername("admin_test").orElseThrow();
        String hashAdmin = admin.getPassword();
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"docente_prueba\","
                + "\"idUsuario\":" + admin.getIdUsuario() + ",\"rol\":\"ADMIN\",\"profesor\":null}")
                .andExpect(status().isNoContent());
        Usuario nuevo = usuarios.findByUsername("docente_prueba").orElseThrow();
        assertThat(nuevo.getRol()).isEqualTo(Rol.PROFESOR);
        assertThat(nuevo.getProfesor()).isNotNull();
        assertThat(admin.getUsername()).isEqualTo("admin_test");
        assertThat(admin.getPassword()).isEqualTo(hashAdmin);
    }

    @Test
    void admitePasswordDe72BytesYConservaLosEspaciosDeLaClave() throws Exception {
        String nueva = " " + "é".repeat(35) + " ";
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevaPassword\":\"" + nueva + "\"}")
                .andExpect(status().isNoContent());
        me(bearer("user_test", nueva)).andExpect(status().isOk());
        loginIncorrecto("user_test", nueva.trim());
    }

    @Test
    void admiteUsernameDe50Caracteres() throws Exception {
        String nuevo = "a".repeat(50);
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"" + nuevo + "\"}")
                .andExpect(status().isNoContent());
        me(bearer(nuevo, "userpass_test")).andExpect(status().isOk());
    }

    @Test
    void volverAlNombreAnteriorNoReactivaLosTokensViejos() throws Exception {
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"docente_prueba\"}")
                .andExpect(status().isNoContent());
        String tokenOriginal = token;
        token = bearer("docente_prueba", "userpass_test");
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"user_test\"}")
                .andExpect(status().isNoContent());
        me(tokenOriginal).andExpect(status().isUnauthorized());
        me(token).andExpect(status().isUnauthorized());
        me(bearer("user_test", "userpass_test")).andExpect(status().isOk());
    }

    @Test
    void reutilizarUnUsernameConOtraCuentaNoAceptaElTokenAntiguo() throws Exception {
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"docente_prueba\"}")
                .andExpect(status().isNoContent());
        Usuario otro = new Usuario();
        otro.setUsername("user_test");
        otro.setPassword(encoder.encode("otra_clave_prueba"));
        otro.setRol(Rol.ADMIN);
        usuarios.saveAndFlush(otro);
        me(token).andExpect(status().isUnauthorized());
    }

    @Test
    void inicializadorNoRecreaCuentasRenombradas() throws Exception {
        long total = usuarios.count();
        cambiar("{\"passwordActual\":\"userpass_test\",\"nuevoUsername\":\"docente_prueba\"}")
                .andExpect(status().isNoContent());
        token = bearer("admin_test", "admin_pass_test");
        cambiar("{\"passwordActual\":\"admin_pass_test\",\"nuevoUsername\":\"direccion_prueba\"}")
                .andExpect(status().isNoContent());
        ReflectionTestUtils.invokeMethod(seeder, "seed");
        assertThat(usuarios.count()).isEqualTo(total);
        assertThat(usuarios.existsByUsername("user_test")).isFalse();
        assertThat(usuarios.existsByUsername("admin_test")).isFalse();
        me(bearer("docente_prueba", "userpass_test")).andExpect(status().isOk());
        me(bearer("direccion_prueba", "admin_pass_test")).andExpect(status().isOk());
    }

    @Test
    void tokenNoExponePasswordNiHashYRechazaVersionesSinSello() throws Exception {
        Jwt jwt = decoder.decode(token.substring(7));
        assertThat(jwt.getClaimAsString("credenciales")).isNotBlank()
                .doesNotContain("userpass_test").isNotEqualTo(usuario().getPassword());
        JwtClaimsSet sinSello = JwtClaimsSet.builder().subject("user_test")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60))
                .claim("roles", java.util.List.of("PROFESOR")).build();
        String antiguo = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), sinSello)).getTokenValue();
        me("Bearer " + antiguo).andExpect(status().isUnauthorized());
    }

    @Test
    void conservaLaComprobacionDeCaducidad() throws Exception {
        Jwt valido = decoder.decode(token.substring(7));
        JwtClaimsSet caducado = JwtClaimsSet.builder().claims(c -> c.putAll(valido.getClaims()))
                .issuedAt(Instant.now().minusSeconds(600)).expiresAt(Instant.now().minusSeconds(180)).build();
        String antiguo = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), caducado)).getTokenValue();
        me("Bearer " + antiguo).andExpect(status().isUnauthorized());
    }

    private Usuario usuario() {
        return usuarios.findByUsername("user_test").orElseThrow();
    }

    private String bearer(String user, String password) {
        return "Bearer " + auth.login(new LoginRequestDto(user, password)).token();
    }

    private ResultActions cambiar(String json) throws Exception {
        return mvc.perform(put("/api/auth/credenciales").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions me(String bearer) throws Exception {
        return mvc.perform(get("/api/auth/me").header("Authorization", bearer));
    }

    private void loginIncorrecto(String user, String password) throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + user + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isUnauthorized());
    }
}
