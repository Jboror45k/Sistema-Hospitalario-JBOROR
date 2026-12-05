package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.RecordatorioCitaSeguimiento;
import com.hospital.sistemahospitalario.model.RecordatorioCitaSeguimiento.EstadoRecordatorio;

import com.hospital.sistemahospitalario.repository.RecordatorioCitaSeguimientoRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.PageRequest;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import java.util.List;
import java.util.Optional;


/**
 * =========================================================
 * SERVICE: Recordatorio de Cita de Seguimiento
 * =========================================================
 *
 * CU-12: Agendamiento de Cita de Seguimiento.
 *
 * RN-CU11-05:
 *
 * - Programar recordatorio antes de la cita.
 * - No enviar si la cita fue cancelada.
 * - Mantener el recordatorio persistido.
 * - Registrar errores de envío.
 *
 * RNF-020:
 *
 * El recordatorio queda almacenado en PostgreSQL,
 * por lo que sobrevive reinicios del servidor.
 *
 * RNF-032:
 *
 * Esta implementación utiliza una cola persistente
 * respaldada por base de datos y procesada mediante
 * una tarea programada.
 *
 * =========================================================
 */
@Service
public class RecordatorioCitaSeguimientoService {


    // =====================================================
    // LOGGER
    // =====================================================

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    RecordatorioCitaSeguimientoService.class
            );


    // =====================================================
    // ZONA HORARIA OFICIAL
    // =====================================================

    private static final ZoneId ZONA_GUATEMALA =
            ZoneId.of(
                    "America/Guatemala"
            );


    // =====================================================
    // CONFIGURACIÓN DEL RECORDATORIO
    // =====================================================

    /*
     * RN-CU11-05 indica enviar el recordatorio
     * entre 1 y 2 días antes.
     *
     * Se utiliza exactamente 1 día antes.
     *
     * También coincide con el asunto:
     *
     * "Recordatorio: Su Cita de Seguimiento Mañana"
     */
    private static final long DIAS_ANTES_RECORDATORIO =
            1L;


    /*
     * Cantidad máxima de ciclos persistentes.
     *
     * CorreoService ya posee sus propios reintentos
     * internos de envío.
     *
     * Este contador representa ciclos completos de
     * procesamiento de la cola.
     */
    private static final int MAXIMO_INTENTOS_PERSISTENTES =
            3;


    // =====================================================
    // TAMAÑO DE LOTE
    // =====================================================

    private static final int TAMANO_LOTE =
            50;


    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final RecordatorioCitaSeguimientoRepository
            recordatorioRepository;

    private final CorreoService
            correoService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public RecordatorioCitaSeguimientoService(
            RecordatorioCitaSeguimientoRepository recordatorioRepository,
            CorreoService correoService
    ) {

        this.recordatorioRepository =
                recordatorioRepository;

        this.correoService =
                correoService;
    }


    // =====================================================
    // PROGRAMAR RECORDATORIO
    // =====================================================

    @Transactional
    public RecordatorioCitaSeguimiento programarRecordatorio(
            Cita cita
    ) {

        // =================================================
        // VALIDAR CITA
        // =================================================

        validarCitaSeguimiento(
                cita
        );


        Long idCita =
                cita.getIdCita();


        // =================================================
        // EVITAR DUPLICADOS
        // =================================================

        Optional<RecordatorioCitaSeguimiento> existente =
                recordatorioRepository
                        .findByCitaIdCita(
                                idCita
                        );


        if (existente.isPresent()) {

            return existente.get();
        }


        // =================================================
        // FECHA DE LA CITA
        // =================================================

        LocalDateTime fechaHoraCita =
                cita.getFechaHoraInicio();


        if (fechaHoraCita == null) {

            throw new IllegalStateException(
                    "La cita de seguimiento no posee "
                            + "una fecha y hora válidas."
            );
        }


        // =================================================
        // CONVERTIR A ZONA HORARIA DE GUATEMALA
        // =================================================

        OffsetDateTime fechaHoraCitaGuatemala =
                fechaHoraCita
                        .atZone(
                                ZONA_GUATEMALA
                        )
                        .toOffsetDateTime();


        OffsetDateTime ahora =
                OffsetDateTime.now(
                        ZONA_GUATEMALA
                );


        // =================================================
        // VALIDAR QUE LA CITA SEA FUTURA
        // =================================================

        if (!fechaHoraCitaGuatemala.isAfter(
                ahora
        )) {

            throw new IllegalStateException(
                    "No puede programarse un recordatorio "
                            + "para una cita que no es futura."
            );
        }


        // =================================================
        // PROGRAMAR 1 DÍA ANTES
        // =================================================

        OffsetDateTime fechaProgramada =
                fechaHoraCitaGuatemala
                        .minusDays(
                                DIAS_ANTES_RECORDATORIO
                        );


        /*
         * Si la cita fue creada con menos de 24 horas
         * de anticipación, ya no es posible enviar el
         * recordatorio exactamente un día antes.
         *
         * En ese caso queda listo para procesamiento
         * inmediato.
         */
        if (fechaProgramada.isBefore(
                ahora
        )) {

            fechaProgramada =
                    ahora;
        }


        // =================================================
        // CREAR REGISTRO PERSISTENTE
        // =================================================

        RecordatorioCitaSeguimiento recordatorio =
                new RecordatorioCitaSeguimiento(
                        cita,
                        fechaProgramada
                );


        RecordatorioCitaSeguimiento guardado =
                recordatorioRepository
                        .saveAndFlush(
                                recordatorio
                        );


        if (guardado.getIdRecordatorio() == null) {

            throw new IllegalStateException(
                    "No fue posible registrar el recordatorio "
                            + "de la cita de seguimiento."
            );
        }


        LOGGER.info(
                "Recordatorio CU-12 programado. "
                        + "Cita: {}, fecha: {}.",
                idCita,
                fechaProgramada
        );


        return guardado;
    }


    // =====================================================
    // PROCESAR COLA AUTOMÁTICAMENTE
    //
    // Se ejecuta cada 60 segundos.
    // =====================================================

    @Scheduled(
            initialDelay = 15000,
            fixedDelay = 60000
    )
    @Transactional
    public void procesarRecordatoriosPendientes() {


        // =================================================
        // RECUPERAR PROCESOS INTERRUMPIDOS
        // =================================================

        recuperarRecordatoriosInterrumpidos();


        OffsetDateTime ahora =
                OffsetDateTime.now(
                        ZONA_GUATEMALA
                );


        // =================================================
        // BUSCAR RECORDATORIOS LISTOS
        // =================================================

        List<RecordatorioCitaSeguimiento> recordatorios =
                recordatorioRepository
                        .listarListosParaProcesar(
                                EstadoRecordatorio.PENDIENTE,
                                EstadoRecordatorio.FALLIDO,
                                ahora,
                                PageRequest.of(
                                        0,
                                        TAMANO_LOTE
                                )
                        );


        if (recordatorios.isEmpty()) {

            return;
        }


        LOGGER.debug(
                "Procesando {} recordatorios CU-12.",
                recordatorios.size()
        );


        // =================================================
        // PROCESAR UNO POR UNO
        // =================================================

        for (
                RecordatorioCitaSeguimiento recordatorio
                :
                recordatorios
        ) {

            try {

                procesarRecordatorio(
                        recordatorio
                );

            } catch (RuntimeException ex) {

                /*
                 * Una falla no debe impedir que los demás
                 * recordatorios del lote sean procesados.
                 */
                LOGGER.error(
                        "Error inesperado procesando "
                                + "recordatorio CU-12 #{}.",
                        recordatorio.getIdRecordatorio(),
                        ex
                );
            }
        }
    }


    // =====================================================
    // PROCESAR UN RECORDATORIO
    // =====================================================

    private void procesarRecordatorio(
            RecordatorioCitaSeguimiento recordatorio
    ) {

        if (recordatorio == null
                ||
                recordatorio.getIdRecordatorio() == null) {

            return;
        }


        // =================================================
        // VALIDAR ESTADO
        // =================================================

        if (!recordatorio.puedeProcesarse()) {

            return;
        }


        // =================================================
        // MÁXIMO DE INTENTOS PERSISTENTES
        // =================================================

        if (recordatorio.getIntentos()
                >=
                MAXIMO_INTENTOS_PERSISTENTES) {

            LOGGER.warn(
                    "Recordatorio CU-12 #{} agotó "
                            + "sus intentos persistentes.",
                    recordatorio.getIdRecordatorio()
            );

            return;
        }


        Cita cita =
                recordatorio.getCita();


        if (cita == null
                ||
                cita.getIdCita() == null) {

            registrarFallo(
                    recordatorio,
                    "El recordatorio no posee una cita válida."
            );

            return;
        }


        // =================================================
        // NO ENVIAR SI CITA CANCELADA
        // RN-CU11-05
        // =================================================

        if (Cita.EstadoCita.CANCELADA.equals(
                cita.getEstado()
        )) {

            recordatorio.cancelar();

            recordatorioRepository
                    .saveAndFlush(
                            recordatorio
                    );


            LOGGER.info(
                    "Recordatorio CU-12 #{} cancelado "
                            + "porque la cita #{} está CANCELADA.",
                    recordatorio.getIdRecordatorio(),
                    cita.getIdCita()
            );

            return;
        }


        // =================================================
        // VALIDAR QUE SIGA SIENDO SEGUIMIENTO
        // =================================================

        if (!cita.esSeguimiento()) {

            registrarFallo(
                    recordatorio,
                    "La cita asociada ya no contiene "
                            + "información válida de seguimiento."
            );

            return;
        }


        // =================================================
        // VALIDAR QUE LA CITA NO HAYA PASADO
        // =================================================

        LocalDateTime fechaHoraCita =
                cita.getFechaHoraInicio();


        if (fechaHoraCita == null) {

            registrarFallo(
                    recordatorio,
                    "La cita no posee una fecha y hora válidas."
            );

            return;
        }


        OffsetDateTime fechaHoraCitaGuatemala =
                fechaHoraCita
                        .atZone(
                                ZONA_GUATEMALA
                        )
                        .toOffsetDateTime();


        OffsetDateTime ahora =
                OffsetDateTime.now(
                        ZONA_GUATEMALA
                );


        /*
         * Si la cita ya ocurrió, no tiene sentido enviar
         * un recordatorio.
         */
        if (!fechaHoraCitaGuatemala.isAfter(
                ahora
        )) {

            recordatorio.cancelar();

            recordatorioRepository
                    .saveAndFlush(
                            recordatorio
                    );


            LOGGER.info(
                    "Recordatorio CU-12 #{} cancelado "
                            + "porque la fecha de la cita #{} "
                            + "ya pasó.",
                    recordatorio.getIdRecordatorio(),
                    cita.getIdCita()
            );

            return;
        }


        // =================================================
        // MARCAR EN PROCESO
        // =================================================

        recordatorio.marcarEnviando();

        recordatorio.registrarIntento();

        recordatorioRepository
                .saveAndFlush(
                        recordatorio
                );


        // =================================================
        // ENVIAR CORREO
        // =================================================

        try {

            correoService
                    .enviarRecordatorioCitaSeguimiento(
                            cita
                    );


            // =============================================
            // MARCAR ENVIADO
            // =============================================

            recordatorio.marcarEnviado();

            recordatorioRepository
                    .saveAndFlush(
                            recordatorio
                    );


            LOGGER.info(
                    "Recordatorio CU-12 #{} enviado "
                            + "correctamente para la cita #{}.",
                    recordatorio.getIdRecordatorio(),
                    cita.getIdCita()
            );


        } catch (MailException ex) {


            // =============================================
            // FALLO DE CORREO
            // =============================================

            registrarFallo(
                    recordatorio,
                    obtenerMensajeError(
                            ex
                    )
            );


            LOGGER.error(
                    "No fue posible enviar el recordatorio "
                            + "CU-12 #{} para la cita #{}. "
                            + "Intento persistente {} de {}.",
                    recordatorio.getIdRecordatorio(),
                    cita.getIdCita(),
                    recordatorio.getIntentos(),
                    MAXIMO_INTENTOS_PERSISTENTES,
                    ex
            );


        } catch (RuntimeException ex) {


            /*
             * También se registra un error inesperado
             * para que el recordatorio no quede
             * permanentemente en ENVIANDO.
             */

            registrarFallo(
                    recordatorio,
                    obtenerMensajeError(
                            ex
                    )
            );


            LOGGER.error(
                    "Error inesperado al procesar "
                            + "recordatorio CU-12 #{}.",
                    recordatorio.getIdRecordatorio(),
                    ex
            );
        }
    }


    // =====================================================
    // REGISTRAR FALLO
    // =====================================================

    private void registrarFallo(
            RecordatorioCitaSeguimiento recordatorio,
            String mensaje
    ) {

        if (recordatorio == null) {

            return;
        }


        recordatorio.marcarFallido(
                mensaje
        );


        recordatorioRepository
                .saveAndFlush(
                        recordatorio
                );
    }


    // =====================================================
    // RECUPERAR RECORDATORIOS INTERRUMPIDOS
    // =====================================================

    private void recuperarRecordatoriosInterrumpidos() {

        List<RecordatorioCitaSeguimiento> interrumpidos =
                recordatorioRepository
                        .findByEstadoOrderByFechaHoraProgramadaAsc(
                                EstadoRecordatorio.ENVIANDO
                        );


        if (interrumpidos.isEmpty()) {

            return;
        }


        for (
                RecordatorioCitaSeguimiento recordatorio
                :
                interrumpidos
        ) {

            /*
             * Si la aplicación se apagó durante el
             * procesamiento, un registro podría haber
             * quedado marcado como ENVIANDO.
             *
             * Se devuelve a PENDIENTE manteniendo la
             * fecha original.
             */

            recordatorio.reprogramar(
                    recordatorio
                            .getFechaHoraProgramada()
            );


            recordatorioRepository
                    .save(
                            recordatorio
                    );
        }


        recordatorioRepository.flush();


        LOGGER.warn(
                "Se recuperaron {} recordatorios CU-12 "
                        + "que habían quedado ENVIANDO.",
                interrumpidos.size()
        );
    }


    // =====================================================
    // VALIDAR CITA DE SEGUIMIENTO
    // =====================================================

    private void validarCitaSeguimiento(
            Cita cita
    ) {

        if (cita == null) {

            throw new IllegalArgumentException(
                    "La cita es obligatoria para "
                            + "programar el recordatorio."
            );
        }


        if (cita.getIdCita() == null
                ||
                cita.getIdCita() <= 0) {

            throw new IllegalArgumentException(
                    "La cita debe estar registrada antes "
                            + "de programar el recordatorio."
            );
        }


        if (!cita.esSeguimiento()) {

            throw new IllegalArgumentException(
                    "Solo pueden programarse recordatorios "
                            + "para citas de seguimiento."
            );
        }


        if (Cita.EstadoCita.CANCELADA.equals(
                cita.getEstado()
        )) {

            throw new IllegalStateException(
                    "No puede programarse un recordatorio "
                            + "para una cita cancelada."
            );
        }


        if (cita.getDisponibilidad() == null) {

            throw new IllegalStateException(
                    "La cita no posee un horario válido."
            );
        }


        if (cita.getFechaHoraInicio() == null) {

            throw new IllegalStateException(
                    "La cita no posee una fecha y hora válidas."
            );
        }
    }


    // =====================================================
    // OBTENER MENSAJE DE ERROR SEGURO
    // =====================================================

    private String obtenerMensajeError(
            Throwable ex
    ) {

        if (ex == null) {

            return "Error no especificado.";
        }


        String mensaje =
                ex.getMessage();


        if (mensaje == null
                ||
                mensaje.isBlank()) {

            return ex.getClass()
                    .getSimpleName();
        }


        mensaje =
                mensaje.trim();


        /*
         * La entidad admite hasta 1000 caracteres.
         */
        if (mensaje.length() > 1000) {

            mensaje =
                    mensaje.substring(
                            0,
                            1000
                    );
        }


        return mensaje;
    }
}