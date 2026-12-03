package com.example.api_bloqueoDias.dto;

import com.example.api_bloqueoDias.model.EstadoSolicitud;
import jakarta.validation.constraints.NotNull;
//este recor es para q el cliente solo pueda cambiar el estado y nada mas
public record CambioEstadoDto(@NotNull EstadoSolicitud estado) {}
