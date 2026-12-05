
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.EventoAgenda;

import java.time.LocalDateTime;
import java.util.List;

/**
 * =========================================================
 * CU-16 - SERVICE: EventoAgenda
 * =========================================================
 *
 * Define las operaciones de gestión de agenda médica.
 *
 * Incluye:
 * - Consultar eventos.
 * - Consultar eventos por rango de fechas.
 * - Buscar un evento.
 * - Crear eventos.
 * - Actualizar eventos.
 * - Eliminar eventos.
 * - Verificar conflictos de horarios.
 *
 * La implementación deberá validar:
 * - Médico autenticado y activo.
 * - Rol Médico.
 * - Sucursal autorizada.
 * - Propiedad de los eventos.
 * - Fechas y datos obligatorios.
 * - Conflictos con citas y disponibilidades.
 *
 * =========================================================
 */
public interface EventoAgendaService {

    // =====================================================
    // LISTAR EVENTOS
    // =====================================================

    List<EventoAgenda> listarEventos(
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // LISTAR EVENTOS POR RANGO
    // =====================================================

    List<EventoAgenda> listarEventosPorRango(
            Long idMedico,
            Long idSucursal,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin
    );

    // =====================================================
    // BUSCAR EVENTO
    // =====================================================

    EventoAgenda buscarEvento(
            Long idEvento,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // CREAR EVENTO
    // =====================================================

    EventoAgenda crearEvento(
            Long idMedico,
            Long idSucursal,
            EventoAgenda evento
    );

    // =====================================================
    // ACTUALIZAR EVENTO
    // =====================================================

    EventoAgenda actualizarEvento(
            Long idEvento,
            Long idMedico,
            Long idSucursal,
            EventoAgenda evento
    );

    // =====================================================
    // ELIMINAR EVENTO
    // =====================================================

    void eliminarEvento(
            Long idEvento,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // VERIFICAR CONFLICTOS
    // =====================================================

    boolean existeConflictoHorario(
            Long idMedico,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            Long idEventoExcluir
    );
}
