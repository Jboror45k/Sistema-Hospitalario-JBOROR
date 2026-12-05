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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * =========================================================
 * ENTIDAD: ConsultaMedica
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * Representa el registro clínico realizado por el médico
 * durante la atención de una cita.
 *
 * Una cita solamente puede tener una consulta médica.
 *
 * Contiene:
 *
 * - Motivo de visita.
 * - Hallazgos clínicos.
 * - Código CIE-10 opcional.
 * - Diagnóstico.
 * - Plan de tratamiento.
 * - Notas adicionales.
 * - Estado de la consulta.
 * - Médico responsable.
 * - Fechas de creación, actualización y finalización.
 *
 * IMPORTANTE:
 *
 * @Version se utiliza para control de concurrencia.
 *
 * Esto NO reemplaza el historial de versiones clínicas
 * requerido por RNF-026.
 *
 * El historial inmutable se implementará posteriormente
 * mediante ConsultaMedicaVersion.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "consultas_medicas"
)
public class ConsultaMedica {

    // =====================================================
    // ESTADOS
    // =====================================================

    public enum EstadoConsulta {

        /**
         * La consulta todavía puede ser editada.
         */
        EN_CURSO,

        /**
         * La evaluación clínica ya fue completada.
         */
        FINALIZADA
    }

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_consulta_medica"
    )
    private Long idConsultaMedica;

    // =====================================================
    // CITA
    //
    // Una cita solamente puede poseer una consulta médica.
    // =====================================================

    @OneToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_cita",
            nullable = false,
            unique = true
    )
    private Cita cita;

    // =====================================================
    // MÉDICO RESPONSABLE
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
    // MOTIVO DE VISITA
    //
    // RN-CU08-02
    // Obligatorio.
    // =====================================================

    @NotBlank(
            message = "El motivo de visita es obligatorio."
    )
    @Size(
            max = 5000,
            message = "El motivo de visita no puede superar "
                    + "los 5000 caracteres."
    )
    @Column(
            name = "motivo_visita",
            nullable = false,
            length = 5000
    )
    private String motivoVisita;

    // =====================================================
    // HALLAZGOS CLÍNICOS
    //
    // RN-CU08-02
    // Obligatorios.
    // =====================================================

    @NotBlank(
            message = "Los hallazgos clínicos son obligatorios."
    )
    @Size(
            max = 5000,
            message = "Los hallazgos clínicos no pueden superar "
                    + "los 5000 caracteres."
    )
    @Column(
            name = "hallazgos_clinicos",
            nullable = false,
            length = 5000
    )
    private String hallazgosClinicos;

    // =====================================================
    // CIE-10
    //
    // Opcional.
    //
    // Inicialmente se almacena el código seleccionado.
    // Cuando implementemos el catálogo/autocompletado,
    // este campo recibirá el código seleccionado por
    // el médico.
    // =====================================================

    @Size(
            max = 20,
            message = "El código CIE-10 no puede superar "
                    + "los 20 caracteres."
    )
    @Column(
            name = "codigo_cie10",
            length = 20
    )
    private String codigoCie10;

    // =====================================================
    // DIAGNÓSTICO
    //
    // RN-CU08-01
    //
    // Obligatorio para FINALIZAR.
    // Debe contener entre 10 y 5000 caracteres.
    //
    // No utilizamos @NotBlank aquí porque mientras la
    // consulta esté EN_CURSO puede encontrarse pendiente.
    // La validación estricta se realiza al finalizar.
    // =====================================================

    @Size(
            max = 5000,
            message = "El diagnóstico no puede superar "
                    + "los 5000 caracteres."
    )
    @Column(
            name = "diagnostico",
            length = 5000
    )
    private String diagnostico;

    // =====================================================
    // PLAN DE TRATAMIENTO
    //
    // RN-CU08-02
    // Obligatorio.
    // =====================================================

    @NotBlank(
            message = "El plan de tratamiento es obligatorio."
    )
    @Size(
            max = 5000,
            message = "El plan de tratamiento no puede superar "
                    + "los 5000 caracteres."
    )
    @Column(
            name = "plan_tratamiento",
            nullable = false,
            length = 5000
    )
    private String planTratamiento;

    // =====================================================
    // NOTAS ADICIONALES
    //
    // Opcionales.
    // =====================================================

    @Size(
            max = 5000,
            message = "Las notas adicionales no pueden superar "
                    + "los 5000 caracteres."
    )
    @Column(
            name = "notas_adicionales",
            length = 5000
    )
    private String notasAdicionales;

    // =====================================================
    // ESTADO
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "estado_consulta",
            nullable = false,
            length = 20
    )
    private EstadoConsulta estadoConsulta =
            EstadoConsulta.EN_CURSO;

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

    @Column(
            name = "fecha_hora_finalizacion"
    )
    private OffsetDateTime fechaHoraFinalizacion;

    // =====================================================
    // CONTROL DE CONCURRENCIA
    //
    // Evita que dos actualizaciones simultáneas
    // sobrescriban silenciosamente información clínica.
    //
    // NO equivale al versionamiento histórico RNF-026.
    // =====================================================

    @Version
    @Column(
            name = "version"
    )
    private Long version;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public ConsultaMedica() {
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

        if (estadoConsulta == null) {

            estadoConsulta =
                    EstadoConsulta.EN_CURSO;
        }
    }

    @PreUpdate
    private void prepararActualizacion() {

        fechaHoraActualizacion =
                OffsetDateTime.now();
    }

    // =====================================================
    // FINALIZAR CONSULTA
    //
    // CU-08 / RN-CU08-01 / RN-CU08-02
    // =====================================================

    public void finalizar() {

        validarDatosObligatorios();

        validarDiagnosticoParaFinalizar();

        if (EstadoConsulta.FINALIZADA.equals(
                estadoConsulta
        )) {

            throw new IllegalStateException(
                    "La consulta médica ya se encuentra finalizada."
            );
        }

        estadoConsulta =
                EstadoConsulta.FINALIZADA;

        fechaHoraFinalizacion =
                OffsetDateTime.now();
    }

    // =====================================================
    // VALIDACIONES CLÍNICAS
    // =====================================================

    public void validarDatosObligatorios() {

        if (motivoVisita == null
                || motivoVisita.isBlank()) {

            throw new IllegalStateException(
                    "El motivo de visita es obligatorio."
            );
        }

        if (hallazgosClinicos == null
                || hallazgosClinicos.isBlank()) {

            throw new IllegalStateException(
                    "Los hallazgos clínicos son obligatorios."
            );
        }

        if (planTratamiento == null
                || planTratamiento.isBlank()) {

            throw new IllegalStateException(
                    "El plan de tratamiento es obligatorio."
            );
        }
    }

    public void validarDiagnosticoParaFinalizar() {

        if (diagnostico == null
                || diagnostico.isBlank()) {

            throw new IllegalStateException(
                    "Debe registrar un diagnóstico antes "
                            + "de finalizar la consulta."
            );
        }

        String diagnosticoLimpio =
                diagnostico.trim();

        if (diagnosticoLimpio.length() < 10) {

            throw new IllegalStateException(
                    "El diagnóstico debe contener al menos "
                            + "10 caracteres."
            );
        }

        if (diagnosticoLimpio.length() > 5000) {

            throw new IllegalStateException(
                    "El diagnóstico no puede superar "
                            + "los 5000 caracteres."
            );
        }
    }

    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaEnCurso() {

        return EstadoConsulta.EN_CURSO.equals(
                estadoConsulta
        );
    }

    public boolean estaFinalizada() {

        return EstadoConsulta.FINALIZADA.equals(
                estadoConsulta
        );
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdConsultaMedica() {

        return idConsultaMedica;
    }

    public void setIdConsultaMedica(
            Long idConsultaMedica
    ) {

        this.idConsultaMedica =
                idConsultaMedica;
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

    public Usuario getMedico() {

        return medico;
    }

    public void setMedico(
            Usuario medico
    ) {

        this.medico =
                medico;
    }

    public String getMotivoVisita() {

        return motivoVisita;
    }

    public void setMotivoVisita(
            String motivoVisita
    ) {

        this.motivoVisita =
                limpiarTexto(
                        motivoVisita
                );
    }

    public String getHallazgosClinicos() {

        return hallazgosClinicos;
    }

    public void setHallazgosClinicos(
            String hallazgosClinicos
    ) {

        this.hallazgosClinicos =
                limpiarTexto(
                        hallazgosClinicos
                );
    }

    public String getCodigoCie10() {

        return codigoCie10;
    }

    public void setCodigoCie10(
            String codigoCie10
    ) {

        this.codigoCie10 =
                limpiarTextoOpcional(
                        codigoCie10
                );
    }

    public String getDiagnostico() {

        return diagnostico;
    }

    public void setDiagnostico(
            String diagnostico
    ) {

        this.diagnostico =
                limpiarTextoOpcional(
                        diagnostico
                );
    }

    public String getPlanTratamiento() {

        return planTratamiento;
    }

    public void setPlanTratamiento(
            String planTratamiento
    ) {

        this.planTratamiento =
                limpiarTexto(
                        planTratamiento
                );
    }

    public String getNotasAdicionales() {

        return notasAdicionales;
    }

    public void setNotasAdicionales(
            String notasAdicionales
    ) {

        this.notasAdicionales =
                limpiarTextoOpcional(
                        notasAdicionales
                );
    }

    public EstadoConsulta getEstadoConsulta() {

        return estadoConsulta;
    }

    public void setEstadoConsulta(
            EstadoConsulta estadoConsulta
    ) {

        this.estadoConsulta =
                estadoConsulta;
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

    public OffsetDateTime getFechaHoraFinalizacion() {

        return fechaHoraFinalizacion;
    }

    public void setFechaHoraFinalizacion(
            OffsetDateTime fechaHoraFinalizacion
    ) {

        this.fechaHoraFinalizacion =
                fechaHoraFinalizacion;
    }

    public Long getVersion() {

        return version;
    }

    // =====================================================
    // LIMPIEZA DE TEXTO
    // =====================================================

    private String limpiarTexto(
            String valor
    ) {

        if (valor == null) {

            return null;
        }

        return valor.trim();
    }

    private String limpiarTextoOpcional(
            String valor
    ) {

        if (valor == null
                || valor.isBlank()) {

            return null;
        }

        return valor.trim();
    }
}