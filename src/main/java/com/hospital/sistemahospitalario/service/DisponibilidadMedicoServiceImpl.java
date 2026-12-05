
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.model.DisponibilidadMedico.EstadoDisponibilidad;
import com.hospital.sistemahospitalario.model.Especialidad;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.DisponibilidadMedicoRepository;
import com.hospital.sistemahospitalario.repository.EventoAgendaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO:
 * Disponibilidad médica
 * =========================================================
 *
 * Contiene la lógica necesaria para:
 *
 * - Consultar fechas disponibles.
 * - Consultar horarios disponibles.
 * - Generar horarios de seguimiento.
 * - Reservar temporalmente un horario.
 * - Liberar una reserva.
 * - Liberar reservas vencidas.
 * - Cambiar horarios durante una reasignación médica.
 *
 * Se utiliza en:
 *
 * - CU-03: Agendamiento de citas.
 * - CU-05: Recepción y Verificación de Cita.
 * - CU-12: Agendamiento de Cita de Seguimiento.
 * - CU-16: Gestión de Agenda Médica.
 *
 * =========================================================
 */
@Service
public class DisponibilidadMedicoServiceImpl
        implements DisponibilidadMedicoService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    /**
     * Duración máxima de una reserva temporal antes
     * de que el paciente complete el pago.
     */
    private static final long MINUTOS_RESERVA = 5;

    // =====================================================
    // CU-12 - HORARIOS OFICIALES
    // =====================================================

    private static final LocalTime HORA_07_00 =
            LocalTime.of(7, 0);

    private static final LocalTime HORA_08_00 =
            LocalTime.of(8, 0);

    private static final LocalTime HORA_09_00 =
            LocalTime.of(9, 0);

    private static final LocalTime HORA_09_30 =
            LocalTime.of(9, 30);

    private static final LocalTime HORA_10_00 =
            LocalTime.of(10, 0);

    private static final LocalTime HORA_10_30 =
            LocalTime.of(10, 30);

    private static final LocalTime HORA_11_00 =
            LocalTime.of(11, 0);

    private static final LocalTime HORA_11_30 =
            LocalTime.of(11, 30);

    private static final LocalTime HORA_12_00 =
            LocalTime.of(12, 0);

    private static final LocalTime HORA_12_30 =
            LocalTime.of(12, 30);

    private static final LocalTime HORA_13_30 =
            LocalTime.of(13, 30);

    private static final LocalTime HORA_14_30 =
            LocalTime.of(14, 30);

    private static final LocalTime HORA_15_30 =
            LocalTime.of(15, 30);

    private static final LocalTime HORA_16_30 =
            LocalTime.of(16, 30);

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final DisponibilidadMedicoRepository
            disponibilidadMedicoRepository;

    private final EntityManager entityManager;

    // =====================================================
    // CU-16 - EVENTOS DE LA AGENDA MÉDICA
    // =====================================================

    private final EventoAgendaRepository eventoAgendaRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public DisponibilidadMedicoServiceImpl(
            DisponibilidadMedicoRepository disponibilidadMedicoRepository,
            EntityManager entityManager,
            EventoAgendaRepository eventoAgendaRepository
    ) {

        this.disponibilidadMedicoRepository =
                disponibilidadMedicoRepository;

        this.entityManager = entityManager;

        this.eventoAgendaRepository = eventoAgendaRepository;
    }

    // =====================================================
    // CU-03 / CU-12
    // GENERAR HORARIOS OFICIALES DEL MÉDICO
    // =====================================================
    //
    // Agenda general compartida por:
    //
    // - CU-03: cita normal.
    // - CU-12: cita de seguimiento.
    //
    // Ambos casos utilizan exactamente los mismos bloques.
    //
    // =====================================================

    @Override
    @Transactional
    public List<DisponibilidadMedico> generarHorariosParaFecha(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fecha
    ) {

        // =================================================
        // VALIDAR IDENTIFICADORES
        // =================================================

        if (idMedico == null || idMedico <= 0) {
            throw new IllegalArgumentException(
                    "El médico es obligatorio para generar los horarios."
            );
        }

        if (idSucursal == null || idSucursal <= 0) {
            throw new IllegalArgumentException(
                    "La sucursal es obligatoria para generar los horarios."
            );
        }

        if (idEspecialidad == null || idEspecialidad <= 0) {
            throw new IllegalArgumentException(
                    "La especialidad es obligatoria para generar los horarios."
            );
        }

        // =================================================
        // VALIDAR FECHA
        // =================================================

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha es obligatoria para generar los horarios."
            );
        }

        /*
         * CU-03 puede utilizar el día actual siempre que
         * posteriormente se filtren las horas que ya pasaron.
         *
         * Por eso solamente se rechazan fechas anteriores.
         */
        if (fecha.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "No se pueden generar horarios en una fecha anterior."
            );
        }

        // =================================================
        // DOMINGO
        // =================================================

        if (DayOfWeek.SUNDAY.equals(fecha.getDayOfWeek())) {
            return List.of();
        }

        // =================================================
        // RECUPERAR MÉDICO
        // =================================================

        Usuario medico = entityManager.find(
                Usuario.class,
                idMedico
        );

        if (medico == null) {
            throw new IllegalArgumentException(
                    "El médico indicado no existe."
            );
        }

        // =================================================
        // RECUPERAR SUCURSAL
        // =================================================

        Sucursal sucursal = entityManager.find(
                Sucursal.class,
                idSucursal
        );

        if (sucursal == null) {
            throw new IllegalArgumentException(
                    "La sucursal indicada no existe."
            );
        }

        // =================================================
        // RECUPERAR ESPECIALIDAD
        // =================================================

        Especialidad especialidad = entityManager.find(
                Especialidad.class,
                idEspecialidad
        );

        if (especialidad == null) {
            throw new IllegalArgumentException(
                    "La especialidad indicada no existe."
            );
        }

        // =================================================
        // DETERMINAR HORARIOS OFICIALES DEL DÍA
        // =================================================

        List<LocalTime[]> rangos =
                obtenerRangosSeguimiento(fecha.getDayOfWeek());

        // =================================================
        // CREAR SOLAMENTE HORARIOS FALTANTES
        // =================================================

        List<DisponibilidadMedico> nuevosHorarios =
                new ArrayList<>();

        for (LocalTime[] rango : rangos) {

            LocalTime horaInicio = rango[0];
            LocalTime horaFin = rango[1];

            boolean yaExiste =
                    disponibilidadMedicoRepository
                            .existsByMedicoIdUsuarioAndFechaAndHoraInicioAndHoraFin(
                                    idMedico,
                                    fecha,
                                    horaInicio,
                                    horaFin
                            );

            if (yaExiste) {
                continue;
            }

            DisponibilidadMedico disponibilidad =
                    new DisponibilidadMedico(
                            medico,
                            sucursal,
                            especialidad,
                            fecha,
                            horaInicio,
                            horaFin
                    );

            nuevosHorarios.add(disponibilidad);
        }

        // =================================================
        // GUARDAR HORARIOS NUEVOS
        // =================================================

        if (!nuevosHorarios.isEmpty()) {
            disponibilidadMedicoRepository.saveAllAndFlush(
                    nuevosHorarios
            );
        }

        // =================================================
        // DEVOLVER SOLO DISPONIBLES
        // =================================================

        return filtrarEventos(
                disponibilidadMedicoRepository
                        .findByMedicoIdUsuarioAndSucursalIdSucursalAndEspecialidadIdEspecialidadAndFechaAndEstadoOrderByHoraInicioAsc(
                                idMedico,
                                idSucursal,
                                idEspecialidad,
                                fecha,
                                EstadoDisponibilidad.DISPONIBLE
                        )
        );
    }

    // =====================================================
    // DISPONIBILIDADES FUTURAS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<DisponibilidadMedico> listarDisponibilidadesFuturas(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad
    ) {

        if (idMedico == null
                || idSucursal == null
                || idEspecialidad == null) {

            return List.of();
        }

        return filtrarEventos(
                disponibilidadMedicoRepository
                        .findByMedicoIdUsuarioAndSucursalIdSucursalAndEspecialidadIdEspecialidadAndFechaGreaterThanEqualAndEstadoOrderByFechaAscHoraInicioAsc(
                                idMedico,
                                idSucursal,
                                idEspecialidad,
                                LocalDate.now(),
                                EstadoDisponibilidad.DISPONIBLE
                        )
        );
    }

    // =====================================================
    // HORARIOS DISPONIBLES POR FECHA
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<DisponibilidadMedico> listarHorariosDisponibles(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fecha
    ) {

        if (idMedico == null
                || idSucursal == null
                || idEspecialidad == null
                || fecha == null) {

            return List.of();
        }

        if (fecha.isBefore(LocalDate.now())) {
            return List.of();
        }

        return filtrarEventos(
                disponibilidadMedicoRepository
                        .findByMedicoIdUsuarioAndSucursalIdSucursalAndEspecialidadIdEspecialidadAndFechaAndEstadoOrderByHoraInicioAsc(
                                idMedico,
                                idSucursal,
                                idEspecialidad,
                                fecha,
                                EstadoDisponibilidad.DISPONIBLE
                        )
        );
    }

    // =====================================================
    // CU-12
    // GENERAR HORARIOS DE SEGUIMIENTO PARA UNA FECHA
    // =====================================================
    //
    // LUNES A VIERNES:
    //
    // 07:00 - 08:00
    // 08:00 - 09:00
    //
    // 09:00 - 09:30
    // DESAYUNO
    //
    // 09:30 - 10:30
    // 10:30 - 11:30
    // 11:30 - 12:30
    //
    // 12:30 - 13:30
    // ALMUERZO
    //
    // 13:30 - 14:30
    // 14:30 - 15:30
    // 15:30 - 16:30
    //
    // 16:30 - 17:00
    // MARGEN ADMINISTRATIVO
    //
    // SÁBADO:
    //
    // 08:00 - 09:00
    // 09:00 - 10:00
    // 10:00 - 11:00
    // 11:00 - 12:00
    //
    // DOMINGO:
    //
    // NO SE GENERAN HORARIOS.
    //
    // =====================================================

    @Override
    @Transactional
    public List<DisponibilidadMedico>
    generarHorariosSeguimientoParaFecha(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fecha
    ) {

        // =================================================
        // CU-12 - REGLA EXCLUSIVA DEL SEGUIMIENTO
        // =================================================
        //
        // El seguimiento solo puede programarse
        // a partir del día siguiente.
        //
        // =================================================

        if (fecha == null) {
            throw new IllegalArgumentException(
                    "La fecha es obligatoria para generar los horarios."
            );
        }

        if (!fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "La fecha del seguimiento debe ser posterior al día de hoy."
            );
        }

        if (DayOfWeek.SUNDAY.equals(fecha.getDayOfWeek())) {
            throw new IllegalArgumentException(
                    "No se generan horarios de seguimiento los domingos."
            );
        }

        // =================================================
        // UTILIZAR AGENDA GENERAL
        // =================================================

        return generarHorariosParaFecha(
                idMedico,
                idSucursal,
                idEspecialidad,
                fecha
        );
    }

    // =====================================================
    // CU-12 - DEFINIR RANGOS DE ATENCIÓN
    // =====================================================

    private List<LocalTime[]> obtenerRangosSeguimiento(
            DayOfWeek dia
    ) {

        // =================================================
        // DOMINGO
        // =================================================

        if (dia == null || DayOfWeek.SUNDAY.equals(dia)) {
            return List.of();
        }

        // =================================================
        // SÁBADO
        // =================================================

        if (DayOfWeek.SATURDAY.equals(dia)) {
            return List.of(
                    new LocalTime[]{
                            HORA_08_00,
                            HORA_09_00
                    },

                    new LocalTime[]{
                            HORA_09_00,
                            HORA_10_00
                    },

                    new LocalTime[]{
                            HORA_10_00,
                            HORA_11_00
                    },

                    new LocalTime[]{
                            HORA_11_00,
                            HORA_12_00
                    }
            );
        }

        // =================================================
        // LUNES A VIERNES
        // =================================================

        return List.of(
                new LocalTime[]{
                        HORA_07_00,
                        HORA_08_00
                },

                new LocalTime[]{
                        HORA_08_00,
                        HORA_09_00
                },

                /*
                 * 09:00 - 09:30
                 *
                 * DESAYUNO.
                 *
                 * No se genera disponibilidad.
                 */

                new LocalTime[]{
                        HORA_09_30,
                        HORA_10_30
                },

                new LocalTime[]{
                        HORA_10_30,
                        HORA_11_30
                },

                new LocalTime[]{
                        HORA_11_30,
                        HORA_12_30
                },

                /*
                 * 12:30 - 13:30
                 *
                 * ALMUERZO.
                 *
                 * No se genera disponibilidad.
                 */

                new LocalTime[]{
                        HORA_13_30,
                        HORA_14_30
                },

                new LocalTime[]{
                        HORA_14_30,
                        HORA_15_30
                },

                new LocalTime[]{
                        HORA_15_30,
                        HORA_16_30
                }

                /*
                 * 16:30 - 17:00
                 *
                 * MARGEN ADMINISTRATIVO.
                 *
                 * No se genera disponibilidad.
                 */
        );
    }

    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<DisponibilidadMedico> buscarPorId(
            Long idDisponibilidad
    ) {

        if (idDisponibilidad == null
                || idDisponibilidad <= 0) {

            return Optional.empty();
        }

        return disponibilidadMedicoRepository.findById(
                idDisponibilidad
        );
    }

    // =====================================================
    // RESERVAR TEMPORALMENTE
    // CU-03 / CU-16
    // =====================================================
    //
    // Los eventos y las reservas deben bloquear
    // primero al médico.
    //
    // Después se bloquea la disponibilidad.
    //
    // =====================================================

    @Override
    @Transactional
    public DisponibilidadMedico reservarTemporalmente(
            Long idDisponibilidad
    ) {

        // =================================================
        // VALIDAR IDENTIFICADOR
        // =================================================

        if (idDisponibilidad == null
                || idDisponibilidad <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un horario válido."
            );
        }

        // =================================================
        // IDENTIFICAR AL MÉDICO
        // =================================================

        DisponibilidadMedico referencia =
                disponibilidadMedicoRepository
                        .findById(idDisponibilidad)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "El horario seleccionado no existe."
                                )
                        );

        if (referencia.getMedico() == null
                || referencia.getMedico().getIdUsuario() == null) {

            throw new IllegalStateException(
                    "El horario no tiene un médico válido."
            );
        }

        Long idMedico =
                referencia.getMedico().getIdUsuario();

        // =================================================
        // CU-16 - BLOQUEAR PRIMERO AL MÉDICO
        // =================================================

        Usuario medicoBloqueado = entityManager.find(
                Usuario.class,
                idMedico,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (medicoBloqueado == null) {
            throw new IllegalStateException(
                    "El médico seleccionado ya no existe."
            );
        }

        // =================================================
        // BLOQUEAR LA DISPONIBILIDAD
        // =================================================

        DisponibilidadMedico disponibilidad =
                disponibilidadMedicoRepository
                        .buscarPorIdParaActualizar(
                                idDisponibilidad
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "El horario seleccionado no existe."
                                )
                        );

        // =================================================
        // VALIDAR MÉDICO DEL HORARIO
        // =================================================

        if (disponibilidad.getMedico() == null
                || !idMedico.equals(
                disponibilidad.getMedico().getIdUsuario()
        )) {

            throw new IllegalStateException(
                    "La asignación del horario cambió. "
                            + "Intente nuevamente."
            );
        }

        // =================================================
        // LIBERAR RESERVA VENCIDA
        // =================================================

        if (disponibilidad.reservaExpirada(
                LocalDateTime.now()
        )) {

            disponibilidad.liberar();
        }

        // =================================================
        // VERIFICAR DISPONIBILIDAD
        // =================================================

        if (!disponibilidad.estaDisponible()) {

            throw new IllegalStateException(
                    "El horario seleccionado ya no está disponible."
            );
        }

        // =================================================
        // CU-16 - COMPROBAR EVENTOS
        // =================================================

        if (estaBloqueadoPorEvento(disponibilidad)) {

            throw new IllegalStateException(
                    "El médico tiene un evento registrado "
                            + "en este horario. Seleccione otro."
            );
        }

        // =================================================
        // CREAR RESERVA TEMPORAL
        // =================================================

        LocalDateTime limiteReserva =
                LocalDateTime.now()
                        .plusMinutes(MINUTOS_RESERVA);

        disponibilidad.reservarHasta(limiteReserva);

        return disponibilidadMedicoRepository.save(
                disponibilidad
        );
    }

    // =====================================================
    // LIBERAR RESERVA
    // CU-03
    // =====================================================

    @Override
    @Transactional
    public void liberarReserva(
            Long idDisponibilidad
    ) {

        if (idDisponibilidad == null
                || idDisponibilidad <= 0) {

            return;
        }

        DisponibilidadMedico disponibilidad =
                disponibilidadMedicoRepository
                        .buscarPorIdParaActualizar(
                                idDisponibilidad
                        )
                        .orElse(null);

        if (disponibilidad == null) {
            return;
        }

        if (EstadoDisponibilidad.RESERVADO.equals(
                disponibilidad.getEstado()
        )) {

            disponibilidad.liberar();

            disponibilidadMedicoRepository.save(
                    disponibilidad
            );
        }
    }

    // =====================================================
    // LIBERAR RESERVAS VENCIDAS
    // CU-03
    // =====================================================

    @Override
    @Transactional
    public void liberarReservasVencidas() {

        List<DisponibilidadMedico> reservasVencidas =
                disponibilidadMedicoRepository
                        .findByEstadoAndReservadoHastaLessThanEqual(
                                EstadoDisponibilidad.RESERVADO,
                                LocalDateTime.now()
                        );

        for (DisponibilidadMedico disponibilidad
                : reservasVencidas) {

            disponibilidad.liberar();
        }

        if (!reservasVencidas.isEmpty()) {

            disponibilidadMedicoRepository.saveAll(
                    reservasVencidas
            );
        }
    }

    // =====================================================
    // FA07
    // CAMBIAR DISPONIBILIDAD POR REASIGNACIÓN
    // =====================================================

    @Override
    @Transactional
    public DisponibilidadMedico
    cambiarDisponibilidadPorReasignacion(
            Long idDisponibilidadActual,
            Long idNuevaDisponibilidad
    ) {

        // =================================================
        // VALIDAR IDENTIFICADORES
        // =================================================

        if (idDisponibilidadActual == null
                || idDisponibilidadActual <= 0) {

            throw new IllegalArgumentException(
                    "La disponibilidad actual es inválida."
            );
        }

        if (idNuevaDisponibilidad == null
                || idNuevaDisponibilidad <= 0) {

            throw new IllegalArgumentException(
                    "La nueva disponibilidad es inválida."
            );
        }

        if (idDisponibilidadActual.equals(
                idNuevaDisponibilidad
        )) {

            throw new IllegalStateException(
                    "Debe seleccionar un horario diferente al actual."
            );
        }

        // =================================================
        // CU-16 - IDENTIFICAR MÉDICOS
        // =================================================

        DisponibilidadMedico referenciaActual =
                disponibilidadMedicoRepository
                        .findById(idDisponibilidadActual)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La disponibilidad actual no existe."
                                )
                        );

        DisponibilidadMedico referenciaNueva =
                disponibilidadMedicoRepository
                        .findById(idNuevaDisponibilidad)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La nueva disponibilidad no existe."
                                )
                        );

        if (referenciaActual.getMedico() == null
                || referenciaNueva.getMedico() == null) {

            throw new IllegalStateException(
                    "No fue posible identificar los médicos."
            );
        }

        Long idMedicoActual =
                referenciaActual.getMedico().getIdUsuario();

        Long idMedicoNuevo =
                referenciaNueva.getMedico().getIdUsuario();

        if (idMedicoActual == null
                || idMedicoNuevo == null) {

            throw new IllegalStateException(
                    "Los médicos asociados no son válidos."
            );
        }

        // =================================================
        // CU-16 - BLOQUEO DETERMINISTA DE MÉDICOS
        // =================================================
        //
        // Se bloquean en orden ascendente de ID.
        //
        // Los eventos utilizan este mismo bloqueo
        // para coordinar la creación de reuniones.
        //
        // =================================================

        Long primerMedicoId =
                Math.min(idMedicoActual, idMedicoNuevo);

        Long segundoMedicoId =
                Math.max(idMedicoActual, idMedicoNuevo);

        Usuario primerMedico =
                entityManager.find(
                        Usuario.class,
                        primerMedicoId,
                        LockModeType.PESSIMISTIC_WRITE
                );

        if (primerMedico == null) {
            throw new IllegalStateException(
                    "Uno de los médicos ya no existe."
            );
        }

        if (!primerMedicoId.equals(segundoMedicoId)) {

            Usuario segundoMedico =
                    entityManager.find(
                            Usuario.class,
                            segundoMedicoId,
                            LockModeType.PESSIMISTIC_WRITE
                    );

            if (segundoMedico == null) {
                throw new IllegalStateException(
                        "Uno de los médicos ya no existe."
                );
            }
        }

        // =================================================
        // BLOQUEO DETERMINISTA DE DISPONIBILIDADES
        // =================================================
        //
        // Las filas se bloquean siempre en el mismo orden
        // de identificador.
        //
        // Esto disminuye el riesgo de deadlocks cuando
        // existen operaciones concurrentes.
        //
        // =================================================

        Long primerId =
                Math.min(
                        idDisponibilidadActual,
                        idNuevaDisponibilidad
                );

        Long segundoId =
                Math.max(
                        idDisponibilidadActual,
                        idNuevaDisponibilidad
                );

        DisponibilidadMedico primera =
                disponibilidadMedicoRepository
                        .buscarPorIdParaActualizar(
                                primerId
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Una de las disponibilidades ya no existe."
                                )
                        );

        DisponibilidadMedico segunda =
                disponibilidadMedicoRepository
                        .buscarPorIdParaActualizar(
                                segundoId
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Una de las disponibilidades ya no existe."
                                )
                        );

        // =================================================
        // DETERMINAR ACTUAL Y NUEVA
        // =================================================

        DisponibilidadMedico disponibilidadActual =
                idDisponibilidadActual.equals(
                        primera.getIdDisponibilidad()
                )
                        ? primera
                        : segunda;

        DisponibilidadMedico nuevaDisponibilidad =
                idNuevaDisponibilidad.equals(
                        primera.getIdDisponibilidad()
                )
                        ? primera
                        : segunda;

        // =================================================
        // VALIDAR NUEVA DISPONIBILIDAD
        // =================================================

        if (!nuevaDisponibilidad.estaDisponible()) {

            throw new IllegalStateException(
                    "El horario del nuevo médico ya no está disponible."
            );
        }

        // =================================================
        // CU-16 - VALIDAR ASIGNACIONES
        // =================================================

        if (disponibilidadActual.getMedico() == null
                || nuevaDisponibilidad.getMedico() == null
                || !idMedicoActual.equals(
                disponibilidadActual
                        .getMedico()
                        .getIdUsuario()
        )
                || !idMedicoNuevo.equals(
                nuevaDisponibilidad
                        .getMedico()
                        .getIdUsuario()
        )) {

            throw new IllegalStateException(
                    "La asignación médica cambió. "
                            + "Intente nuevamente."
            );
        }

        // =================================================
        // CU-16 - IMPEDIR REASIGNACIÓN SOBRE EVENTOS
        // =================================================

        if (estaBloqueadoPorEvento(nuevaDisponibilidad)) {

            throw new IllegalStateException(
                    "No se puede reasignar la cita porque "
                            + "el médico tiene un evento "
                            + "en el horario seleccionado."
            );
        }

        // =================================================
        // VALIDAR HORARIO ACTUAL
        // =================================================

        EstadoDisponibilidad estadoActual =
                disponibilidadActual.getEstado();

        if (!EstadoDisponibilidad.OCUPADO.equals(
                estadoActual
        )
                && !EstadoDisponibilidad.RESERVADO.equals(
                estadoActual
        )) {

            throw new IllegalStateException(
                    "El horario actual de la cita no se encuentra "
                            + "en un estado válido para reasignación."
            );
        }

        // =================================================
        // LIBERAR HORARIO ANTERIOR
        // =================================================

        disponibilidadActual.liberar();

        // =================================================
        // OCUPAR NUEVO HORARIO
        // =================================================

        nuevaDisponibilidad.ocupar();

        // =================================================
        // PERSISTIR AMBOS CAMBIOS
        // =================================================
        //
        // Ambas modificaciones pertenecen a la misma
        // transacción.
        //
        // Si cualquier operación posterior del CU-05 falla,
        // el cambio completo se revierte.
        //
        // =================================================

        disponibilidadMedicoRepository
                .saveAllAndFlush(
                        List.of(
                                disponibilidadActual,
                                nuevaDisponibilidad
                        )
                );

        return nuevaDisponibilidad;
    }

    // =====================================================
    // CU-16 - COMPROBAR EVENTOS QUE BLOQUEAN HORARIOS
    // =====================================================

    private boolean estaBloqueadoPorEvento(
            DisponibilidadMedico disponibilidad
    ) {

        if (disponibilidad == null) {
            return false;
        }

        LocalDateTime inicio = LocalDateTime.of(
                disponibilidad.getFecha(),
                disponibilidad.getHoraInicio()
        );

        LocalDateTime fin = LocalDateTime.of(
                disponibilidad.getFecha(),
                disponibilidad.getHoraFin()
        );

        return eventoAgendaRepository.existeConflictoHorario(
                disponibilidad.getMedico().getIdUsuario(),
                inicio,
                fin,
                -1L
        );
    }

    // =====================================================
    // CU-16 - FILTRAR HORARIOS BLOQUEADOS
    // =====================================================

    private List<DisponibilidadMedico> filtrarEventos(
            List<DisponibilidadMedico> horarios
    ) {

        return horarios.stream()
                .filter(horario ->
                        !estaBloqueadoPorEvento(horario)
                )
                .toList();
    }
}
