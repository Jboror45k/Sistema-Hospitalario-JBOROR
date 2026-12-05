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
 * ENTIDAD: OrdenLaboratorio
 * =========================================================
 *
 * CU-08 / CU-09
 *
 * Representa la cabecera de una orden de laboratorio
 * generada por el médico después de finalizar la
 * evaluación clínica.
 *
 * La orden queda vinculada a:
 *
 * - Cita.
 * - Consulta médica.
 * - Médico solicitante.
 *
 * Además indica si la orden será:
 *
 * - Interna: procesada por el laboratorio del hospital.
 * - Externa: realizada fuera del hospital.
 *
 * Los exámenes seleccionados se almacenan mediante
 * DetalleOrdenLaboratorio.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "ordenes_laboratorio",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_orden_laboratorio_numero",
                        columnNames = "numero_orden"
                )
        }
)
public class OrdenLaboratorio {

    // =====================================================
    // ESTADOS
    // =====================================================

    public enum EstadoOrdenLaboratorio {

        /**
         * Orden creada por el médico.
         *
         * Para una orden interna significa que todavía
         * está pendiente del cobro correspondiente.
         */
        PENDIENTE,

        /**
         * El pago fue confirmado por CU-16 y el laboratorio
         * puede comenzar la toma/procesamiento de muestras.
         */
        EN_PROCESO,

        /**
         * Todos los resultados requeridos fueron
         * correctamente publicados.
         */
        COMPLETADA,

        /**
         * La orden fue cancelada.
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
            name = "id_orden_laboratorio"
    )
    private Long idOrdenLaboratorio;

    // =====================================================
    // NÚMERO DE ORDEN
    //
    // Ejemplo:
    //
    // LAB-20260908-A3F8B214
    // =====================================================

    @Column(
            name = "numero_orden",
            nullable = false,
            unique = true,
            length = 40
    )
    private String numeroOrden;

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
    // OBSERVACIONES
    // =====================================================

    @Column(
            name = "observaciones",
            length = 5000
    )
    private String observaciones;

    // =====================================================
    // CU-09 - FA01
    // ORDEN EXTERNA
    //
    // false:
    // Se procesa dentro del hospital.
    //
    // true:
    // El paciente realizará los exámenes en un
    // laboratorio externo.
    // =====================================================

    @Column(
            name = "orden_externa",
            nullable = false
    )
    private boolean ordenExterna = false;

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
    private EstadoOrdenLaboratorio estado =
            EstadoOrdenLaboratorio.PENDIENTE;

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

    public OrdenLaboratorio() {
    }

    // =====================================================
    // PRE PERSIST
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
                    EstadoOrdenLaboratorio.PENDIENTE;
        }

        if (numeroOrden == null
                || numeroOrden.isBlank()) {

            numeroOrden =
                    generarNumeroOrden();
        }

        limpiarObservaciones();
    }

    // =====================================================
    // PRE UPDATE
    // =====================================================

    @PreUpdate
    private void prepararActualizacion() {

        fechaHoraActualizacion =
                OffsetDateTime.now();

        limpiarObservaciones();
    }

    // =====================================================
    // VALIDAR ORDEN
    // =====================================================

    public void validar() {

        // =================================================
        // CITA
        // =================================================

        if (cita == null
                || cita.getIdCita() == null) {

            throw new IllegalStateException(
                    "La orden de laboratorio debe tener "
                            + "una cita válida."
            );
        }

        // =================================================
        // CONSULTA
        // =================================================

        if (consultaMedica == null
                || consultaMedica
                .getIdConsultaMedica() == null) {

            throw new IllegalStateException(
                    "La orden de laboratorio debe estar "
                            + "asociada a una consulta médica."
            );
        }

        if (!consultaMedica.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica debe estar finalizada "
                            + "antes de generar una orden "
                            + "de laboratorio."
            );
        }

        // =================================================
        // MÉDICO
        // =================================================

        if (medico == null
                || medico.getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La orden de laboratorio debe tener "
                            + "un médico solicitante válido."
            );
        }

        // =================================================
        // OBSERVACIONES
        // =================================================

        if (observaciones != null
                && observaciones.trim().length() > 5000) {

            throw new IllegalStateException(
                    "Las observaciones no pueden superar "
                            + "los 5000 caracteres."
            );
        }
    }

    // =====================================================
    // GENERAR NÚMERO DE ORDEN
    // =====================================================

    private String generarNumeroOrden() {

        String fecha =
                OffsetDateTime
                        .now()
                        .format(
                                DateTimeFormatter
                                        .ofPattern(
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

        return "LAB-"
                + fecha
                + "-"
                + aleatorio;
    }

    // =====================================================
    // CU-09
    // INICIAR PROCESAMIENTO
    // =====================================================

    public void iniciarProcesamiento() {

        // =================================================
        // FA01
        // UNA ORDEN EXTERNA NO SE PROCESA INTERNAMENTE
        // =================================================

        if (ordenExterna) {

            throw new IllegalStateException(
                    "Las órdenes externas no pueden procesarse "
                            + "en el laboratorio interno."
            );
        }

        // =================================================
        // SOLO PENDIENTE PUEDE INICIAR
        // =================================================

        if (!EstadoOrdenLaboratorio.PENDIENTE
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "Solo una orden pendiente puede "
                            + "iniciar procesamiento."
            );
        }

        /*
         * IMPORTANTE:
         *
         * Este método NO valida el pago.
         *
         * CU-16 / LaboratorioService deberán comprobar
         * primero que el pago de laboratorio fue realizado.
         *
         * Únicamente después de dicha validación se debe
         * invocar este método.
         */
        estado =
                EstadoOrdenLaboratorio.EN_PROCESO;
    }

    // =====================================================
    // CU-09
    // COMPLETAR ORDEN
    // =====================================================

    public void completar() {

        if (ordenExterna) {

            throw new IllegalStateException(
                    "Una orden externa no puede completarse "
                            + "mediante el procesamiento "
                            + "del laboratorio interno."
            );
        }

        if (!EstadoOrdenLaboratorio.EN_PROCESO
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "La orden debe encontrarse en proceso "
                            + "antes de completarse."
            );
        }

        /*
         * LaboratorioService será responsable de validar
         * previamente que todos los resultados estén
         * correctamente publicados.
         */
        estado =
                EstadoOrdenLaboratorio.COMPLETADA;
    }

    // =====================================================
    // CANCELAR
    // =====================================================

    public void cancelar() {

        if (EstadoOrdenLaboratorio.COMPLETADA
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "Una orden completada no puede cancelarse."
            );
        }

        if (EstadoOrdenLaboratorio.CANCELADA
                .equals(
                        estado
                )) {

            throw new IllegalStateException(
                    "La orden de laboratorio ya está cancelada."
            );
        }

        estado =
                EstadoOrdenLaboratorio.CANCELADA;
    }

    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaPendiente() {

        return EstadoOrdenLaboratorio.PENDIENTE
                .equals(
                        estado
                );
    }

    public boolean estaEnProceso() {

        return EstadoOrdenLaboratorio.EN_PROCESO
                .equals(
                        estado
                );
    }

    public boolean estaCompletada() {

        return EstadoOrdenLaboratorio.COMPLETADA
                .equals(
                        estado
                );
    }

    public boolean estaCancelada() {

        return EstadoOrdenLaboratorio.CANCELADA
                .equals(
                        estado
                );
    }

    // =====================================================
    // CU-09 - FA01
    // CONSULTA DE TIPO
    // =====================================================

    public boolean esOrdenExterna() {

        return ordenExterna;
    }

    // =====================================================
    // LIMPIEZA
    // =====================================================

    private void limpiarObservaciones() {

        if (observaciones == null
                || observaciones.isBlank()) {

            observaciones = null;

            return;
        }

        observaciones =
                observaciones.trim();
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdOrdenLaboratorio() {

        return idOrdenLaboratorio;
    }

    public void setIdOrdenLaboratorio(
            Long idOrdenLaboratorio
    ) {

        this.idOrdenLaboratorio =
                idOrdenLaboratorio;
    }

    public String getNumeroOrden() {

        return numeroOrden;
    }

    public void setNumeroOrden(
            String numeroOrden
    ) {

        this.numeroOrden =
                numeroOrden;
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

    public String getObservaciones() {

        return observaciones;
    }

    public void setObservaciones(
            String observaciones
    ) {

        this.observaciones =
                observaciones;
    }

    // =====================================================
    // ORDEN EXTERNA
    // =====================================================

    public boolean isOrdenExterna() {

        return ordenExterna;
    }

    public void setOrdenExterna(
            boolean ordenExterna
    ) {

        this.ordenExterna =
                ordenExterna;
    }

    public EstadoOrdenLaboratorio getEstado() {

        return estado;
    }

    public void setEstado(
            EstadoOrdenLaboratorio estado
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