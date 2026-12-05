
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * =========================================================
 * ENTIDAD: ExamenLaboratorio
 * =========================================================
 *
 * CU-08 / CU-09 / CU-10 / CU-14
 *
 * Catálogo de exámenes que pueden ser seleccionados
 * por el médico al generar una orden de laboratorio.
 *
 * Ejemplos:
 *
 * - Hemograma completo
 * - Glucosa
 * - Examen general de orina
 * - Creatinina
 *
 * Cada examen puede definir:
 *
 * - Precio.
 * - Unidad de medida.
 * - Rango de referencia.
 *
 * Solo los exámenes activos deben mostrarse al médico.
 *
 * IMPORTANTE PARA CU-10:
 *
 * El precio debe ser SIEMPRE mayor a cero.
 *
 * Cuando se crea una orden de laboratorio,
 * DetalleOrdenLaboratorio guarda una copia histórica
 * de este precio.
 *
 * CU-14:
 *
 * Se incorpora la relación con el catálogo de
 * laboratorios, conservando los métodos y las
 * validaciones utilizadas por los CU anteriores.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "examenes_laboratorio",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_examen_laboratorio_codigo",
                        columnNames = "codigo"
                )
        }
)
public class ExamenLaboratorio {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_examen_laboratorio"
    )
    private Long idExamenLaboratorio;

    // =====================================================
    // CÓDIGO
    // =====================================================

    @Column(
            name = "codigo",
            nullable = false,
            length = 30
    )
    private String codigo;

    // =====================================================
    // NOMBRE
    // =====================================================

    @Column(
            name = "nombre",
            nullable = false,
            length = 200
    )
    private String nombre;

    // =====================================================
    // DESCRIPCIÓN
    // =====================================================

    @Column(
            name = "descripcion",
            length = 1000
    )
    private String descripcion;

    // =====================================================
    // CU-09 / CU-10
    // PRECIO DEL EXAMEN
    //
    // Corresponde al precio actual del catálogo.
    //
    // Cuando se crea una orden, DetalleOrdenLaboratorio
    // guarda una copia de este valor para mantener
    // el precio histórico.
    //
    // Debe ser siempre MAYOR A CERO.
    // =====================================================

    @Column(
            name = "precio",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal precio = BigDecimal.ZERO;

    // =====================================================
    // CU-09
    // UNIDAD DE MEDIDA
    //
    // Ejemplos:
    //
    // mg/dL
    // g/dL
    // U/L
    //
    // Puede ser null porque algunos resultados son
    // cualitativos:
    //
    // Positivo
    // Negativo
    // Reactivo
    // No reactivo
    // =====================================================

    @Column(
            name = "unidad_medida",
            length = 50
    )
    private String unidadMedida;

    // =====================================================
    // CU-09
    // RANGO DE REFERENCIA
    //
    // Ejemplos:
    //
    // 70 - 100
    // 12.0 - 16.0
    // Negativo
    //
    // Es opcional porque el CU indica que el rango se
    // mostrará únicamente si está configurado.
    // =====================================================

    @Column(
            name = "rango_referencia",
            length = 200
    )
    private String rangoReferencia;

    // =====================================================
    // ACTIVO
    // =====================================================

    @Column(
            name = "activo",
            nullable = false
    )
    private Boolean activo = true;

    // =====================================================
    // CU-14 - LABORATORIO ASOCIADO
    //
    // Cada registro de examen está asociado
    // con un laboratorio del catálogo.
    //
    // La columna id_laboratorio ya fue creada
    // en PostgreSQL y tiene su clave foránea.
    //
    // Temporalmente se permite NULL en el mapeo.
    // La obligatoriedad y validación del laboratorio
    // activo se implementarán de forma controlada
    // en el mantenimiento administrativo.
    //
    // No se modifican las validaciones originales
    // de los CU-08, CU-09 y CU-10.
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_laboratorio",
            referencedColumnName = "id_laboratorio"
    )
    private Laboratorio laboratorio;

    // =====================================================
    // FECHA DE CREACIÓN
    // =====================================================

    @Column(
            name = "fecha_hora_creacion",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime fechaHoraCreacion;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ExamenLaboratorio() {
    }

    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void prepararCreacion() {

        if (activo == null) {

            activo = true;
        }

        if (fechaHoraCreacion == null) {

            fechaHoraCreacion =
                    OffsetDateTime.now();
        }

        if (precio == null) {

            precio =
                    BigDecimal.ZERO;
        }

        limpiarDatos();

        validar();
    }

    // =====================================================
    // PRE UPDATE
    //
    // Importante cuando posteriormente el
    // catálogo pueda ser modificado.
    // =====================================================

    @PreUpdate
    private void prepararActualizacion() {

        limpiarDatos();

        validar();
    }

    // =====================================================
    // VALIDAR
    // =====================================================

    public void validar() {

        // =================================================
        // CÓDIGO
        // =================================================

        if (codigo == null
                || codigo.isBlank()) {

            throw new IllegalStateException(
                    "El código del examen es obligatorio."
            );
        }

        if (codigo.trim().length() > 30) {

            throw new IllegalStateException(
                    "El código del examen no puede superar "
                            + "los 30 caracteres."
            );
        }

        // =================================================
        // NOMBRE
        // =================================================

        if (nombre == null
                || nombre.isBlank()) {

            throw new IllegalStateException(
                    "El nombre del examen es obligatorio."
            );
        }

        if (nombre.trim().length() > 200) {

            throw new IllegalStateException(
                    "El nombre del examen no puede superar "
                            + "los 200 caracteres."
            );
        }

        // =================================================
        // DESCRIPCIÓN
        // =================================================

        if (descripcion != null
                && descripcion.trim().length() > 1000) {

            throw new IllegalStateException(
                    "La descripción del examen no puede superar "
                            + "los 1000 caracteres."
            );
        }

        // =================================================
        // PRECIO
        // CU-10
        //
        // No se permite:
        //
        // - NULL
        // - 0
        // - Valores negativos
        //
        // Esto evita que una nueva orden guarde
        // precio_examen = 0.00.
        // =================================================

        if (precio == null) {

            throw new IllegalStateException(
                    "El precio del examen es obligatorio."
            );
        }

        if (precio.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalStateException(
                    "El precio del examen debe ser mayor a cero."
            );
        }

        /*
         * PostgreSQL utiliza precision 10 / scale 2.
         *
         * Validamos también en Java para no depender
         * únicamente de la base de datos.
         */
        if (precio.scale() > 2) {

            throw new IllegalStateException(
                    "El precio del examen puede contener "
                            + "como máximo dos decimales."
            );
        }

        if (precio.precision() > 10) {

            throw new IllegalStateException(
                    "El precio del examen excede "
                            + "el valor máximo permitido."
            );
        }

        // =================================================
        // UNIDAD
        // =================================================

        if (unidadMedida != null
                && unidadMedida.trim().length() > 50) {

            throw new IllegalStateException(
                    "La unidad de medida no puede superar "
                            + "los 50 caracteres."
            );
        }

        // =================================================
        // RANGO
        // =================================================

        if (rangoReferencia != null
                && rangoReferencia.trim().length() > 200) {

            throw new IllegalStateException(
                    "El rango de referencia no puede superar "
                            + "los 200 caracteres."
            );
        }
    }

    // =====================================================
    // ACTIVAR / INACTIVAR
    // =====================================================

    public void activar() {

        this.activo = true;
    }

    public void inactivar() {

        this.activo = false;
    }

    public boolean estaActivo() {

        return Boolean.TRUE.equals(
                activo
        );
    }

    // =====================================================
    // LIMPIEZA
    // =====================================================

    private void limpiarDatos() {

        // =================================================
        // CÓDIGO
        // =================================================

        if (codigo != null) {

            codigo =
                    codigo.trim()
                            .toUpperCase();
        }

        // =================================================
        // NOMBRE
        // =================================================

        if (nombre != null) {

            nombre =
                    nombre.trim();
        }

        // =================================================
        // DESCRIPCIÓN
        // =================================================

        if (descripcion != null) {

            descripcion =
                    descripcion.isBlank()
                            ? null
                            : descripcion.trim();
        }

        // =================================================
        // UNIDAD
        // =================================================

        if (unidadMedida != null) {

            unidadMedida =
                    unidadMedida.isBlank()
                            ? null
                            : unidadMedida.trim();
        }

        // =================================================
        // RANGO
        // =================================================

        if (rangoReferencia != null) {

            rangoReferencia =
                    rangoReferencia.isBlank()
                            ? null
                            : rangoReferencia.trim();
        }

        // =================================================
        // PRECIO
        // =================================================

        if (precio != null) {

            precio =
                    precio.stripTrailingZeros();

            /*
             * Evitamos escalas negativas producidas por
             * stripTrailingZeros().
             *
             * Ejemplo:
             *
             * 100 puede convertirse internamente en 1E+2.
             */
            if (precio.scale() < 0) {

                precio =
                        precio.setScale(0);
            }
        }
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdExamenLaboratorio() {

        return idExamenLaboratorio;
    }

    public void setIdExamenLaboratorio(
            Long idExamenLaboratorio
    ) {

        this.idExamenLaboratorio =
                idExamenLaboratorio;
    }

    public String getCodigo() {

        return codigo;
    }

    public void setCodigo(
            String codigo
    ) {

        this.codigo =
                codigo;
    }

    public String getNombre() {

        return nombre;
    }

    public void setNombre(
            String nombre
    ) {

        this.nombre =
                nombre;
    }

    public String getDescripcion() {

        return descripcion;
    }

    public void setDescripcion(
            String descripcion
    ) {

        this.descripcion =
                descripcion;
    }

    public BigDecimal getPrecio() {

        return precio;
    }

    public void setPrecio(
            BigDecimal precio
    ) {

        this.precio =
                precio;
    }

    public String getUnidadMedida() {

        return unidadMedida;
    }

    public void setUnidadMedida(
            String unidadMedida
    ) {

        this.unidadMedida =
                unidadMedida;
    }

    public String getRangoReferencia() {

        return rangoReferencia;
    }

    public void setRangoReferencia(
            String rangoReferencia
    ) {

        this.rangoReferencia =
                rangoReferencia;
    }

    public Boolean getActivo() {

        return activo;
    }

    public void setActivo(
            Boolean activo
    ) {

        this.activo =
                activo;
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

    // =====================================================
    // CU-14 - GETTER Y SETTER DEL LABORATORIO
    // =====================================================

    public Laboratorio getLaboratorio() {

        return laboratorio;
    }

    public void setLaboratorio(
            Laboratorio laboratorio
    ) {

        this.laboratorio =
                laboratorio;
    }
}
