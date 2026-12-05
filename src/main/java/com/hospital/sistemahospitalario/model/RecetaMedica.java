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
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * =========================================================
 * ENTIDAD: RecetaMedica
 * =========================================================
 *
 * CU-08 - FA04
 *
 * Cabecera de una receta médica emitida después de
 * finalizar la evaluación clínica.
 *
 * La receta queda asociada a:
 *
 * - Cita.
 * - Consulta médica.
 * - Médico que la emitió.
 *
 * Los medicamentos se almacenan en:
 *
 * DetalleRecetaMedica
 *
 * Posteriormente esta información podrá ser utilizada
 * por el CU-10 - Farmacia.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "recetas_medicas",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_receta_medica_numero",
                        columnNames = "numero_receta"
                )
        }
)
public class RecetaMedica {

    // =====================================================
    // ESTADOS
    // =====================================================

    public enum EstadoReceta {

        /**
         * Receta creada y disponible para Farmacia.
         */
        PENDIENTE,

        /**
         * Farmacia entregó los medicamentos.
         */
        SURTIDA,

        /**
         * Receta anulada.
         */
        CANCELADA
    }

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_receta_medica"
    )
    private Long idRecetaMedica;

    // =====================================================
    // NÚMERO DE RECETA
    //
    // Ejemplo:
    //
    // RX-20260909-A12B34CD
    // =====================================================

    @Column(
            name = "numero_receta",
            nullable = false,
            unique = true,
            length = 40
    )
    private String numeroReceta;

    // =====================================================
    // CITA
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_cita",
            nullable = false
    )
    private Cita cita;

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
    // MÉDICO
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
    // ESTADO
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "estado",
            nullable = false,
            length = 20
    )
    private EstadoReceta estado =
            EstadoReceta.PENDIENTE;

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
    // CONTROL DE CONCURRENCIA
    // =====================================================

    @Version
    @Column(
            name = "version"
    )
    private Long version;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public RecetaMedica() {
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
                    EstadoReceta.PENDIENTE;
        }

        if (numeroReceta == null
                || numeroReceta.isBlank()) {

            numeroReceta =
                    generarNumeroReceta();
        }
    }

    @PreUpdate
    private void prepararActualizacion() {

        fechaHoraActualizacion =
                OffsetDateTime.now();
    }

    // =====================================================
    // VALIDACIÓN
    // =====================================================

    public void validar() {

        // =================================================
        // CITA
        // =================================================

        if (cita == null
                || cita.getIdCita() == null) {

            throw new IllegalStateException(
                    "La receta médica debe estar asociada "
                            + "a una cita válida."
            );
        }

        // =================================================
        // CONSULTA
        // =================================================

        if (consultaMedica == null
                || consultaMedica
                .getIdConsultaMedica() == null) {

            throw new IllegalStateException(
                    "La receta médica debe estar asociada "
                            + "a una consulta médica."
            );
        }

        if (!consultaMedica.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica debe estar finalizada "
                            + "antes de emitir una receta."
            );
        }

        // =================================================
        // MÉDICO
        // =================================================

        if (medico == null
                || medico.getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La receta médica debe tener "
                            + "un médico válido."
            );
        }

        // =================================================
        // ESTADO
        // =================================================

        if (estado == null) {

            throw new IllegalStateException(
                    "La receta médica debe tener "
                            + "un estado válido."
            );
        }
    }

    // =====================================================
    // GENERAR NÚMERO
    // =====================================================

    private String generarNumeroReceta() {

        String fecha =
                OffsetDateTime
                        .now()
                        .format(
                                DateTimeFormatter.ofPattern(
                                        "yyyyMMdd"
                                )
                        );

        String aleatorio =
                UUID.randomUUID()
                        .toString()
                        .replace(
                                "-",
                                ""
                        )
                        .substring(
                                0,
                                8
                        )
                        .toUpperCase();

        return "RX-"
                + fecha
                + "-"
                + aleatorio;
    }

    // =====================================================
    // CAMBIOS DE ESTADO
    // =====================================================

    public void marcarSurtida() {

        if (!EstadoReceta.PENDIENTE
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "Solo una receta pendiente "
                            + "puede marcarse como surtida."
            );
        }

        estado =
                EstadoReceta.SURTIDA;
    }

    public void cancelar() {

        if (EstadoReceta.SURTIDA
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "Una receta surtida no puede cancelarse."
            );
        }

        if (EstadoReceta.CANCELADA
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "La receta ya se encuentra cancelada."
            );
        }

        estado =
                EstadoReceta.CANCELADA;
    }

    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaPendiente() {

        return EstadoReceta.PENDIENTE
                .equals(
                        estado
                );
    }

    public boolean estaSurtida() {

        return EstadoReceta.SURTIDA
                .equals(
                        estado
                );
    }

    public boolean estaCancelada() {

        return EstadoReceta.CANCELADA
                .equals(
                        estado
                );
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdRecetaMedica() {

        return idRecetaMedica;
    }

    public void setIdRecetaMedica(
            Long idRecetaMedica
    ) {

        this.idRecetaMedica =
                idRecetaMedica;
    }

    public String getNumeroReceta() {

        return numeroReceta;
    }

    public void setNumeroReceta(
            String numeroReceta
    ) {

        this.numeroReceta =
                numeroReceta;
    }

    public Cita getCita() {

        return cita;
    }

    public void setCita(
            Cita cita
    ) {

        this.cita =
                cita;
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

    public EstadoReceta getEstado() {

        return estado;
    }

    public void setEstado(
            EstadoReceta estado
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