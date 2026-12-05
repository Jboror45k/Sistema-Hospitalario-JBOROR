package com.hospital.sistemahospitalario.dto;

import com.hospital.sistemahospitalario.model.Pago.MetodoPago;

import java.math.BigDecimal;

/**
 * =========================================================
 * DTO: Cobro de Laboratorio
 * =========================================================
 *
 * CU-10 - Cobro de Laboratorio en Caja.
 *
 * Transporta únicamente los datos necesarios para
 * procesar el pago de una orden de laboratorio.
 *
 * IMPORTANTE:
 *
 * - No es una entidad JPA.
 * - No crea ninguna tabla.
 * - No almacena el número completo de tarjeta.
 * - No almacena CVV.
 * - No recibe el monto total desde el navegador.
 * - El monto real se calcula en el servidor utilizando
 *   los precios históricos de DetalleOrdenLaboratorio.
 *
 * =========================================================
 */
public class CobroLaboratorioDTO {

    // =====================================================
    // ID DE ORDEN DE LABORATORIO
    // =====================================================

    /**
     * Orden de laboratorio que será cobrada.
     */
    private Long idOrdenLaboratorio;

    // =====================================================
    // MÉTODO DE PAGO
    // =====================================================

    /**
     * Métodos permitidos:
     *
     * - EFECTIVO
     * - VISA
     * - MASTERCARD
     * - DEBITO
     */
    private MetodoPago metodoPago;

    // =====================================================
    // MONTO RECIBIDO
    // =====================================================

    /**
     * Cantidad entregada por el paciente.
     *
     * Solo se utiliza cuando el método
     * seleccionado es EFECTIVO.
     *
     * Para pagos con tarjeta permanece null.
     */
    private BigDecimal montoRecibido;

    // =====================================================
    // ÚLTIMOS CUATRO DÍGITOS
    // =====================================================

    /**
     * Últimos cuatro dígitos de la tarjeta.
     *
     * Solo se utilizan para:
     *
     * - VISA
     * - MASTERCARD
     * - DEBITO
     *
     * Para efectivo permanece null.
     *
     * Nunca se recibe ni almacena:
     *
     * - número completo;
     * - CVV;
     * - fecha de vencimiento.
     */
    private String ultimos4Tarjeta;

    // =====================================================
    // UUID DE IDEMPOTENCIA
    // =====================================================

    /**
     * Identificador único del intento de cobro.
     *
     * Evita registrar dos veces exactamente
     * el mismo intento debido a:
     *
     * - doble clic;
     * - reenvío del formulario;
     * - actualización accidental del navegador.
     */
    private String uuidIdempotencia;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public CobroLaboratorioDTO() {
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

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(
            MetodoPago metodoPago
    ) {

        this.metodoPago =
                metodoPago;
    }

    public BigDecimal getMontoRecibido() {
        return montoRecibido;
    }

    public void setMontoRecibido(
            BigDecimal montoRecibido
    ) {

        this.montoRecibido =
                montoRecibido;
    }

    public String getUltimos4Tarjeta() {
        return ultimos4Tarjeta;
    }

    public void setUltimos4Tarjeta(
            String ultimos4Tarjeta
    ) {

        this.ultimos4Tarjeta =
                ultimos4Tarjeta;
    }

    public String getUuidIdempotencia() {
        return uuidIdempotencia;
    }

    public void setUuidIdempotencia(
            String uuidIdempotencia
    ) {

        this.uuidIdempotencia =
                uuidIdempotencia;
    }

    // =====================================================
    // MÉTODOS AUXILIARES
    // =====================================================

    /**
     * Indica si el método seleccionado
     * corresponde a efectivo.
     */
    public boolean esEfectivo() {

        return MetodoPago.EFECTIVO.equals(
                metodoPago
        );
    }

    /**
     * Indica si el método seleccionado
     * corresponde a tarjeta.
     */
    public boolean esTarjeta() {

        return MetodoPago.VISA.equals(
                metodoPago
        )
                ||
                MetodoPago.MASTERCARD.equals(
                        metodoPago
                )
                ||
                MetodoPago.DEBITO.equals(
                        metodoPago
                );
    }
}