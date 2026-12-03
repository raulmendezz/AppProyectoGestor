package com.example.api_bloqueoDias.controller;

import com.example.api_bloqueoDias.dto.ResumenDiaDTO;
import com.example.api_bloqueoDias.service.SesionHorarioConsultaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/consultas")
public class ConsultasController {
    private final SesionHorarioConsultaService service;

    public ConsultasController(SesionHorarioConsultaService service) {
        this.service = service;
    }

    //responde a GET /api/consultas/sesiones-por-dia
    //le pide todos los datos al service -> DTO
    @GetMapping("/sesiones-por-dia")
    public List<ResumenDiaDTO> sesionesPorDia() {
        return service.resumenPorDia();
    }
}
