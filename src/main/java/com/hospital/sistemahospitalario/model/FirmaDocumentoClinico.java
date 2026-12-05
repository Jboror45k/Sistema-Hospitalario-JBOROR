package com.hospital.sistemahospitalario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.OffsetDateTime;

/**
 * =========================================================
 * ENTITY: FirmaDocumentoClinico
 * =========================================================
 *
 * CU-08 - RNF-031
 *
 * Registra la firma criptográfica de documentos
 * clínicos generados por un médico.
 *
 * Permite demostrar:
 *
 * - Médico responsable.
 * - Documento firmado.
 * - Integridad del contenido.
 * - Fecha y hora de firma.
 * - Algoritmo utilizado.
 * - Versión del contenido firmado.
 *
 * IMPORTANTE:
 *
 * Esta entidad NO almacena claves privadas.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "firmas_documentos_clinicos",

        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_firma_documento_clinico",
                        columnNames = {
                                "tipo_documento",
                                "id_documento"
                        }
                )
        },

        indexes = {
                @Index(
                        name = "idx_firma_medico",
                        columnList = "id_medico"
                ),

                @Index(
                        name = "idx_firma_documento",
                        columnList =
                                "tipo_documento,id_documento"
                )
        }
)
public class FirmaDocumentoClinico {

    // =====================================================
    // TIPOS DE DOCUMENTO
    // =====================================================

    public enum TipoDocumentoClinico {

        CONSULTA_MEDICA,

        ORDEN_LABORATORIO,

        RECETA_MEDICA
    }


    // =====================================================
    // VERSIONES DEL CONTENIDO FIRMADO
    // =====================================================
    //
    // V1:
    //
    // Formato original utilizado por CU-08.
    //
    // V2:
    //
    // Formato utilizado por recetas integradas con CU-11.
    // Incluye además:
    //
    // - id del medicamento de catálogo;
    // - cantidad prescrita.
    //
    // IMPORTANTE:
    //
    // Esto NO tiene relación con @Version de Hibernate.
    //
    // =====================================================

    public enum VersionContenidoFirma {

        V1,

        V2
    }


    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_firma_documento"
    )
    private Long idFirmaDocumento;


    // =====================================================
    // MÉDICO RESPONSABLE
    // =====================================================

    @ManyToOne(
            optional = false
    )
    @JoinColumn(
            name = "id_medico",
            nullable = false
    )
    private Usuario medico;


    // =====================================================
    // DOCUMENTO
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "tipo_documento",
            nullable = false,
            length = 40
    )
    private TipoDocumentoClinico
            tipoDocumento;


    @Column(
            name = "id_documento",
            nullable = false
    )
    private Long idDocumento;


    // =====================================================
    // HASH DEL CONTENIDO
    //
    // SHA-256 expresado como hexadecimal.
    // =====================================================

    @Column(
            name = "hash_contenido",
            nullable = false,
            length = 64
    )
    private String hashContenido;


    // =====================================================
    // FIRMA CRIPTOGRÁFICA
    //
    // Resultado de SHA256withRSA codificado Base64.
    // =====================================================

    @Column(
            name = "firma_base64",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String firmaBase64;


    // =====================================================
    // LLAVE PÚBLICA
    //
    // Snapshot de la llave pública utilizada.
    //
    // Permite verificar la firma posteriormente aunque
    // la llave activa sea rotada.
    // =====================================================

    @Column(
            name = "llave_publica_base64",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String llavePublicaBase64;


    // =====================================================
    // ALGORITMO
    // =====================================================

    @Column(
            name = "algoritmo",
            nullable = false,
            length = 50
    )
    private String algoritmo;


    // =====================================================
    // VERSIÓN DEL CONTENIDO FIRMADO
    // =====================================================
    //
    // nullable = true intencionalmente.
    //
    // Las firmas creadas antes de incorporar este campo
    // tendrán NULL en PostgreSQL.
    //
    // NULL se interpreta como V1 para conservar
    // compatibilidad con documentos ya firmados.
    //
    // Las nuevas firmas guardarán explícitamente V1 o V2.
    //
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "version_contenido",
            length = 10
    )
    private VersionContenidoFirma
            versionContenido;


    // =====================================================
    // FECHA
    // =====================================================

    @Column(
            name = "fecha_hora_firma",
            nullable = false
    )
    private OffsetDateTime fechaHoraFirma;


    // =====================================================
    // VERSIONADO OPTIMISTA
    // =====================================================
    //
    // NO confundir con versionContenido.
    //
    // Este campo pertenece al control de concurrencia
    // optimista de JPA/Hibernate.
    //
    // =====================================================

    @Version
    @Column(
            name = "version",
            nullable = false
    )
    private Long version;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public FirmaDocumentoClinico() {
    }


    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void antesDeGuardar() {

        /*
         * Toda nueva firma que no indique explícitamente
         * su formato será considerada V1.
         *
         * Esto mantiene compatibilidad con cualquier otro
         * documento clínico que todavía utilice el formato
         * original.
         */
        if (versionContenido == null) {

            versionContenido =
                    VersionContenidoFirma.V1;
        }


        if (fechaHoraFirma == null) {

            fechaHoraFirma =
                    OffsetDateTime.now();
        }


        if (
                algoritmo == null
                        ||
                        algoritmo.isBlank()
        ) {

            algoritmo =
                    "SHA256withRSA";
        }


        validar();
    }


    // =====================================================
    // VALIDACIONES
    // =====================================================

    private void validar() {

        if (
                medico == null
                        ||
                        medico.getIdUsuario() == null
                        ||
                        medico.getIdUsuario() <= 0
        ) {

            throw new IllegalStateException(
                    "La firma clínica requiere "
                            + "un médico válido."
            );
        }


        if (tipoDocumento == null) {

            throw new IllegalStateException(
                    "El tipo de documento clínico "
                            + "es obligatorio."
            );
        }


        if (
                idDocumento == null
                        ||
                        idDocumento <= 0
        ) {

            throw new IllegalStateException(
                    "El identificador del documento "
                            + "clínico es obligatorio."
            );
        }


        if (
                hashContenido == null
                        ||
                        hashContenido.isBlank()
                        ||
                        hashContenido.length() != 64
        ) {

            throw new IllegalStateException(
                    "El hash del documento clínico "
                            + "no es válido."
            );
        }


        if (
                firmaBase64 == null
                        ||
                        firmaBase64.isBlank()
        ) {

            throw new IllegalStateException(
                    "La firma criptográfica "
                            + "es obligatoria."
            );
        }


        if (
                llavePublicaBase64 == null
                        ||
                        llavePublicaBase64.isBlank()
        ) {

            throw new IllegalStateException(
                    "La llave pública de verificación "
                            + "es obligatoria."
            );
        }


        if (versionContenido == null) {

            throw new IllegalStateException(
                    "La versión del contenido firmado "
                            + "es obligatoria."
            );
        }
    }


    // =====================================================
    // VERSIÓN EFECTIVA DEL CONTENIDO
    // =====================================================
    //
    // IMPORTANTE:
    //
    // Los registros históricos pueden tener NULL porque
    // fueron creados antes de existir version_contenido.
    //
    // En ese caso su formato necesariamente corresponde
    // al contenido canónico original V1.
    //
    // =====================================================

    public VersionContenidoFirma
    getVersionContenidoEfectiva() {

        if (versionContenido == null) {

            return VersionContenidoFirma.V1;
        }

        return versionContenido;
    }


    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdFirmaDocumento() {

        return idFirmaDocumento;
    }


    public void setIdFirmaDocumento(
            Long idFirmaDocumento
    ) {

        this.idFirmaDocumento =
                idFirmaDocumento;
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


    public TipoDocumentoClinico
    getTipoDocumento() {

        return tipoDocumento;
    }


    public void setTipoDocumento(
            TipoDocumentoClinico tipoDocumento
    ) {

        this.tipoDocumento =
                tipoDocumento;
    }


    public Long getIdDocumento() {

        return idDocumento;
    }


    public void setIdDocumento(
            Long idDocumento
    ) {

        this.idDocumento =
                idDocumento;
    }


    public String getHashContenido() {

        return hashContenido;
    }


    public void setHashContenido(
            String hashContenido
    ) {

        this.hashContenido =
                hashContenido;
    }


    public String getFirmaBase64() {

        return firmaBase64;
    }


    public void setFirmaBase64(
            String firmaBase64
    ) {

        this.firmaBase64 =
                firmaBase64;
    }


    public String getLlavePublicaBase64() {

        return llavePublicaBase64;
    }


    public void setLlavePublicaBase64(
            String llavePublicaBase64
    ) {

        this.llavePublicaBase64 =
                llavePublicaBase64;
    }


    public String getAlgoritmo() {

        return algoritmo;
    }


    public void setAlgoritmo(
            String algoritmo
    ) {

        this.algoritmo =
                algoritmo;
    }


    public VersionContenidoFirma
    getVersionContenido() {

        return versionContenido;
    }


    public void setVersionContenido(
            VersionContenidoFirma versionContenido
    ) {

        this.versionContenido =
                versionContenido;
    }


    public OffsetDateTime getFechaHoraFirma() {

        return fechaHoraFirma;
    }


    public void setFechaHoraFirma(
            OffsetDateTime fechaHoraFirma
    ) {

        this.fechaHoraFirma =
                fechaHoraFirma;
    }


    public Long getVersion() {

        return version;
    }


    public void setVersion(
            Long version
    ) {

        this.version =
                version;
    }
}