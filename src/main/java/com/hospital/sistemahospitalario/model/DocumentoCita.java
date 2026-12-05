package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: DocumentoCita
 * =========================================================
 *
 * Representa un documento adjunto asociado a una cita médica.
 *
 * CU-03 - Agendar Citas.
 *
 * Los documentos son opcionales y serán almacenados
 * únicamente cuando el paciente adjunte un archivo válido.
 *
 * Esta entidad almacena:
 *
 * - Cita asociada.
 * - Nombre original del archivo.
 * - Tipo de contenido.
 * - Tamaño en bytes.
 * - Contenido binario del documento.
 * - Fecha de creación.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "documentos_cita",
        indexes = {

                @Index(
                        name = "idx_documento_cita",
                        columnList = "id_cita"
                ),

                @Index(
                        name = "idx_documento_fecha_creacion",
                        columnList = "fecha_creacion"
                )
        }
)
public class DocumentoCita {

    /**
     * Identificador único del documento.
     */
    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_documento"
    )
    private Long idDocumento;


    /**
     * =====================================================
     * CITA ASOCIADA
     * =====================================================
     *
     * Cada documento pertenece obligatoriamente a una cita.
     *
     * Una cita puede tener uno o varios documentos asociados.
     */
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_cita",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_documento_cita"
            )
    )
    private Cita cita;


    /**
     * =====================================================
     * NOMBRE ORIGINAL DEL ARCHIVO
     * =====================================================
     *
     * Ejemplo:
     *
     * resultados_laboratorio.pdf
     */
    @Column(
            name = "nombre_archivo",
            nullable = false,
            length = 255
    )
    private String nombreArchivo;


    /**
     * =====================================================
     * TIPO DE CONTENIDO
     * =====================================================
     *
     * Para el CU-03 deberá ser:
     *
     * application/pdf
     */
    @Column(
            name = "tipo_contenido",
            nullable = false,
            length = 100
    )
    private String tipoContenido;


    /**
     * =====================================================
     * TAMAÑO DEL ARCHIVO
     * =====================================================
     *
     * Se almacena en bytes.
     *
     * La validación de máximo 2 MB se realiza desde
     * DocumentoCitaService.
     */
    @Column(
            name = "tamano_bytes",
            nullable = false
    )
    private Long tamanoBytes;


    /**
     * =====================================================
     * CONTENIDO DEL DOCUMENTO
     * =====================================================
     *
     * El PDF se almacena directamente como BYTEA
     * en PostgreSQL.
     *
     * IMPORTANTE:
     *
     * No se utiliza @Lob porque PostgreSQL/Hibernate puede
     * interpretar un LOB como un Large Object identificado
     * mediante OID, provocando que Hibernate intente enviar
     * un BIGINT en lugar de los bytes reales.
     *
     * Como el tamaño máximo permitido es de 2 MB, BYTEA
     * es adecuado para este caso de uso.
     */
    @Column(
            name = "archivo",
            nullable = false,
            columnDefinition = "BYTEA"
    )
    private byte[] archivo;


    /**
     * =====================================================
     * FECHA DE CREACIÓN
     * =====================================================
     */
    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaCreacion;


    /**
     * Constructor vacío requerido por JPA.
     */
    public DocumentoCita() {
    }


    /**
     * Constructor principal.
     */
    public DocumentoCita(
            Cita cita,
            String nombreArchivo,
            String tipoContenido,
            Long tamanoBytes,
            byte[] archivo
    ) {

        this.cita =
                cita;

        this.nombreArchivo =
                nombreArchivo;

        this.tipoContenido =
                tipoContenido;

        this.tamanoBytes =
                tamanoBytes;

        this.archivo =
                archivo;
    }


    /**
     * =====================================================
     * PRE PERSIST
     * =====================================================
     *
     * Asigna automáticamente la fecha de creación.
     */
    @PrePersist
    private void prepararNuevoDocumento() {

        if (fechaCreacion == null) {

            fechaCreacion =
                    LocalDateTime.now();
        }
    }


    /**
     * =====================================================
     * GETTERS Y SETTERS
     * =====================================================
     */

    public Long getIdDocumento() {
        return idDocumento;
    }

    public void setIdDocumento(
            Long idDocumento
    ) {

        this.idDocumento =
                idDocumento;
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


    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public void setNombreArchivo(
            String nombreArchivo
    ) {

        this.nombreArchivo =
                nombreArchivo;
    }


    public String getTipoContenido() {
        return tipoContenido;
    }

    public void setTipoContenido(
            String tipoContenido
    ) {

        this.tipoContenido =
                tipoContenido;
    }


    public Long getTamanoBytes() {
        return tamanoBytes;
    }

    public void setTamanoBytes(
            Long tamanoBytes
    ) {

        this.tamanoBytes =
                tamanoBytes;
    }


    public byte[] getArchivo() {
        return archivo;
    }

    public void setArchivo(
            byte[] archivo
    ) {

        this.archivo =
                archivo;
    }


    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(
            LocalDateTime fechaCreacion
    ) {

        this.fechaCreacion =
                fechaCreacion;
    }


    /**
     * Descripción corta del documento.
     *
     * No se imprime el arreglo de bytes para evitar
     * cargar contenido binario innecesariamente en logs.
     */
    @Override
    public String toString() {

        return "DocumentoCita{" +
                "idDocumento=" + idDocumento +
                ", nombreArchivo='" + nombreArchivo + '\'' +
                ", tipoContenido='" + tipoContenido + '\'' +
                ", tamanoBytes=" + tamanoBytes +
                '}';
    }
}