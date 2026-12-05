
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Medicamento;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * =========================================================
 * CU-14: SERVICE - MANTENIMIENTO DE MEDICAMENTOS
 * =========================================================
 *
 * Define las operaciones administrativas del catálogo.
 *
 * OPERACIONES:
 *
 * - Listar medicamentos con filtros y paginación.
 * - Buscar medicamentos por identificador.
 * - Crear medicamentos.
 * - Actualizar medicamentos.
 * - Activar medicamentos.
 * - Desactivar medicamentos mediante eliminación lógica.
 *
 * SEGURIDAD:
 *
 * - Validar Administrador desde PostgreSQL.
 * - Verificar usuario y sucursal activos.
 * - Registrar auditoría de las operaciones.
 *
 * COMPATIBILIDAD:
 *
 * - No modifica servicios existentes del CU-11.
 * - No elimina recetas ni despachos históricos.
 * - No modifica el stock real de InventarioFarmacia.
 * - Conserva los precios históricos de medicamentos.
 *
 * =========================================================
 */
public interface MedicamentoMantenimientoService {

    // =====================================================
    // LISTADO ADMINISTRATIVO
    // =====================================================

    Page<Medicamento> listar(
            String busqueda,
            Boolean estado,
            Pageable pageable
    );

    // =====================================================
    // BUSCAR POR IDENTIFICADOR
    // =====================================================

    Medicamento buscarPorId(
            Long idMedicamento
    );

    // =====================================================
    // CREAR MEDICAMENTO
    // =====================================================

    Medicamento crear(
            Medicamento medicamento,
            Long idAdministrador
    );

    // =====================================================
    // ACTUALIZAR MEDICAMENTO
    // =====================================================

    Medicamento actualizar(
            Long idMedicamento,
            Medicamento medicamento,
            Long idAdministrador
    );

    // =====================================================
    // DESACTIVAR MEDICAMENTO
    // =====================================================

    void desactivar(
            Long idMedicamento,
            Long idAdministrador
    );

    // =====================================================
    // REACTIVAR MEDICAMENTO
    // =====================================================

    void activar(
            Long idMedicamento,
            Long idAdministrador
    );
}
