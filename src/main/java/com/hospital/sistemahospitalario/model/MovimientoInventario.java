
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: MovimientoInventario
 * =========================================================
 *
 * CU-14 - Inventario de Medicamentos.
 * CU-15 - Bitácora de Movimientos de Inventario.
 *
 * Registra el historial de movimientos por sucursal.
 *
 * Tipos originales:
 * - Entrada por compra.
 * - Salida por ajuste.
 * - Transferencia entre sucursales.
 * - Ajuste por inventario físico.
 *
 * CU-11:
 * - Salida automática por despacho.
 *
 * CU-15:
 * - Devolución.
 * - Venta.
 * - Reclamo.
 * - Ajuste positivo.
 * - Ajuste negativo.
 *
 * Esta entidad NO modifica directamente el stock.
 * Los cambios se realizarán desde el servicio,
 * utilizando transacciones y control de concurrencia.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "movimientos_inventario",
        indexes = {
                @Index(
                        name = "idx_mov_inv_fecha",
                        columnList = "fecha_movimiento"
                ),
                @Index(
                        name = "idx_mov_inv_medicamento",
                        columnList = "id_medicamento"
                ),
                @Index(
                        name = "idx_mov_inv_origen",
                        columnList = "id_sucursal_origen"
                )
        }
)
public class MovimientoInventario {

    // =====================================================
    // TIPOS DE MOVIMIENTO
    // =====================================================

    public enum TipoMovimiento {

        // Movimientos existentes
        ENTRADA_COMPRA,
        SALIDA_AJUSTE,
        TRANSFERENCIA,
        AJUSTE_INVENTARIO_FISICO,

        // CU-11 - Despacho automático
        SALIDA_DESPACHO,

        // CU-15 - Nuevos movimientos
        DEVOLUCION,
        VENTA,
        RECLAMO,
        AJUSTE_POSITIVO,
        AJUSTE_NEGATIVO
    }

    // =====================================================
    // IDENTIFICADOR
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimiento")
    private Long idMovimiento;

    // =====================================================
    // MEDICAMENTO
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_medicamento",
            nullable = false,
            updatable = false
    )
    private Medicamento medicamento;

    // =====================================================
    // SUCURSAL ORIGEN O SUCURSAL AFECTADA
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_sucursal_origen",
            nullable = false,
            updatable = false
    )
    private Sucursal sucursalOrigen;

    // =====================================================
    // SUCURSAL DESTINO
    // Solo se utiliza para transferencias.
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_sucursal_destino",
            updatable = false
    )
    private Sucursal sucursalDestino;

    // =====================================================
    // TIPO DE MOVIMIENTO
    // =====================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "tipo_movimiento",
            nullable = false,
            length = 40,
            updatable = false
    )
    private TipoMovimiento tipoMovimiento;

    // =====================================================
    // CANTIDAD
    // =====================================================

    @Column(
            name = "cantidad",
            nullable = false,
            updatable = false
    )
    private Integer cantidad;

    // =====================================================
    // EXISTENCIAS ANTES Y DESPUÉS
    // =====================================================

    @Column(
            name = "stock_anterior_origen",
            nullable = false,
            updatable = false
    )
    private Integer stockAnteriorOrigen;

    @Column(
            name = "stock_posterior_origen",
            nullable = false,
            updatable = false
    )
    private Integer stockPosteriorOrigen;

    @Column(
            name = "stock_anterior_destino",
            updatable = false
    )
    private Integer stockAnteriorDestino;

    @Column(
            name = "stock_posterior_destino",
            updatable = false
    )
    private Integer stockPosteriorDestino;

    // =====================================================
    // MOTIVO
    // =====================================================
    // Se conserva la longitud original del CU-14.
    // Las reglas específicas del CU-15 se validarán
    // también en el servicio correspondiente.
    // =====================================================

    @Column(
            name = "motivo",
            nullable = false,
            length = 1000,
            updatable = false
    )
    private String motivo;

    // =====================================================
    // CU-15 - COSTO UNITARIO
    // =====================================================

    @Column(
            name = "costo_unitario",
            precision = 10,
            scale = 2,
            updatable = false
    )
    private BigDecimal costoUnitario;

    // =====================================================
    // CU-15 - NÚMERO DE REFERENCIA
    // =====================================================

    @Column(
            name = "numero_referencia",
            length = 100,
            updatable = false
    )
    private String numeroReferencia;

    // =====================================================
    // CU-15 - ESTADO
    // =====================================================
    // Cambiar estado NO modifica las existencias.
    // =====================================================

    @Column(
            name = "estado",
            nullable = false
    )
    private Boolean estado = true;

    // =====================================================
    // USUARIO RESPONSABLE
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_usuario",
            nullable = false,
            updatable = false
    )
    private Usuario usuario;

    // =====================================================
    // FECHA DEL MOVIMIENTO
    // =====================================================

    @Column(
            name = "fecha_movimiento",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaMovimiento;

    // =====================================================
    // CONSTRUCTOR VACÍO PARA JPA
    // =====================================================

    protected MovimientoInventario() {
    }

    // =====================================================
    // CONSTRUCTOR ORIGINAL
    // =====================================================
    // Se conserva para mantener compatibilidad con
    // CU-11 y CU-14.
    // =====================================================

    public MovimientoInventario(
            Medicamento medicamento,
            Sucursal sucursalOrigen,
            Sucursal sucursalDestino,
            TipoMovimiento tipoMovimiento,
            Integer cantidad,
            String motivo,
            Usuario usuario,
            Integer stockAnteriorOrigen,
            Integer stockPosteriorOrigen,
            Integer stockAnteriorDestino,
            Integer stockPosteriorDestino
    ) {
        this.medicamento = medicamento;
        this.sucursalOrigen = sucursalOrigen;
        this.sucursalDestino = sucursalDestino;
        this.tipoMovimiento = tipoMovimiento;
        this.cantidad = cantidad;
        this.motivo = motivo;
        this.usuario = usuario;
        this.stockAnteriorOrigen = stockAnteriorOrigen;
        this.stockPosteriorOrigen = stockPosteriorOrigen;
        this.stockAnteriorDestino = stockAnteriorDestino;
        this.stockPosteriorDestino = stockPosteriorDestino;
    }

    // =====================================================
    // VALIDACIÓN ANTES DE GUARDAR
    // =====================================================

    @PrePersist
    private void validarAntesDeGuardar() {

        // =================================================
        // DATOS OBLIGATORIOS
        // =================================================

        if (medicamento == null
                || sucursalOrigen == null
                || usuario == null
                || tipoMovimiento == null) {

            throw new IllegalArgumentException(
                    "Faltan datos obligatorios del movimiento."
            );
        }

        // =================================================
        // CANTIDAD
        // =================================================

        if (cantidad == null || cantidad <= 0) {

            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor a cero."
            );
        }

        // =================================================
        // MOTIVO
        // =================================================

        if (motivo == null
                || motivo.trim().length() < 10
                || motivo.trim().length() > 1000) {

            throw new IllegalArgumentException(
                    "El motivo debe contener entre 10 y 1000 caracteres."
            );
        }

        motivo = motivo.trim();

        // =================================================
        // CU-15 - VALIDACIÓN DE COSTO UNITARIO
        // =================================================
        // Se validan los valores cuando se proporciona
        // un costo.
        //
        // La obligatoriedad de compra se implementará
        // en MovimientoInventarioService para mantener
        // compatibilidad con las operaciones antiguas.
        // =================================================

        if (costoUnitario != null) {

            if (costoUnitario.compareTo(
                    BigDecimal.ZERO
            ) <= 0) {

                throw new IllegalArgumentException(
                        "El costo unitario debe ser mayor a cero."
                );
            }

            if (costoUnitario.scale() > 2) {

                throw new IllegalArgumentException(
                        "El costo unitario debe tener máximo 2 decimales."
                );
            }

            if (costoUnitario.precision()
                    - costoUnitario.scale() > 8) {

                throw new IllegalArgumentException(
                        "El costo unitario no puede superar 8 dígitos enteros."
                );
            }
        }

        // =================================================
        // CU-15 - NÚMERO DE REFERENCIA
        // =================================================

        if (numeroReferencia != null) {

            numeroReferencia = numeroReferencia.trim();

            if (numeroReferencia.length() > 100) {

                throw new IllegalArgumentException(
                        "El número de referencia no puede superar 100 caracteres."
                );
            }

            if (numeroReferencia.isBlank()) {
                numeroReferencia = null;
            }
        }

        // =================================================
        // CU-15 - ESTADO
        // =================================================

        if (estado == null) {
            estado = true;
        }

        // =================================================
        // EXISTENCIAS ORIGEN
        // =================================================

        if (stockAnteriorOrigen == null
                || stockPosteriorOrigen == null
                || stockAnteriorOrigen < 0
                || stockPosteriorOrigen < 0) {

            throw new IllegalArgumentException(
                    "Las existencias de origen no son válidas."
            );
        }

        // =================================================
        // TRANSFERENCIAS
        // =================================================

        if (tipoMovimiento == TipoMovimiento.TRANSFERENCIA) {

            if (sucursalDestino == null) {

                throw new IllegalArgumentException(
                        "Debe seleccionar la sucursal destino."
                );
            }

            if (sucursalOrigen.getIdSucursal() == null
                    || sucursalOrigen.getIdSucursal().equals(
                    sucursalDestino.getIdSucursal()
            )) {

                throw new IllegalArgumentException(
                        "La sucursal destino debe ser diferente al origen."
                );
            }

            if (stockAnteriorDestino == null
                    || stockPosteriorDestino == null
                    || stockAnteriorDestino < 0
                    || stockPosteriorDestino < 0) {

                throw new IllegalArgumentException(
                        "Las existencias de destino no son válidas."
                );
            }

        } else {

            if (sucursalDestino != null
                    || stockAnteriorDestino != null
                    || stockPosteriorDestino != null) {

                throw new IllegalArgumentException(
                        "Este movimiento no necesita una sucursal destino."
                );
            }
        }

        // =================================================
        // FECHA AUTOMÁTICA
        // =================================================

        fechaMovimiento = LocalDateTime.now();
    }

    // =====================================================
    // GETTERS
    // Sin setters para los datos históricos principales.
    // =====================================================

    public Long getIdMovimiento() {
        return idMovimiento;
    }

    public Medicamento getMedicamento() {
        return medicamento;
    }

    public Sucursal getSucursalOrigen() {
        return sucursalOrigen;
    }

    public Sucursal getSucursalDestino() {
        return sucursalDestino;
    }

    public TipoMovimiento getTipoMovimiento() {
        return tipoMovimiento;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public Integer getStockAnteriorOrigen() {
        return stockAnteriorOrigen;
    }

    public Integer getStockPosteriorOrigen() {
        return stockPosteriorOrigen;
    }

    public Integer getStockAnteriorDestino() {
        return stockAnteriorDestino;
    }

    public Integer getStockPosteriorDestino() {
        return stockPosteriorDestino;
    }

    public String getMotivo() {
        return motivo;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public LocalDateTime getFechaMovimiento() {
        return fechaMovimiento;
    }

    // =====================================================
    // CU-15 - COSTO UNITARIO
    // =====================================================

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    // =====================================================
    // CU-15 - NÚMERO DE REFERENCIA
    // =====================================================

    public String getNumeroReferencia() {
        return numeroReferencia;
    }

    public void setNumeroReferencia(String numeroReferencia) {
        this.numeroReferencia = numeroReferencia;
    }

    // =====================================================
    // CU-15 - ESTADO
    // =====================================================

    public Boolean getEstado() {
        return estado;
    }

    public boolean estaActivo() {
        return Boolean.TRUE.equals(estado);
    }

    public void activar() {
        this.estado = true;
    }

    public void desactivar() {
        this.estado = false;
    }
}
