
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.TareaMedica;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CU-16 - REPOSITORY: TareaMedica
 * =========================================================
 *
 * Administra las tareas personales del médico.
 *
 * Permite:
 *
 * - Consultar las tareas del médico por sucursal.
 * - Buscar una tarea verificando su propietario.
 * - Filtrar tareas pendientes y completadas.
 * - Consultar tareas por fecha límite.
 * - Contar las tareas de cada estado.
 *
 * Las validaciones de rol, usuario activo y sucursal
 * se realizarán adicionalmente en la capa Service.
 *
 * =========================================================
 */
public interface TareaMedicaRepository
        extends JpaRepository<TareaMedica, Long> {

    // =====================================================
    // TODAS LAS TAREAS DEL MÉDICO
    // =====================================================

    List<TareaMedica>
    findByMedicoIdUsuarioAndSucursalIdSucursalOrderByFechaLimiteAsc(
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR TAREA POR PROPIETARIO Y SUCURSAL
    // =====================================================

    Optional<TareaMedica>
    findByIdTareaAndMedicoIdUsuarioAndSucursalIdSucursal(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // FILTRAR POR ESTADO
    // =====================================================

    List<TareaMedica>
    findByMedicoIdUsuarioAndSucursalIdSucursalAndCompletadaOrderByFechaLimiteAsc(
            Long idMedico,
            Long idSucursal,
            Boolean completada
    );

    // =====================================================
    // CONSULTAR TAREAS POR RANGO DE FECHAS
    // =====================================================

    @Query("""
            SELECT t
            FROM TareaMedica t
            WHERE t.medico.idUsuario = :idMedico
              AND t.sucursal.idSucursal = :idSucursal
              AND t.fechaLimite >= :fechaInicio
              AND t.fechaLimite < :fechaFin
            ORDER BY t.fechaLimite ASC
            """)
    List<TareaMedica> buscarTareasPorFecha(
            @Param("idMedico") Long idMedico,
            @Param("idSucursal") Long idSucursal,
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin
    );

    // =====================================================
    // CONTAR TAREAS SEGÚN ESTADO
    // =====================================================

    long countByMedicoIdUsuarioAndSucursalIdSucursalAndCompletada(
            Long idMedico,
            Long idSucursal,
            Boolean completada
    );
}
