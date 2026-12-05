
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.MovimientoInventario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * =========================================================
 * SERVICE: MovimientoInventarioService
 * =========================================================
 *
 * CU-15 - Bitácora de Movimientos de Inventario.
 *
 * Define las operaciones necesarias para:
 *
 * - Consultar el historial de movimientos.
 * - Filtrar por medicamento, sucursal, tipo y usuario.
 * - Buscar por número de referencia.
 * - Registrar movimientos manuales.
 * - Consultar el detalle de un movimiento.
 * - Activar y desactivar registros.
 *
 * Reglas importantes:
 *
 * - Los movimientos se registran por sucursal.
 * - El despacho automático pertenece al CU-11.
 * - Nunca se permite stock negativo.
 * - La actualización del inventario y el movimiento
 *   deben formar parte de la misma transacción.
 * - Activar o desactivar NO modifica el stock.
 *
 * =========================================================
 */
public interface MovimientoInventarioService {

    // =====================================================
    // CONSULTAR BITÁCORA CON FILTROS
    // =====================================================

    Page<MovimientoInventario> buscarMovimientos(
            Long idUsuario,
            Long idSucursal,
            Long idMedicamento,
            MovimientoInventario.TipoMovimiento tipo,
            String numeroReferencia,
            Long idUsuarioResponsable,
            Boolean estado,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            Pageable pageable
    );

    // =====================================================
    // CONSULTAR DETALLE
    // =====================================================

    MovimientoInventario buscarPorId(
            Long idMovimiento,
            Long idUsuario
    );

    // =====================================================
    // REGISTRAR MOVIMIENTO MANUAL
    // =====================================================

    MovimientoInventario registrarMovimiento(
            Long idUsuario,
            Long idMedicamento,
            Long idSucursal,
            MovimientoInventario.TipoMovimiento tipo,
            Integer cantidad,
            BigDecimal costoUnitario,
            String numeroReferencia,
            String motivo
    );

    // =====================================================
    // ACTIVAR / DESACTIVAR REGISTRO
    // =====================================================

    void cambiarEstado(
            Long idMovimiento,
            Long idUsuario,
            boolean activar
    );
}
