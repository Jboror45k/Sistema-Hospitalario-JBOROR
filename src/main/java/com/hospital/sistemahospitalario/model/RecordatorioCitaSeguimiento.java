package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(
        name = "recordatorios_cita_seguimiento",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_recordatorio_cita_seguimiento",
                        columnNames = {
                                "id_cita"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_recordatorio_estado_fecha",
                        columnList = "estado, fecha_hora_programada"
                )
        }
)
public class RecordatorioCitaSeguimiento {

    public enum EstadoRecordatorio {

        PENDIENTE,
        ENVIANDO,
        ENVIADO,
        FALLIDO,
        CANCELADO
    }


    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_recordatorio"
    )
    private Long idRecordatorio;


    // =====================================================
    // CITA DE SEGUIMIENTO
    // =====================================================

    @OneToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_cita",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(
                    name = "fk_recordatorio_cita_seguimiento"
            )
    )
    private Cita cita;


    // =====================================================
    // FECHA PROGRAMADA
    // =====================================================

    @Column(
            name = "fecha_hora_programada",
            nullable = false
    )
    private OffsetDateTime fechaHoraProgramada;


    // =====================================================
    // ESTADO
    // =====================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "estado",
            nullable = false,
            length = 30
    )
    private EstadoRecordatorio estado =
            EstadoRecordatorio.PENDIENTE;


    // =====================================================
    // INTENTOS
    // =====================================================

    @Column(
            name = "intentos",
            nullable = false
    )
    private int intentos = 0;


    // =====================================================
    // ÚLTIMO ERROR
    // =====================================================

    @Column(
            name = "ultimo_error",
            length = 1000
    )
    private String ultimoError;


    // =====================================================
    // FECHAS DE CONTROL
    // =====================================================

    @Column(
            name = "fecha_hora_creacion",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime fechaHoraCreacion;


    @Column(
            name = "fecha_hora_envio"
    )
    private OffsetDateTime fechaHoraEnvio;


    // =====================================================
    // CONTROL DE CONCURRENCIA
    // =====================================================

    @Version
    @Column(
            name = "version"
    )
    private Long version;


    // =====================================================
    // CONSTRUCTOR JPA
    // =====================================================

    protected RecordatorioCitaSeguimiento() {
    }


    // =====================================================
    // CONSTRUCTOR PRINCIPAL
    // =====================================================

    public RecordatorioCitaSeguimiento(
            Cita cita,
            OffsetDateTime fechaHoraProgramada
    ) {

        this.cita =
                cita;

        this.fechaHoraProgramada =
                fechaHoraProgramada;

        this.estado =
                EstadoRecordatorio.PENDIENTE;

        this.intentos =
                0;
    }


    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void prepararCreacion() {

        if (fechaHoraCreacion == null) {

            fechaHoraCreacion =
                    OffsetDateTime.now();
        }

        if (estado == null) {

            estado =
                    EstadoRecordatorio.PENDIENTE;
        }

        validar();
    }


    // =====================================================
    // PRE UPDATE
    // =====================================================

    @PreUpdate
    private void prepararActualizacion() {

        validar();
    }


    // =====================================================
    // VALIDACIÓN
    // =====================================================

    public void validar() {

        if (cita == null
                ||
                cita.getIdCita() == null) {

            throw new IllegalStateException(
                    "El recordatorio debe pertenecer a una cita válida."
            );
        }


        if (!cita.esSeguimiento()) {

            throw new IllegalStateException(
                    "Solo pueden registrarse recordatorios para citas de seguimiento."
            );
        }


        if (fechaHoraProgramada == null) {

            throw new IllegalStateException(
                    "La fecha programada del recordatorio es obligatoria."
            );
        }


        if (estado == null) {

            throw new IllegalStateException(
                    "El estado del recordatorio es obligatorio."
            );
        }


        if (intentos < 0) {

            throw new IllegalStateException(
                    "La cantidad de intentos del recordatorio no es válida."
            );
        }


        if (ultimoError != null) {

            ultimoError =
                    ultimoError.trim();

            if (ultimoError.isBlank()) {

                ultimoError =
                        null;
            }

            if (ultimoError != null
                    &&
                    ultimoError.length() > 1000) {

                ultimoError =
                        ultimoError.substring(
                                0,
                                1000
                        );
            }
        }


        if (estado == EstadoRecordatorio.ENVIADO
                &&
                fechaHoraEnvio == null) {

            throw new IllegalStateException(
                    "Un recordatorio enviado debe registrar la fecha de envío."
            );
        }


        if (estado != EstadoRecordatorio.ENVIADO) {

            fechaHoraEnvio =
                    null;
        }
    }


    // =====================================================
    // MARCAR EN PROCESO
    // =====================================================

    public void marcarEnviando() {

        if (estado == EstadoRecordatorio.CANCELADO
                ||
                estado == EstadoRecordatorio.ENVIADO) {

            throw new IllegalStateException(
                    "El recordatorio ya no puede ser procesado."
            );
        }

        estado =
                EstadoRecordatorio.ENVIANDO;
    }


    // =====================================================
    // REGISTRAR INTENTO
    // =====================================================

    public void registrarIntento() {

        intentos =
                intentos + 1;
    }


    // =====================================================
    // MARCAR ENVIADO
    // =====================================================

    public void marcarEnviado() {

        estado =
                EstadoRecordatorio.ENVIADO;

        fechaHoraEnvio =
                OffsetDateTime.now();

        ultimoError =
                null;
    }


    // =====================================================
    // MARCAR FALLIDO
    // =====================================================

    public void marcarFallido(
            String error
    ) {

        estado =
                EstadoRecordatorio.FALLIDO;

        fechaHoraEnvio =
                null;

        if (error == null
                ||
                error.isBlank()) {

            ultimoError =
                    "Error no especificado.";

            return;
        }

        String errorLimpio =
                error.trim();

        if (errorLimpio.length() > 1000) {

            errorLimpio =
                    errorLimpio.substring(
                            0,
                            1000
                    );
        }

        ultimoError =
                errorLimpio;
    }


    // =====================================================
    // REPROGRAMAR
    // =====================================================

    public void reprogramar(
            OffsetDateTime nuevaFecha
    ) {

        if (nuevaFecha == null) {

            throw new IllegalArgumentException(
                    "La nueva fecha del recordatorio es obligatoria."
            );
        }


        if (estado == EstadoRecordatorio.ENVIADO
                ||
                estado == EstadoRecordatorio.CANCELADO) {

            throw new IllegalStateException(
                    "El recordatorio ya no puede ser reprogramado."
            );
        }


        fechaHoraProgramada =
                nuevaFecha;

        estado =
                EstadoRecordatorio.PENDIENTE;

        ultimoError =
                null;
    }


    // =====================================================
    // CANCELAR
    // =====================================================

    public void cancelar() {

        if (estado == EstadoRecordatorio.ENVIADO) {

            return;
        }

        estado =
                EstadoRecordatorio.CANCELADO;

        fechaHoraEnvio =
                null;
    }


    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaPendiente() {

        return estado ==
                EstadoRecordatorio.PENDIENTE;
    }


    public boolean estaEnviando() {

        return estado ==
                EstadoRecordatorio.ENVIANDO;
    }


    public boolean estaEnviado() {

        return estado ==
                EstadoRecordatorio.ENVIADO;
    }


    public boolean estaFallido() {

        return estado ==
                EstadoRecordatorio.FALLIDO;
    }


    public boolean estaCancelado() {

        return estado ==
                EstadoRecordatorio.CANCELADO;
    }


    public boolean puedeProcesarse() {

        return estado ==
                EstadoRecordatorio.PENDIENTE
                ||
                estado ==
                        EstadoRecordatorio.FALLIDO;
    }


    // =====================================================
    // GETTERS
    // =====================================================

    public Long getIdRecordatorio() {

        return idRecordatorio;
    }


    public Cita getCita() {

        return cita;
    }


    public OffsetDateTime getFechaHoraProgramada() {

        return fechaHoraProgramada;
    }


    public EstadoRecordatorio getEstado() {

        return estado;
    }


    public int getIntentos() {

        return intentos;
    }


    public String getUltimoError() {

        return ultimoError;
    }


    public OffsetDateTime getFechaHoraCreacion() {

        return fechaHoraCreacion;
    }


    public OffsetDateTime getFechaHoraEnvio() {

        return fechaHoraEnvio;
    }


    public Long getVersion() {

        return version;
    }
}