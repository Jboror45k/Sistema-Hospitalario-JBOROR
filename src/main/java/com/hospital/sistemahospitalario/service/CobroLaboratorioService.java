package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.CobroLaboratorioDTO;
import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.Pago;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICIO: Cobro de Laboratorio
 * =========================================================
 *
 * CU-10 - Cobro de Laboratorio en Caja.
 *
 * Define las operaciones necesarias para:
 *
 * - Buscar órdenes pendientes.
 * - Buscar por número de orden.
 * - Buscar por DPI.
 * - Restringir todas las operaciones por sucursal.
 * - Consultar los exámenes de una orden.
 * - Calcular el monto total desde precios históricos.
 * - Procesar efectivo o tarjeta.
 * - Registrar el pago.
 * - Cambiar la orden de PENDIENTE a EN_PROCESO.
 * - Recuperar comprobantes.
 *
 * SEGURIDAD:
 *
 * - El cajero solamente puede consultar órdenes
 *   pertenecientes a su sucursal.
 *
 * - El cajero solamente puede cobrar órdenes internas.
 *
 * - Una orden solamente puede cobrarse cuando
 *   se encuentra PENDIENTE.
 *
 * - El monto nunca se obtiene desde el navegador.
 *
 * =========================================================
 */
public interface CobroLaboratorioService {

    // =====================================================
    // BUSCAR POR NÚMERO DE ORDEN
    // =====================================================

    /**
     * Busca una orden interna PENDIENTE mediante
     * su número de orden.
     *
     * La búsqueda queda limitada a la sucursal
     * del cajero.
     */
    Optional<OrdenLaboratorio> buscarOrdenPendientePorNumero(
            String numeroOrden,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR POR DPI
    // =====================================================

    /**
     * Busca todas las órdenes internas PENDIENTES
     * asociadas al DPI indicado.
     *
     * Solamente devuelve órdenes pertenecientes
     * a la sucursal del cajero.
     */
    List<OrdenLaboratorio> buscarOrdenesPendientesPorDpi(
            String dpi,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    /**
     * Busca una orden PENDIENTE mediante su ID.
     *
     * Se utiliza principalmente cuando el cajero
     * selecciona una orden de los resultados obtenidos
     * mediante DPI.
     *
     * También protege contra manipulación manual del ID.
     */
    Optional<OrdenLaboratorio> buscarOrdenPendientePorId(
            Long idOrdenLaboratorio,
            Long idSucursal
    );

    // =====================================================
    // LISTAR DETALLES
    // =====================================================

    /**
     * Obtiene los exámenes pertenecientes a una orden.
     *
     * Primero debe comprobar que la orden pertenece
     * a la sucursal indicada.
     */
    List<DetalleOrdenLaboratorio> listarDetallesOrden(
            Long idOrdenLaboratorio,
            Long idSucursal
    );

    // =====================================================
    // CALCULAR TOTAL
    // =====================================================

    /**
     * Calcula el monto total de la orden utilizando
     * exclusivamente los precios históricos almacenados
     * en DetalleOrdenLaboratorio.
     *
     * Nunca utiliza el precio actual del catálogo.
     */
    BigDecimal calcularMontoTotal(
            Long idOrdenLaboratorio,
            Long idSucursal
    );

    // =====================================================
    // REGISTRAR COBRO
    // =====================================================

    /**
     * Procesa el cobro de laboratorio.
     *
     * Debe:
     *
     * - validar la orden;
     * - validar sucursal;
     * - impedir órdenes externas;
     * - impedir doble cobro;
     * - validar idempotencia;
     * - calcular el monto en servidor;
     * - procesar efectivo o tarjeta;
     * - registrar el pago;
     * - cambiar PENDIENTE -> EN_PROCESO solamente
     *   cuando el pago quede APROBADO.
     */
    Pago registrarCobro(
            CobroLaboratorioDTO cobroLaboratorioDTO,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR PAGO APROBADO DE UNA ORDEN
    // =====================================================

    /**
     * Obtiene el pago APROBADO asociado
     * específicamente a una orden de laboratorio.
     */
    Optional<Pago> buscarPagoAprobadoPorOrden(
            Long idOrdenLaboratorio,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR COMPROBANTE
    // =====================================================

    /**
     * Recupera un pago de laboratorio mediante
     * su número de transacción.
     *
     * Solamente puede recuperarse cuando pertenece
     * a la sucursal indicada.
     */
    Optional<Pago> buscarPorNumeroTransaccion(
            String numeroTransaccion,
            Long idSucursal
    );

    // =====================================================
    // COMPROBAR SI YA FUE PAGADA
    // =====================================================

    /**
     * Comprueba si la orden ya posee
     * un pago APROBADO.
     */
    boolean ordenYaPagada(
            Long idOrdenLaboratorio,
            Long idSucursal
    );
}