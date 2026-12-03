package com.example.api_bloqueoDias.service;

import com.example.api_bloqueoDias.dto.ResumenDiaDTO;
import com.example.api_bloqueoDias.repository.SesionHorarioConsultaRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SesionHorarioConsultaService {
    private final SesionHorarioConsultaRepository repository;

    public SesionHorarioConsultaService(SesionHorarioConsultaRepository repository) {
        this.repository = repository;
    }

    public List<ResumenDiaDTO> resumenPorDia() {

        List<ResumenDiaDTO> resultado = new ArrayList<>();

        for (Object[] fila : repository.contarPorDia()) {
            int dia = ((Number) fila[0]).intValue();
            long total = ((Number) fila[1]).longValue();

            resultado.add(new ResumenDiaDTO(dia, total));
        }

        return resultado;


    }
}
