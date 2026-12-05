package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import org.springframework.web.multipart.MultipartFile;

/**
 * =========================================================
 * SERVICIO: Confirmación de Cita
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 *
 * Define la operación final del proceso de agendamiento.
 *
 * Su implementación será responsable de ejecutar como una
 * sola unidad de negocio:
 *
 * 1. Crear la cita en estado PENDIENTE_PAGO.
 * 2. Reservar temporalmente el horario seleccionado.
 * 3. Validar el documento adjunto.
 * 4. Ejecutar validación antivirus.
 * 5. Guardar el documento asociado a la cita.
 *
 * Si cualquier operación falla, la implementación deberá
 * permitir que la transacción completa sea revertida.
 *
 * =========================================================
 */
public interface ConfirmacionCitaService {

    /**
     * =====================================================
     * CONFIRMAR CITA
     * =====================================================
     *
     * Ejecuta el proceso final de confirmación del CU-03.
     *
     * El documento es opcional.
     *
     * Cuando existe documento:
     *
     * - Debe ser PDF válido.
     * - No debe estar vacío.
     * - No debe estar encriptado.
     * - No puede superar 2 MB.
     * - Debe superar la validación antivirus.
     *
     * @param idPaciente identificador del paciente.
     * @param idSucursal identificador de la sucursal.
     * @param idEspecialidad identificador de la especialidad.
     * @param idMedico identificador del médico.
     * @param idDisponibilidad identificador del horario.
     * @param motivoConsulta motivo de la consulta.
     * @param documento documento PDF opcional.
     *
     * @return cita creada en estado PENDIENTE_PAGO.
     *
     * @throws IllegalArgumentException cuando alguno de los
     *         datos recibidos no cumple las reglas.
     *
     * @throws IllegalStateException cuando el proceso no
     *         puede completarse correctamente.
     */
    Cita confirmarCita(
            Long idPaciente,
            Long idSucursal,
            Long idEspecialidad,
            Long idMedico,
            Long idDisponibilidad,
            String motivoConsulta,
            MultipartFile documento
    );
}