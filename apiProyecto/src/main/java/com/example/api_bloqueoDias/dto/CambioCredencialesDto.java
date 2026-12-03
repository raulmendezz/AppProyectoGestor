package com.example.api_bloqueoDias.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

//clase de solo datos
//esto es lo que el cliente envia para cambiar su usuario y/o contraseña.
public record CambioCredencialesDto(
        @NotBlank String passwordActual,
        @Size(max = 50) String nuevoUsername,
        String nuevaPassword
) {
//este toString es para evitar q si se imprime el objeto se vean las contraseñas
    @Override
    public String toString() {
        return "CambioCredencialesDto[credenciales protegidas]";
    }
}