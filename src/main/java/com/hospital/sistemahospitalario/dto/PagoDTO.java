package com.hospital.sistemahospitalario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * DTO: Pago
 * =========================================================
 * Recibe los datos ingresados por el paciente en el
 * formulario de pago del CU-04.
 *
 * IMPORTANTE:
 *
 * - No es una entidad JPA.
 * - No crea ninguna tabla.
 * - El número completo de tarjeta no se almacena.
 * - El CVV no se almacena.
 * - El monto no se recibe desde el navegador; el sistema
 *   lo determinará para evitar modificaciones del cliente.
 * =========================================================
 */
public class PagoDTO {

    /**
     * Número de tarjeta ficticia utilizada para realizar
     * el pago simulado.
     *
     * Reglas CU-04:
     * - Obligatorio.
     * - Entre 13 y 19 dígitos.
     *
     * La validación mediante algoritmo de Luhn se realizará
     * posteriormente dentro del servicio.
     */
    @NotBlank(
            message = "El número de tarjeta es obligatorio."
    )
    @Pattern(
            regexp = "^[0-9]{13,19}$",
            message = "El número de tarjeta debe contener entre 13 y 19 dígitos."
    )
    private String numeroTarjeta;

    /**
     * Nombre del titular.
     *
     * Reglas CU-04:
     * - Obligatorio.
     * - Entre 5 y 100 caracteres.
     *
     * El servicio lo convertirá a mayúsculas antes
     * de realizar la validación contra la pasarela simulada.
     */
    @NotBlank(
            message = "El nombre del titular es obligatorio."
    )
    @Size(
            min = 5,
            max = 100,
            message = "El nombre del titular debe contener entre 5 y 100 caracteres."
    )
    private String nombreTitular;

    /**
     * Fecha de vencimiento.
     *
     * Formato obligatorio:
     * MM/AA
     *
     * Ejemplo:
     * 08/29
     *
     * La validación de que la tarjeta todavía no haya
     * vencido se realizará posteriormente en el servicio.
     */
    @NotBlank(
            message = "La fecha de vencimiento es obligatoria."
    )
    @Pattern(
            regexp = "^(0[1-9]|1[0-2])/([0-9]{2})$",
            message = "Formato inválido. Use MM/AA."
    )
    private String vencimiento;

    /**
     * Código de seguridad.
     *
     * Reglas CU-04:
     * - Obligatorio.
     * - Solamente números.
     * - 3 o 4 dígitos.
     *
     * Este dato solamente existe durante la petición.
     * Nunca se guarda en PostgreSQL.
     */
    @NotBlank(
            message = "El CVV es obligatorio."
    )
    @Pattern(
            regexp = "^[0-9]{3,4}$",
            message = "El CVV debe contener 3 o 4 dígitos."
    )
    private String cvv;

    /**
     * Identificador único del intento de pago.
     *
     * Se genera al mostrar el formulario y se envía
     * nuevamente cuando el paciente pulsa Pagar.
     *
     * Permitirá evitar el procesamiento duplicado
     * del mismo intento de pago.
     */
    @NotBlank(
            message = "El identificador del pago es obligatorio."
    )
    @Pattern(
            regexp = "^[0-9a-fA-F]{8}-"
                    + "[0-9a-fA-F]{4}-"
                    + "[1-5][0-9a-fA-F]{3}-"
                    + "[89abAB][0-9a-fA-F]{3}-"
                    + "[0-9a-fA-F]{12}$",
            message = "El identificador del pago no es válido."
    )
    private String uuidIdempotencia;

    /**
     * Constructor vacío.
     */
    public PagoDTO() {
    }

    public String getNumeroTarjeta() {
        return numeroTarjeta;
    }

    public void setNumeroTarjeta(
            String numeroTarjeta
    ) {
        this.numeroTarjeta = numeroTarjeta;
    }

    public String getNombreTitular() {
        return nombreTitular;
    }

    public void setNombreTitular(
            String nombreTitular
    ) {
        this.nombreTitular = nombreTitular;
    }

    public String getVencimiento() {
        return vencimiento;
    }

    public void setVencimiento(
            String vencimiento
    ) {
        this.vencimiento = vencimiento;
    }

    public String getCvv() {
        return cvv;
    }

    public void setCvv(
            String cvv
    ) {
        this.cvv = cvv;
    }

    public String getUuidIdempotencia() {
        return uuidIdempotencia;
    }

    public void setUuidIdempotencia(
            String uuidIdempotencia
    ) {
        this.uuidIdempotencia = uuidIdempotencia;
    }
}