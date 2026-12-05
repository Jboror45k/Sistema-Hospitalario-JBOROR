package com.hospital.sistemahospitalario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * =========================================================
 * DTO: Agendar cita
 * =========================================================
 * Almacena temporalmente las selecciones realizadas por
 * el paciente durante los cinco pasos del asistente.
 *
 * Este DTO no crea ninguna tabla en PostgreSQL.
 * Solamente transporta información entre:
 *
 * Vista -> Controlador -> Servicio
 * =========================================================
 */
public class AgendarCitaDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Paso 1: sucursal seleccionada.
     */
    private Long idSucursal;

    /**
     * Paso 2: especialidad seleccionada.
     */
    private Long idEspecialidad;

    /**
     * Paso 3: médico seleccionado.
     */
    private Long idMedico;

    /**
     * Paso 4: fecha y horario seleccionados.
     */
    private Long idDisponibilidad;

    /**
     * Paso 5: motivo de la consulta.
     */
    @NotBlank(
            message = "El motivo de consulta es obligatorio."
    )
    @Size(
            min = 10,
            max = 2000,
            message = "El motivo debe contener entre 10 y 2000 caracteres."
    )
    private String motivoConsulta;

    /**
     * Constructor vacío requerido por Spring.
     */
    public AgendarCitaDTO() {
    }

    public Long getIdSucursal() {
        return idSucursal;
    }

    public void setIdSucursal(Long idSucursal) {
        this.idSucursal = idSucursal;
    }

    public Long getIdEspecialidad() {
        return idEspecialidad;
    }

    public void setIdEspecialidad(Long idEspecialidad) {
        this.idEspecialidad = idEspecialidad;
    }

    public Long getIdMedico() {
        return idMedico;
    }

    public void setIdMedico(Long idMedico) {
        this.idMedico = idMedico;
    }

    public Long getIdDisponibilidad() {
        return idDisponibilidad;
    }

    public void setIdDisponibilidad(
            Long idDisponibilidad
    ) {
        this.idDisponibilidad = idDisponibilidad;
    }

    public String getMotivoConsulta() {
        return motivoConsulta;
    }

    public void setMotivoConsulta(
            String motivoConsulta
    ) {
        this.motivoConsulta = motivoConsulta;
    }

    /**
     * Limpia las selecciones posteriores cuando
     * el paciente cambia la sucursal.
     */
    public void limpiarDespuesDeSucursal() {
        this.idEspecialidad = null;
        this.idMedico = null;
        this.idDisponibilidad = null;
        this.motivoConsulta = null;
    }

    /**
     * Limpia las selecciones posteriores cuando
     * el paciente cambia la especialidad.
     */
    public void limpiarDespuesDeEspecialidad() {
        this.idMedico = null;
        this.idDisponibilidad = null;
        this.motivoConsulta = null;
    }

    /**
     * Limpia las selecciones posteriores cuando
     * el paciente cambia de médico.
     */
    public void limpiarDespuesDeMedico() {
        this.idDisponibilidad = null;
        this.motivoConsulta = null;
    }

    /**
     * Reinicia completamente el asistente.
     */
    public void reiniciar() {
        this.idSucursal = null;
        this.idEspecialidad = null;
        this.idMedico = null;
        this.idDisponibilidad = null;
        this.motivoConsulta = null;
    }
}