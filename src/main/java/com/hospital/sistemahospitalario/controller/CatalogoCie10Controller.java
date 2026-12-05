package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.CatalogoCie10;
import com.hospital.sistemahospitalario.service.CatalogoCie10Service;
import com.hospital.sistemahospitalario.service.MedicoService;

import jakarta.servlet.http.HttpSession;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * =========================================================
 * CONTROLLER: Catálogo CIE-10
 * =========================================================
 *
 * CU-08
 *
 * Endpoint utilizado por el formulario de consulta
 * para realizar autocompletado CIE-10.
 *
 * =========================================================
 */
@RestController
public class CatalogoCie10Controller {

    private final CatalogoCie10Service
            catalogoCie10Service;

    private final MedicoService
            medicoService;

    public CatalogoCie10Controller(
            CatalogoCie10Service catalogoCie10Service,
            MedicoService medicoService
    ) {

        this.catalogoCie10Service =
                catalogoCie10Service;

        this.medicoService =
                medicoService;
    }

    // =====================================================
    // AUTOCOMPLETADO
    // =====================================================

    @GetMapping("/medico/cie10/buscar")
    public List<Cie10Respuesta> buscar(
            @RequestParam(
                    name = "q",
                    required = false
            )
            String texto,

            HttpSession session
    ) {

        // =================================================
        // VALIDAR SESIÓN
        // =================================================

        Long idMedico =
                obtenerIdSesion(
                        session,
                        "idUsuario"
                );

        Long idSucursal =
                obtenerIdSesion(
                        session,
                        "idSucursalUsuario"
                );

        // =================================================
        // VALIDAR QUE REALMENTE SEA MÉDICO
        // =================================================

        medicoService
                .validarMedicoAutenticado(
                        idMedico,
                        idSucursal
                );

        // =================================================
        // BUSCAR
        // =================================================

        return catalogoCie10Service
                .buscar(
                        texto
                )
                .stream()
                .map(
                        cie10 ->
                                new Cie10Respuesta(
                                        cie10.getCodigo(),
                                        cie10.getDescripcion()
                                )
                )
                .toList();
    }

    // =====================================================
    // SESIÓN
    // =====================================================

    private Long obtenerIdSesion(
            HttpSession session,
            String atributo
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "La sesión ha expirado."
            );
        }

        Object valor =
                session.getAttribute(
                        atributo
                );

        if (!(valor instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "La sesión ha expirado o no es válida."
            );
        }

        return numero.longValue();
    }

    // =====================================================
    // DTO JSON
    // =====================================================

    public record Cie10Respuesta(
            String codigo,
            String descripcion
    ) {
    }
}