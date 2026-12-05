
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.model.EventoAgenda;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.DisponibilidadMedicoRepository;
import com.hospital.sistemahospitalario.repository.EventoAgendaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * =========================================================
 * CU-16 - SERVICE IMPL: EventoAgenda
 * =========================================================
 *
 * Gestiona los eventos personales de los médicos.
 *
 * Funcionalidades:
 * - Listar eventos.
 * - Consultar eventos por fecha.
 * - Crear eventos.
 * - Actualizar eventos.
 * - Eliminar eventos.
 * - Validar médico y sucursal.
 * - Verificar conflictos de horarios.
 *
 * IMPORTANTE:
 * La identidad del médico debe obtenerse de la sesión
 * autenticada en el Controller.
 *
 * La integración con las reservas del CU-03 y CU-11
 * se completará posteriormente.
 *
 * =========================================================
 */
@Service
public class EventoAgendaServiceImpl
        implements EventoAgendaService {

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final EventoAgendaRepository eventoRepository;

    private final DisponibilidadMedicoRepository disponibilidadRepository;

    private final EntityManager entityManager;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public EventoAgendaServiceImpl(
            EventoAgendaRepository eventoRepository,
            DisponibilidadMedicoRepository disponibilidadRepository,
            EntityManager entityManager
    ) {
        this.eventoRepository = eventoRepository;
        this.disponibilidadRepository = disponibilidadRepository;
        this.entityManager = entityManager;
    }

    // =====================================================
    // LISTAR EVENTOS DEL MÉDICO
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<EventoAgenda> listarEventos(
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal, false);

        return eventoRepository
                .findByMedicoIdUsuarioAndSucursalIdSucursalOrderByFechaInicioAsc(
                        idMedico,
                        idSucursal
                );
    }

    // =====================================================
    // LISTAR EVENTOS POR RANGO
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<EventoAgenda> listarEventosPorRango(
            Long idMedico,
            Long idSucursal,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin
    ) {

        validarMedico(idMedico, idSucursal, false);
        validarRango(fechaInicio, fechaFin);

        return eventoRepository.buscarEventosEnRango(
                idMedico,
                idSucursal,
                fechaInicio,
                fechaFin
        );
    }

    // =====================================================
    // BUSCAR EVENTO PROPIO
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public EventoAgenda buscarEvento(
            Long idEvento,
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal, false);

        return obtenerEventoPropio(
                idEvento,
                idMedico,
                idSucursal
        );
    }

    // =====================================================
    // CREAR EVENTO
    // =====================================================

    @Override
    @Transactional
    public EventoAgenda crearEvento(
            Long idMedico,
            Long idSucursal,
            EventoAgenda evento
    ) {

        Usuario medico = validarMedico(
                idMedico,
                idSucursal,
                true
        );

        validarDatosEvento(evento);

        validarFechaNueva(evento.getFechaInicio());

        validarConflictos(
                idMedico,
                evento.getFechaInicio(),
                evento.getFechaFin(),
                null
        );

        Sucursal sucursal = medico.getSucursal();

        // El propietario nunca se toma del formulario.
        evento.setIdEvento(null);
        evento.setMedico(medico);
        evento.setSucursal(sucursal);

        // Un evento nuevo no debe heredar una versión.
        // La versión la administra Hibernate.

        return eventoRepository.saveAndFlush(evento);
    }

    // =====================================================
    // ACTUALIZAR EVENTO
    // =====================================================

    @Override
    @Transactional
    public EventoAgenda actualizarEvento(
            Long idEvento,
            Long idMedico,
            Long idSucursal,
            EventoAgenda datos
    ) {

        validarMedico(idMedico, idSucursal, true);

        EventoAgenda existente = obtenerEventoPropio(
                idEvento,
                idMedico,
                idSucursal
        );

        validarDatosEvento(datos);

        validarFechaNueva(datos.getFechaInicio());

        validarConflictos(
                idMedico,
                datos.getFechaInicio(),
                datos.getFechaFin(),
                idEvento
        );

        // Actualizar únicamente campos editables.
        // No se cambia médico, sucursal ni identificador.

        existente.setTitulo(datos.getTitulo().trim());

        existente.setDescripcion(
                datos.getDescripcion() == null
                        ? null
                        : datos.getDescripcion().trim()
        );

        existente.setFechaInicio(datos.getFechaInicio());
        existente.setFechaFin(datos.getFechaFin());
        existente.setTipoEvento(datos.getTipoEvento());
        existente.setTodoElDia(datos.getTodoElDia());

        return eventoRepository.saveAndFlush(existente);
    }

    // =====================================================
    // ELIMINAR EVENTO
    // =====================================================

    @Override
    @Transactional
    public void eliminarEvento(
            Long idEvento,
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal, true);

        EventoAgenda evento = obtenerEventoPropio(
                idEvento,
                idMedico,
                idSucursal
        );

        eventoRepository.delete(evento);
        eventoRepository.flush();
    }

    // =====================================================
    // VERIFICAR CONFLICTOS DE EVENTOS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public boolean existeConflictoHorario(
            Long idMedico,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            Long idEventoExcluir
    ) {

        validarRango(fechaInicio, fechaFin);

        if (idMedico == null || idMedico <= 0) {
            throw new IllegalArgumentException(
                    "El médico es obligatorio."
            );
        }

        // Evitar un parámetro NULL en la consulta JPQL.
        Long idExcluir = idEventoExcluir == null
                ? -1L
                : idEventoExcluir;

        return eventoRepository.existeConflictoHorario(
                idMedico,
                fechaInicio,
                fechaFin,
                idExcluir
        );
    }

    // =====================================================
    // VALIDAR MÉDICO Y SUCURSAL
    // =====================================================

    private Usuario validarMedico(
            Long idMedico,
            Long idSucursal,
            boolean bloquear
    ) {

        if (idMedico == null || idMedico <= 0) {
            throw new IllegalArgumentException(
                    "El médico es obligatorio."
            );
        }

        if (idSucursal == null || idSucursal <= 0) {
            throw new IllegalArgumentException(
                    "La sucursal es obligatoria."
            );
        }

        Usuario medico = bloquear
                ? entityManager.find(
                Usuario.class,
                idMedico,
                LockModeType.PESSIMISTIC_WRITE
        )
                : entityManager.find(
                Usuario.class,
                idMedico
        );

        if (medico == null) {
            throw new IllegalArgumentException(
                    "El médico no existe."
            );
        }

        if (!Boolean.TRUE.equals(medico.getEstado())) {
            throw new IllegalStateException(
                    "El médico se encuentra inactivo."
            );
        }

        if (medico.getRol() == null
                || !Boolean.TRUE.equals(
                medico.getRol().getActivo()
        )
                || !"Médico".equalsIgnoreCase(
                medico.getRol().getNombreRol().trim()
        )) {

            throw new IllegalStateException(
                    "El usuario no tiene un rol Médico activo."
            );
        }

        if (medico.getSucursal() == null
                || !idSucursal.equals(
                medico.getSucursal().getIdSucursal()
        )) {

            throw new IllegalStateException(
                    "El médico no pertenece a la sucursal indicada."
            );
        }

        return medico;
    }

    // =====================================================
    // OBTENER EVENTO DEL MÉDICO
    // =====================================================

    private EventoAgenda obtenerEventoPropio(
            Long idEvento,
            Long idMedico,
            Long idSucursal
    ) {

        if (idEvento == null || idEvento <= 0) {
            throw new IllegalArgumentException(
                    "El evento seleccionado es inválido."
            );
        }

        return eventoRepository
                .findByIdEventoAndMedicoIdUsuarioAndSucursalIdSucursal(
                        idEvento,
                        idMedico,
                        idSucursal
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El evento no existe o no pertenece al médico."
                        )
                );
    }

    // =====================================================
    // VALIDAR DATOS DEL EVENTO
    // =====================================================

    private void validarDatosEvento(EventoAgenda evento) {

        if (evento == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del evento."
            );
        }

        if (evento.getTitulo() == null
                || evento.getTitulo().isBlank()) {

            throw new IllegalArgumentException(
                    "El título del evento es obligatorio."
            );
        }

        String titulo = evento.getTitulo().trim();

        if (titulo.length() < 5 || titulo.length() > 200) {
            throw new IllegalArgumentException(
                    "El título debe contener entre 5 y 200 caracteres."
            );
        }

        if (evento.getDescripcion() != null
                && evento.getDescripcion().length() > 500) {

            throw new IllegalArgumentException(
                    "La descripción no puede superar los 500 caracteres."
            );
        }

        if (evento.getTipoEvento() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un tipo de evento."
            );
        }

        if (evento.getTodoElDia() == null) {
            evento.setTodoElDia(false);
        }

        validarRango(
                evento.getFechaInicio(),
                evento.getFechaFin()
        );

        evento.setTitulo(titulo);

        if (evento.getDescripcion() != null) {
            evento.setDescripcion(
                    evento.getDescripcion().trim()
            );
        }
    }

    // =====================================================
    // VALIDAR RANGO DE FECHAS
    // =====================================================

    private void validarRango(
            LocalDateTime inicio,
            LocalDateTime fin
    ) {

        if (inicio == null || fin == null) {
            throw new IllegalArgumentException(
                    "Las fechas de inicio y fin son obligatorias."
            );
        }

        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException(
                    "La fecha de fin debe ser posterior a la fecha de inicio."
            );
        }
    }

    // =====================================================
    // VALIDAR FECHA DE EVENTO NUEVO
    // =====================================================

    private void validarFechaNueva(LocalDateTime inicio) {

        if (inicio == null
                || inicio.toLocalDate().isBefore(
                LocalDateTime.now().toLocalDate()
        )) {

            throw new IllegalArgumentException(
                    "El evento debe comenzar en una fecha actual o futura."
            );
        }
    }

    // =====================================================
    // VALIDAR CONFLICTOS
    // =====================================================

    private void validarConflictos(
            Long idMedico,
            LocalDateTime inicio,
            LocalDateTime fin,
            Long idEventoExcluir
    ) {

        // -------------------------------------------------
        // CONFLICTOS CON OTROS EVENTOS
        // -------------------------------------------------

        if (existeConflictoHorario(
                idMedico,
                inicio,
                fin,
                idEventoExcluir
        )) {

            throw new IllegalStateException(
                    "El médico ya tiene un evento registrado en ese horario."
            );
        }

        // -------------------------------------------------
        // CONFLICTOS CON DISPONIBILIDADES RESERVADAS
        // U OCUPADAS POR CITAS
        // -------------------------------------------------

        List<DisponibilidadMedico> horarios =
                disponibilidadRepository
                        .findByMedicoIdUsuarioAndFechaAndEstadoOrderByHoraInicioAsc(
                                idMedico,
                                inicio.toLocalDate(),
                                DisponibilidadMedico.EstadoDisponibilidad.OCUPADO
                        );

        List<DisponibilidadMedico> reservas =
                disponibilidadRepository
                        .findByMedicoIdUsuarioAndFechaAndEstadoOrderByHoraInicioAsc(
                                idMedico,
                                inicio.toLocalDate(),
                                DisponibilidadMedico.EstadoDisponibilidad.RESERVADO
                        );

        verificarTraslapes(horarios, inicio, fin);
        verificarTraslapes(reservas, inicio, fin);

        // Un evento puede abarcar varios días.
        // Comprobar también las fechas posteriores.
        var fecha = inicio.toLocalDate().plusDays(1);

        while (!fecha.isAfter(fin.toLocalDate())) {

            var ocupados =
                    disponibilidadRepository
                            .findByMedicoIdUsuarioAndFechaAndEstadoOrderByHoraInicioAsc(
                                    idMedico,
                                    fecha,
                                    DisponibilidadMedico.EstadoDisponibilidad.OCUPADO
                            );

            var reservados =
                    disponibilidadRepository
                            .findByMedicoIdUsuarioAndFechaAndEstadoOrderByHoraInicioAsc(
                                    idMedico,
                                    fecha,
                                    DisponibilidadMedico.EstadoDisponibilidad.RESERVADO
                            );

            verificarTraslapes(ocupados, inicio, fin);
            verificarTraslapes(reservados, inicio, fin);

            fecha = fecha.plusDays(1);
        }
    }

    // =====================================================
    // COMPROBAR TRASLAPE DE HORARIOS
    // =====================================================

    private void verificarTraslapes(
            List<DisponibilidadMedico> horarios,
            LocalDateTime inicio,
            LocalDateTime fin
    ) {

        for (DisponibilidadMedico horario : horarios) {

            LocalDateTime horarioInicio = LocalDateTime.of(
                    horario.getFecha(),
                    horario.getHoraInicio()
            );

            LocalDateTime horarioFin = LocalDateTime.of(
                    horario.getFecha(),
                    horario.getHoraFin()
            );

            if (inicio.isBefore(horarioFin)
                    && fin.isAfter(horarioInicio)) {

                throw new IllegalStateException(
                        "El horario coincide con una cita "
                                + "o reserva médica existente."
                );
            }
        }
    }
}
