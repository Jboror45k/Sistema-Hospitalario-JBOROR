
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Laboratorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CU-14 - SERVICE: MANTENIMIENTO DE LABORATORIOS
 * =========================================================
 *
 * Define las operaciones administrativas para el
 * catálogo de laboratorios del Sistema Hospitalario.
 *
 * IMPORTANTE:
 *
 * - No sustituye LaboratorioService del CU-09.
 * - No modifica órdenes ni resultados clínicos.
 * - Conserva la separación de responsabilidades.
 *
 * REGLAS:
 *
 * - Validar permisos del Administrador.
 * - Evitar nombres activos duplicados.
 * - Registrar auditoría.
 * - Utilizar eliminación lógica.
 *
 * =========================================================
 */
public interface LaboratorioMantenimientoService {

    // =====================================================
    // LISTAR ACTIVOS
    // =====================================================

    List<Laboratorio> listarActivos();

    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    Optional<Laboratorio> buscarPorId(
            Long idLaboratorio
    );

    // =====================================================
    // LISTADO CON FILTROS Y PAGINACIÓN
    // =====================================================

    Page<Laboratorio> buscarParaMantenimiento(
            String nombre,
            Boolean estado,
            Pageable pageable
    );

    // =====================================================
    // CREAR LABORATORIO
    // =====================================================

    Laboratorio crearParaMantenimiento(
            String nombre,
            String descripcion,
            Long idAdministrador
    );

    // =====================================================
    // ACTUALIZAR LABORATORIO
    // =====================================================

    Laboratorio actualizarParaMantenimiento(
            Long idLaboratorio,
            String nombre,
            String descripcion,
            Long idAdministrador
    );

    // =====================================================
    // DESACTIVAR LABORATORIO
    // =====================================================

    void desactivarParaMantenimiento(
            Long idLaboratorio,
            Long idAdministrador
    );

    // =====================================================
    // REACTIVAR LABORATORIO
    // =====================================================

    void reactivarParaMantenimiento(
            Long idLaboratorio,
            Long idAdministrador
    );
}
