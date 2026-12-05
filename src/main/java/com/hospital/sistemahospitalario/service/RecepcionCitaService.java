package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Usuario;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE: RecepcionCitaService
 * =========================================================
 *
 * CU-05: Recepción y Verificación de Cita.
 *
 * Responsabilidades:
 *
 * - Buscar citas por número y sucursal.
 * - Buscar citas activas por DPI y sucursal.
 * - Consultar historial de citas por DPI y sucursal.
 * - Verificar existencia global del paciente.
 * - Registrar llegada únicamente en la sucursal autorizada.
 * - Clasificar emergencias únicamente en la sucursal.
 * - Consultar médicos válidos para reasignación.
 * - Reasignar médicos respetando sucursal,
 *   especialidad y disponibilidad.
 *
 * SEGURIDAD POR SUCURSAL:
 *
 * El recepcionista solamente puede consultar y modificar
 * citas pertenecientes a su propia sucursal.
 *
 * El paciente continúa siendo global, ya que puede
 * tener citas en diferentes sucursales.
 *
 * =========================================================
 */
public interface RecepcionCitaService {

    // =====================================================
    // BUSCAR POR NÚMERO DE CITA Y SUCURSAL
    // =====================================================

    Optional<Cita> buscarPorNumeroCita(
            Long idCita,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR CITAS ACTIVAS POR DPI Y SUCURSAL
    // =====================================================

    /**
     * Estados activos considerados por recepción:
     *
     * - PENDIENTE_PAGO
     * - PAGADA
     * - PACIENTE_PRESENTE
     */
    List<Cita> buscarCitasActivasPorDpi(
            String dpi,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR TODAS LAS CITAS POR DPI Y SUCURSAL
    // =====================================================

    /**
     * Permite consultar las citas del paciente
     * únicamente dentro de la sucursal del recepcionista.
     *
     * Esto permite identificar citas canceladas,
     * expiradas, atendidas, etc.
     */
    List<Cita> buscarTodasPorDpi(
            String dpi,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR PACIENTE
    // BÚSQUEDA GLOBAL
    // =====================================================

    /**
     * El paciente no se limita por sucursal.
     *
     * Un mismo paciente puede tener citas en
     * diferentes sedes.
     */
    Optional<Usuario> buscarPacientePorDpi(
            String dpi
    );

    // =====================================================
    // VERIFICAR EXISTENCIA DEL PACIENTE
    // BÚSQUEDA GLOBAL
    // =====================================================

    boolean existePacientePorDpi(
            String dpi
    );

    // =====================================================
    // REGISTRAR LLEGADA
    // FLUJO NORMAL / cu-05
    // ====================================================

    /**
     * Registra la llegada únicamente cuando la cita
     * pertenece a la sucursal indicada.
     *
     * PAGADA -> PACIENTE_PRESENTE
     */
    Cita registrarLlegada(
            Long idCita,
            Long idSucursal
    );

    // =====================================================
    // FA01 / FA08
    // CLASIFICAR COMO EMERGENCIA
    // =====================================================

    /**
     * Clasifica la cita como EMERGENCIA únicamente
     * cuando pertenece a la sucursal autorizada.
     */
    Cita clasificarComoEmergencia(
            Long idCita,
            Long idSucursal
    );

    // =====================================================
    // FA07
    // MÉDICOS DISPONIBLES PARA REASIGNACIÓN
    // =====================================================

    /**
     * La cita primero debe pertenecer a la sucursal
     * del recepcionista.
     *
     * Después se aplican las reglas existentes:
     *
     * - médico activo;
     * - rol Médico;
     * - misma sucursal;
     * - misma especialidad;
     * - diferente al médico actual;
     * - disponibilidad en el horario de la cita.
     */
    List<Usuario> buscarMedicosDisponiblesParaReasignacion(
            Long idCita,
            Long idSucursal
    );

    // =====================================================
    // FA07
    // REASIGNAR MÉDICO
    // =====================================================

    /**
     * Reasigna el médico solamente si:
     *
     * - la cita pertenece a la sucursal autorizada;
     * - el estado permite reasignación;
     * - el nuevo médico es válido;
     * - pertenece a la misma sucursal;
     * - pertenece a la misma especialidad;
     * - está disponible en el horario correspondiente.
     */
    Cita reasignarMedico(
            Long idCita,
            Long idNuevoMedico,
            String notaReasignacion,
            Long idSucursal
    );
}