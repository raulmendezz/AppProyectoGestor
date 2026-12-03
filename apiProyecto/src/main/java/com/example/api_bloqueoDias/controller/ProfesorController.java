package com.example.api_bloqueoDias.controller;

import com.example.api_bloqueoDias.dto.ProfesorResumenDto;
import com.example.api_bloqueoDias.dto.ImportacionProfesoresDto;
import com.example.api_bloqueoDias.model.Profesor;
import com.example.api_bloqueoDias.service.ProfesorService;
import com.example.api_bloqueoDias.service.ProfesorImportacionService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/profesores")
public class ProfesorController {
    private final ProfesorService service;
    private final ProfesorImportacionService importacionService;

    public ProfesorController(ProfesorService service, ProfesorImportacionService importacionService) {
        this.service = service;
        this.importacionService = importacionService;
    }

    @GetMapping
    public ResponseEntity<List<ProfesorResumenDto>> listar() {
        return ResponseEntity.ok(service.listar().stream().map(ProfesorResumenDto::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProfesorResumenDto> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ProfesorResumenDto.from(service.obtener(id)));
    }

    @PostMapping
    public ResponseEntity<ProfesorResumenDto> crear(@Valid @RequestBody Profesor entidad) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ProfesorResumenDto.from(service.crear(entidad)));
    }

    //operation hace q ese tenxto de parametro aparezca en Swagger
    @Operation(summary = "Importa profesores nuevos desde XML: todo o nada")

    @PostMapping(value = "/importar-xml", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportacionProfesoresDto> importarXml(@RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(importacionService.importar(archivo));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProfesorResumenDto> actualizar(@PathVariable Long id, @Valid @RequestBody Profesor entidad) {
        return ResponseEntity.ok(ProfesorResumenDto.from(service.actualizar(id, entidad)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
