package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.InventarioFarmacia;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: InventarioFarmaciaRepository
 * =========================================================
 *
 * Maneja el inventario de medicamentos por sucursal.
 *
 * Permite:
 *
 * - Buscar inventario por medicamento y sucursal.
 * - Listar inventario activo de una sucursal.
 * - Validar duplicados medicamento + sucursal.
 *
 * =========================================================
 */
@Repository
public interface InventarioFarmaciaRepository
        extends JpaRepository<InventarioFarmacia, Long> {

    // =====================================================
    // BUSCAR INVENTARIO DE UN MEDICAMENTO EN UNA SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medicamento",
                    "sucursal"
            }
    )
    Optional<InventarioFarmacia>
    findByMedicamentoIdMedicamentoAndSucursalIdSucursal(
            Long idMedicamento,
            Long idSucursal
    );

    // =====================================================
    // BUSCAR INVENTARIO ACTIVO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medicamento",
                    "sucursal"
            }
    )
    Optional<InventarioFarmacia>
    findByMedicamentoIdMedicamentoAndSucursalIdSucursalAndEstadoTrue(
            Long idMedicamento,
            Long idSucursal
    );

    // =====================================================
    // LISTAR INVENTARIO ACTIVO DE UNA SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medicamento",
                    "sucursal"
            }
    )
    List<InventarioFarmacia>
    findBySucursalIdSucursalAndEstadoTrueOrderByMedicamentoNombreMedicamentoAsc(
            Long idSucursal
    );

    // =====================================================
    // VALIDAR DUPLICADO
    // =====================================================

    boolean
    existsByMedicamentoIdMedicamentoAndSucursalIdSucursal(
            Long idMedicamento,
            Long idSucursal
    );


    // =====================================================
    // CU-14 - INVENTARIO CON FILTROS Y PAGINACIÓN
    // =====================================================

    @EntityGraph(attributePaths = {
            "medicamento",
            "sucursal"
    })
    @Query("""
            SELECT i
            FROM InventarioFarmacia i
            WHERE (
                :idSucursal IS NULL
                OR i.sucursal.idSucursal = :idSucursal
            )
            AND (
                :busqueda = ''
                OR LOWER(i.medicamento.nombreMedicamento)
                   LIKE CONCAT('%', :busqueda, '%')
            )
            AND (
                :filtrarEstado = false
                OR i.estado = :estado
            )
            """)
    Page<InventarioFarmacia> buscarParaMantenimiento(
            @Param("idSucursal") Long idSucursal,
            @Param("busqueda") String busqueda,
            @Param("estado") Boolean estado,
            @Param("filtrarEstado") boolean filtrarEstado,
            Pageable pageable
    );

    // =====================================================
    // CU-14 - ALERTAS DE STOCK MÍNIMO
    // =====================================================

    @EntityGraph(attributePaths = {
            "medicamento",
            "sucursal"
    })
    @Query("""
            SELECT i
            FROM InventarioFarmacia i
            WHERE i.estado = true
              AND i.medicamento.estado = true
              AND i.sucursal.estado = true
              AND i.stockActual <= i.stockMinimo
              AND (
                  :idSucursal IS NULL
                  OR i.sucursal.idSucursal = :idSucursal
              )
            ORDER BY i.sucursal.nombreSucursal ASC,
                     i.medicamento.nombreMedicamento ASC
            """)
    List<InventarioFarmacia> buscarStockBajo(
            @Param("idSucursal") Long idSucursal
    );


}