package com.example.api_bloqueoDias.service;

import com.example.api_bloqueoDias.dto.LoginRequestDto;
import com.example.api_bloqueoDias.dto.LoginResponseDto;
import com.example.api_bloqueoDias.dto.CambioCredencialesDto;
import com.example.api_bloqueoDias.exception.CredencialesInvalidasException;
import com.example.api_bloqueoDias.exception.ReglaNegocioException;
import com.example.api_bloqueoDias.repository.UsuarioRepository;
import com.example.api_bloqueoDias.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.example.api_bloqueoDias.dto.MeDto;
import com.example.api_bloqueoDias.model.Profesor;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.nio.charset.StandardCharsets;

import com.example.api_bloqueoDias.model.Usuario;

@Service
public class AuthService {
    // Hash de relleno para evitar timing attacks cuando el usuario no existe
    private static final String DUMMY_HASH = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtTokenService jwtService;

    public AuthService(UsuarioRepository repo, PasswordEncoder encoder, JwtTokenService jwtService) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public MeDto me(String username) {
        Usuario u = repo.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado: " + username));
        Profesor p = u.getProfesor();
        MeDto.ProfesorDto pd = p == null ? null : new MeDto.ProfesorDto(p.getIdProfesor(), p.getNombre(),
                p.getApellidos(), p.getDepartamento(), p.getEspecialidad(), p.getTelefono());
        return new MeDto(u.getUsername(), u.getRol().name(), pd);
    }

    @Transactional
    public void cambiarCredenciales(String username, CambioCredencialesDto dto) {
        Usuario u = repo.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado: " + username));
        if (dto.passwordActual() == null || dto.passwordActual().isBlank()
                || dto.passwordActual().getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(dto.passwordActual(), u.getPassword())) {
            throw new CredencialesInvalidasException("La contraseña actual no es correcta.");
        }

        String nuevoUsername = dto.nuevoUsername() == null ? u.getUsername() : dto.nuevoUsername().trim();
        if (nuevoUsername.isBlank() || nuevoUsername.length() > 50) {
            throw new IllegalArgumentException("El nombre de usuario debe tener entre 1 y 50 caracteres.");
        }
        if (nuevoUsername.equals(u.getUsername()) && dto.nuevaPassword() == null) {
            throw new IllegalArgumentException("Indica un nombre de usuario diferente o una nueva contraseña.");
        }
        if (repo.findByUsername(nuevoUsername).filter(otro -> !otro.getIdUsuario().equals(u.getIdUsuario())).isPresent()) {
            throw new ReglaNegocioException("Ese nombre de usuario ya está en uso.");
        }

        String nuevaPassword = dto.nuevaPassword() == null ? dto.passwordActual() : dto.nuevaPassword();
        if (nuevaPassword.isBlank() || nuevaPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("La contraseña no puede estar vacía ni superar 72 bytes en UTF-8.");
        }
        u.setUsername(nuevoUsername);
        // Un hash nuevo también al cambiar solo el nombre invalida los tokens anteriores.
        u.setPassword(encoder.encode(nuevaPassword));
        repo.saveAndFlush(u);
    }

    public LoginResponseDto login(LoginRequestDto dto) {
        Optional<Usuario> opt = repo.findByUsername(dto.username());
        if (opt.isEmpty()) {
            encoder.matches(dto.password(), DUMMY_HASH);
            throw new CredencialesInvalidasException("Credenciales inválidas.");
        }
        Usuario u = opt.get();
        if (!encoder.matches(dto.password(), u.getPassword())) {
            throw new CredencialesInvalidasException("Credenciales inválidas.");
        }
        String token = jwtService.generarToken(u);
        return new LoginResponseDto(token, "Bearer", jwtService.getExpiracionSegundos(), u.getUsername(), u.getRol().name());
    }
}
