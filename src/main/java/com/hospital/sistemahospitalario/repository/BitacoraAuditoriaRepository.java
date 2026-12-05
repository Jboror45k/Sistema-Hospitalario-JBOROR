package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.BitacoraAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * =========================================================
 * REPOSITORY: BitacoraAuditoria
 * =========================================================
 *
 * Permite guardar y consultar los registros de auditoría
 * almacenados en la tabla "bitacora_auditoria".
 *
 * =========================================================
 */
@Repository
public interface BitacoraAuditoriaRepository
        extends JpaRepository<BitacoraAuditoria, Long> {
}