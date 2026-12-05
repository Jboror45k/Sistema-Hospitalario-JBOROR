package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Pago;

/**
 * =========================================================
 * SERVICE: Correo electrónico
 * =========================================================
 *
 * Define las operaciones para enviar correos electrónicos
 * del Sistema Hospitalario.
 *
 * CU-00: confirmación de cita médica.
 * CU-02: correo de bienvenida.
 * CU-04: comprobante de pago.
 * CU-11: sustitución de medicamento.
 * CU-12: cita de seguimiento.
 *
 * =========================================================
 */
public interface CorreoService {

    // =====================================================
    // CU-00
    // CONFIRMACIÓN DE CITA
    // =====================================================

    /**
     * Envía al paciente el correo de confirmación
     * cuando la cita ha sido agendada exitosamente.
     *
     * Debe incluir:
     *
     * - Nombre del paciente.
     * - Especialidad.
     * - Médico.
     * - Fecha.
     * - Hora.
     * - Sucursal.
     *
     * @param cita cita creada
     */
    void enviarConfirmacionCita(
            Cita cita
    );


    // =====================================================
    // CU-02
    // CORREO DE BIENVENIDA
    // =====================================================

    /**
     * Envía el correo de bienvenida.
     */
    void enviarCorreoBienvenida(
            String destinatario,
            String nombreCompleto
    );


    // =====================================================
    // CU-04
    // COMPROBANTE DE PAGO
    // =====================================================

    /**
     * Envía el comprobante de pago al paciente.
     */
    void enviarComprobantePago(
            Cita cita,
            Pago pago
    );


    // =====================================================
    // CU-11
    // NOTIFICACIÓN DE SUSTITUCIÓN DE MEDICAMENTO
    // =====================================================

    /**
     * Notifica al médico tratante cuando Farmacia
     * sustituye un medicamento prescrito.
     *
     * @param destinatario correo del médico
     * @param nombreMedico nombre del médico
     * @param numeroReceta número visible de receta
     * @param medicamentoOriginal medicamento prescrito
     * @param medicamentoSustituto medicamento entregado
     * @param motivo motivo registrado por Farmacia
     */
    void enviarNotificacionSustitucionMedicamento(
            String destinatario,
            String nombreMedico,
            String numeroReceta,
            String medicamentoOriginal,
            String medicamentoSustituto,
            String motivo
    );


    // =====================================================
    // CU-12
    // CONFIRMACIÓN DE CITA DE SEGUIMIENTO
    // RN-CU11-04
    // =====================================================

    /**
     * Envía al paciente el correo de confirmación
     * cuando una cita de seguimiento ha sido agendada.
     *
     * Debe incluir:
     *
     * - Fecha.
     * - Hora.
     * - Tipo de seguimiento.
     * - Médico.
     * - Sucursal.
     * - Observaciones.
     *
     * Asunto:
     *
     * Cita de Seguimiento Agendada - Hospital Jboror
     *
     * @param cita cita de seguimiento creada
     */
    void enviarConfirmacionCitaSeguimiento(
            Cita cita
    );


    // =====================================================
    // CU-12
    // RECORDATORIO DE CITA DE SEGUIMIENTO
    // RN-CU11-05
    // =====================================================

    /**
     * Envía al paciente un recordatorio de su cita
     * de seguimiento.
     *
     * Debe incluir:
     *
     * - Fecha.
     * - Hora.
     * - Tipo de seguimiento.
     * - Médico.
     * - Sucursal.
     *
     * No debe enviarse si la cita fue cancelada.
     *
     * Asunto:
     *
     * Recordatorio: Su Cita de Seguimiento Mañana
     *
     * @param cita cita de seguimiento
     */
    void enviarRecordatorioCitaSeguimiento(
            Cita cita
    );
}