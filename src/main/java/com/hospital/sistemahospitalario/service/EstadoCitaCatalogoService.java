package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.EstadoCitaCatalogo;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CU-14 - SERVICE: CATÁLOGO DE ESTADOS DE CITA
 * =========================================================
 *
 * Define las operaciones administrativas para
 * mantener los estados de cita del hospital.
 *
 * REGLAS IMPORTANTES:
 *
 * - Se conservan los 12 estados de Cita.EstadoCita.
 * - No se permite crear códigos ajenos al enum.
 * - No se modifican las transiciones hospitalarias.
 * - Solo el Administrador puede realizar cambios.
 * - Las modificaciones deben registrarse en auditoría.
 *
 * =========================================================
 */
public interface EstadoCitaCatalogoService {

    // =====================================================
    // LISTAR ESTADOS
    // =====================================================

    List<EstadoCitaCatalogo> listarTodos();

    // =====================================================
    // BUSCAR POR IDENTIFICADOR
    // =====================================================

    Optional<EstadoCitaCatalogo> buscarPorId(
            Long idEstadoCita
    );

    // =====================================================
    // BUSCAR POR CÓDIGO
    // =====================================================

    Optional<EstadoCitaCatalogo> buscarPorCodigo(
            Cita.EstadoCita codigo
    );

    // =====================================================
    // INICIALIZAR LOS ESTADOS EXISTENTES
    // =====================================================
    //
    // Registra los 12 estados definidos en Cita.java
    // cuando todavía no existen en el catálogo.
    //
    // No modifica las citas almacenadas.
    // =====================================================

    void inicializarEstados();

    // =====================================================
    // ACTUALIZAR INFORMACIÓN ADMINISTRATIVA
    // =====================================================
    //
    // Permite editar el nombre visible y la descripción.
    //
    // El código interno permanece protegido.
    // =====================================================

    EstadoCitaCatalogo actualizarParaMantenimiento(
            Long idEstadoCita,
            String nombre,
            String descripcion,
            Long idAdministrador
    );
}