package com.example.api_bloqueoDias.repository;

import com.example.api_bloqueoDias.model.Fichaje;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FichajeRepository extends JpaRepository<Fichaje, Long> {
    Optional<Fichaje> findByProfesorIdProfesorAndSalidaIsNull(Long idProfesor);
}
