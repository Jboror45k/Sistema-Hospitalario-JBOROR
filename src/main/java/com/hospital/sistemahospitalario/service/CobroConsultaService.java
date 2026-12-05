package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.CobroConsultaDTO;
import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Pago;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICIO: Cobro de Consulta
 * =========================================================
 *
 * CU-06 - Cobro de Consulta en Caja.
 *
 * Define las operaciones necesarias para realizar
 * el cobro presencial de una consulta médica.
 *
 * SEGURIDAD POR SUCURSAL:
 *
 * - El cajero solamente puede buscar citas de su sucursal.
 * - El cajero solamente puede cobrar citas de su sucursal.
 * - Los comprobantes solamente pueden consultarse
 *   dentro de la sucursal correspondiente.
 *
 * =========================================================
 */
public interface CobroConsultaService {

    // =====================================================
    // BUSCAR POR NÚMERO DE CITA Y SUCURSAL
    // =====================================================

    /**
     * Busca una cita PENDIENTE_PAGO mediante su número,
     * limitada a la sucursal del cajero.
     */
    Optional<Cita> buscarCitaPendientePorNumero(
            Long idCita,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR POR DPI Y SUCURSAL
    // =====================================================

    /**
     * Busca citas PENDIENTE_PAGO asociadas al DPI,
     * únicamente dentro de la sucursal del cajero.
     */
    List<Cita> buscarCitasPendientesPorDpi(
            String dpi,
            Long idSucursal
    );

    // =====================================================
    // PROCESAR COBRO
    // =====================================================

    /**
     * Procesa el cobro presencial.
     *
     * Además de las reglas normales del CU-06,
     * debe comprobar que la cita pertenezca
     * a la sucursal del cajero.
     */
    Pago registrarCobro(
            CobroConsultaDTO cobroConsultaDTO,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR PAGO APROBADO DE UNA CITA Y SUCURSAL
    // =====================================================

    /**
     * Obtiene el pago APROBADO de una cita,
     * únicamente cuando pertenece a la sucursal indicada.
     */
    Optional<Pago> buscarPagoAprobadoPorCita(
            Long idCita,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR POR NÚMERO DE TRANSACCIÓN Y SUCURSAL
    // =====================================================

    /**
     * Recupera un pago mediante su número de transacción,
     * limitado a la sucursal correspondiente.
     */
    Optional<Pago> buscarPorNumeroTransaccion(
            String numeroTransaccion,
            Long idSucursal
    );

    // =====================================================
    // COMPROBAR SI YA ESTÁ PAGADA EN LA SUCURSAL
    // =====================================================

    /**
     * Comprueba si la cita ya posee un pago APROBADO
     * dentro de la sucursal indicada.
     */
    boolean citaYaPagada(
            Long idCita,
            Long idSucursal
    );
}