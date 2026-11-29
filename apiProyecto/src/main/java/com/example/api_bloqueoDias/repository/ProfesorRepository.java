package com.example.api_bloqueoDias.repository;
import com.example.api_bloqueoDias.model.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ProfesorRepository extends JpaRepository<Profesor, Long> {
 boolean existsByDniIgnoreCase(String dni);
 // Bloqueo compatible con MariaDB de XAMPP y MySQL, sin añadir FOR UPDATE OF.
 @Query(value = "SELECT * FROM profesores WHERE id_profesor = :id FOR UPDATE", nativeQuery = true)
 Optional<Profesor> bloquearParaFichaje(@Param("id") Long id);
}
