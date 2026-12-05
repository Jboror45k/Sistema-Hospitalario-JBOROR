
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

/**
 * =========================================================
 * ENTIDAD: Medicamento
 * =========================================================
 *
 * Representa el catálogo general de medicamentos
 * disponibles en el Sistema Hospitalario.
 *
 * Esta entidad NO almacena el stock por sucursal.
 * El stock es gestionado mediante InventarioFarmacia.
 *
 * Reglas principales:
 *
 * - Nombre obligatorio.
 * - Descripción obligatoria.
 * - Precio obligatorio y mayor a cero.
 * - Unidad obligatoria.
 * - Stock mínimo opcional y no negativo.
 * - Estado activo/inactivo.
 * - Permite identificar medicamentos controlados.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "medicamentos",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_medicamento_nombre",
                        columnNames = "nombre_medicamento"
                )
        }
)
public class Medicamento {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_medicamento")
    private Long idMedicamento;

    // =====================================================
    // NOMBRE
    // =====================================================

    @NotBlank(
            message = "El nombre del medicamento es obligatorio."
    )
    @Size(
            max = 200,
            message = "El nombre del medicamento no puede superar los 200 caracteres."
    )
    @Column(
            name = "nombre_medicamento",
            nullable = false,
            unique = true,
            length = 200
    )
    private String nombreMedicamento;

    // =====================================================
    // DESCRIPCIÓN
    // =====================================================

    @NotBlank(
            message = "La descripción del medicamento es obligatoria."
    )
    @Size(
            max = 500,
            message = "La descripción del medicamento no puede superar los 500 caracteres."
    )
    @Column(
            name = "descripcion",
            nullable = false,
            length = 500
    )
    private String descripcion;

    // =====================================================
    // PRECIO
    // =====================================================

    @NotNull(
            message = "El precio del medicamento es obligatorio."
    )
    @Positive(
            message = "El precio debe ser mayor a 0."
    )
    @Digits(
            integer = 8,
            fraction = 2,
            message = "El precio debe tener máximo 8 enteros y 2 decimales."
    )
    @Column(
            name = "precio",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal precio;

    // =====================================================
    // UNIDAD DEL MEDICAMENTO
    // =====================================================

    @NotBlank(
            message = "La unidad es obligatoria."
    )
    @Size(
            max = 50,
            message = "La unidad no puede superar los 50 caracteres."
    )
    @Column(
            name = "unidad",
            length = 50
    )
    private String unidad;

    // =====================================================
    // STOCK MÍNIMO PARA ALERTAS
    // =====================================================

    @PositiveOrZero(
            message = "El stock mínimo no puede ser negativo."
    )
    @Column(
            name = "stock_minimo"
    )
    private Integer stockMinimo;

    // =====================================================
    // MEDICAMENTO CONTROLADO
    // RNF-017
    // =====================================================

    @Column(
            name = "controlado",
            nullable = false
    )
    private Boolean controlado = false;

    // =====================================================
    // ESTADO
    // =====================================================

    @Column(
            name = "estado",
            nullable = false
    )
    private Boolean estado = true;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public Medicamento() {
    }

    // =====================================================
    // CONSTRUCTOR PRINCIPAL
    // =====================================================

    public Medicamento(
            String nombreMedicamento,
            String descripcion,
            BigDecimal precio,
            Boolean controlado,
            Boolean estado
    ) {

        this.nombreMedicamento =
                nombreMedicamento;

        this.descripcion =
                descripcion;

        this.precio =
                precio;

        this.controlado =
                controlado != null
                        ? controlado
                        : false;

        this.estado =
                estado != null
                        ? estado
                        : true;
    }

    // =====================================================
    // CICLO DE VIDA
    // =====================================================

    @PrePersist
    @PreUpdate
    private void prepararDatos() {

        limpiarDatos();

        if (controlado == null) {
            controlado = false;
        }

        if (estado == null) {
            estado = true;
        }
    }

    // =====================================================
    // LIMPIEZA
    // =====================================================

    private void limpiarDatos() {

        if (nombreMedicamento != null) {

            nombreMedicamento =
                    nombreMedicamento.trim();
        }

        if (descripcion != null) {

            descripcion =
                    descripcion.trim();
        }

        if (unidad != null) {

            unidad =
                    unidad.trim();
        }
    }

    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaActivo() {

        return Boolean.TRUE.equals(
                estado
        );
    }

    public boolean esControlado() {

        return Boolean.TRUE.equals(
                controlado
        );
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdMedicamento() {

        return idMedicamento;
    }

    public void setIdMedicamento(
            Long idMedicamento
    ) {

        this.idMedicamento =
                idMedicamento;
    }

    public String getNombreMedicamento() {

        return nombreMedicamento;
    }

    public void setNombreMedicamento(
            String nombreMedicamento
    ) {

        this.nombreMedicamento =
                nombreMedicamento;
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

    public String getUnidad() {

        return unidad;
    }

    public void setUnidad(
            String unidad
    ) {

        this.unidad =
                unidad;
    }

    public Integer getStockMinimo() {

        return stockMinimo;
    }

    public void setStockMinimo(
            Integer stockMinimo
    ) {

        this.stockMinimo =
                stockMinimo;
    }

    public Boolean getControlado() {

        return controlado;
    }

    public void setControlado(
            Boolean controlado
    ) {

        this.controlado =
                controlado;
    }

    public Boolean getEstado() {

        return estado;
    }

    public void setEstado(
            Boolean estado
    ) {

        this.estado =
                estado;
    }

    // =====================================================
    // TO STRING
    // =====================================================

    @Override
    public String toString() {

        return nombreMedicamento;
    }
}
