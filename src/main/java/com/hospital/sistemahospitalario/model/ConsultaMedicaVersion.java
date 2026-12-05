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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.OffsetDateTime;

/**
 * =========================================================
 * ENTIDAD: ConsultaMedicaVersion
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * RNF-026:
 * El historial clínico debe mantener versionamiento
 * para efectos de auditoría.
 *
 * Esta entidad guarda una fotografía inmutable de los
 * datos clínicos de ConsultaMedica en cada versión.
 *
 * IMPORTANTE:
 *
 * Esta entidad NO utiliza @Version.
 *
 * @Version sirve para concurrencia optimista.
 *
 * ConsultaMedicaVersion sirve para conservar el
 * contenido histórico de una consulta.
 *
 * Ejemplo:
 *
 * Consulta #15
 *
 * Versión 1:
 * Diagnóstico inicial.
 *
 * Versión 2:
 * Diagnóstico modificado.
 *
 * Versión 3:
 * Consulta finalizada.
 *
 * Las versiones anteriores NO se sobrescriben.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "consulta_medica_versiones",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_consulta_medica_version",
                        columnNames = {
                                "id_consulta_medica",
                                "numero_version"
                        }
                )
        }
)
public class ConsultaMedicaVersion {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_consulta_medica_version"
    )
    private Long idConsultaMedicaVersion;

    // =====================================================
    // CONSULTA MÉDICA ORIGINAL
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
    // NÚMERO DE VERSIÓN
    //
    // 1, 2, 3, 4...
    // =====================================================

    @Column(
            name = "numero_version",
            nullable = false
    )
    private Long numeroVersion;

    // =====================================================
    // DATOS DE LA CITA
    //
    // Se guardan también como valores históricos.
    // =====================================================

    @Column(
            name = "id_cita",
            nullable = false
    )
    private Long idCita;

    // =====================================================
    // MÉDICO QUE GENERÓ ESTA VERSIÓN
    //
    // Guardamos los valores como texto/ID para conservar
    // el dato histórico aunque posteriormente el usuario
    // cambie de nombre, rol o sea desactivado.
    // =====================================================

    @Column(
            name = "id_medico",
            nullable = false
    )
    private Long idMedico;

    @Column(
            name = "nombre_medico",
            nullable = false,
            length = 200
    )
    private String nombreMedico;

    @Column(
            name = "usuario_medico",
            length = 100
    )
    private String usuarioMedico;

    // =====================================================
    // MOTIVO DE VISITA
    // =====================================================

    @Column(
            name = "motivo_visita",
            nullable = false,
            length = 5000
    )
    private String motivoVisita;

    // =====================================================
    // HALLAZGOS CLÍNICOS
    // =====================================================

    @Column(
            name = "hallazgos_clinicos",
            nullable = false,
            length = 5000
    )
    private String hallazgosClinicos;

    // =====================================================
    // CIE-10
    // =====================================================

    @Column(
            name = "codigo_cie10",
            length = 20
    )
    private String codigoCie10;

    // =====================================================
    // DIAGNÓSTICO
    //
    // Puede ser NULL mientras la consulta se encuentre
    // EN_CURSO.
    // =====================================================

    @Column(
            name = "diagnostico",
            length = 5000
    )
    private String diagnostico;

    // =====================================================
    // PLAN DE TRATAMIENTO
    // =====================================================

    @Column(
            name = "plan_tratamiento",
            nullable = false,
            length = 5000
    )
    private String planTratamiento;

    // =====================================================
    // NOTAS ADICIONALES
    // =====================================================

    @Column(
            name = "notas_adicionales",
            length = 5000
    )
    private String notasAdicionales;

    // =====================================================
    // ESTADO DE LA CONSULTA EN ESTA VERSIÓN
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "estado_consulta",
            nullable = false,
            length = 20
    )
    private ConsultaMedica.EstadoConsulta estadoConsulta;

    // =====================================================
    // MOTIVO DE LA VERSIÓN
    //
    // Ejemplos:
    //
    // GUARDADO
    // FINALIZACION
    // =====================================================

    @Column(
            name = "accion_version",
            nullable = false,
            length = 50
    )
    private String accionVersion;

    // =====================================================
    // FECHA
    // =====================================================

    @Column(
            name = "fecha_hora_version",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime fechaHoraVersion;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ConsultaMedicaVersion() {
    }

    // =====================================================
    // CICLO DE VIDA
    // =====================================================

    @PrePersist
    private void prepararCreacion() {

        if (fechaHoraVersion == null) {

            fechaHoraVersion =
                    OffsetDateTime.now();
        }
    }

    // =====================================================
    // CREAR FOTOGRAFÍA DE LA CONSULTA
    // =====================================================

    public static ConsultaMedicaVersion crearDesde(
            ConsultaMedica consultaMedica,
            Long numeroVersion,
            Usuario medico,
            String accionVersion
    ) {

        // =================================================
        // VALIDAR CONSULTA
        // =================================================

        if (consultaMedica == null) {

            throw new IllegalArgumentException(
                    "La consulta médica es obligatoria "
                            + "para generar una versión."
            );
        }

        if (consultaMedica.getIdConsultaMedica() == null) {

            throw new IllegalStateException(
                    "La consulta médica debe estar guardada "
                            + "antes de generar una versión."
            );
        }

        // =================================================
        // VALIDAR CITA
        // =================================================

        if (consultaMedica.getCita() == null
                ||
                consultaMedica.getCita()
                        .getIdCita() == null) {

            throw new IllegalStateException(
                    "La consulta médica no tiene una cita válida."
            );
        }

        // =================================================
        // VALIDAR MÉDICO
        // =================================================

        if (medico == null
                ||
                medico.getIdUsuario() == null) {

            throw new IllegalArgumentException(
                    "El médico es obligatorio para "
                            + "generar la versión clínica."
            );
        }

        // =================================================
        // VALIDAR NÚMERO DE VERSIÓN
        // =================================================

        if (numeroVersion == null
                || numeroVersion <= 0) {

            throw new IllegalArgumentException(
                    "El número de versión debe ser mayor que cero."
            );
        }

        // =================================================
        // VALIDAR ACCIÓN
        // =================================================

        if (accionVersion == null
                || accionVersion.isBlank()) {

            throw new IllegalArgumentException(
                    "La acción de la versión es obligatoria."
            );
        }

        // =================================================
        // CREAR SNAPSHOT
        // =================================================

        ConsultaMedicaVersion version =
                new ConsultaMedicaVersion();

        version.setConsultaMedica(
                consultaMedica
        );

        version.setNumeroVersion(
                numeroVersion
        );

        version.setIdCita(
                consultaMedica
                        .getCita()
                        .getIdCita()
        );

        version.setIdMedico(
                medico.getIdUsuario()
        );

        version.setNombreMedico(
                obtenerNombreMedico(
                        medico
                )
        );

        version.setUsuarioMedico(
                medico.getNombreUsuario()
        );

        version.setMotivoVisita(
                consultaMedica.getMotivoVisita()
        );

        version.setHallazgosClinicos(
                consultaMedica.getHallazgosClinicos()
        );

        version.setCodigoCie10(
                consultaMedica.getCodigoCie10()
        );

        version.setDiagnostico(
                consultaMedica.getDiagnostico()
        );

        version.setPlanTratamiento(
                consultaMedica.getPlanTratamiento()
        );

        version.setNotasAdicionales(
                consultaMedica.getNotasAdicionales()
        );

        version.setEstadoConsulta(
                consultaMedica.getEstadoConsulta()
        );

        version.setAccionVersion(
                accionVersion.trim()
        );

        version.setFechaHoraVersion(
                OffsetDateTime.now()
        );

        return version;
    }

    // =====================================================
    // OBTENER NOMBRE DEL MÉDICO
    // =====================================================

    private static String obtenerNombreMedico(
            Usuario medico
    ) {

        if (medico.getNombreCompleto() != null
                &&
                !medico.getNombreCompleto()
                        .isBlank()) {

            return medico
                    .getNombreCompleto()
                    .trim();
        }

        if (medico.getNombreUsuario() != null
                &&
                !medico.getNombreUsuario()
                        .isBlank()) {

            return medico
                    .getNombreUsuario()
                    .trim();
        }

        return "Médico";
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdConsultaMedicaVersion() {

        return idConsultaMedicaVersion;
    }

    public void setIdConsultaMedicaVersion(
            Long idConsultaMedicaVersion
    ) {

        this.idConsultaMedicaVersion =
                idConsultaMedicaVersion;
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

    public Long getNumeroVersion() {

        return numeroVersion;
    }

    public void setNumeroVersion(
            Long numeroVersion
    ) {

        this.numeroVersion =
                numeroVersion;
    }

    public Long getIdCita() {

        return idCita;
    }

    public void setIdCita(
            Long idCita
    ) {

        this.idCita =
                idCita;
    }

    public Long getIdMedico() {

        return idMedico;
    }

    public void setIdMedico(
            Long idMedico
    ) {

        this.idMedico =
                idMedico;
    }

    public String getNombreMedico() {

        return nombreMedico;
    }

    public void setNombreMedico(
            String nombreMedico
    ) {

        this.nombreMedico =
                limpiarTexto(
                        nombreMedico
                );
    }

    public String getUsuarioMedico() {

        return usuarioMedico;
    }

    public void setUsuarioMedico(
            String usuarioMedico
    ) {

        this.usuarioMedico =
                limpiarTextoOpcional(
                        usuarioMedico
                );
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

    public ConsultaMedica.EstadoConsulta getEstadoConsulta() {

        return estadoConsulta;
    }

    public void setEstadoConsulta(
            ConsultaMedica.EstadoConsulta estadoConsulta
    ) {

        this.estadoConsulta =
                estadoConsulta;
    }

    public String getAccionVersion() {

        return accionVersion;
    }

    public void setAccionVersion(
            String accionVersion
    ) {

        this.accionVersion =
                limpiarTexto(
                        accionVersion
                );
    }

    public OffsetDateTime getFechaHoraVersion() {

        return fechaHoraVersion;
    }

    public void setFechaHoraVersion(
            OffsetDateTime fechaHoraVersion
    ) {

        this.fechaHoraVersion =
                fechaHoraVersion;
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