package com.hospital.sistemahospitalario.dto;

import com.hospital.sistemahospitalario.model.Cita.PrioridadCita;
import com.hospital.sistemahospitalario.model.Cita.TipoSeguimiento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * DTO: Formulario de Cita de Seguimiento
 * =========================================================
 *
 * CU-12: Agendamiento de Cita de Seguimiento.
 *
 * Contiene únicamente los datos que el médico puede
 * seleccionar o ingresar desde el formulario.
 *
 * SEGURIDAD:
 *
 * NO recibe:
 *
 * - paciente
 * - médico
 * - sucursal
 * - especialidad
 * - consulta de origen
 *
 * Estos datos se recuperan y validan nuevamente
 * desde la base de datos.
 *
 * =========================================================
 */
public class SeguimientoCitaForm {

    // =====================================================
    // TIPO DE SEGUIMIENTO
    // RN-CU11-01
    // =====================================================

    @NotNull(
            message = "Debe seleccionar el tipo de seguimiento."
    )
    private TipoSeguimiento tipoSeguimiento;


    // =====================================================
    // HORARIO SELECCIONADO
    // RN-CU11-02
    // =====================================================

    @NotNull(
            message = "Debe seleccionar una fecha y hora."
    )
    @Positive(
            message = "El horario seleccionado no es válido."
    )
    private Long idDisponibilidad;


    // =====================================================
    // OBSERVACIONES / MOTIVO
    // RN-CU11-03
    // =====================================================

    @NotBlank(
            message = "Las observaciones del seguimiento son obligatorias."
    )
    @Size(
            min = 10,
            max = 2000,
            message =
                    "Las observaciones deben contener entre 10 y 2000 caracteres."
    )
    private String observaciones;


    // =====================================================
    // PRIORIDAD
    // =====================================================

    @NotNull(
            message = "Debe seleccionar la prioridad de la cita."
    )
    private PrioridadCita prioridad =
            PrioridadCita.NORMAL;


    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public SeguimientoCitaForm() {
    }


    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public TipoSeguimiento getTipoSeguimiento() {

        return tipoSeguimiento;
    }

    public void setTipoSeguimiento(
            TipoSeguimiento tipoSeguimiento
    ) {

        this.tipoSeguimiento =
                tipoSeguimiento;
    }


    public Long getIdDisponibilidad() {

        return idDisponibilidad;
    }

    public void setIdDisponibilidad(
            Long idDisponibilidad
    ) {

        this.idDisponibilidad =
                idDisponibilidad;
    }


    public String getObservaciones() {

        return observaciones;
    }

    public void setObservaciones(
            String observaciones
    ) {

        this.observaciones =
                observaciones;
    }


    public PrioridadCita getPrioridad() {

        return prioridad;
    }

    public void setPrioridad(
            PrioridadCita prioridad
    ) {

        this.prioridad =
                prioridad;
    }
}