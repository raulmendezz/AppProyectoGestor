package com.example.api_bloqueoDias.service;

import com.example.api_bloqueoDias.dto.EstadoFichajeDto;
import com.example.api_bloqueoDias.dto.FichajeDto;
import com.example.api_bloqueoDias.exception.ReglaNegocioException;
import com.example.api_bloqueoDias.model.Fichaje;
import com.example.api_bloqueoDias.model.Profesor;
import com.example.api_bloqueoDias.model.Usuario;
import com.example.api_bloqueoDias.repository.FichajeRepository;
import com.example.api_bloqueoDias.repository.ProfesorRepository;
import com.example.api_bloqueoDias.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.time.Clock;
import java.time.Instant;

@Service
public class FichajeService {
    private final FichajeRepository repo;
    private final ProfesorRepository profesores;
    private final UsuarioRepository usuarios;
    private final Clock reloj;

    public FichajeService(FichajeRepository repo, ProfesorRepository profesores, UsuarioRepository usuarios, Clock reloj) {
        this.repo = repo;
        this.profesores = profesores;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public EstadoFichajeDto actual(String username) {
        Profesor profesor = profesorDe(username);
        return repo.findByProfesorIdProfesorAndSalidaIsNull(profesor.getIdProfesor())
                .map(f -> new EstadoFichajeDto(true, dto(f)))
                .orElseGet(() -> new EstadoFichajeDto(false, null));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FichajeDto entrar(String username) {
        Profesor profesor = bloquearProfesor(username);
        if (repo.findByProfesorIdProfesorAndSalidaIsNull(profesor.getIdProfesor()).isPresent()) {
            throw new ReglaNegocioException("Ya tienes un fichaje abierto. Registra primero la salida.");
        }
        Fichaje fichaje = new Fichaje();
        fichaje.setProfesor(profesor);
        fichaje.setEntrada(reloj.instant());
        return dto(repo.saveAndFlush(fichaje));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FichajeDto salir(String username) {
        Profesor profesor = bloquearProfesor(username);
        Fichaje fichaje = repo.findByProfesorIdProfesorAndSalidaIsNull(profesor.getIdProfesor())
                .orElseThrow(() -> new ReglaNegocioException("No tienes ningún fichaje abierto."));
        Instant salida = reloj.instant();
        if (salida.isBefore(fichaje.getEntrada())) {
            throw new ReglaNegocioException("La hora del servidor es anterior a la entrada. Revisa el reloj del servidor.");
        }
        fichaje.setSalida(salida);
        return dto(repo.saveAndFlush(fichaje));
    }

    private Profesor profesorDe(String username) {
        Usuario usuario = usuarios.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado: " + username));
        if (usuario.getProfesor() == null) {
            throw new ReglaNegocioException("Tu usuario no tiene ningún profesor enlazado.");
        }
        return usuario.getProfesor();
    }

    private Profesor bloquearProfesor(String username) {
        // Las entradas y salidas del mismo profesor esperan a que termine la anterior.
        // READ_COMMITTED permite leer el resultado confirmado de la petición anterior.
        return profesores.bloquearParaFichaje(profesorDe(username).getIdProfesor())
                .orElseThrow(() -> new EntityNotFoundException("Profesor no encontrado."));
    }

    private FichajeDto dto(Fichaje fichaje) {
        return new FichajeDto(fichaje.getIdFichaje(), fichaje.getEntrada(), fichaje.getSalida());
    }
}
