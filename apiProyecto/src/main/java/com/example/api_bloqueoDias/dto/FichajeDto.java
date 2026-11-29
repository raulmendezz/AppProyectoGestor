package com.example.api_bloqueoDias.dto;

import java.time.Instant;

public record FichajeDto(Long idFichaje, Instant entrada, Instant salida) {}
