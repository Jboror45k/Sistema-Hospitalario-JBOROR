package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: DetalleOrdenLaboratorio
 * =========================================================
 *
 * CU-08 / CU-09
 *
 * Permite:
 *
 * - Listar los exámenes de una orden.
 * - Buscar un detalle individual.
 * - Validar que un examen no se repita.
 * - Restringir el acceso por sucursal.
 * - Contar los exámenes de una orden.
 *
 * =========================================================
 */
public interface DetalleOrdenLaboratorioRepository
        extends JpaRepository<DetalleOrdenLaboratorio, Long> {

    // =====================================================
    // LISTAR DETALLES DE UNA ORDEN
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "ordenLaboratorio",
                    "examenLaboratorio"
            }
    )
    List<DetalleOrdenLaboratorio>
    findByOrdenLaboratorioIdOrdenLaboratorioOrderByNombreExamenAsc(
            Long idOrdenLaboratorio
    );

    // =====================================================
    // BUSCAR DETALLE POR ID
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "ordenLaboratorio",
                    "examenLaboratorio"
            }
    )
    Optional<DetalleOrdenLaboratorio>
    findByIdDetalleOrdenLaboratorio(
            Long idDetalleOrdenLaboratorio
    );

    // =====================================================
    // CU-09
    // DETALLE SEGURO POR SUCURSAL
    //
    // Impide que un laboratorista pueda modificar
    // resultados pertenecientes a otra sucursal.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "ordenLaboratorio",
                    "examenLaboratorio"
            }
    )
    Optional<DetalleOrdenLaboratorio>
    findByIdDetalleOrdenLaboratorioAndOrdenLaboratorioCitaSucursalIdSucursal(
            Long idDetalleOrdenLaboratorio,
            Long idSucursal
    );

    // =====================================================
    // CU-09
    // DETALLE SEGURO POR ORDEN + SUCURSAL
    //
    // Además de validar la sucursal, comprueba que
    // realmente pertenece a la orden que se está trabajando.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "ordenLaboratorio",
                    "examenLaboratorio"
            }
    )
    Optional<DetalleOrdenLaboratorio>
    findByIdDetalleOrdenLaboratorioAndOrdenLaboratorioIdOrdenLaboratorioAndOrdenLaboratorioCitaSucursalIdSucursal(
            Long idDetalleOrdenLaboratorio,
            Long idOrdenLaboratorio,
            Long idSucursal
    );

    // =====================================================
    // EVITAR EXAMEN DUPLICADO EN UNA ORDEN
    // =====================================================

    boolean existsByOrdenLaboratorioIdOrdenLaboratorioAndExamenLaboratorioIdExamenLaboratorio(
            Long idOrdenLaboratorio,
            Long idExamenLaboratorio
    );

    // =====================================================
    // CONTAR EXÁMENES DE UNA ORDEN
    //
    // CU-09 utilizará este conteo para comprobar si
    // todos los resultados fueron publicados.
    // =====================================================

    long countByOrdenLaboratorioIdOrdenLaboratorio(
            Long idOrdenLaboratorio
    );

    // =====================================================
    // ELIMINAR DETALLES DE UNA ORDEN
    //
    // Se conserva para compatibilidad con operaciones
    // administrativas existentes.
    // =====================================================

    void deleteByOrdenLaboratorioIdOrdenLaboratorio(
            Long idOrdenLaboratorio
    );
}