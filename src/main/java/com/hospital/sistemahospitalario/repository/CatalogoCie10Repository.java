package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.CatalogoCie10;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: Catálogo CIE-10
 * =========================================================
 *
 * CU-08
 *
 * Permite:
 * - Buscar códigos activos.
 * - Buscar un código exacto.
 * - Realizar autocompletado por código o descripción.
 *
 * =========================================================
 */
@Repository
public interface CatalogoCie10Repository
        extends JpaRepository<CatalogoCie10, Long> {

    // =====================================================
    // BUSCAR CÓDIGO EXACTO
    // =====================================================

    Optional<CatalogoCie10>
    findByCodigoIgnoreCaseAndActivoTrue(
            String codigo
    );

    // =====================================================
    // AUTOCOMPLETADO
    // =====================================================

    @Query("""
            SELECT c
            FROM CatalogoCie10 c
            WHERE c.activo = true
              AND (
                    UPPER(c.codigo)
                        LIKE CONCAT(UPPER(:texto), '%')
                    OR
                    UPPER(c.descripcion)
                        LIKE CONCAT('%', UPPER(:texto), '%')
              )
            ORDER BY c.codigo ASC
            """)
    List<CatalogoCie10> buscarActivos(
            @Param("texto") String texto,
            Pageable pageable
    );
}