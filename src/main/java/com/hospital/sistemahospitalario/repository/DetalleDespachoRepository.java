package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.DetalleDespacho;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * =========================================================
 * REPOSITORY: DetalleDespachoRepository
 * =========================================================
 *
 * CU-11 - Despacho de Medicamentos
 *
 * Permite:
 *
 * - Listar los medicamentos de un despacho.
 * - Consultar los detalles por receta original.
 * - Verificar trazabilidad entre receta y despacho.
 *
 * =========================================================
 */
public interface DetalleDespachoRepository
        extends JpaRepository<DetalleDespacho, Long> {


    // =====================================================
    // LISTAR DETALLES DE UN DESPACHO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "despacho",
                    "detalleRecetaMedica",
                    "medicamento"
            }
    )
    List<DetalleDespacho>
    findByDespachoIdDespachoOrderByIdDetalleDespachoAsc(
            Long idDespacho
    );


    // =====================================================
    // LISTAR POR DETALLE DE RECETA
    // =====================================================
    //
    // Sirve para mantener trazabilidad entre lo prescrito
    // y lo realmente entregado.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "despacho",
                    "detalleRecetaMedica",
                    "medicamento"
            }
    )
    List<DetalleDespacho>
    findByDetalleRecetaMedicaIdDetalleRecetaMedicaOrderByIdDetalleDespachoAsc(
            Long idDetalleRecetaMedica
    );


    // =====================================================
    // EXISTE DETALLE PARA PRESCRIPCIÓN
    // =====================================================

    boolean
    existsByDetalleRecetaMedicaIdDetalleRecetaMedica(
            Long idDetalleRecetaMedica
    );
}