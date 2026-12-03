package com.example.api_bloqueoDias.security;

import com.example.api_bloqueoDias.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
public class JwtTokenService {
    private final JwtEncoder encoder;
    @Value("${app.security.jwt-expiracion-minutos:60}")
    private long expiracionMinutos;
    @Value("${app.security.jwt-secret}")
    private String jwtSecret;

    public JwtTokenService(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public String generarToken(Usuario usuario) {
        Instant now = Instant.now();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getUsername())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiracionMinutos * 60))
                .claim("roles", List.of(usuario.getRol().name()))
                .claim("credenciales", selloCredenciales(usuario))
                .build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public boolean credencialesVigentes(Jwt jwt, Usuario usuario) {
        Object sello = jwt.getClaims().get("credenciales");
        return sello instanceof String texto && MessageDigest.isEqual(
                selloCredenciales(usuario).getBytes(StandardCharsets.UTF_8), texto.getBytes(StandardCharsets.UTF_8));
    }

    // El token lleva un sello HMAC, nunca la contraseña ni su hash BCrypt.
    private String selloCredenciales(Usuario usuario) {
        String datos = "credenciales:" + usuario.getIdUsuario() + ":" + usuario.getUsername()
                + ":" + usuario.getRol().name() + ":" + usuario.getPassword();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(datos.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se ha podido comprobar el estado de las credenciales.", ex);
        }
    }

    public long getExpiracionSegundos() {
        return expiracionMinutos * 60;
    }
}
