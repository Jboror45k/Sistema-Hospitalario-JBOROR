package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.PagoDTO;
import com.hospital.sistemahospitalario.model.Pago;

import java.util.Optional;

/**
 * =========================================================
 * SERVICIO: Pago
 * =========================================================
 * Define las operaciones necesarias para realizar
 * el pago de una cita médica.
 *
 * Pertenece al:
 * CU-04 - Pago en Línea con Tarjeta.
 * =========================================================
 */
public interface PagoService {

    /**
     * Procesa el pago de una cita.
     *
     * El servicio deberá:
     *
     * - Comprobar que la cita existe.
     * - Comprobar que pertenece al paciente.
     * - Comprobar que está PENDIENTE_PAGO.
     * - Comprobar que el tiempo de reserva no expiró.
     * - Comprobar que existe un monto válido.
     * - Evitar pagos duplicados.
     * - Procesar la tarjeta mediante la pasarela simulada.
     * - Registrar el intento de pago.
     * - Cambiar la cita a PAGADA cuando sea aprobado.
     *
     * @param idCita identificador de la cita
     * @param idPaciente paciente autenticado
     * @param pagoDTO datos temporales del formulario
     *
     * @return pago procesado
     */
    Pago procesarPago(
            Long idCita,
            Long idPaciente,
            PagoDTO pagoDTO
    );

    /**
     * Obtiene el pago aprobado de una cita.
     *
     * Se utilizará para mostrar el comprobante.
     *
     * @param idCita identificador de la cita
     * @param idPaciente paciente autenticado
     *
     * @return pago aprobado si existe
     */
    Optional<Pago> buscarPagoAprobado(
            Long idCita,
            Long idPaciente
    );

    /**
     * Comprueba si la cita ya posee un pago aprobado.
     *
     * Evita que una misma cita sea cobrada dos veces.
     */
    boolean citaYaPagada(
            Long idCita
    );
}