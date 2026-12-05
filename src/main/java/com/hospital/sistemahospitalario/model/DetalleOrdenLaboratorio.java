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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

/**
 * =========================================================
 * ENTIDAD: DetalleOrdenLaboratorio
 * =========================================================
 *
 * CU-08 / CU-09 / CU-10
 *
 * Representa un examen incluido dentro de una
 * OrdenLaboratorio.
 *
 * Una misma orden NO puede contener el mismo
 * examen dos veces.
 *
 * Se guarda una fotografía histórica de:
 *
 * - Código.
 * - Nombre.
 * - Precio.
 * - Unidad de medida.
 * - Rango de referencia.
 *
 * De esta forma, cambios futuros en el catálogo no
 * alterarán órdenes creadas anteriormente.
 *
 * IMPORTANTE PARA CU-10:
 *
 * El precio histórico de cada examen debe ser
 * siempre mayor a cero, ya que este valor será
 * utilizado posteriormente para calcular el
 * total del cobro de laboratorio.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "detalle_orden_laboratorio",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_orden_examen_laboratorio",
                        columnNames = {
                                "id_orden_laboratorio",
                                "id_examen_laboratorio"
                        }
                )
        }
)
public class DetalleOrdenLaboratorio {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_detalle_orden_laboratorio"
    )
    private Long idDetalleOrdenLaboratorio;

    // =====================================================
    // ORDEN
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_orden_laboratorio",
            nullable = false
    )
    private OrdenLaboratorio ordenLaboratorio;

    // =====================================================
    // EXAMEN DEL CATÁLOGO
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_examen_laboratorio",
            nullable = false
    )
    private ExamenLaboratorio examenLaboratorio;

    // =====================================================
    // SNAPSHOT DEL CÓDIGO
    // =====================================================

    @Column(
            name = "codigo_examen",
            nullable = false,
            length = 30
    )
    private String codigoExamen;

    // =====================================================
    // SNAPSHOT DEL NOMBRE
    // =====================================================

    @Column(
            name = "nombre_examen",
            nullable = false,
            length = 200
    )
    private String nombreExamen;

    // =====================================================
    // CU-09 / CU-10
    // SNAPSHOT DEL PRECIO
    //
    // No se consulta posteriormente el precio actual del
    // catálogo para calcular el total de una orden vieja.
    //
    // CU-10 utiliza este precio histórico para calcular
    // el monto que debe cobrar Caja.
    // =====================================================

    @Column(
            name = "precio_examen",
            nullable = false,
            precision = 10,
            scale = 2,
            columnDefinition = "numeric(10,2) default 0.00"
    )
    private BigDecimal precioExamen =
            BigDecimal.ZERO;

    // =====================================================
    // CU-09
    // SNAPSHOT DE UNIDAD DE MEDIDA
    //
    // Puede ser null para resultados cualitativos.
    // =====================================================

    @Column(
            name = "unidad_medida",
            length = 50
    )
    private String unidadMedida;

    // =====================================================
    // CU-09
    // SNAPSHOT DEL RANGO DE REFERENCIA
    //
    // Es opcional porque no necesariamente todos los
    // exámenes tienen un rango configurado.
    // =====================================================

    @Column(
            name = "rango_referencia",
            length = 200
    )
    private String rangoReferencia;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public DetalleOrdenLaboratorio() {
    }

    // =====================================================
    // CONSTRUCTOR PRINCIPAL
    // =====================================================

    public DetalleOrdenLaboratorio(
            OrdenLaboratorio ordenLaboratorio,
            ExamenLaboratorio examenLaboratorio
    ) {

        this.ordenLaboratorio =
                ordenLaboratorio;

        this.examenLaboratorio =
                examenLaboratorio;
    }

    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void prepararCreacion() {

        // =================================================
        // VALIDAR RELACIONES Y DATOS DEL CATÁLOGO
        // =================================================

        validar();

        // =================================================
        // SNAPSHOT CÓDIGO
        // =================================================

        codigoExamen =
                examenLaboratorio
                        .getCodigo()
                        .trim();

        // =================================================
        // SNAPSHOT NOMBRE
        // =================================================

        nombreExamen =
                examenLaboratorio
                        .getNombre()
                        .trim();

        // =================================================
        // SNAPSHOT PRECIO
        //
        // Se conserva el precio existente en el momento
        // exacto en que se crea la orden.
        // =================================================

        precioExamen =
                examenLaboratorio
                        .getPrecio()
                        .setScale(2);

        // =================================================
        // SNAPSHOT UNIDAD
        // =================================================

        unidadMedida =
                limpiarTextoOpcional(
                        examenLaboratorio
                                .getUnidadMedida()
                );

        // =================================================
        // SNAPSHOT RANGO
        // =================================================

        rangoReferencia =
                limpiarTextoOpcional(
                        examenLaboratorio
                                .getRangoReferencia()
                );
    }

    // =====================================================
    // VALIDAR
    // =====================================================

    public void validar() {

        // =================================================
        // ORDEN
        // =================================================

        if (ordenLaboratorio == null
                ||
                ordenLaboratorio
                        .getIdOrdenLaboratorio() == null) {

            throw new IllegalStateException(
                    "El detalle debe pertenecer a una "
                            + "orden de laboratorio guardada."
            );
        }

        // =================================================
        // EXAMEN
        // =================================================

        if (examenLaboratorio == null
                ||
                examenLaboratorio
                        .getIdExamenLaboratorio() == null) {

            throw new IllegalStateException(
                    "Debe seleccionar un examen "
                            + "de laboratorio válido."
            );
        }

        // =================================================
        // ACTIVO
        // =================================================

        if (!examenLaboratorio.estaActivo()) {

            throw new IllegalStateException(
                    "El examen seleccionado "
                            + "se encuentra inactivo."
            );
        }

        // =================================================
        // CÓDIGO
        // =================================================

        if (examenLaboratorio.getCodigo() == null
                ||
                examenLaboratorio
                        .getCodigo()
                        .isBlank()) {

            throw new IllegalStateException(
                    "El examen seleccionado "
                            + "no tiene un código válido."
            );
        }

        if (examenLaboratorio
                .getCodigo()
                .trim()
                .length() > 30) {

            throw new IllegalStateException(
                    "El código del examen supera "
                            + "la longitud permitida."
            );
        }

        // =================================================
        // NOMBRE
        // =================================================

        if (examenLaboratorio.getNombre() == null
                ||
                examenLaboratorio
                        .getNombre()
                        .isBlank()) {

            throw new IllegalStateException(
                    "El examen seleccionado "
                            + "no tiene un nombre válido."
            );
        }

        if (examenLaboratorio
                .getNombre()
                .trim()
                .length() > 200) {

            throw new IllegalStateException(
                    "El nombre del examen supera "
                            + "la longitud permitida."
            );
        }

        // =================================================
        // PRECIO
        // CU-10
        //
        // El precio debe ser:
        //
        // - No NULL.
        // - Mayor a cero.
        // - Máximo dos decimales.
        //
        // Así evitamos crear nuevas órdenes con
        // precio_examen = 0.00.
        // =================================================

        BigDecimal precio =
                examenLaboratorio.getPrecio();

        if (precio == null) {

            throw new IllegalStateException(
                    "El examen seleccionado no tiene "
                            + "un precio configurado."
            );
        }

        if (precio.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalStateException(
                    "El precio del examen debe ser "
                            + "mayor a cero."
            );
        }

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

        if (examenLaboratorio.getUnidadMedida() != null
                &&
                examenLaboratorio
                        .getUnidadMedida()
                        .trim()
                        .length() > 50) {

            throw new IllegalStateException(
                    "La unidad de medida supera "
                            + "la longitud permitida."
            );
        }

        // =================================================
        // RANGO DE REFERENCIA
        // =================================================

        if (examenLaboratorio.getRangoReferencia() != null
                &&
                examenLaboratorio
                        .getRangoReferencia()
                        .trim()
                        .length() > 200) {

            throw new IllegalStateException(
                    "El rango de referencia supera "
                            + "la longitud permitida."
            );
        }
    }

    // =====================================================
    // LIMPIAR TEXTO OPCIONAL
    // =====================================================

    private String limpiarTextoOpcional(
            String valor
    ) {

        if (valor == null
                || valor.isBlank()) {

            return null;
        }

        return valor.trim();
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdDetalleOrdenLaboratorio() {

        return idDetalleOrdenLaboratorio;
    }

    public void setIdDetalleOrdenLaboratorio(
            Long idDetalleOrdenLaboratorio
    ) {

        this.idDetalleOrdenLaboratorio =
                idDetalleOrdenLaboratorio;
    }

    public OrdenLaboratorio getOrdenLaboratorio() {

        return ordenLaboratorio;
    }

    public void setOrdenLaboratorio(
            OrdenLaboratorio ordenLaboratorio
    ) {

        this.ordenLaboratorio =
                ordenLaboratorio;
    }

    public ExamenLaboratorio getExamenLaboratorio() {

        return examenLaboratorio;
    }

    public void setExamenLaboratorio(
            ExamenLaboratorio examenLaboratorio
    ) {

        this.examenLaboratorio =
                examenLaboratorio;
    }

    public String getCodigoExamen() {

        return codigoExamen;
    }

    public String getNombreExamen() {

        return nombreExamen;
    }

    public BigDecimal getPrecioExamen() {

        return precioExamen;
    }

    public String getUnidadMedida() {

        return unidadMedida;
    }

    public String getRangoReferencia() {

        return rangoReferencia;
    }
}