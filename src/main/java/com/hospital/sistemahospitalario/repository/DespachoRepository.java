package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Despacho;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: DespachoRepository
 * =========================================================
 *
 * CU-11 - Despacho de Medicamentos
 *
 * Permite:
 *
 * - Buscar despacho por ID.
 * - Buscar despacho por receta.
 * - Verificar si una receta ya fue despachada.
 * - Listar despachos por sucursal.
 * - Listar despachos por farmacéutico.
 *
 * =========================================================
 */
public interface DespachoRepository
        extends JpaRepository<Despacho, Long> {


    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "recetaMedica",
                    "farmaceutico",
                    "sucursal"
            }
    )
    Optional<Despacho>
    findByIdDespacho(
            Long idDespacho
    );


    // =====================================================
    // BUSCAR POR RECETA
    // =====================================================
    //
    // Permite impedir que la misma receta genere
    // más de un despacho definitivo.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "recetaMedica",
                    "farmaceutico",
                    "sucursal"
            }
    )
    Optional<Despacho>
    findByRecetaMedicaIdRecetaMedica(
            Long idRecetaMedica
    );


    // =====================================================
    // EXISTE DESPACHO PARA RECETA
    // =====================================================

    boolean
    existsByRecetaMedicaIdRecetaMedica(
            Long idRecetaMedica
    );


    // =====================================================
    // LISTAR POR SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "recetaMedica",
                    "farmaceutico",
                    "sucursal"
            }
    )
    List<Despacho>
    findBySucursalIdSucursalOrderByFechaHoraDespachoDesc(
            Long idSucursal
    );


    // =====================================================
    // LISTAR POR FARMACÉUTICO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "recetaMedica",
                    "farmaceutico",
                    "sucursal"
            }
    )
    List<Despacho>
    findByFarmaceuticoIdUsuarioOrderByFechaHoraDespachoDesc(
            Long idFarmaceutico
    );


    // =====================================================
    // LISTAR POR SUCURSAL Y ESTADO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "recetaMedica",
                    "farmaceutico",
                    "sucursal"
            }
    )
    List<Despacho>
    findBySucursalIdSucursalAndEstadoOrderByFechaHoraDespachoDesc(
            Long idSucursal,
            Despacho.EstadoDespacho estado
    );
}