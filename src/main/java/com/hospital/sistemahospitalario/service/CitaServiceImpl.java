package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.model.Especialidad;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.EspecialidadRepository;
import com.hospital.sistemahospitalario.repository.SucursalRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Cita
 * =========================================================
 * Contiene la lógica necesaria para:
 *
 * - Crear citas pendientes de pago.
 * - Asignar el monto de consulta.
 * - Validar paciente, médico, sucursal y especialidad.
 * - Reservar temporalmente un horario.
 * - Consultar citas de un paciente.
 * - Cancelar citas pendientes.
 * - Expirar citas cuyo tiempo de pago terminó.
 *
 * Se utiliza en:
 * - CU-03: Agendamiento de citas.
 * - CU-04: Pago de citas.
 * =========================================================
 */
@Service
public class CitaServiceImpl implements CitaService {

    private static final String ROL_PACIENTE = "Paciente";
    private static final String ROL_MEDICO = "Médico";

    private final CitaRepository citaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SucursalRepository sucursalRepository;
    private final EspecialidadRepository especialidadRepository;
    private final DisponibilidadMedicoService disponibilidadMedicoService;

    private final SucursalEspecialidadService
            sucursalEspecialidadService;

    private final CorreoService correoService;

    // =====================================================
    // AUDITORÍA
    // =====================================================

    private final AuditoriaService auditoriaService;

    /**
     * Monto configurable utilizado para las citas nuevas.
     */
    private final BigDecimal montoConsultaDefault;

    /**
     * Spring Boot inyecta automáticamente los
     * repositorios, servicios y configuraciones requeridas.
     */
    public CitaServiceImpl(
            CitaRepository citaRepository,
            UsuarioRepository usuarioRepository,
            SucursalRepository sucursalRepository,
            EspecialidadRepository especialidadRepository,
            DisponibilidadMedicoService disponibilidadMedicoService,
            SucursalEspecialidadService sucursalEspecialidadService,
            CorreoService correoService,
            AuditoriaService auditoriaService,
            @Value("${hospital.consulta.monto-default}")
            BigDecimal montoConsultaDefault
    ) {

        this.citaRepository = citaRepository;
        this.usuarioRepository = usuarioRepository;
        this.sucursalRepository = sucursalRepository;
        this.especialidadRepository = especialidadRepository;

        this.disponibilidadMedicoService =
                disponibilidadMedicoService;

        this.sucursalEspecialidadService =
                sucursalEspecialidadService;

        this.correoService =
                correoService;

        this.auditoriaService =
                auditoriaService;

        /*
         * El sistema no debe iniciar con un monto
         * inválido para las consultas.
         */
        if (montoConsultaDefault == null
                || montoConsultaDefault.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalArgumentException(
                    "La propiedad hospital.consulta.monto-default "
                            + "debe contener un monto mayor a cero."
            );
        }

        /*
         * Normaliza siempre el monto a dos decimales.
         */
        this.montoConsultaDefault =
                montoConsultaDefault.setScale(
                        2,
                        RoundingMode.HALF_UP
                );
    }

    /**
     * Crea una cita nueva en estado PENDIENTE_PAGO.
     */
    @Override
    @Transactional
    public Cita crearCitaPendientePago(
            Long idPaciente,
            Long idSucursal,
            Long idEspecialidad,
            Long idMedico,
            Long idDisponibilidad,
            String motivoConsulta
    ) {

        validarIdentificadores(
                idPaciente,
                idSucursal,
                idEspecialidad,
                idMedico,
                idDisponibilidad
        );

        String motivoLimpio =
                validarMotivoConsulta(
                        motivoConsulta
                );

        /*
         * Antes de crear una cita nueva se liberan
         * las reservas cuyo tiempo ya terminó.
         */
        expirarCitasPendientesInternamente();

        Usuario paciente =
                buscarPaciente(
                        idPaciente
                );

        Sucursal sucursal =
                buscarSucursalActiva(
                        idSucursal
                );

        Especialidad especialidad =
                buscarEspecialidadActiva(
                        idEspecialidad
                );


        /*
         * =================================================
         * CU-13
         * VALIDAR ESPECIALIDAD HABILITADA EN LA SEDE
         * =================================================
         *
         * La sucursal y la especialidad pueden existir
         * y estar activas individualmente, pero además
         * debe existir una asignación activa entre ambas.
         *
         * Esta validación se realiza nuevamente justo
         * antes de continuar con la creación de la cita.
         *
         * De esta manera, si el Administrador desactiva
         * la combinación mientras el paciente está
         * avanzando por el asistente, no podrá confirmar
         * una nueva cita utilizando dicha combinación.
         *
         * No afecta citas creadas anteriormente.
         * =================================================
         */
        if (!sucursalEspecialidadService
                .estaActiva(
                        idSucursal,
                        idEspecialidad
                )) {

            throw new IllegalStateException(
                    "La especialidad seleccionada ya no está disponible "
                            + "en la sucursal indicada."
            );
        }


        Usuario medico =
                buscarMedico(
                        idMedico,
                        idSucursal,
                        idEspecialidad
                );

        DisponibilidadMedico disponibilidad =
                disponibilidadMedicoService
                        .buscarPorId(
                                idDisponibilidad
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "El horario seleccionado no existe."
                                )
                        );

        validarDisponibilidadSeleccionada(
                disponibilidad,
                idMedico,
                idSucursal,
                idEspecialidad
        );

        // =================================================
        // CU-03 / CU-12
        // ESTADOS QUE BLOQUEAN UN HORARIO
        // =================================================
        //
        // Una cita en cualquiera de estos estados significa
        // que el médico ya tiene comprometido ese horario.
        //
        // Se utiliza exactamente la misma definición que en
        // CU-12 para que las citas normales y las citas de
        // seguimiento se bloqueen mutuamente.
        //
        // =================================================

        List<EstadoCita> estadosQueBloqueanHorario =
                List.of(
                        EstadoCita.PENDIENTE_PAGO,
                        EstadoCita.PAGADA,
                        EstadoCita.PACIENTE_PRESENTE,
                        EstadoCita.SIGNOS_VITALES,
                        EstadoCita.ESPERA_CONSULTA,
                        EstadoCita.CONSULTA_MEDICA,
                        EstadoCita.EVALUADA_PENDIENTE_CIERRE
                );

        /*
         * Evita que una disponibilidad tenga otra cita
         * activa asociada.
         *
         * Esta validación aplica tanto para:
         *
         * - citas normales del CU-03;
         * - citas de seguimiento del CU-12.
         */
        boolean horarioAsignado =
                citaRepository
                        .existsByDisponibilidadIdDisponibilidadAndEstadoIn(
                                idDisponibilidad,
                                estadosQueBloqueanHorario
                        );

        if (horarioAsignado) {

            throw new IllegalStateException(
                    "El horario seleccionado ya tiene una cita asignada."
            );
        }

        // =================================================
        // CU-03 / CU-12
        // VALIDAR AGENDA REAL DEL MÉDICO
        // =================================================
        //
        // La validación anterior utiliza el identificador
        // exacto de la disponibilidad.
        //
        // Esta segunda validación protege la agenda real del
        // médico por:
        //
        // - médico;
        // - fecha;
        // - hora de inicio;
        // - estados activos de cita.
        //
        // De esta manera:
        //
        // - una cita normal bloquea un seguimiento;
        // - un seguimiento bloquea una cita normal.
        //
        // =================================================

        boolean medicoTieneCitaEnHorario =
                citaRepository
                        .existsByMedicoIdUsuarioAndDisponibilidadFechaAndDisponibilidadHoraInicioAndEstadoIn(
                                idMedico,
                                disponibilidad.getFecha(),
                                disponibilidad.getHoraInicio(),
                                estadosQueBloqueanHorario
                        );

        if (medicoTieneCitaEnHorario) {

            throw new IllegalStateException(
                    "El médico ya tiene una cita asignada "
                            + "en la fecha y hora seleccionadas."
            );
        }

        /*
         * La disponibilidad queda reservada durante
         * cinco minutos mientras se realiza el pago.
         */
        DisponibilidadMedico disponibilidadReservada =
                disponibilidadMedicoService
                        .reservarTemporalmente(
                                idDisponibilidad
                        );

        Cita cita =
                new Cita();

        cita.setPaciente(
                paciente
        );

        cita.setMedico(
                medico
        );

        cita.setSucursal(
                sucursal
        );

        cita.setEspecialidad(
                especialidad
        );

        cita.setDisponibilidad(
                disponibilidadReservada
        );

        cita.setMotivoConsulta(
                motivoLimpio
        );

        /*
         * Guarda dentro de la cita el monto que deberá
         * pagarse.
         */
        cita.setMontoConsulta(
                montoConsultaDefault
        );

        // =================================================
        // GUARDAR CITA
        // =================================================

        Cita citaGuardada =
                citaRepository.saveAndFlush(
                        cita
                );


        // =================================================
        // AUDITORÍA
        // CREAR CITA
        // =================================================

        auditoriaService.registrar(
                paciente.getIdUsuario(),
                paciente.getNombreUsuario(),
                paciente.getRol() != null
                        ? paciente.getRol().getNombreRol()
                        : ROL_PACIENTE,
                sucursal.getIdSucursal(),
                sucursal.getNombreSucursal(),
                "CITAS",
                "CREAR_CITA",
                "CITA",
                citaGuardada.getIdCita(),
                "Se creó la cita #"
                        + citaGuardada.getIdCita()
                        + " en estado PENDIENTE_PAGO."
        );


        // =================================================
        // CU-00
        // ENVIAR CONFIRMACIÓN DE CITA
        // =================================================

        try {

            correoService
                    .enviarConfirmacionCita(
                            citaGuardada
                    );

        } catch (MailException ex) {

            System.err.println(
                    "La cita #"
                            + citaGuardada.getIdCita()
                            + " fue registrada correctamente, "
                            + "pero no fue posible enviar el "
                            + "correo de confirmación después "
                            + "de los reintentos automáticos. "
                            + ex.getMessage()
            );
        }

        return citaGuardada;
    }

    /**
     * Busca una cita mediante su identificador.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Cita> buscarPorId(
            Long idCita
    ) {

        if (idCita == null) {
            return Optional.empty();
        }

        return citaRepository.findById(
                idCita
        );
    }

    /**
     * Busca una cita y verifica que pertenezca
     * al paciente indicado.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Cita> buscarPorIdYPaciente(
            Long idCita,
            Long idPaciente
    ) {

        if (idCita == null
                || idPaciente == null) {

            return Optional.empty();
        }

        return citaRepository
                .findByIdCitaAndPacienteIdUsuario(
                        idCita,
                        idPaciente
                );
    }

    /**
     * Obtiene todas las citas de un paciente.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Cita> listarPorPaciente(
            Long idPaciente
    ) {

        if (idPaciente == null) {
            return List.of();
        }

        return citaRepository
                .findByPacienteIdUsuarioOrderByFechaCreacionDesc(
                        idPaciente
                );
    }

    /**
     * Cancela una cita pendiente y libera el horario.
     */
    @Override
    @Transactional
    public void cancelarCitaPendiente(
            Long idCita,
            Long idPaciente
    ) {

        if (idCita == null
                || idPaciente == null) {

            throw new IllegalArgumentException(
                    "La cita y el paciente son obligatorios."
            );
        }

        Cita cita =
                citaRepository
                        .findByIdCitaAndPacienteIdUsuario(
                                idCita,
                                idPaciente
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La cita indicada no existe "
                                                + "o no pertenece al paciente."
                                )
                        );

        if (cita.getEstado()
                != EstadoCita.PENDIENTE_PAGO) {

            throw new IllegalStateException(
                    "Solamente se puede cancelar una cita "
                            + "pendiente de pago."
            );
        }

        cita.cancelar();

        citaRepository.save(
                cita
        );

        if (cita.getDisponibilidad() != null) {

            disponibilidadMedicoService
                    .liberarReserva(
                            cita.getDisponibilidad()
                                    .getIdDisponibilidad()
                    );
        }


        // =================================================
        // AUDITORÍA
        // CANCELAR CITA
        // =================================================

        Usuario paciente =
                cita.getPaciente();

        Sucursal sucursal =
                cita.getSucursal();

        auditoriaService.registrar(
                paciente != null
                        ? paciente.getIdUsuario()
                        : idPaciente,
                paciente != null
                        ? paciente.getNombreUsuario()
                        : null,
                paciente != null
                        && paciente.getRol() != null
                        ? paciente.getRol().getNombreRol()
                        : ROL_PACIENTE,
                sucursal != null
                        ? sucursal.getIdSucursal()
                        : null,
                sucursal != null
                        ? sucursal.getNombreSucursal()
                        : "Sin sucursal",
                "CITAS",
                "CANCELAR_CITA",
                "CITA",
                cita.getIdCita(),
                "El paciente canceló la cita #"
                        + cita.getIdCita()
                        + "."
        );
    }

    /**
     * Expira citas pendientes cuyo límite de pago
     * ya terminó.
     */
    @Override
    @Transactional
    public void expirarCitasPendientes() {

        expirarCitasPendientesInternamente();
    }

    /**
     * Realiza internamente la expiración y liberación
     * de horarios vencidos.
     */
    private void expirarCitasPendientesInternamente() {

        List<Cita> citasVencidas =
                citaRepository
                        .findByEstadoAndFechaLimitePagoLessThanEqual(
                                EstadoCita.PENDIENTE_PAGO,
                                LocalDateTime.now()
                        );

        for (Cita cita : citasVencidas) {

            cita.marcarExpirada();

            if (cita.getDisponibilidad() != null) {

                disponibilidadMedicoService
                        .liberarReserva(
                                cita.getDisponibilidad()
                                        .getIdDisponibilidad()
                        );
            }
        }

        if (!citasVencidas.isEmpty()) {

            citaRepository.saveAll(
                    citasVencidas
            );


            // =============================================
            // AUDITORÍA DE EXPIRACIONES AUTOMÁTICAS
            // =============================================

            for (Cita cita : citasVencidas) {

                Sucursal sucursal =
                        cita.getSucursal();

                auditoriaService.registrar(
                        null,
                        "SISTEMA",
                        "SISTEMA",
                        sucursal != null
                                ? sucursal.getIdSucursal()
                                : null,
                        sucursal != null
                                ? sucursal.getNombreSucursal()
                                : "Sin sucursal",
                        "CITAS",
                        "EXPIRAR_CITA",
                        "CITA",
                        cita.getIdCita(),
                        "La cita #"
                                + cita.getIdCita()
                                + " expiró automáticamente "
                                + "por finalizar el tiempo de pago."
                );
            }
        }
    }

    /**
     * Comprueba que todos los identificadores
     * necesarios fueron enviados.
     */
    private void validarIdentificadores(
            Long idPaciente,
            Long idSucursal,
            Long idEspecialidad,
            Long idMedico,
            Long idDisponibilidad
    ) {

        if (idPaciente == null) {

            throw new IllegalArgumentException(
                    "El paciente es obligatorio."
            );
        }

        if (idSucursal == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una sucursal."
            );
        }

        if (idEspecialidad == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una especialidad."
            );
        }

        if (idMedico == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un médico."
            );
        }

        if (idDisponibilidad == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una fecha y horario."
            );
        }
    }

    /**
     * Valida la longitud del motivo de consulta.
     */
    private String validarMotivoConsulta(
            String motivoConsulta
    ) {

        if (motivoConsulta == null
                || motivoConsulta.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "El motivo de consulta es obligatorio."
            );
        }

        String motivoLimpio =
                motivoConsulta.trim();

        if (motivoLimpio.length() < 10) {

            throw new IllegalArgumentException(
                    "El motivo de consulta debe contener "
                            + "al menos 10 caracteres."
            );
        }

        if (motivoLimpio.length() > 2000) {

            throw new IllegalArgumentException(
                    "El motivo de consulta no puede superar "
                            + "los 2000 caracteres."
            );
        }

        return motivoLimpio;
    }

    /**
     * Obtiene y valida al paciente.
     */
    private Usuario buscarPaciente(
            Long idPaciente
    ) {

        Usuario paciente =
                usuarioRepository
                        .findById(
                                idPaciente
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "El paciente seleccionado no existe."
                                )
                        );

        if (!Boolean.TRUE.equals(
                paciente.getEstado()
        )) {

            throw new IllegalStateException(
                    "La cuenta del paciente está inactiva."
            );
        }

        validarRol(
                paciente,
                ROL_PACIENTE,
                "El usuario seleccionado no tiene el rol Paciente."
        );

        return paciente;
    }

    /**
     * Obtiene y valida la sucursal.
     */
    private Sucursal buscarSucursalActiva(
            Long idSucursal
    ) {

        Sucursal sucursal =
                sucursalRepository
                        .findById(
                                idSucursal
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La sucursal seleccionada no existe."
                                )
                        );

        if (!Boolean.TRUE.equals(
                sucursal.getEstado()
        )) {

            throw new IllegalStateException(
                    "La sucursal seleccionada está inactiva."
            );
        }

        return sucursal;
    }

    /**
     * Obtiene y valida la especialidad.
     */
    private Especialidad buscarEspecialidadActiva(
            Long idEspecialidad
    ) {

        Especialidad especialidad =
                especialidadRepository
                        .findById(
                                idEspecialidad
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La especialidad seleccionada no existe."
                                )
                        );

        if (!Boolean.TRUE.equals(
                especialidad.getEstado()
        )) {

            throw new IllegalStateException(
                    "La especialidad seleccionada está inactiva."
            );
        }

        return especialidad;
    }

    /**
     * Obtiene y valida al médico.
     */
    private Usuario buscarMedico(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad
    ) {

        Usuario medico =
                usuarioRepository
                        .findById(
                                idMedico
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "El médico seleccionado no existe."
                                )
                        );

        if (!Boolean.TRUE.equals(
                medico.getEstado()
        )) {

            throw new IllegalStateException(
                    "El médico seleccionado está inactivo."
            );
        }

        validarRol(
                medico,
                ROL_MEDICO,
                "El usuario seleccionado no tiene el rol Médico."
        );

        if (medico.getSucursal() == null
                || !Objects.equals(
                medico.getSucursal()
                        .getIdSucursal(),
                idSucursal
        )) {

            throw new IllegalStateException(
                    "El médico no pertenece a la "
                            + "sucursal seleccionada."
            );
        }

        if (medico.getEspecialidad() == null
                || !Objects.equals(
                medico.getEspecialidad()
                        .getIdEspecialidad(),
                idEspecialidad
        )) {

            throw new IllegalStateException(
                    "El médico no pertenece a la "
                            + "especialidad seleccionada."
            );
        }

        return medico;
    }

    /**
     * Valida el rol de un usuario.
     */
    private void validarRol(
            Usuario usuario,
            String rolEsperado,
            String mensajeError
    ) {

        if (usuario.getRol() == null
                || usuario.getRol()
                .getNombreRol() == null
                || !usuario.getRol()
                .getNombreRol()
                .trim()
                .equalsIgnoreCase(
                        rolEsperado
                )) {

            throw new IllegalStateException(
                    mensajeError
            );
        }
    }

    /**
     * Comprueba que el horario pertenezca al médico,
     * sucursal y especialidad seleccionados.
     */
    private void validarDisponibilidadSeleccionada(
            DisponibilidadMedico disponibilidad,
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad
    ) {

        if (disponibilidad.getMedico() == null
                || !Objects.equals(
                disponibilidad.getMedico()
                        .getIdUsuario(),
                idMedico
        )) {

            throw new IllegalStateException(
                    "El horario no pertenece al médico seleccionado."
            );
        }

        if (disponibilidad.getSucursal() == null
                || !Objects.equals(
                disponibilidad.getSucursal()
                        .getIdSucursal(),
                idSucursal
        )) {

            throw new IllegalStateException(
                    "El horario no pertenece a la "
                            + "sucursal seleccionada."
            );
        }

        if (disponibilidad.getEspecialidad() == null
                || !Objects.equals(
                disponibilidad.getEspecialidad()
                        .getIdEspecialidad(),
                idEspecialidad
        )) {

            throw new IllegalStateException(
                    "El horario no pertenece a la "
                            + "especialidad seleccionada."
            );
        }

        if (disponibilidad.getFecha()
                .isBefore(
                        LocalDate.now()
                )) {

            throw new IllegalStateException(
                    "No se puede reservar una fecha anterior."
            );
        }

        if (disponibilidad.getFecha()
                .isEqual(
                        LocalDate.now()
                )
                && disponibilidad.getHoraInicio()
                .isBefore(
                        LocalTime.now()
                )) {

            throw new IllegalStateException(
                    "El horario seleccionado ya pasó."
            );
        }
    }
}