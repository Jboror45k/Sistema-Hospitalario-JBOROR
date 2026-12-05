package com.hospital.sistemahospitalario.dto;

import com.hospital.sistemahospitalario.model.Pago.MetodoPago;

import java.math.BigDecimal;

/**
 * =========================================================
 * DTO: Cobro de Consulta
 * =========================================================
 *
 * Transporta los datos necesarios para realizar
 * el cobro presencial de una consulta médica.
 *
 * Pertenece al:
 *
 * CU-06 - Cobro de Consulta en Caja.
 *
 * IMPORTANTE:
 *
 * - No es una entidad JPA.
 * - No crea ninguna tabla.
 * - No almacena números completos de tarjeta.
 * - No almacena CVV.
 * - El monto real de la consulta se obtiene desde
 *   la base de datos y nunca desde el navegador.
 * =========================================================
 */
public class CobroConsultaDTO {

    // =====================================================
    // ID DE CITA
    // =====================================================

    /**
     * Cita que será cobrada.
     */
    private Long idCita;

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
     * Solamente se utiliza cuando el método
     * seleccionado es EFECTIVO.
     *
     * Para pagos con tarjeta debe permanecer null.
     */
    private BigDecimal montoRecibido;

    // =====================================================
    // ÚLTIMOS CUATRO DÍGITOS
    // =====================================================

    /**
     * Últimos cuatro dígitos utilizados como referencia
     * cuando el pago se realiza mediante tarjeta.
     *
     * Para efectivo debe permanecer null.
     *
     * Nunca se recibe ni almacena el número completo
     * de tarjeta en CU-06.
     */
    private String ultimos4Tarjeta;

    // =====================================================
    // UUID DE IDEMPOTENCIA
    // =====================================================

    /**
     * Identificador único del intento de cobro.
     *
     * Evita registrar dos veces el mismo pago
     * por doble clic o reenvío del formulario.
     */
    private String uuidIdempotencia;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public CobroConsultaDTO() {
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdCita() {
        return idCita;
    }

    public void setIdCita(
            Long idCita
    ) {

        this.idCita =
                idCita;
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
     * Indica si el método seleccionado corresponde
     * a un pago en efectivo.
     */
    public boolean esEfectivo() {

        return MetodoPago.EFECTIVO.equals(
                metodoPago
        );
    }

    /**
     * Indica si el método seleccionado corresponde
     * a algún tipo de tarjeta.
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