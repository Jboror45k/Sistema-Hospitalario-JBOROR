package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: InventarioFarmacia
 * =========================================================
 *
 * Representa el inventario de medicamentos por sucursal.
 *
 * Cada combinación:
 *
 * - Medicamento
 * - Sucursal
 *
 * debe existir una sola vez.
 *
 * El inventario mantiene:
 *
 * - Stock actual.
 * - Stock mínimo.
 * - Estado.
 * - Control de concurrencia optimista.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "inventario_farmacia",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_inventario_farmacia_medicamento_sucursal",
                        columnNames = {
                                "id_medicamento",
                                "id_sucursal"
                        }
                )
        }
)
public class InventarioFarmacia {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_inventario_farmacia")
    private Long idInventarioFarmacia;

    // =====================================================
    // MEDICAMENTO
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_medicamento",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_inventario_farmacia_medicamento"
            )
    )
    private Medicamento medicamento;

    // =====================================================
    // SUCURSAL
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_sucursal",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_inventario_farmacia_sucursal"
            )
    )
    private Sucursal sucursal;

    // =====================================================
    // STOCK ACTUAL
    // =====================================================

    @Column(
            name = "stock_actual",
            nullable = false
    )
    private Integer stockActual = 0;

    // =====================================================
    // STOCK MÍNIMO
    // =====================================================

    @Column(
            name = "stock_minimo",
            nullable = false
    )
    private Integer stockMinimo = 0;

    // =====================================================
    // ESTADO
    // =====================================================

    @Column(
            name = "estado",
            nullable = false
    )
    private Boolean estado = true;

    // =====================================================
    // FECHAS
    // =====================================================

    @Column(
            name = "fecha_hora_creacion",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaHoraCreacion;

    @Column(
            name = "fecha_hora_actualizacion",
            nullable = false
    )
    private LocalDateTime fechaHoraActualizacion;

    // =====================================================
    // CONCURRENCIA OPTIMISTA
    // RNF-025
    // =====================================================

    @Version
    @Column(name = "version")
    private Long version;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public InventarioFarmacia() {
    }

    // =====================================================
    // CICLO DE VIDA
    // =====================================================

    @PrePersist
    private void prepararCreacion() {

        validar();

        LocalDateTime ahora =
                LocalDateTime.now();

        fechaHoraCreacion =
                ahora;

        fechaHoraActualizacion =
                ahora;

        if (estado == null) {
            estado = true;
        }
    }

    @PreUpdate
    private void prepararActualizacion() {

        validar();

        fechaHoraActualizacion =
                LocalDateTime.now();
    }

    // =====================================================
    // VALIDACIÓN
    // =====================================================

    public void validar() {

        if (medicamento == null
                || medicamento.getIdMedicamento() == null) {

            throw new IllegalStateException(
                    "El inventario debe tener un medicamento válido."
            );
        }

        if (sucursal == null
                || sucursal.getIdSucursal() == null) {

            throw new IllegalStateException(
                    "El inventario debe pertenecer a una sucursal válida."
            );
        }

        if (stockActual == null
                || stockActual < 0) {

            throw new IllegalStateException(
                    "El stock actual no puede ser negativo."
            );
        }

        if (stockMinimo == null
                || stockMinimo < 0) {

            throw new IllegalStateException(
                    "El stock mínimo no puede ser negativo."
            );
        }
    }

    // =====================================================
    // CONSULTAS
    // =====================================================

    public boolean estaActivo() {

        return Boolean.TRUE.equals(
                estado
        );
    }

    public boolean sinStock() {

        return stockActual == null
                || stockActual <= 0;
    }

    public boolean estaEnStockMinimo() {

        return stockActual != null
                && stockMinimo != null
                && stockActual <= stockMinimo;
    }

    public boolean tieneStockSuficiente(
            int cantidad
    ) {

        return cantidad > 0
                && stockActual != null
                && stockActual >= cantidad;
    }

    // =====================================================
    // DESCONTAR STOCK
    // =====================================================

    public void descontarStock(
            int cantidad
    ) {

        if (cantidad <= 0) {

            throw new IllegalArgumentException(
                    "La cantidad a descontar debe ser mayor a cero."
            );
        }

        if (!tieneStockSuficiente(
                cantidad
        )) {

            throw new IllegalStateException(
                    "Stock insuficiente. El stock actual es "
                            + stockActual
                            + " unidad(es)."
            );
        }

        stockActual =
                stockActual - cantidad;
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdInventarioFarmacia() {

        return idInventarioFarmacia;
    }

    public void setIdInventarioFarmacia(
            Long idInventarioFarmacia
    ) {

        this.idInventarioFarmacia =
                idInventarioFarmacia;
    }

    public Medicamento getMedicamento() {

        return medicamento;
    }

    public void setMedicamento(
            Medicamento medicamento
    ) {

        this.medicamento =
                medicamento;
    }

    public Sucursal getSucursal() {

        return sucursal;
    }

    public void setSucursal(
            Sucursal sucursal
    ) {

        this.sucursal =
                sucursal;
    }

    public Integer getStockActual() {

        return stockActual;
    }

    public void setStockActual(
            Integer stockActual
    ) {

        this.stockActual =
                stockActual;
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

    public Boolean getEstado() {

        return estado;
    }

    public void setEstado(
            Boolean estado
    ) {

        this.estado =
                estado;
    }

    public LocalDateTime getFechaHoraCreacion() {

        return fechaHoraCreacion;
    }

    public LocalDateTime getFechaHoraActualizacion() {

        return fechaHoraActualizacion;
    }

    public Long getVersion() {

        return version;
    }
}