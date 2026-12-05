package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.DetalleRecetaMedica;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * =========================================================
 * REPOSITORY: DetalleRecetaMedicaRepository
 * =========================================================
 *
 * CU-08 - FA04
 * CU-11 - Despacho de Medicamentos
 *
 * Maneja los medicamentos incluidos dentro
 * de una receta médica.
 *
 * Para CU-11 también recupera el medicamento
 * asociado al catálogo.
 *
 * IMPORTANTE:
 *
 * Farmacia solo consulta estos detalles.
 * No debe modificar la receta médica original.
 *
 * =========================================================
 */
@Repository
public interface DetalleRecetaMedicaRepository
        extends JpaRepository<DetalleRecetaMedica, Long> {


    // =====================================================
    // LISTAR MEDICAMENTOS DE UNA RECETA
    // =====================================================
    //
    // Se carga:
    //
    // - recetaMedica
    // - medicamentoCatalogo
    //
    // Esto permite que CU-11 consulte directamente
    // el medicamento registrado en el catálogo sin
    // depender únicamente del texto histórico.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "recetaMedica",
                    "medicamentoCatalogo"
            }
    )
    List<DetalleRecetaMedica>
    findByRecetaMedicaIdRecetaMedicaOrderByIdDetalleRecetaMedicaAsc(
            Long idRecetaMedica
    );


    // =====================================================
    // CONTAR MEDICAMENTOS
    // =====================================================

    long countByRecetaMedicaIdRecetaMedica(
            Long idRecetaMedica
    );


    // =====================================================
    // ELIMINAR DETALLES
    // =====================================================
    //
    // Se mantiene porque puede ser utilizado por CU-08.
    //
    // CU-11 NO utilizará este método.
    // Farmacia nunca debe eliminar los medicamentos
    // de una receta médica ya emitida.
    //
    // =====================================================

    void deleteByRecetaMedicaIdRecetaMedica(
            Long idRecetaMedica
    );
}