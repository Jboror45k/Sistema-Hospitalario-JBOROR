package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.SolicitudSeguimiento;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: SolicitudSeguimientoRepository
 * =========================================================
 *
 * CU-08 - FA02
 *
 * Maneja las solicitudes de seguimiento creadas
 * por el médico después de finalizar la consulta.
 *
 * CU-11 podrá utilizar posteriormente estas solicitudes
 * para realizar el agendamiento definitivo.
 *
 * =========================================================
 */
@Repository
public interface SolicitudSeguimientoRepository
        extends JpaRepository<SolicitudSeguimiento, Long> {

    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "citaOrigen",
                    "citaOrigen.paciente",
                    "citaOrigen.sucursal",
                    "citaOrigen.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<SolicitudSeguimiento>
    findByIdSolicitudSeguimiento(
            Long idSolicitudSeguimiento
    );

    // =====================================================
    // LISTAR POR CITA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "citaOrigen",
                    "consultaMedica",
                    "medico"
            }
    )
    List<SolicitudSeguimiento>
    findByCitaOrigenIdCitaOrderByFechaHoraCreacionDesc(
            Long idCita
    );

    // =====================================================
    // LISTAR POR CONSULTA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "citaOrigen",
                    "consultaMedica",
                    "medico"
            }
    )
    List<SolicitudSeguimiento>
    findByConsultaMedicaIdConsultaMedicaOrderByFechaHoraCreacionDesc(
            Long idConsultaMedica
    );

    // =====================================================
    // BUSCAR SOLICITUD SEGURA
    //
    // Evita que un médico consulte una solicitud:
    //
    // - de otro médico
    // - de otra sucursal
    //
    // aunque modifique manualmente la URL.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "citaOrigen",
                    "citaOrigen.paciente",
                    "citaOrigen.sucursal",
                    "citaOrigen.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<SolicitudSeguimiento>
    findByIdSolicitudSeguimientoAndMedicoIdUsuarioAndCitaOrigenSucursalIdSucursal(
            Long idSolicitudSeguimiento,
            Long idMedico,
            Long idSucursal
    );

    // =====================================================
    // COMPROBAR SOLICITUD PENDIENTE
    //
    // Nos servirá para impedir que por doble clic
    // se creen dos solicitudes pendientes iguales
    // para la misma consulta.
    // =====================================================

    // =====================================================
// BUSCAR SOLICITUD PENDIENTE POR CONSULTA
// =====================================================

    @EntityGraph(
            attributePaths = {
                    "citaOrigen",
                    "citaOrigen.paciente",
                    "citaOrigen.sucursal",
                    "citaOrigen.especialidad",
                    "consultaMedica",
                    "medico"
            }
    )
    Optional<SolicitudSeguimiento>
    findFirstByConsultaMedicaIdConsultaMedicaAndEstadoOrderByFechaHoraCreacionDesc(
            Long idConsultaMedica,
            SolicitudSeguimiento.EstadoSeguimiento estado
    );

    boolean existsByConsultaMedicaIdConsultaMedicaAndEstado(
            Long idConsultaMedica,
            SolicitudSeguimiento.EstadoSeguimiento estado
    );
}