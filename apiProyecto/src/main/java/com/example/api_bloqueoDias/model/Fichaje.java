package com.example.api_bloqueoDias.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "fichajes", indexes = @Index(name = "idx_fichajes_profesor_salida", columnList = "id_profesor,salida"))
@Getter
@Setter
@NoArgsConstructor
public class Fichaje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idFichaje;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_profesor", nullable = false)
    private Profesor profesor;
    @NotNull
    @Column(nullable = false, updatable = false)
    private Instant entrada;
    private Instant salida;
}
