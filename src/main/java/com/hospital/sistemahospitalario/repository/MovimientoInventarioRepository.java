
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.MovimientoInventario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: MovimientoInventarioRepository
 * =========================================================
 *
 * CU-14 - Inventario de Medicamentos.
 * CU-15 - Bitácora de Movimientos de Inventario.
 *
 * Permite consultar:
 *
 * - Historial de movimientos.
 * - Movimientos por medicamento.
 * - Movimientos por sucursal.
 * - Transferencias entre sucursales.
 * - Resumen mensual de movimientos.
 * - Filtros avanzados del CU-15.
 * - Detalle de un movimiento.
 *
 * Los movimientos se registran desde el servicio
 * dentro de una transacción.
 *
 * =========================================================
 */
@Repository
public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Long> {

    // =====================================================
    // CU-14 - HISTORIAL ORIGINAL
    // =====================================================
    // Se conserva para no afectar las consultas existentes.
    // =====================================================

    @EntityGraph(attributePaths = {
            "medicamento",
            "sucursalOrigen",
            "sucursalDestino",
            "usuario"
    })
    @Query("""
            SELECT m
            FROM MovimientoInventario m
            WHERE (
                :filtrarSucursal = false
                OR m.sucursalOrigen.idSucursal = :idSucursal
                OR m.sucursalDestino.idSucursal = :idSucursal
            )
            AND (
                :filtrarMedicamento = false
                OR m.medicamento.idMedicamento = :idMedicamento
            )
            AND (
                :filtrarTipo = false
                OR m.tipoMovimiento = :tipo
            )
            AND m.fechaMovimiento >= :fechaInicio
            AND m.fechaMovimiento < :fechaFin
            """)
    Page<MovimientoInventario> buscarMovimientos(
            @Param("idSucursal") Long idSucursal,
            @Param("filtrarSucursal") boolean filtrarSucursal,
            @Param("idMedicamento") Long idMedicamento,
            @Param("filtrarMedicamento") boolean filtrarMedicamento,
            @Param("tipo") MovimientoInventario.TipoMovimiento tipo,
            @Param("filtrarTipo") boolean filtrarTipo,
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin,
            Pageable pageable
    );

    // =====================================================
    // CU-14 - MOVIMIENTOS DE UN MEDICAMENTO
    // =====================================================

    @EntityGraph(attributePaths = {
            "medicamento",
            "sucursalOrigen",
            "sucursalDestino",
            "usuario"
    })
    List<MovimientoInventario>
    findByMedicamentoIdMedicamentoOrderByFechaMovimientoDesc(
            Long idMedicamento
    );

    // =====================================================
    // CU-14 - RESUMEN MENSUAL POR TIPO
    // =====================================================

    @Query("""
            SELECT m.tipoMovimiento, COUNT(m), SUM(m.cantidad)
            FROM MovimientoInventario m
            WHERE m.fechaMovimiento >= :inicio
              AND m.fechaMovimiento < :fin
              AND (
                  :filtrarSucursal = false
                  OR m.sucursalOrigen.idSucursal = :idSucursal
                  OR m.sucursalDestino.idSucursal = :idSucursal
              )
            GROUP BY m.tipoMovimiento
            """)
    List<Object[]> obtenerResumenMensual(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin,
            @Param("idSucursal") Long idSucursal,
            @Param("filtrarSucursal") boolean filtrarSucursal
    );

    // =====================================================
    // CU-15 - HISTORIAL CON FILTROS AVANZADOS
    // =====================================================
    // Permite filtrar por:
    // - Sucursal
    // - Medicamento
    // - Tipo
    // - Referencia
    // - Usuario
    // - Estado
    // - Rango de fechas
    //
    // Se mantienen indicadores booleanos para evitar
    // problemas con parámetros NULL en PostgreSQL.
    // =====================================================

    @EntityGraph(attributePaths = {
            "medicamento",
            "sucursalOrigen",
            "sucursalDestino",
            "usuario"
    })
    @Query("""
            SELECT m
            FROM MovimientoInventario m
            WHERE (
                :filtrarSucursal = false
                OR m.sucursalOrigen.idSucursal = :idSucursal
                OR m.sucursalDestino.idSucursal = :idSucursal
            )
            AND (
                :filtrarMedicamento = false
                OR m.medicamento.idMedicamento = :idMedicamento
            )
            AND (
                :filtrarTipo = false
                OR m.tipoMovimiento = :tipo
            )
            AND (
                :filtrarReferencia = false
                OR LOWER(COALESCE(m.numeroReferencia, ''))
                   LIKE CONCAT('%', :referencia, '%')
            )
            AND (
                :filtrarUsuario = false
                OR m.usuario.idUsuario = :idUsuario
            )
            AND (
                :filtrarEstado = false
                OR m.estado = :estado
            )
            AND m.fechaMovimiento >= :fechaInicio
            AND m.fechaMovimiento < :fechaFin
            """)
    Page<MovimientoInventario> buscarBitacoraCu15(
            @Param("idSucursal") Long idSucursal,
            @Param("filtrarSucursal") boolean filtrarSucursal,
            @Param("idMedicamento") Long idMedicamento,
            @Param("filtrarMedicamento") boolean filtrarMedicamento,
            @Param("tipo") MovimientoInventario.TipoMovimiento tipo,
            @Param("filtrarTipo") boolean filtrarTipo,
            @Param("referencia") String referencia,
            @Param("filtrarReferencia") boolean filtrarReferencia,
            @Param("idUsuario") Long idUsuario,
            @Param("filtrarUsuario") boolean filtrarUsuario,
            @Param("estado") Boolean estado,
            @Param("filtrarEstado") boolean filtrarEstado,
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin,
            Pageable pageable
    );

    // =====================================================
    // CU-15 - DETALLE DE MOVIMIENTO
    // =====================================================

    @EntityGraph(attributePaths = {
            "medicamento",
            "sucursalOrigen",
            "sucursalDestino",
            "usuario"
    })
    Optional<MovimientoInventario> findByIdMovimiento(
            Long idMovimiento
    );

    // =====================================================
    // CU-15 - DETALLE POR MOVIMIENTO Y SUCURSAL
    // =====================================================
    // Evita consultar movimientos de otra sucursal
    // cuando el acceso está limitado por sede.
    // =====================================================

    @EntityGraph(attributePaths = {
            "medicamento",
            "sucursalOrigen",
            "sucursalDestino",
            "usuario"
    })
    @Query("""
            SELECT m
            FROM MovimientoInventario m
            WHERE m.idMovimiento = :idMovimiento
              AND (
                  m.sucursalOrigen.idSucursal = :idSucursal
                  OR m.sucursalDestino.idSucursal = :idSucursal
              )
            """)
    Optional<MovimientoInventario> buscarDetallePorSucursal(
            @Param("idMovimiento") Long idMovimiento,
            @Param("idSucursal") Long idSucursal
    );
}
