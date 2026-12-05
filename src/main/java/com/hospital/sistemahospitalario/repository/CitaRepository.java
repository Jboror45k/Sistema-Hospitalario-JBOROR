package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: Cita
 * =========================================================
 *
 * Utilizado en:
 *
 * - CU-03: Agendar Citas.
 * - CU-04: Pago en Línea.
 * - CU-05: Recepción y Verificación de Cita.
 * - CU-06: Cobro de Consulta en Caja.
 * - CU-07: Toma de Signos Vitales.
 * - CU-08: Consulta Médica.
 * - CU-12: Agendamiento de Cita de Seguimiento.
 *
 * =========================================================
 */
@Repository
public interface CitaRepository
        extends JpaRepository<Cita, Long> {

    // =====================================================
    // CU-03 / CU-04
    // CITAS DEL PACIENTE
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteIdUsuarioOrderByFechaCreacionDesc(
            Long idPaciente
    );


    // =====================================================
    // CU-03 / CU-04
    // CITAS DEL PACIENTE POR ESTADO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteIdUsuarioAndEstadoOrderByFechaCreacionDesc(
            Long idPaciente,
            EstadoCita estado
    );


    // =====================================================
    // CU-04
    // CITA DEL PACIENTE AUTENTICADO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    Optional<Cita>
    findByIdCitaAndPacienteIdUsuario(
            Long idCita,
            Long idPaciente
    );


    // =====================================================
    // CU-05
    // BUSCAR POR NÚMERO DE CITA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    Optional<Cita>
    findByIdCita(
            Long idCita
    );


    // =====================================================
    // CU-05
    // BUSCAR POR DPI
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteDpiOrderByFechaCreacionDesc(
            String dpi
    );


    // =====================================================
    // CU-05
    // CITAS ACTIVAS POR DPI
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteDpiAndEstadoInOrderByFechaCreacionDesc(
            String dpi,
            Collection<EstadoCita> estados
    );


    // =====================================================
    // CU-05
    // CITAS ACTIVAS MEDIANTE ID DEL PACIENTE
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteIdUsuarioAndEstadoInOrderByFechaCreacionDesc(
            Long idPaciente,
            Collection<EstadoCita> estados
    );


    // =====================================================
    // CU-05
    // CITAS ACTIVAS POR DPI Y SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteDpiAndSucursalIdSucursalAndEstadoInOrderByFechaCreacionDesc(
            String dpi,
            Long idSucursal,
            Collection<EstadoCita> estados
    );


    // =====================================================
    // CU-05
    // TODAS LAS CITAS POR DPI Y SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteDpiAndSucursalIdSucursalOrderByFechaCreacionDesc(
            String dpi,
            Long idSucursal
    );


    // =====================================================
    // CU-06
    // BUSCAR CITA PENDIENTE POR NÚMERO DE CITA
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    Optional<Cita>
    findByIdCitaAndEstado(
            Long idCita,
            EstadoCita estado
    );


    // =====================================================
    // CU-06
    // BUSCAR CITAS PENDIENTES POR DPI
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteDpiAndEstadoOrderByFechaCreacionDesc(
            String dpi,
            EstadoCita estado
    );


    // =====================================================
    // CU-06
    // BUSCAR CITA PENDIENTE POR NÚMERO Y SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    Optional<Cita>
    findByIdCitaAndSucursalIdSucursalAndEstado(
            Long idCita,
            Long idSucursal,
            EstadoCita estado
    );


    // =====================================================
    // CU-06
    // BUSCAR CITAS PENDIENTES POR DPI Y SUCURSAL
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByPacienteDpiAndSucursalIdSucursalAndEstadoOrderByFechaCreacionDesc(
            String dpi,
            Long idSucursal,
            EstadoCita estado
    );


    // =====================================================
    // CU-07
    // LISTAR CITAS POR ESTADO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByEstadoOrderByFechaHoraLlegadaAsc(
            EstadoCita estado
    );


    // =====================================================
    // CU-07
    // LISTAR CITAS POR SUCURSAL Y ESTADO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findBySucursalIdSucursalAndEstadoOrderByFechaHoraLlegadaAsc(
            Long idSucursal,
            EstadoCita estado
    );


    // =====================================================
    // CU-07
    // BUSCAR CITA POR ID Y SUCURSAL
    // SEGURIDAD CONTRA ACCESO ENTRE SEDES
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    Optional<Cita>
    findByIdCitaAndSucursalIdSucursal(
            Long idCita,
            Long idSucursal
    );


    // =====================================================
    // CU-07
    // LISTAR CITAS POR VARIOS ESTADOS
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByEstadoInOrderByFechaHoraLlegadaAsc(
            Collection<EstadoCita> estados
    );


    // =====================================================
    // CU-03 / CU-04
    // HORARIO OCUPADO POR DISPONIBILIDAD
    // =====================================================

    boolean
    existsByDisponibilidadIdDisponibilidadAndEstadoIn(
            Long idDisponibilidad,
            Collection<EstadoCita> estados
    );


    // =====================================================
    // CU-12
    // HORARIO OCUPADO POR MÉDICO + FECHA + HORA
    // =====================================================
    //
    // Esta validación complementa la comprobación por
    // idDisponibilidad.
    //
    // Permite comprobar que un médico no tenga otra cita
    // activa exactamente en la misma fecha y hora aunque
    // exista otro registro de disponibilidad.
    //
    // Se utilizará al confirmar una cita de seguimiento.
    // =====================================================

    boolean
    existsByMedicoIdUsuarioAndDisponibilidadFechaAndDisponibilidadHoraInicioAndEstadoIn(
            Long idMedico,
            LocalDate fecha,
            LocalTime horaInicio,
            Collection<EstadoCita> estados
    );


    // =====================================================
    // CU-03 / CU-04
    // CITAS QUE DEBEN EXPIRAR
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "disponibilidad"
            }
    )
    List<Cita>
    findByEstadoAndFechaLimitePagoLessThanEqual(
            EstadoCita estado,
            LocalDateTime fechaLimite
    );


    // =====================================================
    // CITAS DEL MÉDICO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByMedicoIdUsuarioOrderByFechaCreacionDesc(
            Long idMedico
    );


    // =====================================================
    // CU-08
    // PANEL DEL MÉDICO
    //
    // Obtiene únicamente las citas:
    // - asignadas al médico autenticado;
    // - pertenecientes a su sucursal;
    // - que se encuentren en los estados solicitados.
    //
    // Se utiliza para:
    // - ESPERA_CONSULTA
    // - CONSULTA_MEDICA
    // - EVALUADA_PENDIENTE_CIERRE
    //
    // Se utiliza una sola consulta para las tres secciones
    // del panel y posteriormente el Service las separa.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    List<Cita>
    findByMedicoIdUsuarioAndSucursalIdSucursalAndEstadoInOrderByFechaHoraLlegadaAsc(
            Long idMedico,
            Long idSucursal,
            Collection<EstadoCita> estados
    );


    // =====================================================
    // CU-08
    // BUSCAR CITA DEL MÉDICO AUTENTICADO
    //
    // Seguridad contra:
    // - acceso a citas de otro médico;
    // - acceso a citas de otra sucursal;
    // - manipulación manual del ID en la URL.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad"
            }
    )
    Optional<Cita>
    findByIdCitaAndMedicoIdUsuarioAndSucursalIdSucursal(
            Long idCita,
            Long idMedico,
            Long idSucursal
    );


    // =====================================================
    // CU-12
    // CITAS DE SEGUIMIENTO POR CONSULTA DE ORIGEN
    // =====================================================
    //
    // Permite consultar las citas de seguimiento
    // generadas desde una consulta médica.
    //
    // Puede existir más de un seguimiento para una misma
    // consulta, por eso devuelve List<Cita>.
    //
    // Se cargan las relaciones necesarias para evitar
    // problemas de LazyInitializationException.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "paciente",
                    "medico",
                    "sucursal",
                    "especialidad",
                    "disponibilidad",
                    "consultaOrigen"
            }
    )
    List<Cita>
    findByConsultaOrigenIdConsultaMedicaOrderByFechaCreacionDesc(
            Long idConsultaMedica
    );
}