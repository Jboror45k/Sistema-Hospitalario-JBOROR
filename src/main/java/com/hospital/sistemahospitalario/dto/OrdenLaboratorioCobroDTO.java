package com.hospital.sistemahospitalario.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * =========================================================
 * DTO: Orden de Laboratorio para Cobro
 * =========================================================
 *
 * CU-10 - Cobro de Laboratorio en Caja.
 *
 * Representa la información que necesita visualizar
 * el cajero al buscar órdenes pendientes.
 *
 * Se utiliza principalmente para mostrar:
 *
 * - Número de orden.
 * - Paciente.
 * - DPI.
 * - Cantidad de exámenes.
 * - Fecha de creación.
 * - Monto total.
 * - Sucursal.
 *
 * IMPORTANTE:
 *
 * - No es una entidad JPA.
 * - No crea ninguna tabla.
 * - El monto es calculado por el servidor.
 * - La fecha utiliza OffsetDateTime porque
 *   OrdenLaboratorio maneja ese mismo tipo.
 *
 * =========================================================
 */
public class OrdenLaboratorioCobroDTO {

    // =====================================================
    // IDENTIFICADOR
    // =====================================================

    private Long idOrdenLaboratorio;

    // =====================================================
    // NÚMERO DE ORDEN
    // =====================================================

    private String numeroOrden;

    // =====================================================
    // PACIENTE
    // =====================================================

    private String nombrePaciente;

    // =====================================================
    // DPI
    // =====================================================

    private String dpi;

    // =====================================================
    // CANTIDAD DE EXÁMENES
    // =====================================================

    private int cantidadExamenes;

    // =====================================================
    // FECHA DE CREACIÓN
    // =====================================================

    /**
     * Se utiliza OffsetDateTime para mantener
     * compatibilidad directa con OrdenLaboratorio.
     */
    private OffsetDateTime fechaHoraCreacion;

    // =====================================================
    // MONTO TOTAL
    // =====================================================

    private BigDecimal montoTotal;

    // =====================================================
    // SUCURSAL
    // =====================================================

    private String nombreSucursal;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public OrdenLaboratorioCobroDTO() {
    }

    // =====================================================
    // CONSTRUCTOR COMPLETO
    // =====================================================

    public OrdenLaboratorioCobroDTO(
            Long idOrdenLaboratorio,
            String numeroOrden,
            String nombrePaciente,
            String dpi,
            int cantidadExamenes,
            OffsetDateTime fechaHoraCreacion,
            BigDecimal montoTotal,
            String nombreSucursal
    ) {

        this.idOrdenLaboratorio =
                idOrdenLaboratorio;

        this.numeroOrden =
                numeroOrden;

        this.nombrePaciente =
                nombrePaciente;

        this.dpi =
                dpi;

        this.cantidadExamenes =
                cantidadExamenes;

        this.fechaHoraCreacion =
                fechaHoraCreacion;

        this.montoTotal =
                montoTotal;

        this.nombreSucursal =
                nombreSucursal;
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdOrdenLaboratorio() {
        return idOrdenLaboratorio;
    }

    public void setIdOrdenLaboratorio(
            Long idOrdenLaboratorio
    ) {

        this.idOrdenLaboratorio =
                idOrdenLaboratorio;
    }

    public String getNumeroOrden() {
        return numeroOrden;
    }

    public void setNumeroOrden(
            String numeroOrden
    ) {

        this.numeroOrden =
                numeroOrden;
    }

    public String getNombrePaciente() {
        return nombrePaciente;
    }

    public void setNombrePaciente(
            String nombrePaciente
    ) {

        this.nombrePaciente =
                nombrePaciente;
    }

    public String getDpi() {
        return dpi;
    }

    public void setDpi(
            String dpi
    ) {

        this.dpi =
                dpi;
    }

    public int getCantidadExamenes() {
        return cantidadExamenes;
    }

    public void setCantidadExamenes(
            int cantidadExamenes
    ) {

        this.cantidadExamenes =
                cantidadExamenes;
    }

    public OffsetDateTime getFechaHoraCreacion() {
        return fechaHoraCreacion;
    }

    public void setFechaHoraCreacion(
            OffsetDateTime fechaHoraCreacion
    ) {

        this.fechaHoraCreacion =
                fechaHoraCreacion;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(
            BigDecimal montoTotal
    ) {

        this.montoTotal =
                montoTotal;
    }

    public String getNombreSucursal() {
        return nombreSucursal;
    }

    public void setNombreSucursal(
            String nombreSucursal
    ) {

        this.nombreSucursal =
                nombreSucursal;
    }
}