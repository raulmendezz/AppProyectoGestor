package com.example.api_bloqueoDias.dto;

import java.time.Instant;

//para id y el momento exacto de entrada y salida
public record FichajeDto(Long idFichaje, Instant entrada, Instant salida) {}
