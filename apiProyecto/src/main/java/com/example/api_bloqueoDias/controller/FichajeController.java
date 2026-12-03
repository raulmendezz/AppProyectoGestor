package com.example.api_bloqueoDias.controller;

import com.example.api_bloqueoDias.dto.EstadoFichajeDto;
import com.example.api_bloqueoDias.dto.FichajeDto;
import com.example.api_bloqueoDias.service.FichajeService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fichajes")
public class FichajeController {
    private final FichajeService service;

    public FichajeController(FichajeService service) {
        this.service = service;
    }

    //parte de fichajes
    @Operation(summary = "Consulta si el profesor conectado tiene un fichaje abierto")
    @GetMapping("/actual")
    public ResponseEntity<EstadoFichajeDto> actual(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.actual(jwt.getSubject()));
    }

    @Operation(summary = "Registra una entrada con la hora del servidor")
    @PostMapping("/entrada")
    public ResponseEntity<FichajeDto> entrar(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.entrar(jwt.getSubject()));
    }

    @Operation(summary = "Registra la salida del fichaje abierto")
    @PostMapping("/salida")
    public ResponseEntity<FichajeDto> salir(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.salir(jwt.getSubject()));
    }
}
