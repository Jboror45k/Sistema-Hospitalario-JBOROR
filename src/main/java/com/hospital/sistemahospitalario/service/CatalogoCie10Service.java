package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.CatalogoCie10;
import com.hospital.sistemahospitalario.repository.CatalogoCie10Repository;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * =========================================================
 * SERVICE: Catálogo CIE-10
 * =========================================================
 *
 * CU-08
 *
 * Permite:
 *
 * - Buscar códigos CIE-10 activos.
 * - Buscar por código.
 * - Buscar por descripción.
 * - Limitar resultados para autocompletado.
 * - Validar que un código seleccionado exista realmente.
 *
 * =========================================================
 */
@Service
public class CatalogoCie10Service {

    private static final int MAX_RESULTADOS = 10;

    private final CatalogoCie10Repository
            catalogoCie10Repository;

    public CatalogoCie10Service(
            CatalogoCie10Repository catalogoCie10Repository
    ) {

        this.catalogoCie10Repository =
                catalogoCie10Repository;
    }

    // =====================================================
    // AUTOCOMPLETADO
    // =====================================================

    @Transactional(readOnly = true)
    public List<CatalogoCie10> buscar(
            String texto
    ) {

        if (texto == null
                || texto.isBlank()) {

            return List.of();
        }

        String termino =
                texto.trim();

        /*
         * Evitamos consultas innecesarias con textos
         * exageradamente grandes.
         */
        if (termino.length() > 100) {

            termino =
                    termino.substring(
                            0,
                            100
                    );
        }

        return catalogoCie10Repository
                .buscarActivos(
                        termino,
                        PageRequest.of(
                                0,
                                MAX_RESULTADOS
                        )
                );
    }

    // =====================================================
    // VALIDAR CÓDIGO
    //
    // CIE-10 es opcional.
    //
    // Pero si el médico escribe uno, debe existir
    // en el catálogo activo.
    // =====================================================

    @Transactional(readOnly = true)
    public String validarCodigoOpcional(
            String codigo
    ) {

        if (codigo == null
                || codigo.isBlank()) {

            return null;
        }

        String codigoLimpio =
                codigo.trim()
                        .toUpperCase(
                                Locale.ROOT
                        );

        if (codigoLimpio.length() > 20) {

            throw new IllegalStateException(
                    "El código CIE-10 no es válido."
            );
        }

        CatalogoCie10 cie10 =
                catalogoCie10Repository
                        .findByCodigoIgnoreCaseAndActivoTrue(
                                codigoLimpio
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El código CIE-10 ingresado "
                                                        + "no existe o está inactivo."
                                        )
                        );

        return cie10.getCodigo();
    }
}