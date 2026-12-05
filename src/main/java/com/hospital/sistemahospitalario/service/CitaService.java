package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Cita
 * =========================================================
 *
 * Define las operaciones necesarias para crear,
 * consultar, cancelar y expirar citas médicas.
 *
 * Se utiliza en:
 *
 * - CU-03: Agendamiento de citas.
 * - CU-04: Pago de citas.
 *
 * =========================================================
 */
public interface CitaService {

    /**
     * Crea una cita nueva en estado PENDIENTE_PAGO.
     *
     * Antes de guardar, el sistema deberá comprobar:
     *
     * - Que el paciente exista y esté activo.
     * - Que la sucursal esté activa.
     * - Que la especialidad esté activa.
     * - Que el médico pertenezca a la sucursal y
     *   especialidad seleccionadas.
     * - Que el horario esté disponible.
     * - Que el motivo tenga entre 10 y 2000 caracteres.
     *
     * @param idPaciente identificador del paciente
     * @param idSucursal identificador de la sucursal
     * @param idEspecialidad identificador de especialidad
     * @param idMedico identificador del médico
     * @param idDisponibilidad identificador del horario
     * @param motivoConsulta motivo de la consulta
     * @return cita pendiente de pago
     */
    Cita crearCitaPendientePago(
            Long idPaciente,
            Long idSucursal,
            Long idEspecialidad,
            Long idMedico,
            Long idDisponibilidad,
            String motivoConsulta
    );


    /**
     * Busca una cita mediante su identificador.
     *
     * @param idCita identificador de la cita
     * @return cita encontrada, si existe
     */
    Optional<Cita> buscarPorId(
            Long idCita
    );


    /**
     * Busca una cita y comprueba que pertenezca
     * al paciente indicado.
     *
     * @param idCita identificador de la cita
     * @param idPaciente identificador del paciente
     * @return cita encontrada, si pertenece al paciente
     */
    Optional<Cita> buscarPorIdYPaciente(
            Long idCita,
            Long idPaciente
    );


    /**
     * Obtiene todas las citas de un paciente,
     * ordenadas desde la más reciente.
     *
     * @param idPaciente identificador del paciente
     * @return lista de citas del paciente
     */
    List<Cita> listarPorPaciente(
            Long idPaciente
    );


    /**
     * Cancela una cita pendiente y libera el horario
     * que estaba reservado temporalmente.
     *
     * Se utilizará cuando el paciente abandone el
     * procedimiento o regrese a un paso anterior.
     *
     * @param idCita identificador de la cita
     * @param idPaciente identificador del paciente
     */
    void cancelarCitaPendiente(
            Long idCita,
            Long idPaciente
    );


    /**
     * Marca como expiradas las citas pendientes cuyo
     * límite de cinco minutos ya terminó y libera
     * sus respectivos horarios.
     */
    void expirarCitasPendientes();
}