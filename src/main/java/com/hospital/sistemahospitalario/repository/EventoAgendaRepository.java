
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.EventoAgenda;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CU-16 - REPOSITORY: EventoAgenda
 * =========================================================
 *
 * Administra los eventos de la agenda médica.
 *
 * Permite:
 *
 * - Consultar eventos del médico por sucursal.
 * - Buscar eventos por identificador y propietario.
 * - Consultar eventos dentro de un rango de fechas.
 * - Detectar eventos que se cruzan con otros horarios.
 *
 * La autorización definitiva se realizará en el Service.
 *
 * =========================================================
 */
public interface EventoAgendaRepository
        extends JpaRepository<EventoAgenda, Long> {

    // =====================================================
    // EVENTOS DEL MÉDICO POR SUCURSAL
    // =====================================================

    List<EventoAgenda>
    findByMedicoIdUsuarioAndSucursalIdSucursalOrderByFechaInicioAsc(
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR EVENTO DEL MÉDICO
    // =====================================================

    Optional<EventoAgenda>
    findByIdEventoAndMedicoIdUsuarioAndSucursalIdSucursal(
            Long idEvento,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // EVENTOS DENTRO DE UN RANGO DE FECHAS
    // =====================================================

    @Query("""
            SELECT e
            FROM EventoAgenda e
            WHERE e.medico.idUsuario = :idMedico
              AND e.sucursal.idSucursal = :idSucursal
              AND e.fechaInicio < :fechaFin
              AND e.fechaFin > :fechaInicio
            ORDER BY e.fechaInicio ASC
            """)
    List<EventoAgenda> buscarEventosEnRango(
            @Param("idMedico") Long idMedico,
            @Param("idSucursal") Long idSucursal,
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin
    );

    // =====================================================
    // COMPROBAR CONFLICTOS DE HORARIO
    // =====================================================

    @Query("""
            SELECT CASE WHEN COUNT(e) > 0
                        THEN true
                        ELSE false END
            FROM EventoAgenda e
            WHERE e.medico.idUsuario = :idMedico
              AND e.fechaInicio < :fechaFin
              AND e.fechaFin > :fechaInicio
              AND (:idEventoExcluir IS NULL
                   OR e.idEvento <> :idEventoExcluir)
            """)
    boolean existeConflictoHorario(
            @Param("idMedico") Long idMedico,
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin,
            @Param("idEventoExcluir") Long idEventoExcluir
    );
}
