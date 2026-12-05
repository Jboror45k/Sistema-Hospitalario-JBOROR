package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico;
import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico.TipoDocumentoClinico;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: FirmaDocumentoClinico
 * =========================================================
 *
 * CU-08 - RNF-031
 *
 * Permite:
 *
 * - Buscar la firma de un documento clínico.
 * - Evitar firmas duplicadas.
 * - Consultar firmas realizadas por un médico.
 *
 * =========================================================
 */
@Repository
public interface FirmaDocumentoClinicoRepository
        extends JpaRepository<
        FirmaDocumentoClinico,
        Long
        > {

    // =====================================================
    // BUSCAR FIRMA POR DOCUMENTO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medico",
                    "medico.rol",
                    "medico.sucursal"
            }
    )
    Optional<FirmaDocumentoClinico>
    findByTipoDocumentoAndIdDocumento(
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento
    );

    // =====================================================
    // COMPROBAR SI YA EXISTE FIRMA
    // =====================================================

    boolean existsByTipoDocumentoAndIdDocumento(
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento
    );

    // =====================================================
    // FIRMA SEGURA:
    // DOCUMENTO + MÉDICO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medico",
                    "medico.rol",
                    "medico.sucursal"
            }
    )
    Optional<FirmaDocumentoClinico>
    findByTipoDocumentoAndIdDocumentoAndMedicoIdUsuario(
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento,
            Long idMedico
    );

    // =====================================================
    // HISTORIAL DE FIRMAS DEL MÉDICO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medico"
            }
    )
    List<FirmaDocumentoClinico>
    findByMedicoIdUsuarioOrderByFechaHoraFirmaDesc(
            Long idMedico
    );
}