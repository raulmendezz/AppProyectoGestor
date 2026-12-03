package com.example.api_bloqueoDias.dto;

// clase para llevar datos
public class ResumenDiaDTO {

    private int diaSemana;

    private long totalSesiones;

    public ResumenDiaDTO(int diaSemana, long totalSesiones) {
        this.diaSemana = diaSemana;
        this.totalSesiones = totalSesiones;
    }

    public int getDiaSemana() {
        return diaSemana;
    }

    public long getTotalSesiones() {
        return totalSesiones;
    }
}