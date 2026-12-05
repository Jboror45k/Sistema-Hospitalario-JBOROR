package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * =========================================================
 * IMPLEMENTACIÓN: ConfirmacionCitaServiceImpl
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 *
 * Coordina la operación final del agendamiento de una cita
 * dentro de una sola transacción.
 *
 * El objetivo es evitar estados parciales como:
 *
 * - cita creada pero documento no guardado,
 * - horario reservado aunque falle el antivirus,
 * - documento guardado sin una cita válida.
 *
 * Si cualquier parte del proceso falla, Spring realizará
 * rollback de toda la transacción.
 *
 * =========================================================
 */
@Service
public class ConfirmacionCitaServiceImpl
        implements ConfirmacionCitaService {

    private final CitaService
            citaService;

    private final DocumentoCitaService
            documentoCitaService;


    /**
     * Inyección de dependencias mediante constructor.
     */
    public ConfirmacionCitaServiceImpl(
            CitaService citaService,
            DocumentoCitaService documentoCitaService
    ) {

        this.citaService =
                citaService;

        this.documentoCitaService =
                documentoCitaService;
    }


    /**
     * =====================================================
     * CONFIRMAR CITA
     * =====================================================
     *
     * Todo este método se ejecuta como una sola transacción.
     *
     * Orden:
     *
     * 1. Validar el documento.
     * 2. Crear cita PENDIENTE_PAGO.
     * 3. Reservar horario.
     * 4. Ejecutar antivirus.
     * 5. Guardar documento.
     * 6. Retornar cita.
     *
     * Si cualquier operación lanza una excepción Runtime,
     * toda la transacción será revertida.
     */
    @Override
    @Transactional
    public Cita confirmarCita(
            Long idPaciente,
            Long idSucursal,
            Long idEspecialidad,
            Long idMedico,
            Long idDisponibilidad,
            String motivoConsulta,
            MultipartFile documento
    ) {

        /*
         * =================================================
         * VALIDAR DOCUMENTO ANTES DE CREAR LA CITA
         * =================================================
         *
         * Esta validación cubre:
         *
         * - extensión PDF,
         * - tipo MIME,
         * - máximo 2 MB,
         * - PDF real,
         * - PDF no encriptado.
         *
         * El antivirus todavía se ejecutará dentro de
         * guardarDocumento(...).
         */
        documentoCitaService.validarDocumento(
                documento
        );


        /*
         * =================================================
         * CREAR CITA
         * =================================================
         *
         * CitaService se encarga de:
         *
         * - validar paciente,
         * - validar sucursal,
         * - validar especialidad,
         * - validar médico,
         * - validar horario,
         * - reservar temporalmente el horario,
         * - crear la cita PENDIENTE_PAGO,
         * - asignar monto,
         * - establecer tiempo límite de pago.
         */
        Cita citaCreada =
                citaService
                        .crearCitaPendientePago(
                                idPaciente,
                                idSucursal,
                                idEspecialidad,
                                idMedico,
                                idDisponibilidad,
                                motivoConsulta
                        );


        /*
         * =================================================
         * GUARDAR DOCUMENTO
         * =================================================
         *
         * Si el documento es null o vacío:
         *
         * guardarDocumento(...) simplemente devuelve null.
         *
         * Si existe:
         *
         * - obtiene los bytes,
         * - ejecuta ClamAV,
         * - crea DocumentoCita,
         * - guarda en PostgreSQL.
         *
         * Si ClamAV detecta una amenaza o ocurre cualquier
         * error, se lanza una RuntimeException y Spring hace
         * rollback de toda esta transacción.
         */
        documentoCitaService.guardarDocumento(
                citaCreada,
                documento
        );


        /*
         * =================================================
         * PROCESO COMPLETADO
         * =================================================
         */
        return citaCreada;
    }
}