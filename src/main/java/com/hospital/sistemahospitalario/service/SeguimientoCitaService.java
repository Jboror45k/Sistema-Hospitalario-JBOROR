package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.SeguimientoCitaForm;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.ConsultaMedica;
import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.model.SolicitudSeguimiento;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.ConsultaMedicaRepository;
import com.hospital.sistemahospitalario.repository.SolicitudSeguimientoRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * =========================================================
 * SERVICE: Cita de Seguimiento
 * =========================================================
 *
 * CU-12: Agendamiento de Cita de Seguimiento.
 *
 * Responsabilidades:
 *
 * - Validar al médico autenticado.
 * - Validar la consulta médica de origen.
 * - Evitar acceso a consultas de otros médicos.
 * - Evitar acceso entre sucursales.
 * - Recuperar paciente, médico, sucursal y especialidad
 *   exclusivamente desde la base de datos.
 * - Consultar horarios disponibles del mismo médico.
 * - Validar que el horario sea futuro.
 * - No permitir citas de seguimiento los domingos.
 * - Validar médico, sucursal y especialidad del horario.
 * - Evitar utilizar horarios ocupados.
 * - Evitar que el médico tenga dos citas activas en la
 *   misma fecha y hora.
 * - Reservar temporalmente el horario.
 * - Crear la cita de seguimiento.
 * - Mantener el flujo normal de pago.
 * - Registrar auditoría.
 *
 * SEGURIDAD:
 *
 * Nunca se confía en paciente, médico, sucursal o
 * especialidad enviados desde el navegador.
 *
 * =========================================================
 */
@Service
public class SeguimientoCitaService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String MODULO_AUDITORIA =
            "CITAS";

    private static final String ACCION_AGENDAR_SEGUIMIENTO =
            "AGENDAR_SEGUIMIENTO";

    private static final String ROL_MEDICO =
            "Médico";


    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final ConsultaMedicaRepository
            consultaMedicaRepository;

    private final CitaRepository
            citaRepository;

    private final SolicitudSeguimientoRepository
            solicitudSeguimientoRepository;

    private final MedicoService
            medicoService;

    private final DisponibilidadMedicoService
            disponibilidadMedicoService;

    private final AuditoriaService
            auditoriaService;

    private final CorreoService
            correoService;

    private final RecordatorioCitaSeguimientoService
            recordatorioCitaSeguimientoService;

    /*
     * Se utiliza exactamente la misma configuración
     * de precio que las citas normales.
     *
     * De esta forma CU-12 no inventa ni confía en un
     * monto enviado desde el formulario.
     */
    private final BigDecimal montoConsultaDefault;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public SeguimientoCitaService(
            ConsultaMedicaRepository consultaMedicaRepository,
            CitaRepository citaRepository,
            SolicitudSeguimientoRepository solicitudSeguimientoRepository,
            MedicoService medicoService,
            DisponibilidadMedicoService disponibilidadMedicoService,
            AuditoriaService auditoriaService,
            CorreoService correoService,
            RecordatorioCitaSeguimientoService recordatorioCitaSeguimientoService,

            @Value("${hospital.consulta.monto-default}")
            BigDecimal montoConsultaDefault
    ) {

        this.consultaMedicaRepository =
                consultaMedicaRepository;

        this.citaRepository =
                citaRepository;

        this.solicitudSeguimientoRepository =
                solicitudSeguimientoRepository;

        this.medicoService =
                medicoService;

        this.disponibilidadMedicoService =
                disponibilidadMedicoService;

        this.auditoriaService =
                auditoriaService;

        this.correoService =
                correoService;

        this.recordatorioCitaSeguimientoService =
                recordatorioCitaSeguimientoService;


        // =================================================
        // VALIDAR CONFIGURACIÓN DE MONTO
        // =================================================

        if (montoConsultaDefault == null
                ||
                montoConsultaDefault.compareTo(
                        BigDecimal.ZERO
                ) <= 0) {

            throw new IllegalArgumentException(
                    "La propiedad hospital.consulta.monto-default "
                            + "debe contener un monto mayor a cero."
            );
        }

        this.montoConsultaDefault =
                montoConsultaDefault.setScale(
                        2,
                        RoundingMode.HALF_UP
                );
    }


    // =====================================================
    // PREPARAR CONSULTA DE ORIGEN
    // =====================================================
    //
    // Se utiliza al abrir el formulario.
    //
    // NO crea ninguna cita.
    // NO reserva ningún horario.
    //
    // FA02:
    // Si el médico vuelve o cancela desde la pantalla,
    // no existe ningún cambio persistido.
    // =====================================================

    @Transactional(readOnly = true)
    public ConsultaMedica prepararSeguimiento(
            Long idConsultaMedica,
            Long idMedicoSesion,
            Long idSucursalSesion
    ) {

        Usuario medico =
                medicoService
                        .validarMedicoAutenticado(
                                idMedicoSesion,
                                idSucursalSesion
                        );

        return obtenerConsultaOrigenSegura(
                idConsultaMedica,
                medico,
                idSucursalSesion
        );
    }


    // =====================================================
    // LISTAR DISPONIBILIDADES PARA SEGUIMIENTO
    // =====================================================

    @Transactional(readOnly = true)
    public List<DisponibilidadMedico>
    listarDisponibilidades(
            Long idConsultaMedica,
            Long idMedicoSesion,
            Long idSucursalSesion
    ) {

        Usuario medico =
                medicoService
                        .validarMedicoAutenticado(
                                idMedicoSesion,
                                idSucursalSesion
                        );

        ConsultaMedica consulta =
                obtenerConsultaOrigenSegura(
                        idConsultaMedica,
                        medico,
                        idSucursalSesion
                );

        Cita citaOrigen =
                consulta.getCita();


        /*
         * CU-12:
         *
         * De las disponibilidades del médico solamente
         * se muestran:
         *
         * - fechas posteriores al día actual;
         * - lunes a sábado;
         * - horarios en estado DISPONIBLE.
         *
         * DisponibilidadMedicoService ya filtra por:
         *
         * - médico;
         * - sucursal;
         * - especialidad;
         * - estado DISPONIBLE.
         *
         * Aquí agregamos las reglas exclusivas de CU-12
         * para no modificar el comportamiento de CU-03.
         */
        return disponibilidadMedicoService
                .listarDisponibilidadesFuturas(
                        medico.getIdUsuario(),

                        citaOrigen
                                .getSucursal()
                                .getIdSucursal(),

                        citaOrigen
                                .getEspecialidad()
                                .getIdEspecialidad()
                )
                .stream()
                .filter(disponibilidad ->
                        disponibilidad.getFecha() != null
                )
                .filter(disponibilidad ->
                        disponibilidad
                                .getFecha()
                                .isAfter(
                                        LocalDate.now()
                                )
                )
                .filter(disponibilidad ->
                        !DayOfWeek.SUNDAY.equals(
                                disponibilidad
                                        .getFecha()
                                        .getDayOfWeek()
                        )
                )
                .toList();
    }


    // =====================================================
    // CU-12
    // LISTAR HORARIOS POR FECHA SELECCIONADA
    // =====================================================
    //
    // Se utiliza cuando el médico selecciona una fecha
    // desde el calendario del formulario de seguimiento.
    //
    // REGLAS:
    //
    // - La fecha es obligatoria.
    // - Debe ser posterior al día actual.
    // - No se permiten domingos.
    // - Se utiliza únicamente el médico autenticado.
    // - Se conserva la sucursal de la sesión.
    // - Se conserva la especialidad de la cita de origen.
    // - Se generan automáticamente los horarios faltantes.
    // - Solo se muestran disponibilidades DISPONIBLES.
    // - No se muestran horas donde el médico ya tenga
    //   otra cita activa.
    //
    // IMPORTANTE:
    //
    // Este método puede crear únicamente registros de
    // DisponibilidadMedico faltantes para la fecha elegida.
    //
    // NO crea una cita.
    // NO reserva ningún horario.
    // NO realiza ningún pago.
    //
    // La reserva definitiva continúa realizándose al
    // confirmar la cita mediante crearSeguimiento().
    //
    // =====================================================

    @Transactional
    public List<DisponibilidadMedico>
    listarHorariosPorFechaSeguimiento(
            Long idConsultaMedica,
            Long idMedicoSesion,
            Long idSucursalSesion,
            LocalDate fecha
    ) {

        // =================================================
        // VALIDAR FECHA
        // =================================================

        if (fecha == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una fecha."
            );
        }


        // =================================================
        // FECHA ESTRICTAMENTE FUTURA
        // =================================================

        if (!fecha.isAfter(
                LocalDate.now()
        )) {

            throw new IllegalArgumentException(
                    "La fecha de la cita de seguimiento "
                            + "debe ser posterior al día de hoy."
            );
        }


        // =================================================
        // DOMINGO NO DISPONIBLE
        // =================================================

        if (DayOfWeek.SUNDAY.equals(
                fecha.getDayOfWeek()
        )) {

            throw new IllegalArgumentException(
                    "No se pueden agendar citas de seguimiento "
                            + "los días domingo."
            );
        }


        // =================================================
        // VALIDAR MÉDICO AUTENTICADO
        // =================================================

        Usuario medico =
                medicoService
                        .validarMedicoAutenticado(
                                idMedicoSesion,
                                idSucursalSesion
                        );


        // =================================================
        // CONSULTA DE ORIGEN SEGURA
        // =================================================

        ConsultaMedica consulta =
                obtenerConsultaOrigenSegura(
                        idConsultaMedica,
                        medico,
                        idSucursalSesion
                );


        // =================================================
        // CITA DE ORIGEN
        // =================================================

        Cita citaOrigen =
                consulta.getCita();


        // =================================================
        // GENERAR HORARIOS FIJOS FALTANTES
        // =================================================
        //
        // CU-12:
        //
        // Lunes a viernes:
        //
        // 07:00 - 08:00
        // 08:00 - 09:00
        //
        // desayuno
        //
        // 09:30 - 10:30
        // 10:30 - 11:30
        // 11:30 - 12:30
        //
        // almuerzo
        //
        // 13:30 - 14:30
        // 14:30 - 15:30
        // 15:30 - 16:30
        //
        // Sábado:
        //
        // 08:00 - 09:00
        // 09:00 - 10:00
        // 10:00 - 11:00
        // 11:00 - 12:00
        //
        // El service de disponibilidad solamente crea los
        // horarios que todavía no existen.
        //
        // =================================================

        List<DisponibilidadMedico> horarios =
                disponibilidadMedicoService
                        .generarHorariosSeguimientoParaFecha(
                                medico.getIdUsuario(),

                                citaOrigen
                                        .getSucursal()
                                        .getIdSucursal(),

                                citaOrigen
                                        .getEspecialidad()
                                        .getIdEspecialidad(),

                                fecha
                        );


        // =================================================
        // ESTADOS QUE BLOQUEAN UN HORARIO
        // =================================================
        //
        // Una cita en cualquiera de estos estados representa
        // que el médico ya tiene comprometida esa hora.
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


        // =================================================
        // FILTRAR HORARIOS REALMENTE LIBRES
        // =================================================
        //
        // La generación anterior devuelve únicamente
        // disponibilidades en estado DISPONIBLE.
        //
        // Aun así se realiza una segunda comprobación
        // contra las citas reales del médico.
        //
        // Así, si por cualquier motivo existe una cita
        // activa para esa fecha y hora, el horario no se
        // mostrará en el calendario.
        //
        // =================================================

        return horarios
                .stream()

                .filter(disponibilidad ->
                        disponibilidad != null
                )

                .filter(disponibilidad ->
                        disponibilidad.getFecha() != null
                )

                .filter(disponibilidad ->
                        fecha.equals(
                                disponibilidad.getFecha()
                        )
                )

                .filter(disponibilidad ->
                        disponibilidad.getHoraInicio() != null
                )

                .filter(disponibilidad ->
                        disponibilidad.getHoraFin() != null
                )

                .filter(disponibilidad ->
                        !citaRepository
                                .existsByMedicoIdUsuarioAndDisponibilidadFechaAndDisponibilidadHoraInicioAndEstadoIn(
                                        medico.getIdUsuario(),

                                        disponibilidad.getFecha(),

                                        disponibilidad.getHoraInicio(),

                                        estadosQueBloqueanHorario
                                )
                )

                .toList();
    }


    // =====================================================
    // CREAR CITA DE SEGUIMIENTO
    // =====================================================

    @Transactional
    public Cita crearSeguimiento(
            Long idConsultaMedica,
            Long idMedicoSesion,
            Long idSucursalSesion,
            SeguimientoCitaForm formulario
    ) {

        // =================================================
        // VALIDAR FORMULARIO
        // =================================================

        validarFormulario(
                formulario
        );


        // =================================================
        // VALIDAR MÉDICO AUTENTICADO
        // =================================================

        Usuario medico =
                medicoService
                        .validarMedicoAutenticado(
                                idMedicoSesion,
                                idSucursalSesion
                        );


        // =================================================
        // CONSULTA MÉDICA ORIGEN
        // =================================================

        ConsultaMedica consultaOrigen =
                obtenerConsultaOrigenSegura(
                        idConsultaMedica,
                        medico,
                        idSucursalSesion
                );


        // =================================================
        // CITA ORIGINAL
        // =================================================

        Cita citaOrigen =
                consultaOrigen.getCita();


        // =================================================
        // OBSERVACIONES
        // RN-CU11-03
        // =================================================

        String observaciones =
                limpiarYValidarObservaciones(
                        formulario.getObservaciones()
                );


        // =================================================
        // DISPONIBILIDAD SELECCIONADA
        // =================================================

        DisponibilidadMedico disponibilidad =
                disponibilidadMedicoService
                        .buscarPorId(
                                formulario
                                        .getIdDisponibilidad()
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalArgumentException(
                                                "El horario seleccionado no existe."
                                        )
                        );


        // =================================================
        // VALIDAR HORARIO
        //
        // Se valida antes de reservar y nuevamente dentro
        // de reservarTemporalmente() mediante bloqueo.
        // =================================================

        validarDisponibilidadSeleccionada(
                disponibilidad,
                citaOrigen,
                medico
        );


        // =================================================
        // VALIDACIÓN ADICIONAL DE CITA ASIGNADA
        // =================================================
        //
        // Es una primera barrera.
        //
        // La protección definitiva contra carrera está
        // dentro de DisponibilidadMedicoService mediante
        // PESSIMISTIC_WRITE.
        // =================================================

        boolean horarioAsignado =
                citaRepository
                        .existsByDisponibilidadIdDisponibilidadAndEstadoIn(
                                formulario.getIdDisponibilidad(),

                                List.of(
                                        EstadoCita.PENDIENTE_PAGO,
                                        EstadoCita.PAGADA,
                                        EstadoCita.PACIENTE_PRESENTE,
                                        EstadoCita.SIGNOS_VITALES,
                                        EstadoCita.ESPERA_CONSULTA,
                                        EstadoCita.CONSULTA_MEDICA,
                                        EstadoCita.EVALUADA_PENDIENTE_CIERRE
                                )
                        );

        if (horarioAsignado) {

            throw new IllegalStateException(
                    "El horario seleccionado ya tiene una cita asignada. "
                            + "Seleccione otro horario disponible."
            );
        }


        // =================================================
        // CU-12
        // VALIDAR AGENDA REAL DEL MÉDICO
        // =================================================
        //
        // La validación anterior revisa el ID exacto de la
        // disponibilidad.
        //
        // Esta segunda validación protege un caso adicional:
        //
        // podrían existir por error dos disponibilidades
        // distintas para el mismo médico, fecha y hora.
        //
        // Por eso también se consulta directamente:
        //
        // - médico;
        // - fecha;
        // - hora de inicio;
        // - estados activos de cita.
        //
        // Esto evita que el médico termine con dos citas
        // activas exactamente en el mismo horario.
        //
        // No bloquean horarios las citas canceladas,
        // expiradas u otros estados que ya no representen
        // una cita activa.
        // =================================================

        boolean medicoTieneCitaEnHorario =
                citaRepository
                        .existsByMedicoIdUsuarioAndDisponibilidadFechaAndDisponibilidadHoraInicioAndEstadoIn(
                                medico.getIdUsuario(),

                                disponibilidad.getFecha(),

                                disponibilidad.getHoraInicio(),

                                List.of(
                                        EstadoCita.PENDIENTE_PAGO,
                                        EstadoCita.PAGADA,
                                        EstadoCita.PACIENTE_PRESENTE,
                                        EstadoCita.SIGNOS_VITALES,
                                        EstadoCita.ESPERA_CONSULTA,
                                        EstadoCita.CONSULTA_MEDICA,
                                        EstadoCita.EVALUADA_PENDIENTE_CIERRE
                                )
                        );

        if (medicoTieneCitaEnHorario) {

            throw new IllegalStateException(
                    "El médico ya tiene una cita asignada "
                            + "en la fecha y hora seleccionadas. "
                            + "Seleccione otro horario disponible."
            );
        }


        // =================================================
        // FA01
        // RESERVA ATÓMICA DEL HORARIO
        // =================================================
        //
        // El service de disponibilidad vuelve a buscar
        // la fila con bloqueo PESSIMISTIC_WRITE.
        //
        // Si otro usuario tomó el horario primero,
        // se producirá IllegalStateException.
        // =================================================

        DisponibilidadMedico disponibilidadReservada =
                disponibilidadMedicoService
                        .reservarTemporalmente(
                                formulario
                                        .getIdDisponibilidad()
                        );


        // =================================================
        // VALIDAR NUEVAMENTE DATOS DEL HORARIO RESERVADO
        // =================================================

        validarDisponibilidadReservada(
                disponibilidadReservada,
                citaOrigen,
                medico
        );


        // =================================================
        // CREAR NUEVA CITA
        // =================================================

        Cita seguimiento =
                new Cita();


        // =================================================
        // RELACIONES SEGURAS
        //
        // Nunca se toman desde formulario.
        // =================================================

        seguimiento.setPaciente(
                citaOrigen.getPaciente()
        );

        seguimiento.setMedico(
                citaOrigen.getMedico()
        );

        seguimiento.setSucursal(
                citaOrigen.getSucursal()
        );

        seguimiento.setEspecialidad(
                citaOrigen.getEspecialidad()
        );

        seguimiento.setDisponibilidad(
                disponibilidadReservada
        );


        // =================================================
        // DATOS PROPIOS DEL SEGUIMIENTO
        // =================================================

        seguimiento.setConsultaOrigen(
                consultaOrigen
        );

        seguimiento.setTipoSeguimiento(
                formulario.getTipoSeguimiento()
        );

        seguimiento.setMotivoConsulta(
                observaciones
        );

        seguimiento.setPrioridad(
                formulario.getPrioridad()
        );


        // =================================================
        // MONTO
        //
        // Se conserva la misma configuración usada
        // actualmente por CU-03.
        //
        // El navegador nunca decide el precio.
        // =================================================

        seguimiento.setMontoConsulta(
                montoConsultaDefault
        );


        // =================================================
        // ESTADO
        //
        // No se modifica manualmente.
        //
        // Cita inicia en PENDIENTE_PAGO mediante su propia
        // configuración y @PrePersist.
        // =================================================


        // =================================================
        // GUARDAR
        // =================================================

        Cita citaGuardada =
                citaRepository
                        .saveAndFlush(
                                seguimiento
                        );


        // =================================================
        // VERIFICAR PERSISTENCIA DEL SEGUIMIENTO
        // =================================================

        if (citaGuardada.getIdCita() == null) {

            throw new IllegalStateException(
                    "No fue posible registrar la cita de seguimiento."
            );
        }

        if (!citaGuardada.esSeguimiento()) {

            throw new IllegalStateException(
                    "La cita fue registrada sin la información "
                            + "de seguimiento requerida."
            );
        }


        // =================================================
        // CU-12
        // MARCAR SOLICITUD DE SEGUIMIENTO COMO AGENDADA
        // =================================================
        //
        // Si la cita fue creada desde una solicitud pendiente
        // generada en CU-08, se actualiza esa solicitud dentro
        // de la misma transacción.
        //
        // Si cualquier operación posterior falla y la
        // transacción se revierte, tanto la cita como el cambio
        // de estado de la solicitud se revierten juntos.
        //
        // No se crea una solicitud nueva desde aquí.
        // =================================================

        SolicitudSeguimiento solicitudPendiente =
                solicitudSeguimientoRepository
                        .findFirstByConsultaMedicaIdConsultaMedicaAndEstadoOrderByFechaHoraCreacionDesc(
                                consultaOrigen.getIdConsultaMedica(),
                                SolicitudSeguimiento.EstadoSeguimiento.PENDIENTE_AGENDAMIENTO
                        )
                        .orElse(null);

        if (solicitudPendiente != null) {

            solicitudPendiente.marcarAgendado();

            solicitudSeguimientoRepository
                    .saveAndFlush(
                            solicitudPendiente
                    );
        }


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                medico,
                citaGuardada,
                consultaOrigen
        );


        // =================================================
        // CU-12
        // RECORDATORIO PERSISTENTE
        // RN-CU11-05
        // RNF-020 / RNF-032
        // =================================================
        //
        // Se registra dentro de la misma transacción que
        // crea la cita. Si esta programación falla, también
        // se revierte la creación de la cita para evitar
        // dejar un seguimiento sin su recordatorio.
        //
        // El correo del recordatorio NO se envía aquí.
        // El scheduler persistente lo procesará cuando
        // llegue la fecha programada.
        // =================================================

        recordatorioCitaSeguimientoService
                .programarRecordatorio(
                        citaGuardada
                );


        // =================================================
        // CU-12
        // CORREO DE CONFIRMACIÓN
        // RN-CU11-04
        // =================================================
        //
        // La cita NO debe perderse si el correo falla.
        // Por eso MailException se captura dentro de esta
        // operación y no se propaga hacia la transacción.
        //
        // El recordatorio tampoco se envía aquí.
        // Ya quedó registrado en la cola persistente y será
        // procesado por RecordatorioCitaSeguimientoService.
        // =================================================

        try {

            correoService
                    .enviarConfirmacionCitaSeguimiento(
                            citaGuardada
                    );

        } catch (MailException ex) {

            System.err.println(
                    "La cita de seguimiento #"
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


    // =====================================================
    // LISTAR SEGUIMIENTOS DE UNA CONSULTA
    // =====================================================

    @Transactional(readOnly = true)
    public List<Cita> listarSeguimientos(
            Long idConsultaMedica,
            Long idMedicoSesion,
            Long idSucursalSesion
    ) {

        Usuario medico =
                medicoService
                        .validarMedicoAutenticado(
                                idMedicoSesion,
                                idSucursalSesion
                        );

        ConsultaMedica consulta =
                obtenerConsultaOrigenSegura(
                        idConsultaMedica,
                        medico,
                        idSucursalSesion
                );

        return citaRepository
                .findByConsultaOrigenIdConsultaMedicaOrderByFechaCreacionDesc(
                        consulta.getIdConsultaMedica()
                );
    }


    // =====================================================
    // OBTENER CONSULTA ORIGEN SEGURA
    // =====================================================

    private ConsultaMedica obtenerConsultaOrigenSegura(
            Long idConsultaMedica,
            Usuario medico,
            Long idSucursalSesion
    ) {

        // =================================================
        // ID
        // =================================================

        if (idConsultaMedica == null
                ||
                idConsultaMedica <= 0) {

            throw new IllegalArgumentException(
                    "La consulta médica de origen es obligatoria."
            );
        }


        // =================================================
        // MÉDICO
        // =================================================

        if (medico == null
                ||
                medico.getIdUsuario() == null
                ||
                medico.getIdUsuario() <= 0) {

            throw new IllegalStateException(
                    "No fue posible identificar al médico autenticado."
            );
        }


        // =================================================
        // BUSCAR CONSULTA
        // =================================================

        ConsultaMedica consulta =
                consultaMedicaRepository
                        .findByIdConsultaMedica(
                                idConsultaMedica
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "La consulta médica indicada no existe."
                                        )
                        );


        // =================================================
        // ESTADO DE CONSULTA
        // =================================================
        //
        // El documento permite:
        //
        // - EN_CURSO
        // - FINALIZADA
        //
        // No se inventa un límite de días para
        // "recientemente finalizada", porque el requisito
        // disponible no define un número exacto.
        // =================================================

        if (!consulta.estaEnCurso()
                &&
                !consulta.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica no se encuentra en un estado "
                            + "válido para agendar seguimiento."
            );
        }


        // =================================================
        // VALIDAR MÉDICO PROPIETARIO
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
        // CITA DE ORIGEN
        // =================================================

        Cita citaOrigen =
                consulta.getCita();

        if (citaOrigen == null
                ||
                citaOrigen.getIdCita() == null
                ||
                citaOrigen.getIdCita() <= 0) {

            throw new IllegalStateException(
                    "La consulta médica no tiene una cita "
                            + "de origen válida."
            );
        }


        // =================================================
        // MÉDICO DE LA CITA
        // =================================================

        if (citaOrigen.getMedico() == null
                ||
                citaOrigen.getMedico()
                        .getIdUsuario() == null
                ||
                !citaOrigen.getMedico()
                        .getIdUsuario()
                        .equals(
                                medico.getIdUsuario()
                        )) {

            throw new IllegalStateException(
                    "La cita de origen no pertenece "
                            + "al médico autenticado."
            );
        }


        // =================================================
        // SUCURSAL
        // =================================================

        if (citaOrigen.getSucursal() == null
                ||
                citaOrigen.getSucursal()
                        .getIdSucursal() == null
                ||
                !citaOrigen.getSucursal()
                        .getIdSucursal()
                        .equals(
                                idSucursalSesion
                        )) {

            throw new IllegalStateException(
                    "La consulta médica pertenece a otra sucursal."
            );
        }


        // =================================================
        // PACIENTE
        // =================================================

        if (citaOrigen.getPaciente() == null
                ||
                citaOrigen.getPaciente()
                        .getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La consulta médica no tiene un paciente válido."
            );
        }


        // =================================================
        // ESPECIALIDAD
        // =================================================

        if (citaOrigen.getEspecialidad() == null
                ||
                citaOrigen.getEspecialidad()
                        .getIdEspecialidad() == null) {

            throw new IllegalStateException(
                    "La consulta médica no tiene una "
                            + "especialidad válida."
            );
        }


        return consulta;
    }


    // =====================================================
    // VALIDAR FORMULARIO
    // =====================================================

    private void validarFormulario(
            SeguimientoCitaForm formulario
    ) {

        if (formulario == null) {

            throw new IllegalArgumentException(
                    "Los datos de la cita de seguimiento "
                            + "son obligatorios."
            );
        }


        // =================================================
        // RN-CU11-01
        // TIPO OBLIGATORIO
        // =================================================

        if (formulario.getTipoSeguimiento() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar el tipo de seguimiento."
            );
        }


        // =================================================
        // RN-CU11-02
        // HORARIO OBLIGATORIO
        // =================================================

        if (formulario.getIdDisponibilidad() == null
                ||
                formulario.getIdDisponibilidad() <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una fecha y hora válida."
            );
        }


        // =================================================
        // RN-CU11-03
        // OBSERVACIONES
        // =================================================

        limpiarYValidarObservaciones(
                formulario.getObservaciones()
        );


        // =================================================
        // PRIORIDAD
        // =================================================

        if (formulario.getPrioridad() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar la prioridad de la cita."
            );
        }
    }


    // =====================================================
    // OBSERVACIONES
    // RN-CU11-03
    // =====================================================

    private String limpiarYValidarObservaciones(
            String observaciones
    ) {

        if (observaciones == null
                ||
                observaciones.isBlank()) {

            throw new IllegalArgumentException(
                    "Las observaciones del seguimiento son obligatorias."
            );
        }

        String observacionesLimpias =
                observaciones.trim();

        if (observacionesLimpias.length() < 10
                ||
                observacionesLimpias.length() > 2000) {

            throw new IllegalArgumentException(
                    "Las observaciones deben contener "
                            + "entre 10 y 2000 caracteres."
            );
        }

        return observacionesLimpias;
    }


    // =====================================================
    // VALIDAR DISPONIBILIDAD SELECCIONADA
    // =====================================================

    private void validarDisponibilidadSeleccionada(
            DisponibilidadMedico disponibilidad,
            Cita citaOrigen,
            Usuario medico
    ) {

        if (disponibilidad == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un horario válido."
            );
        }

        if (citaOrigen == null) {

            throw new IllegalStateException(
                    "No fue posible identificar la cita de origen."
            );
        }


        // =================================================
        // DISPONIBLE
        // =================================================

        if (!disponibilidad.estaDisponible()) {

            throw new IllegalStateException(
                    "El horario seleccionado ya no está disponible."
            );
        }


        // =================================================
        // MISMO MÉDICO
        // =================================================

        if (disponibilidad.getMedico() == null
                ||
                disponibilidad.getMedico()
                        .getIdUsuario() == null
                ||
                !disponibilidad.getMedico()
                        .getIdUsuario()
                        .equals(
                                medico.getIdUsuario()
                        )) {

            throw new IllegalStateException(
                    "El horario seleccionado no pertenece "
                            + "al médico de la consulta."
            );
        }


        // =================================================
        // MISMA SUCURSAL
        // =================================================

        if (disponibilidad.getSucursal() == null
                ||
                disponibilidad.getSucursal()
                        .getIdSucursal() == null
                ||
                citaOrigen.getSucursal() == null
                ||
                citaOrigen.getSucursal()
                        .getIdSucursal() == null
                ||
                !disponibilidad.getSucursal()
                        .getIdSucursal()
                        .equals(
                                citaOrigen.getSucursal()
                                        .getIdSucursal()
                        )) {

            throw new IllegalStateException(
                    "El horario seleccionado pertenece "
                            + "a otra sucursal."
            );
        }


        // =================================================
        // MISMA ESPECIALIDAD
        // =================================================

        if (disponibilidad.getEspecialidad() == null
                ||
                disponibilidad.getEspecialidad()
                        .getIdEspecialidad() == null
                ||
                citaOrigen.getEspecialidad() == null
                ||
                citaOrigen.getEspecialidad()
                        .getIdEspecialidad() == null
                ||
                !disponibilidad.getEspecialidad()
                        .getIdEspecialidad()
                        .equals(
                                citaOrigen.getEspecialidad()
                                        .getIdEspecialidad()
                        )) {

            throw new IllegalStateException(
                    "El horario seleccionado no corresponde "
                            + "a la especialidad de la consulta."
            );
        }


        // =================================================
        // RN-CU11-02
        // FECHA/HORA FUTURA
        // =================================================

        validarFechaHoraFutura(
                disponibilidad
        );
    }


    // =====================================================
    // VALIDAR DISPONIBILIDAD DESPUÉS DE RESERVAR
    // =====================================================

    private void validarDisponibilidadReservada(
            DisponibilidadMedico disponibilidad,
            Cita citaOrigen,
            Usuario medico
    ) {

        if (disponibilidad == null) {

            throw new IllegalStateException(
                    "No fue posible reservar el horario seleccionado."
            );
        }

        if (disponibilidad.getMedico() == null
                ||
                disponibilidad.getMedico()
                        .getIdUsuario() == null
                ||
                !disponibilidad.getMedico()
                        .getIdUsuario()
                        .equals(
                                medico.getIdUsuario()
                        )) {

            throw new IllegalStateException(
                    "El horario reservado no pertenece "
                            + "al médico correspondiente."
            );
        }

        if (disponibilidad.getSucursal() == null
                ||
                disponibilidad.getSucursal()
                        .getIdSucursal() == null
                ||
                citaOrigen.getSucursal() == null
                ||
                !disponibilidad.getSucursal()
                        .getIdSucursal()
                        .equals(
                                citaOrigen.getSucursal()
                                        .getIdSucursal()
                        )) {

            throw new IllegalStateException(
                    "El horario reservado pertenece a otra sucursal."
            );
        }

        if (disponibilidad.getEspecialidad() == null
                ||
                disponibilidad.getEspecialidad()
                        .getIdEspecialidad() == null
                ||
                citaOrigen.getEspecialidad() == null
                ||
                !disponibilidad.getEspecialidad()
                        .getIdEspecialidad()
                        .equals(
                                citaOrigen.getEspecialidad()
                                        .getIdEspecialidad()
                        )) {

            throw new IllegalStateException(
                    "El horario reservado pertenece "
                            + "a otra especialidad."
            );
        }

        validarFechaHoraFutura(
                disponibilidad
        );
    }


    // =====================================================
    // VALIDAR FECHA/HORA FUTURA
    // RN-CU11-02
    //
    // REGLAS CU-12:
    //
    // - La fecha debe ser posterior al día actual.
    // - No se permiten citas de seguimiento los domingos.
    // - La fecha y hora deben encontrarse en el futuro.
    // =====================================================

    private void validarFechaHoraFutura(
            DisponibilidadMedico disponibilidad
    ) {

        if (disponibilidad.getFecha() == null
                ||
                disponibilidad.getHoraInicio() == null) {

            throw new IllegalStateException(
                    "El horario seleccionado no tiene "
                            + "una fecha y hora válidas."
            );
        }


        LocalDate fecha =
                disponibilidad.getFecha();


        // =================================================
        // FECHA ESTRICTAMENTE FUTURA
        // =================================================

        if (!fecha.isAfter(
                LocalDate.now()
        )) {

            throw new IllegalStateException(
                    "La fecha de la cita de seguimiento "
                            + "debe ser posterior al día de hoy."
            );
        }


        // =================================================
        // DOMINGO NO DISPONIBLE
        // =================================================

        if (DayOfWeek.SUNDAY.equals(
                fecha.getDayOfWeek()
        )) {

            throw new IllegalStateException(
                    "No se pueden agendar citas de seguimiento "
                            + "los días domingo."
            );
        }


        // =================================================
        // FECHA Y HORA FUTURAS
        // =================================================

        LocalDateTime fechaHora =
                LocalDateTime.of(
                        fecha,
                        disponibilidad.getHoraInicio()
                );

        if (!fechaHora.isAfter(
                LocalDateTime.now()
        )) {

            throw new IllegalStateException(
                    "La fecha y hora del seguimiento "
                            + "deben ser futuras."
            );
        }
    }


    // =====================================================
    // AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario medico,
            Cita seguimiento,
            ConsultaMedica consultaOrigen
    ) {

        if (medico == null
                ||
                medico.getIdUsuario() == null) {

            throw new IllegalStateException(
                    "No fue posible identificar al médico "
                            + "responsable del seguimiento."
            );
        }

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

                ACCION_AGENDAR_SEGUIMIENTO,

                "CITA",

                seguimiento != null
                        ? seguimiento.getIdCita()
                        : null,

                "El médico agendó la cita de seguimiento #"
                        + (
                        seguimiento != null
                                ? seguimiento.getIdCita()
                                : "N/A"
                )
                        + " desde la consulta médica #"
                        + (
                        consultaOrigen != null
                                ? consultaOrigen
                                .getIdConsultaMedica()
                                : "N/A"
                )
                        + "."
        );
    }
}