package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.model.ConsultaMedica;

import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;
import com.hospital.sistemahospitalario.repository.ConsultaMedicaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * =========================================================
 * SERVICE: Medico
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * Responsabilidades:
 *
 * - Validar al médico autenticado contra la BD.
 * - Validar estado, rol, sucursal y especialidad.
 * - Evitar acceso entre médicos.
 * - Evitar acceso entre sucursales.
 * - Obtener las citas visibles en el panel.
 * - Buscar una cita perteneciente al médico.
 * - Iniciar una consulta médica.
 * - Marcar al paciente como No Asistió.
 * - Finalizar definitivamente la atención.
 * - Registrar auditoría de las transiciones clínicas.
 *
 * =========================================================
 */
@Service
public class MedicoService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String ROL_MEDICO =
            "Médico";

    private static final String MODULO_AUDITORIA =
            "CONSULTA_MEDICA";

    private static final List<EstadoCita>
            ESTADOS_PANEL_MEDICO =
            List.of(
                    EstadoCita.ESPERA_CONSULTA,
                    EstadoCita.CONSULTA_MEDICA,
                    EstadoCita.EVALUADA_PENDIENTE_CIERRE
            );

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final UsuarioRepository usuarioRepository;

    private final CitaRepository citaRepository;

    private final AuditoriaService auditoriaService;

    private final SignoVitalService signoVitalService;

    private final ConsultaMedicaRepository
            consultaMedicaRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public MedicoService(
            UsuarioRepository usuarioRepository,
            CitaRepository citaRepository,
            AuditoriaService auditoriaService,
            SignoVitalService signoVitalService,
            ConsultaMedicaRepository consultaMedicaRepository
    ) {

        this.usuarioRepository =
                usuarioRepository;

        this.citaRepository =
                citaRepository;

        this.auditoriaService =
                auditoriaService;

        this.signoVitalService =
                signoVitalService;

        this.consultaMedicaRepository =
                consultaMedicaRepository;
    }

    // =====================================================
    // VALIDAR MÉDICO AUTENTICADO
    // =====================================================

    @Transactional(readOnly = true)
    public Usuario validarMedicoAutenticado(
            Long idMedico,
            Long idSucursalSesion
    ) {

        // =================================================
        // VALIDAR ID
        // =================================================

        if (idMedico == null
                || idMedico <= 0) {

            throw new IllegalArgumentException(
                    "El identificador del médico es obligatorio."
            );
        }

        // =================================================
        // VALIDAR SUCURSAL DE SESIÓN
        // =================================================

        if (idSucursalSesion == null
                || idSucursalSesion <= 0) {

            throw new IllegalArgumentException(
                    "La sucursal del médico es obligatoria."
            );
        }

        // =================================================
        // BUSCAR MÉDICO
        // =================================================

        Usuario medico =
                usuarioRepository
                        .findByIdUsuario(
                                idMedico
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "El médico autenticado no existe."
                                )
                        );

        // =================================================
        // VALIDAR ESTADO
        // =================================================

        if (!Boolean.TRUE.equals(
                medico.getEstado()
        )) {

            throw new IllegalStateException(
                    "El médico se encuentra inactivo."
            );
        }

        // =================================================
        // VALIDAR ROL
        // =================================================

        if (medico.getRol() == null
                ||
                medico.getRol()
                        .getNombreRol() == null
                ||
                medico.getRol()
                        .getNombreRol()
                        .isBlank()
                ||
                !ROL_MEDICO.equalsIgnoreCase(
                        medico.getRol()
                                .getNombreRol()
                                .trim()
                )) {

            throw new IllegalStateException(
                    "El usuario autenticado no tiene rol de Médico."
            );
        }

        // =================================================
        // VALIDAR SUCURSAL
        // =================================================

        if (medico.getSucursal() == null
                ||
                medico.getSucursal()
                        .getIdSucursal() == null
                ||
                medico.getSucursal()
                        .getIdSucursal() <= 0) {

            throw new IllegalStateException(
                    "El médico no tiene una sucursal válida asignada."
            );
        }

        // =================================================
        // COMPARAR SUCURSAL REAL VS SESIÓN
        // =================================================

        if (!medico.getSucursal()
                .getIdSucursal()
                .equals(
                        idSucursalSesion
                )) {

            throw new IllegalStateException(
                    "La sucursal de la sesión no coincide "
                            + "con la sucursal asignada al médico."
            );
        }

        // =================================================
        // VALIDAR ESPECIALIDAD
        // =================================================

        if (medico.getEspecialidad() == null
                ||
                medico.getEspecialidad()
                        .getIdEspecialidad() == null
                ||
                medico.getEspecialidad()
                        .getIdEspecialidad() <= 0) {

            throw new IllegalStateException(
                    "El médico no tiene una especialidad válida asignada."
            );
        }

        return medico;
    }

    // =====================================================
    // CU-08
    // CITAS DEL PANEL
    // =====================================================

    @Transactional(readOnly = true)
    public List<Cita> listarCitasPanel(
            Long idMedico,
            Long idSucursalSesion
    ) {

        Usuario medico =
                validarMedicoAutenticado(
                        idMedico,
                        idSucursalSesion
                );

        return citaRepository
                .findByMedicoIdUsuarioAndSucursalIdSucursalAndEstadoInOrderByFechaHoraLlegadaAsc(
                        medico.getIdUsuario(),
                        medico.getSucursal()
                                .getIdSucursal(),
                        ESTADOS_PANEL_MEDICO
                );
    }

    // =====================================================
    // EN ESPERA
    // =====================================================

    public List<Cita> obtenerCitasEnEspera(
            List<Cita> citasPanel
    ) {

        return filtrarPorEstado(
                citasPanel,
                EstadoCita.ESPERA_CONSULTA
        );
    }

    // =====================================================
    // EN CONSULTA
    // =====================================================

    public List<Cita> obtenerCitasEnConsulta(
            List<Cita> citasPanel
    ) {

        return filtrarPorEstado(
                citasPanel,
                EstadoCita.CONSULTA_MEDICA
        );
    }

    // =====================================================
    // EVALUADAS PENDIENTES
    // =====================================================

    public List<Cita> obtenerCitasEvaluadasPendientes(
            List<Cita> citasPanel
    ) {

        return filtrarPorEstado(
                citasPanel,
                EstadoCita.EVALUADA_PENDIENTE_CIERRE
        );
    }

    // =====================================================
    // BUSCAR CITA DEL MÉDICO
    // =====================================================

    @Transactional(readOnly = true)
    public Cita buscarCitaDelMedico(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion
    ) {

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de la cita es obligatorio."
            );
        }

        Usuario medico =
                validarMedicoAutenticado(
                        idMedico,
                        idSucursalSesion
                );

        return citaRepository
                .findByIdCitaAndMedicoIdUsuarioAndSucursalIdSucursal(
                        idCita,
                        medico.getIdUsuario(),
                        medico.getSucursal()
                                .getIdSucursal()
                )
                .orElseThrow(
                        () -> new IllegalStateException(
                                "La cita no existe, no está asignada "
                                        + "al médico autenticado o pertenece "
                                        + "a otra sucursal."
                        )
                );
    }

    // =====================================================
    // CU-08
    // INICIAR CONSULTA MÉDICA
    //
    // ESPERA_CONSULTA -> CONSULTA_MEDICA
    // =====================================================

    @Transactional
    public Cita iniciarConsulta(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion
    ) {

        Usuario medico =
                validarMedicoAutenticado(
                        idMedico,
                        idSucursalSesion
                );

        Cita cita =
                citaRepository
                        .findByIdCitaAndMedicoIdUsuarioAndSucursalIdSucursal(
                                idCita,
                                medico.getIdUsuario(),
                                medico.getSucursal()
                                        .getIdSucursal()
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La cita no existe, no está asignada "
                                                + "al médico autenticado o pertenece "
                                                + "a otra sucursal."
                                )
                        );

        // =================================================
        // PRECONDICIÓN DEL CU-08
        // =================================================

        if (!cita.estaEnEsperaConsulta()) {

            throw new IllegalStateException(
                    "La cita no se encuentra en espera de consulta médica."
            );
        }

        // =================================================
        // PRECONDICIÓN CU-08
        // SIGNOS VITALES REGISTRADOS
        // =================================================

        if (!signoVitalService
                .existenSignosVitales(
                        cita.getIdCita()
                )) {

            throw new IllegalStateException(
                    "La cita no tiene signos vitales registrados. "
                            + "No es posible iniciar la consulta médica."
            );
        }

        // =================================================
        // TRANSICIÓN
        // =================================================

        cita.iniciarConsultaMedica();

        Cita citaGuardada =
                citaRepository.save(
                        cita
                );

        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                medico,
                "CONSULTA_INICIADA",
                citaGuardada,
                "El médico inició la consulta médica "
                        + "de la cita #"
                        + citaGuardada.getIdCita()
                        + "."
        );

        return citaGuardada;
    }

    // =====================================================
    // CU-08 - FA06
    // MARCAR NO ASISTIÓ
    //
    // ESPERA_CONSULTA -> NO_ASISTIO
    // =====================================================

    @Transactional
    public Cita marcarNoAsistio(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion
    ) {

        Usuario medico =
                validarMedicoAutenticado(
                        idMedico,
                        idSucursalSesion
                );

        Cita cita =
                citaRepository
                        .findByIdCitaAndMedicoIdUsuarioAndSucursalIdSucursal(
                                idCita,
                                medico.getIdUsuario(),
                                medico.getSucursal()
                                        .getIdSucursal()
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La cita no existe, no está asignada "
                                                + "al médico autenticado o pertenece "
                                                + "a otra sucursal."
                                )
                        );

        // =================================================
        // LA ENTIDAD CITA VALIDA EL ESTADO
        // =================================================

        cita.marcarNoAsistio();

        Cita citaGuardada =
                citaRepository.save(
                        cita
                );

        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                medico,
                "PACIENTE_NO_ASISTIO",
                citaGuardada,
                "La cita #"
                        + citaGuardada.getIdCita()
                        + " fue marcada como No Asistió."
        );

        return citaGuardada;
    }

    // =====================================================
    // CU-08
    // FINALIZAR ATENCIÓN
    //
    // EVALUADA_PENDIENTE_CIERRE
    //          ↓
    // ATENCION_FINALIZADA
    // =====================================================

    @Transactional
    public Cita finalizarAtencion(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion
    ) {

        // =================================================
        // VALIDAR ID DE CITA
        // =================================================

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de la cita es obligatorio."
            );
        }

        // =================================================
        // VALIDAR MÉDICO AUTENTICADO
        // =================================================

        Usuario medico =
                validarMedicoAutenticado(
                        idMedico,
                        idSucursalSesion
                );

        // =================================================
        // BUSCAR CITA SEGURA
        //
        // Evita:
        // - cita de otro médico
        // - cita de otra sucursal
        // - ID inexistente o manipulado
        // =================================================

        Cita cita =
                citaRepository
                        .findByIdCitaAndMedicoIdUsuarioAndSucursalIdSucursal(
                                idCita,
                                medico.getIdUsuario(),
                                medico.getSucursal()
                                        .getIdSucursal()
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La cita no existe, no está asignada "
                                                + "al médico autenticado o pertenece "
                                                + "a otra sucursal."
                                )
                        );

        // =================================================
        // ESTADO OBLIGATORIO
        // =================================================

        if (!cita.estaEvaluadaPendienteCierre()) {

            throw new IllegalStateException(
                    "Solo una cita evaluada y pendiente "
                            + "de cierre puede finalizar la atención."
            );
        }

        // =================================================
        // CONSULTA MÉDICA
        // =================================================

        ConsultaMedica consulta =
                consultaMedicaRepository
                        .findByCitaIdCita(
                                cita.getIdCita()
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La cita no tiene una consulta "
                                                + "médica registrada."
                                )
                        );

        // =================================================
        // LA CONSULTA DEBE ESTAR FINALIZADA
        // =================================================

        if (!consulta.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica debe estar finalizada "
                            + "antes de cerrar definitivamente "
                            + "la atención."
            );
        }

        // =================================================
        // VALIDAR MÉDICO DE LA CONSULTA
        // =================================================

        if (consulta.getMedico() == null
                ||
                consulta.getMedico()
                        .getIdUsuario() == null
                ||
                !consulta.getMedico()
                        .getIdUsuario()
                        .equals(
                                medico.getIdUsuario()
                        )) {

            throw new IllegalStateException(
                    "La consulta médica no pertenece "
                            + "al médico autenticado."
            );
        }

        // =================================================
        // TRANSICIÓN DE ESTADO
        //
        // La propia entidad Cita vuelve a validar:
        //
        // EVALUADA_PENDIENTE_CIERRE
        //        ↓
        // ATENCION_FINALIZADA
        // =================================================

        cita.finalizarAtencion();

        // =================================================
        // GUARDAR
        // =================================================

        Cita citaGuardada =
                citaRepository.saveAndFlush(
                        cita
                );

        // =================================================
        // VERIFICAR RESULTADO
        // =================================================

        if (!EstadoCita.ATENCION_FINALIZADA
                .equals(
                        citaGuardada.getEstado()
                )) {

            throw new IllegalStateException(
                    "No fue posible finalizar correctamente "
                            + "la atención médica."
            );
        }

        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                medico,
                "ATENCION_FINALIZADA",
                citaGuardada,
                "El médico finalizó definitivamente "
                        + "la atención de la cita #"
                        + citaGuardada.getIdCita()
                        + "."
        );

        return citaGuardada;
    }

    // =====================================================
    // FILTRAR POR ESTADO
    // =====================================================

    private List<Cita> filtrarPorEstado(
            List<Cita> citas,
            EstadoCita estado
    ) {

        if (citas == null
                || citas.isEmpty()) {

            return List.of();
        }

        if (estado == null) {

            return List.of();
        }

        return citas
                .stream()
                .filter(
                        cita ->
                                cita != null
                                        &&
                                        estado.equals(
                                                cita.getEstado()
                                        )
                )
                .toList();
    }

    // =====================================================
    // AUDITORÍA DEL CU-08
    // =====================================================

    private void registrarAuditoria(
            Usuario medico,
            String accion,
            Cita cita,
            String descripcion
    ) {

        auditoriaService.registrar(
                medico.getIdUsuario(),

                medico.getNombreUsuario(),

                medico.getRol() != null
                        ? medico.getRol()
                        .getNombreRol()
                        : ROL_MEDICO,

                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getIdSucursal()
                        : null,

                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getNombreSucursal()
                        : "Sin sucursal",

                MODULO_AUDITORIA,

                accion,

                "CITA",

                cita != null
                        ? cita.getIdCita()
                        : null,

                descripcion
        );
    }
}