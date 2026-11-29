package com.example.api_bloqueoDias.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambioCredencialesDto(
 @NotBlank String passwordActual,
 @Size(max = 50) String nuevoUsername,
 String nuevaPassword
) {
 @Override
 public String toString() {
  return "CambioCredencialesDto[credenciales protegidas]";
 }
}
