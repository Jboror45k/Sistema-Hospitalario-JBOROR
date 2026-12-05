package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.PagoDTO;
import com.hospital.sistemahospitalario.model.TarjetaSimulada;

/**
 * =========================================================
 * SERVICIO: Pasarela de Pago Simulada
 * =========================================================
 * Representa una pasarela bancaria ficticia utilizada
 * exclusivamente para pruebas académicas del CU-04.
 *
 * No existe conexión con bancos reales.
 * No deben utilizarse tarjetas reales.
 *
 * La implementación deberá:
 *
 * - Validar el número mediante algoritmo de Luhn.
 * - Validar que la tarjeta no esté vencida.
 * - Generar el hash del número de tarjeta.
 * - Buscar la tarjeta ficticia en PostgreSQL.
 * - Comparar los datos permitidos.
 * - Devolver el resultado configurado.
 *
 * Resultados posibles:
 *
 * - APROBADO
 * - RECHAZO_BANCARIO
 * - ERROR_PROCESAMIENTO
 * - ERROR_COMUNICACION
 *
 * El CVV nunca será almacenado.
 * =========================================================
 */
public interface PasarelaPagoSimuladaService {

    /**
     * Procesa una solicitud contra la pasarela simulada.
     *
     * @param pagoDTO datos temporales ingresados
     *                en el formulario
     *
     * @return resultado configurado para la tarjeta
     *         ficticia encontrada
     */
    TarjetaSimulada.ResultadoSimulado procesarPago(
            PagoDTO pagoDTO
    );

    /**
     * Valida un número de tarjeta mediante
     * el algoritmo de Luhn.
     *
     * @param numeroTarjeta número ficticio ingresado
     * @return true cuando cumple Luhn
     */
    boolean validarLuhn(
            String numeroTarjeta
    );

    /**
     * Genera el identificador SHA-256 utilizado
     * para localizar la tarjeta simulada.
     *
     * El número completo nunca se almacena
     * directamente en PostgreSQL.
     *
     * @param numeroTarjeta número ficticio
     * @return hash hexadecimal SHA-256
     */
    String generarHashTarjeta(
            String numeroTarjeta
    );
}