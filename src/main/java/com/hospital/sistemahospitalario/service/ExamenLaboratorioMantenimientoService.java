
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.ExamenLaboratorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

/**
 * =========================================================
 * CU-14 - SERVICE: MANTENIMIENTO DE EXÁMENES
 * =========================================================
 *
 * Sistema Hospitalario Jboror.
 *
 * Permite administrar el catálogo de exámenes
 * de laboratorio sin modificar las operaciones
 * existentes de los CU-08, CU-09 y CU-10.
 *
 * Responsabilidades:
 *
 * - Listar exámenes con filtros y paginación.
 * - Consultar un examen existente.
 * - Registrar nuevos exámenes.
 * - Actualizar exámenes existentes.
 * - Activar y desactivar registros.
 * - Validar nombres y códigos duplicados.
 * - Validar el laboratorio asociado.
 * - Registrar auditoría de mantenimiento.
 *
 * La implementación aplicará las reglas
 * de negocio correspondientes al CU-14.
 *
 * =========================================================
 */
public interface ExamenLaboratorioMantenimientoService {

    // =====================================================
    // LISTAR CON FILTROS Y PAGINACIÓN
    // =====================================================

    Page<ExamenLaboratorio> listar(
            String texto,
            Boolean activo,
            Pageable pageable
    );

    // =====================================================
    // CONSULTAR POR ID
    // =====================================================

    ExamenLaboratorio buscarPorId(
            Long idExamenLaboratorio
    );

    // =====================================================
    // CREAR EXAMEN
    // =====================================================

    ExamenLaboratorio crear(
            String codigo,
            String nombre,
            String descripcion,
            BigDecimal precio,
            String unidadMedida,
            String rangoReferencia,
            Long idLaboratorio,
            Long idUsuario
    );

    // =====================================================
    // ACTUALIZAR EXAMEN
    // =====================================================

    ExamenLaboratorio actualizar(
            Long idExamenLaboratorio,
            String codigo,
            String nombre,
            String descripcion,
            BigDecimal precio,
            String unidadMedida,
            String rangoReferencia,
            Long idLaboratorio,
            Long idUsuario
    );

    // =====================================================
    // ACTIVAR EXAMEN
    // =====================================================

    void activar(
            Long idExamenLaboratorio,
            Long idUsuario
    );

    // =====================================================
    // DESACTIVAR EXAMEN (ELIMINACIÓN LÓGICA)
    // =====================================================

    void desactivar(
            Long idExamenLaboratorio,
            Long idUsuario
    );
}
