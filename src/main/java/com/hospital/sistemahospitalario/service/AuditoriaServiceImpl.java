package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.BitacoraAuditoria;
import com.hospital.sistemahospitalario.repository.BitacoraAuditoriaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Auditoria
 * =========================================================
 *
 * Registra las acciones importantes realizadas dentro
 * del Sistema Hospitalario.
 *
 * La auditoría participa en la misma transacción de la
 * operación principal cuando existe una.
 *
 * Esto permite que:
 *
 * - Si la operación principal termina correctamente,
 *   la auditoría también se confirme.
 *
 * - Si la operación principal falla y realiza rollback,
 *   la auditoría también se revierta.
 *
 * Si registrar() se invoca sin una transacción previa,
 * Spring crea una transacción nueva de forma normal.
 *
 * =========================================================
 */
@Service
public class AuditoriaServiceImpl
        implements AuditoriaService {

    // =====================================================
    // REPOSITORY
    // =====================================================

    private final BitacoraAuditoriaRepository
            bitacoraAuditoriaRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public AuditoriaServiceImpl(
            BitacoraAuditoriaRepository bitacoraAuditoriaRepository
    ) {

        this.bitacoraAuditoriaRepository =
                bitacoraAuditoriaRepository;
    }

    // =====================================================
    // REGISTRAR AUDITORÍA
    // =====================================================

    @Override
    @Transactional
    public void registrar(
            Long idUsuario,
            String nombreUsuario,
            String rol,
            Long idSucursal,
            String nombreSucursal,
            String modulo,
            String accion,
            String entidad,
            Long idEntidad,
            String descripcion
    ) {

        // =================================================
        // CREAR REGISTRO
        // =================================================

        BitacoraAuditoria registro =
                new BitacoraAuditoria();

        // =================================================
        // USUARIO
        // =================================================

        registro.setIdUsuario(
                idUsuario
        );

        registro.setNombreUsuario(
                nombreUsuario
        );

        registro.setRol(
                rol
        );

        // =================================================
        // SUCURSAL
        // =================================================

        registro.setIdSucursal(
                idSucursal
        );

        registro.setNombreSucursal(
                nombreSucursal
        );

        // =================================================
        // OPERACIÓN
        // =================================================

        registro.setModulo(
                modulo
        );

        registro.setAccion(
                accion
        );

        registro.setEntidad(
                entidad
        );

        registro.setIdEntidad(
                idEntidad
        );

        registro.setDescripcion(
                descripcion
        );

        // =================================================
        // GUARDAR
        //
        // Al utilizar @Transactional sin REQUIRES_NEW:
        //
        // - Si existe una transacción, se une a ella.
        // - Si no existe, Spring crea una.
        // =================================================

        bitacoraAuditoriaRepository.save(
                registro
        );
    }
}