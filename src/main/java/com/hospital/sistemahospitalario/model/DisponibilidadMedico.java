package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * =========================================================
 * ENTIDAD: DisponibilidadMedico
 * =========================================================
 * Representa cada horario que un médico tiene disponible
 * para atender citas.
 *
 * Esta entidad será utilizada en el paso 4 del wizard del
 * CU-03 para mostrar únicamente las fechas y horas que
 * pueden seleccionarse.
 *
 * Estados:
 * - DISPONIBLE: puede ser seleccionado por un paciente.
 * - RESERVADO: apartado temporalmente mientras se paga.
 * - OCUPADO: cita confirmada y horario no disponible.
 * - INACTIVO: horario deshabilitado administrativamente.
 * =========================================================
 */
@Entity
@Table(
        name = "disponibilidades_medicas",

        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_disponibilidad_medico_horario",
                        columnNames = {
                                "id_medico",
                                "fecha",
                                "hora_inicio",
                                "hora_fin"
                        }
                )
        },

        indexes = {
                @Index(
                        name = "idx_disponibilidad_medico",
                        columnList = "id_medico"
                ),
                @Index(
                        name = "idx_disponibilidad_sucursal",
                        columnList = "id_sucursal"
                ),
                @Index(
                        name = "idx_disponibilidad_especialidad",
                        columnList = "id_especialidad"
                ),
                @Index(
                        name = "idx_disponibilidad_fecha_estado",
                        columnList = "fecha, estado"
                )
        }
)
public class DisponibilidadMedico {

    /**
     * Posibles estados de un horario médico.
     */
    public enum EstadoDisponibilidad {

        /**
         * El horario puede ser seleccionado.
         */
        DISPONIBLE,

        /**
         * El horario está apartado temporalmente durante
         * el proceso de pago.
         */
        RESERVADO,

        /**
         * El horario pertenece a una cita confirmada.
         */
        OCUPADO,

        /**
         * El horario fue deshabilitado.
         */
        INACTIVO
    }

    /**
     * Identificador único de la disponibilidad.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_disponibilidad")
    private Long idDisponibilidad;

    /**
     * Médico propietario del horario.
     *
     * La validación de que el usuario realmente tenga
     * el rol Médico se realizará en el servicio.
     */
    @NotNull(
            message = "El médico es obligatorio."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_medico",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_disponibilidad_medico"
            )
    )
    private Usuario medico;

    /**
     * Sucursal donde el médico atenderá.
     */
    @NotNull(
            message = "La sucursal es obligatoria."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_sucursal",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_disponibilidad_sucursal"
            )
    )
    private Sucursal sucursal;

    /**
     * Especialidad correspondiente al horario.
     */
    @NotNull(
            message = "La especialidad es obligatoria."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_especialidad",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_disponibilidad_especialidad"
            )
    )
    private Especialidad especialidad;

    /**
     * Fecha de atención.
     *
     * La fecha es obligatoria.
     *
     * IMPORTANTE:
     *
     * La regla que impide CREAR disponibilidades en fechas
     * pasadas debe aplicarse en la capa de servicio.
     *
     * No se utiliza @FutureOrPresent en la entidad porque
     * una disponibilidad válida eventualmente se convierte
     * en histórica. Hibernate debe poder actualizar su
     * estado posteriormente sin provocar una violación
     * de Bean Validation.
     */
    @NotNull(
            message = "La fecha del horario es obligatoria."
    )
    @Column(
            name = "fecha",
            nullable = false
    )
    private LocalDate fecha;

    /**
     * Hora en la que inicia el espacio disponible.
     */
    @NotNull(
            message = "La hora de inicio es obligatoria."
    )
    @Column(
            name = "hora_inicio",
            nullable = false
    )
    private LocalTime horaInicio;

    /**
     * Hora en la que finaliza el espacio disponible.
     */
    @NotNull(
            message = "La hora final es obligatoria."
    )
    @Column(
            name = "hora_fin",
            nullable = false
    )
    private LocalTime horaFin;

    /**
     * Estado actual del horario.
     */
    @NotNull(
            message = "El estado de la disponibilidad es obligatorio."
    )
    @Enumerated(EnumType.STRING)
    @Column(
            name = "estado",
            nullable = false,
            length = 20
    )
    private EstadoDisponibilidad estado =
            EstadoDisponibilidad.DISPONIBLE;

    /**
     * Fecha y hora en que expira la reserva temporal.
     */
    @Column(name = "reservado_hasta")
    private LocalDateTime reservadoHasta;

    /**
     * Constructor vacío requerido por JPA.
     */
    public DisponibilidadMedico() {
    }

    /**
     * Constructor principal para crear un horario médico.
     */
    public DisponibilidadMedico(
            Usuario medico,
            Sucursal sucursal,
            Especialidad especialidad,
            LocalDate fecha,
            LocalTime horaInicio,
            LocalTime horaFin
    ) {
        this.medico = medico;
        this.sucursal = sucursal;
        this.especialidad = especialidad;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.estado = EstadoDisponibilidad.DISPONIBLE;
    }

    /**
     * Verifica que la hora final sea posterior a la hora
     * inicial antes de insertar o actualizar el registro.
     */
    @PrePersist
    @PreUpdate
    private void validarRangoHorario() {

        if (
                horaInicio != null
                        && horaFin != null
                        && !horaFin.isAfter(horaInicio)
        ) {
            throw new IllegalStateException(
                    "La hora final debe ser posterior a la hora inicial."
            );
        }
    }

    /**
     * Reserva temporalmente el horario.
     */
    public void reservarHasta(
            LocalDateTime fechaExpiracion
    ) {

        if (fechaExpiracion == null) {
            throw new IllegalArgumentException(
                    "La fecha de expiración es obligatoria."
            );
        }

        if (!EstadoDisponibilidad.DISPONIBLE.equals(estado)) {
            throw new IllegalStateException(
                    "El horario no se encuentra disponible."
            );
        }

        this.estado = EstadoDisponibilidad.RESERVADO;
        this.reservadoHasta = fechaExpiracion;
    }

    /**
     * Libera una reserva temporal.
     */
    public void liberar() {
        this.estado = EstadoDisponibilidad.DISPONIBLE;
        this.reservadoHasta = null;
    }

    /**
     * Marca el horario como ocupado.
     */
    public void ocupar() {
        this.estado = EstadoDisponibilidad.OCUPADO;
        this.reservadoHasta = null;
    }

    /**
     * Deshabilita administrativamente el horario.
     */
    public void inactivar() {
        this.estado = EstadoDisponibilidad.INACTIVO;
        this.reservadoHasta = null;
    }

    /**
     * Comprueba si la reserva temporal ya venció.
     */
    public boolean reservaExpirada(
            LocalDateTime fechaActual
    ) {

        return EstadoDisponibilidad.RESERVADO.equals(estado)
                && reservadoHasta != null
                && fechaActual != null
                && !reservadoHasta.isAfter(fechaActual);
    }

    /**
     * Indica si el horario puede seleccionarse.
     */
    public boolean estaDisponible() {
        return EstadoDisponibilidad.DISPONIBLE.equals(estado);
    }

    public Long getIdDisponibilidad() {
        return idDisponibilidad;
    }

    public void setIdDisponibilidad(Long idDisponibilidad) {
        this.idDisponibilidad = idDisponibilidad;
    }

    public Usuario getMedico() {
        return medico;
    }

    public void setMedico(Usuario medico) {
        this.medico = medico;
    }

    public Sucursal getSucursal() {
        return sucursal;
    }

    public void setSucursal(Sucursal sucursal) {
        this.sucursal = sucursal;
    }

    public Especialidad getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(
            Especialidad especialidad
    ) {
        this.especialidad = especialidad;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public EstadoDisponibilidad getEstado() {
        return estado;
    }

    public void setEstado(
            EstadoDisponibilidad estado
    ) {
        this.estado = estado;
    }

    public LocalDateTime getReservadoHasta() {
        return reservadoHasta;
    }

    public void setReservadoHasta(
            LocalDateTime reservadoHasta
    ) {
        this.reservadoHasta = reservadoHasta;
    }

    /**
     * Devuelve una descripción corta del horario.
     */
    @Override
    public String toString() {

        return fecha
                + " "
                + horaInicio
                + " - "
                + horaFin;
    }
}