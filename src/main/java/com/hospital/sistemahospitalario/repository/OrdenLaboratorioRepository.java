package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio.EstadoOrdenLaboratorio;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: OrdenLaboratorio
 * =========================================================
 *
 * Utilizado en:
 *
 * - CU-08: Consulta Médica.
 * - CU-09: Gestión de Laboratorio.
 * - CU-10: Cobro de Laboratorio en Caja.
 *
 * Permite:
 *
 * - Consultar órdenes del médico.
 * - Consultar órdenes por cita.
 * - Consultar órdenes por consulta médica.
 * - Restringir consultas por sucursal.
 * - Soportar filtros dinámicos del módulo de laboratorio.
 * - Buscar órdenes pendientes para cobro en Caja.
 * - Buscar órdenes pendientes por DPI.
 * - Evitar procesar órdenes externas desde Caja.
 * - Bloquear una orden durante el proceso de cobro.
 *
 * =========================================================
 */
public interface OrdenLaboratorioRepository
        extends JpaRepository<OrdenLaboratorio, Long>,
        JpaSpecificationExecutor<OrdenLaboratorio> {

    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<OrdenLaboratorio>
    findByIdOrdenLaboratorio(
            Long idOrdenLaboratorio
    );

    // =====================================================
    // BUSCAR POR NÚMERO DE ORDEN
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<OrdenLaboratorio>
    findByNumeroOrden(
            String numeroOrden
    );

    // =====================================================
    // ÓRDENES DE UNA CITA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    List<OrdenLaboratorio>
    findByCitaIdCitaOrderByFechaHoraCreacionDesc(
            Long idCita
    );

    // =====================================================
    // ÓRDENES DE UNA CONSULTA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    List<OrdenLaboratorio>
    findByConsultaMedicaIdConsultaMedicaOrderByFechaHoraCreacionDesc(
            Long idConsultaMedica
    );

    // =====================================================
    // HISTORIAL DE ÓRDENES DEL MÉDICO
    // CU-08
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
    List<OrdenLaboratorio>
    findByMedicoIdUsuarioAndCitaSucursalIdSucursalOrderByFechaHoraCreacionDesc(
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // CU-08
    // ORDEN SEGURA DEL MÉDICO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<OrdenLaboratorio>
    findByIdOrdenLaboratorioAndMedicoIdUsuarioAndCitaSucursalIdSucursal(
            Long idOrdenLaboratorio,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // CU-09
    // ORDEN SEGURA DEL LABORATORIO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<OrdenLaboratorio>
    findByIdOrdenLaboratorioAndCitaSucursalIdSucursal(
            Long idOrdenLaboratorio,
            Long idSucursal
    );

    // =====================================================
    // CU-09
    // BUSCAR POR NÚMERO + SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<OrdenLaboratorio>
    findByNumeroOrdenAndCitaSucursalIdSucursal(
            String numeroOrden,
            Long idSucursal
    );

    // =====================================================
    // CU-10
    // BUSCAR ORDEN PENDIENTE POR NÚMERO
    //
    // Solamente permite:
    //
    // - misma sucursal;
    // - estado PENDIENTE;
    // - orden interna.
    //
    // Se cargan paciente y sucursal porque serán
    // necesarios en la pantalla de Caja.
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
    Optional<OrdenLaboratorio>
    findByNumeroOrdenAndCitaSucursalIdSucursalAndEstadoAndOrdenExternaFalse(
            String numeroOrden,
            Long idSucursal,
            EstadoOrdenLaboratorio estado
    );

    // =====================================================
    // CU-10
    // BUSCAR ÓRDENES PENDIENTES POR DPI
    //
    // Permite que un paciente tenga varias órdenes
    // pendientes dentro de la misma sucursal.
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
    List<OrdenLaboratorio>
    findByCitaPacienteDpiAndCitaSucursalIdSucursalAndEstadoAndOrdenExternaFalseOrderByFechaHoraCreacionDesc(
            String dpi,
            Long idSucursal,
            EstadoOrdenLaboratorio estado
    );

    // =====================================================
    // CU-10
    // SELECCIONAR ORDEN PENDIENTE DE FORMA SEGURA
    //
    // Se utiliza al seleccionar una orden desde
    // los resultados obtenidos por DPI.
    //
    // Protege contra manipulación manual del ID.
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
    Optional<OrdenLaboratorio>
    findByIdOrdenLaboratorioAndCitaSucursalIdSucursalAndEstadoAndOrdenExternaFalse(
            Long idOrdenLaboratorio,
            Long idSucursal,
            EstadoOrdenLaboratorio estado
    );

    // =====================================================
    // CU-10
    // BLOQUEAR ORDEN DURANTE EL COBRO
    //
    // PESSIMISTIC_WRITE impide que dos transacciones
    // procesen simultáneamente la misma orden.
    //
    // Debe utilizarse únicamente dentro de un método
    // @Transactional.
    // =====================================================

    @Lock(
            LockModeType.PESSIMISTIC_WRITE
    )
    @Query("""
        SELECT o
        FROM OrdenLaboratorio o
        WHERE o.idOrdenLaboratorio = :idOrdenLaboratorio
          AND o.cita.sucursal.idSucursal = :idSucursal
          AND o.estado = :estado
          AND o.ordenExterna = false
        """)
    Optional<OrdenLaboratorio>
    buscarOrdenParaCobroConBloqueo(
            @Param("idOrdenLaboratorio")
            Long idOrdenLaboratorio,

            @Param("idSucursal")
            Long idSucursal,

            @Param("estado")
            EstadoOrdenLaboratorio estado
    );

    // =====================================================
    // VALIDAR NÚMERO ÚNICO
    // =====================================================

    boolean existsByNumeroOrden(
            String numeroOrden
    );
}