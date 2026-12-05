package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.RecetaMedica;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: RecetaMedicaRepository
 * =========================================================
 *
 * CU-08 - FA04
 * CU-11 - Despacho de Medicamentos
 *
 * Permite consultar recetas médicas generadas
 * desde una consulta finalizada.
 *
 * También incorpora consultas seguras para Farmacia.
 *
 * IMPORTANTE:
 *
 * El Repository se encarga principalmente de recuperar
 * información desde PostgreSQL.
 *
 * Las reglas de negocio como:
 *
 * - Vigencia máxima de 7 días.
 * - Receta ya despachada.
 * - Medicamentos válidos.
 * - Inventario.
 *
 * se validan en DespachoMedicamentoService.
 *
 * Para CU-11 sí podemos limitar desde la consulta
 * determinados criterios seguros como:
 *
 * - sucursal;
 * - estado de la receta.
 *
 * =========================================================
 */
@Repository
public interface RecetaMedicaRepository
        extends JpaRepository<RecetaMedica, Long> {


    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "cita.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<RecetaMedica>
    findByIdRecetaMedica(
            Long idRecetaMedica
    );


    // =====================================================
    // BUSCAR POR NÚMERO DE RECETA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<RecetaMedica>
    findByNumeroReceta(
            String numeroReceta
    );


    // =====================================================
    // LISTAR RECETAS DE UNA CITA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    List<RecetaMedica>
    findByCitaIdCitaOrderByFechaHoraCreacionDesc(
            Long idCita
    );


    // =====================================================
    // CU-08
    // SEGURIDAD DEL MÉDICO
    // =====================================================
    //
    // Solo permite recuperar una receta si pertenece:
    //
    // - al médico autenticado;
    // - a la sucursal autenticada.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "cita.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<RecetaMedica>
    findByIdRecetaMedicaAndMedicoIdUsuarioAndCitaSucursalIdSucursal(
            Long idRecetaMedica,
            Long idMedico,
            Long idSucursal
    );


    // =====================================================
    // CU-11
    // BUSCAR RECETA POR ID + SUCURSAL
    // =====================================================
    //
    // Farmacia no debe poder consultar una receta
    // perteneciente a otra sucursal.
    //
    // La sucursal NO se confía desde HTML.
    //
    // El Service obtiene la sucursal real del
    // farmacéutico autenticado.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "cita.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<RecetaMedica>
    findByIdRecetaMedicaAndCitaSucursalIdSucursal(
            Long idRecetaMedica,
            Long idSucursal
    );


    // =====================================================
    // CU-11
    // BUSCAR POR CONSULTA + SUCURSAL
    // =====================================================
    //
    // Este método se conserva por compatibilidad.
    //
    // Puede devolver recetas en distintos estados.
    //
    // Para el flujo normal de Farmacia utilizaremos
    // el método que además filtra por estado.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "cita.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    List<RecetaMedica>
    findByConsultaMedicaIdConsultaMedicaAndCitaSucursalIdSucursalOrderByFechaHoraCreacionDesc(
            Long idConsultaMedica,
            Long idSucursal
    );


    // =====================================================
    // CU-11
    // BUSCAR POR CONSULTA + SUCURSAL + ESTADO
    // =====================================================
    //
    // Este es el método que utilizará Farmacia.
    //
    // Permite consultar únicamente recetas que tengan
    // el estado solicitado.
    //
    // Para despacho utilizaremos:
    //
    // EstadoReceta.PENDIENTE
    //
    // De esta manera una receta:
    //
    // - SURTIDA;
    // - CANCELADA;
    //
    // no aparecerá como disponible para despacho.
    //
    // La vigencia de 7 días se valida posteriormente
    // en DespachoMedicamentoService.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "cita.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    List<RecetaMedica>
    findByConsultaMedicaIdConsultaMedicaAndCitaSucursalIdSucursalAndEstadoOrderByFechaHoraCreacionDesc(
            Long idConsultaMedica,
            Long idSucursal,
            RecetaMedica.EstadoReceta estado
    );


    // =====================================================
    // CU-11
    // BUSCAR NÚMERO DE RECETA + SUCURSAL
    // =====================================================
    //
    // Permite buscar mediante el número visible:
    //
    // RX-20260927-8EE2C224
    //
    // La receta debe pertenecer a la misma sucursal
    // del farmacéutico autenticado.
    //
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "cita.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<RecetaMedica>
    findByNumeroRecetaAndCitaSucursalIdSucursal(
            String numeroReceta,
            Long idSucursal
    );


    // =====================================================
    // NÚMERO DUPLICADO
    // =====================================================

    boolean existsByNumeroReceta(
            String numeroReceta
    );
    // =====================================================
// CU-11
// LISTAR RECETAS POR SUCURSAL
// PARA FILTROS DE FARMACIA
// =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "consultaMedica",
                    "medico"
            }
    )
    List<RecetaMedica>
    findByCitaSucursalIdSucursalOrderByFechaHoraCreacionDesc(
            Long idSucursal
    );
}