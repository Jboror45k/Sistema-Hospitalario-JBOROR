
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.TareaMedica;

import java.time.LocalDateTime;
import java.util.List;

/**
 * =========================================================
 * CU-16 - SERVICE: TareaMedica
 * =========================================================
 *
 * Define las operaciones del panel lateral TaskPanel.
 *
 * Funcionalidades:
 *
 * - Listar tareas del médico.
 * - Consultar tareas por fecha.
 * - Filtrar pendientes y completadas.
 * - Crear tareas.
 * - Completar tareas.
 * - Regresar tareas a pendientes.
 * - Eliminar tareas.
 * - Contar tareas por estado.
 *
 * Seguridad:
 *
 * - Médico autenticado y activo.
 * - Rol Médico.
 * - Sucursal autorizada.
 * - Propiedad de las tareas.
 *
 * =========================================================
 */
public interface TareaMedicaService {

    // =====================================================
    // LISTAR TODAS LAS TAREAS
    // =====================================================

    List<TareaMedica> listarTareas(
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // LISTAR TAREAS POR FECHA
    // =====================================================

    List<TareaMedica> listarTareasPorFecha(
            Long idMedico,
            Long idSucursal,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin
    );

    // =====================================================
    // FILTRAR POR ESTADO
    // =====================================================

    List<TareaMedica> filtrarPorEstado(
            Long idMedico,
            Long idSucursal,
            Boolean completada
    );

    // =====================================================
    // BUSCAR TAREA PROPIA
    // =====================================================

    TareaMedica buscarTarea(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // CREAR TAREA
    // =====================================================

    TareaMedica crearTarea(
            Long idMedico,
            Long idSucursal,
            TareaMedica tarea
    );

    // =====================================================
    // COMPLETAR TAREA
    // =====================================================

    TareaMedica completarTarea(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // MARCAR COMO PENDIENTE
    // =====================================================

    TareaMedica marcarPendiente(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // ELIMINAR TAREA
    // =====================================================

    void eliminarTarea(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // CONTAR TAREAS POR ESTADO
    // =====================================================

    long contarTareas(
            Long idMedico,
            Long idSucursal,
            Boolean completada
    );
}
