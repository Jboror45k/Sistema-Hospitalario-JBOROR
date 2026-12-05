package com.hospital.sistemahospitalario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.OffsetDateTime;

/**
 * =========================================================
 * ENTIDAD: SolicitudSeguimiento
 * =========================================================
 *
 * CU-08 - FA02
 *
 * Registra que el médico determinó que el paciente
 * requiere una cita de seguimiento.
 *
 * CU-08 crea la solicitud.
 * CU-11 continuará con el agendamiento definitivo.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "solicitudes_seguimiento"
)
public class SolicitudSeguimiento {

    // =====================================================
    // ESTADOS
    // =====================================================

    public enum EstadoSeguimiento {

        /**
         * Solicitud creada por el médico.
         * Todavía debe ser agendada en CU-11.
         */
        PENDIENTE_AGENDAMIENTO,

        /**
         * CU-11 ya realizó el agendamiento.
         */
        AGENDADO,

        /**
         * Solicitud anulada.
         */
        CANCELADO
    }

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_solicitud_seguimiento"
    )
    private Long idSolicitudSeguimiento;

    // =====================================================
    // CITA ORIGINAL
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_cita_origen",
            nullable = false
    )
    private Cita citaOrigen;

    // =====================================================
    // CONSULTA MÉDICA
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_consulta_medica",
            nullable = false
    )
    private ConsultaMedica consultaMedica;

    // =====================================================
    // MÉDICO SOLICITANTE
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_medico",
            nullable = false
    )
    private Usuario medico;

    // =====================================================
    // MOTIVO
    // =====================================================

    @Column(
            name = "motivo",
            nullable = false,
            length = 2000
    )
    private String motivo;

    // =====================================================
    // OBSERVACIONES
    // =====================================================

    @Column(
            name = "observaciones",
            length = 3000
    )
    private String observaciones;

    // =====================================================
    // ESTADO
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "estado",
            nullable = false,
            length = 30
    )
    private EstadoSeguimiento estado =
            EstadoSeguimiento.PENDIENTE_AGENDAMIENTO;

    // =====================================================
    // FECHAS
    // =====================================================

    @Column(
            name = "fecha_hora_creacion",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime fechaHoraCreacion;

    @Column(
            name = "fecha_hora_actualizacion",
            nullable = false
    )
    private OffsetDateTime fechaHoraActualizacion;

    // =====================================================
    // CONCURRENCIA
    // =====================================================

    @Version
    @Column(
            name = "version"
    )
    private Long version;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public SolicitudSeguimiento() {
    }

    // =====================================================
    // CICLO DE VIDA
    // =====================================================

    @PrePersist
    private void prepararCreacion() {

        OffsetDateTime ahora =
                OffsetDateTime.now();

        if (fechaHoraCreacion == null) {

            fechaHoraCreacion =
                    ahora;
        }

        fechaHoraActualizacion =
                ahora;

        if (estado == null) {

            estado =
                    EstadoSeguimiento
                            .PENDIENTE_AGENDAMIENTO;
        }

        limpiarDatos();

        validar();
    }

    @PreUpdate
    private void prepararActualizacion() {

        fechaHoraActualizacion =
                OffsetDateTime.now();

        limpiarDatos();

        validar();
    }

    // =====================================================
    // VALIDACIÓN
    // =====================================================

    public void validar() {

        if (citaOrigen == null
                || citaOrigen.getIdCita() == null) {

            throw new IllegalStateException(
                    "La solicitud de seguimiento debe "
                            + "tener una cita de origen válida."
            );
        }

        if (consultaMedica == null
                || consultaMedica
                .getIdConsultaMedica() == null) {

            throw new IllegalStateException(
                    "La solicitud de seguimiento debe "
                            + "estar asociada a una consulta médica."
            );
        }

        if (!consultaMedica.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica debe estar finalizada "
                            + "antes de solicitar seguimiento."
            );
        }

        if (medico == null
                || medico.getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La solicitud de seguimiento debe "
                            + "tener un médico válido."
            );
        }

        if (motivo == null
                || motivo.isBlank()) {

            throw new IllegalStateException(
                    "El motivo del seguimiento es obligatorio."
            );
        }

        if (motivo.length() > 2000) {

            throw new IllegalStateException(
                    "El motivo del seguimiento no puede "
                            + "superar los 2000 caracteres."
            );
        }

        if (observaciones != null
                && observaciones.length() > 3000) {

            throw new IllegalStateException(
                    "Las observaciones no pueden superar "
                            + "los 3000 caracteres."
            );
        }

        if (estado == null) {

            throw new IllegalStateException(
                    "La solicitud debe tener un estado válido."
            );
        }
    }

    // =====================================================
    // CAMBIOS DE ESTADO
    // =====================================================

    public void marcarAgendado() {

        if (!EstadoSeguimiento
                .PENDIENTE_AGENDAMIENTO
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "Solo una solicitud pendiente "
                            + "puede marcarse como agendada."
            );
        }

        estado =
                EstadoSeguimiento.AGENDADO;
    }

    public void cancelar() {

        if (EstadoSeguimiento.AGENDADO
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "Un seguimiento ya agendado "
                            + "no puede cancelarse desde CU-08."
            );
        }

        if (EstadoSeguimiento.CANCELADO
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "La solicitud ya está cancelada."
            );
        }

        estado =
                EstadoSeguimiento.CANCELADO;
    }

    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaPendienteAgendamiento() {

        return EstadoSeguimiento
                .PENDIENTE_AGENDAMIENTO
                .equals(
                        estado
                );
    }

    public boolean estaAgendado() {

        return EstadoSeguimiento.AGENDADO
                .equals(
                        estado
                );
    }

    public boolean estaCancelado() {

        return EstadoSeguimiento.CANCELADO
                .equals(
                        estado
                );
    }

    // =====================================================
    // LIMPIEZA
    // =====================================================

    private void limpiarDatos() {

        if (motivo != null) {

            motivo =
                    motivo.trim();
        }

        if (observaciones != null) {

            observaciones =
                    observaciones.isBlank()
                            ? null
                            : observaciones.trim();
        }
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdSolicitudSeguimiento() {

        return idSolicitudSeguimiento;
    }

    public void setIdSolicitudSeguimiento(
            Long idSolicitudSeguimiento
    ) {

        this.idSolicitudSeguimiento =
                idSolicitudSeguimiento;
    }

    public Cita getCitaOrigen() {

        return citaOrigen;
    }

    public void setCitaOrigen(
            Cita citaOrigen
    ) {

        this.citaOrigen =
                citaOrigen;
    }

    public ConsultaMedica getConsultaMedica() {

        return consultaMedica;
    }

    public void setConsultaMedica(
            ConsultaMedica consultaMedica
    ) {

        this.consultaMedica =
                consultaMedica;
    }

    public Usuario getMedico() {

        return medico;
    }

    public void setMedico(
            Usuario medico
    ) {

        this.medico =
                medico;
    }

    public String getMotivo() {

        return motivo;
    }

    public void setMotivo(
            String motivo
    ) {

        this.motivo =
                motivo;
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

    public EstadoSeguimiento getEstado() {

        return estado;
    }

    public void setEstado(
            EstadoSeguimiento estado
    ) {

        this.estado =
                estado;
    }

    public OffsetDateTime getFechaHoraCreacion() {

        return fechaHoraCreacion;
    }

    public void setFechaHoraCreacion(
            OffsetDateTime fechaHoraCreacion
    ) {

        this.fechaHoraCreacion =
                fechaHoraCreacion;
    }

    public OffsetDateTime getFechaHoraActualizacion() {

        return fechaHoraActualizacion;
    }

    public void setFechaHoraActualizacion(
            OffsetDateTime fechaHoraActualizacion
    ) {

        this.fechaHoraActualizacion =
                fechaHoraActualizacion;
    }

    public Long getVersion() {

        return version;
    }
}