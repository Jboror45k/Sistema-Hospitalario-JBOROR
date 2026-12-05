package com.hospital.sistemahospitalario.dto.recepcion;

/**
 * =========================================================
 * DTO: RecepcionBusquedaDTO
 * =========================================================
 *
 * Utilizado en CU-05:
 * Recepción y Verificación de Cita.
 *
 * Permite realizar la búsqueda mediante:
 *
 * - Número de cita.
 * - DPI del paciente.
 *
 * El controlador y el servicio serán responsables de
 * validar el tipo de búsqueda seleccionado.
 * =========================================================
 */
public class RecepcionBusquedaDTO {

    // =====================================================
    // TIPO DE BÚSQUEDA
    // =====================================================

    /**
     * Valores esperados:
     *
     * NUMERO_CITA
     * DPI
     */
    private String tipoBusqueda =
            "NUMERO_CITA";

    // =====================================================
    // NÚMERO DE CITA
    // =====================================================

    private String numeroCita;

    // =====================================================
    // DPI
    // =====================================================

    private String dpi;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public RecepcionBusquedaDTO() {
    }

    // =====================================================
    // VALIDACIONES
    // =====================================================

    /**
     * Indica si el usuario seleccionó búsqueda
     * por número de cita.
     */
    public boolean buscarPorNumeroCita() {

        return "NUMERO_CITA".equals(
                tipoBusqueda
        );
    }

    /**
     * Indica si el usuario seleccionó búsqueda por DPI.
     */
    public boolean buscarPorDpi() {

        return "DPI".equals(
                tipoBusqueda
        );
    }

    /**
     * Valida si el número de cita fue ingresado.
     */
    public boolean tieneNumeroCita() {

        return numeroCita != null
                &&
                !numeroCita.trim().isEmpty();
    }

    /**
     * Valida si el DPI fue ingresado.
     */
    public boolean tieneDpi() {

        return dpi != null
                &&
                !dpi.trim().isEmpty();
    }

    /**
     * Valida el formato del DPI.
     *
     * RN-GLOBAL-001:
     *
     * - Exactamente 13 caracteres.
     * - Únicamente números.
     */
    public boolean dpiValido() {

        return tieneDpi()
                &&
                dpi.matches(
                        "^[0-9]{13}$"
                );
    }

    /**
     * Valida que el número de cita sea numérico.
     */
    public boolean numeroCitaValido() {

        if (!tieneNumeroCita()) {

            return false;
        }

        return numeroCita.matches(
                "^[0-9]+$"
        );
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public String getTipoBusqueda() {
        return tipoBusqueda;
    }

    public void setTipoBusqueda(
            String tipoBusqueda
    ) {
        this.tipoBusqueda = tipoBusqueda;
    }

    public String getNumeroCita() {
        return numeroCita;
    }

    public void setNumeroCita(
            String numeroCita
    ) {

        this.numeroCita =
                numeroCita;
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
}