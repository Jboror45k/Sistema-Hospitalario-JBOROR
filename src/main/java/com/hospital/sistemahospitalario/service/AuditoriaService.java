package com.hospital.sistemahospitalario.service;

/**
 * =========================================================
 * SERVICE: Auditoria
 * =========================================================
 *
 * Define las operaciones disponibles para registrar
 * acciones dentro de la bitácora general del sistema.
 *
 * =========================================================
 */
public interface AuditoriaService {

    /**
     * Registra una acción en la bitácora.
     *
     * @param idUsuario       usuario que realizó la acción
     * @param nombreUsuario   nombre de usuario
     * @param rol             rol del usuario
     * @param idSucursal      sucursal asociada
     * @param nombreSucursal  nombre de la sucursal
     * @param modulo          módulo donde ocurrió
     * @param accion          acción realizada
     * @param entidad         entidad afectada
     * @param idEntidad       id del registro afectado
     * @param descripcion     descripción de la acción
     */
    void registrar(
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
    );
}