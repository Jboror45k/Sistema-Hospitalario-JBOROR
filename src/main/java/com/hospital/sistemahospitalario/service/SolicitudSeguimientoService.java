package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.ConsultaMedica;
import com.hospital.sistemahospitalario.model.SolicitudSeguimiento;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.ConsultaMedicaRepository;
import com.hospital.sistemahospitalario.repository.SolicitudSeguimientoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;


/**
 * =========================================================
 * SERVICE: SolicitudSeguimientoService
 * =========================================================
 *
 * CU-08 - FA02
 *
 * Registra que el médico determinó que el paciente
 * necesita seguimiento.
 *
 * CU-08:
 *
 * - Genera la solicitud.
 * - La deja PENDIENTE_AGENDAMIENTO.
 * - Permite recuperar una solicitud pendiente existente.
 *
 * CU-12:
 *
 * - Continúa con el agendamiento definitivo.
 * - Utiliza la consulta médica asociada a la solicitud.
 *
 * Seguridad:
 *
 * - Médico autenticado.
 * - Médico activo.
 * - Misma sucursal.
 * - Cita asignada al médico.
 * - Cita evaluada pendiente de cierre.
 * - Consulta FINALIZADA.
 * - Consulta perteneciente al médico.
 * - Prevención de solicitud pendiente duplicada.
 * - Auditoría.
 *
 * =========================================================
 */
@Service
public class SolicitudSeguimientoService {


    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String MODULO_AUDITORIA =
            "CONSULTA_MEDICA";


    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final MedicoService medicoService;

    private final ConsultaMedicaRepository
            consultaMedicaRepository;

    private final SolicitudSeguimientoRepository
            solicitudSeguimientoRepository;

    private final AuditoriaService auditoriaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public SolicitudSeguimientoService(
            MedicoService medicoService,
            ConsultaMedicaRepository consultaMedicaRepository,
            SolicitudSeguimientoRepository solicitudSeguimientoRepository,
            AuditoriaService auditoriaService
    ) {

        this.medicoService =
                medicoService;

        this.consultaMedicaRepository =
                consultaMedicaRepository;

        this.solicitudSeguimientoRepository =
                solicitudSeguimientoRepository;

        this.auditoriaService =
                auditoriaService;
    }


    // =====================================================
    // PREPARAR CITA PARA FORMULARIO
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public Cita prepararCitaParaSeguimiento(
            Long idCita,
            Long idMedico,
            Long idSucursal
    ) {

        DatosSeguimiento datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );

        return datos.cita();
    }


    // =====================================================
    // BUSCAR SOLICITUD PENDIENTE
    //
    // Permite que CU-08 detecte que la solicitud ya existe
    // y muestre el botón para continuar con CU-12.
    //
    // IMPORTANTE:
    //
    // Se vuelve a validar:
    //
    // - médico autenticado;
    // - sucursal;
    // - cita;
    // - consulta;
    // - propietario.
    //
    // Nunca se confía únicamente en el ID recibido
    // desde el navegador.
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public Optional<SolicitudSeguimiento>
    buscarSolicitudPendiente(
            Long idCita,
            Long idMedico,
            Long idSucursal
    ) {

        // =================================================
        // VALIDAR TODO EL CONTEXTO
        // =================================================

        DatosSeguimiento datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );


        Long idConsultaMedica =
                datos.consultaMedica()
                        .getIdConsultaMedica();


        // =================================================
        // BUSCAR SOLICITUD PENDIENTE
        // =================================================

        Optional<SolicitudSeguimiento> solicitud =
                solicitudSeguimientoRepository
                        .findFirstByConsultaMedicaIdConsultaMedicaAndEstadoOrderByFechaHoraCreacionDesc(
                                idConsultaMedica,

                                SolicitudSeguimiento
                                        .EstadoSeguimiento
                                        .PENDIENTE_AGENDAMIENTO
                        );


        // =================================================
        // VALIDACIÓN DEFENSIVA ADICIONAL
        // =================================================

        if (solicitud.isPresent()) {

            SolicitudSeguimiento encontrada =
                    solicitud.get();


            if (encontrada.getMedico() == null
                    ||
                    encontrada.getMedico()
                            .getIdUsuario() == null
                    ||
                    !Objects.equals(
                            encontrada.getMedico()
                                    .getIdUsuario(),
                            datos.medico()
                                    .getIdUsuario()
                    )) {

                throw new IllegalStateException(
                        "La solicitud de seguimiento pendiente "
                                + "no pertenece al médico autenticado."
                );
            }


            if (encontrada.getCitaOrigen() == null
                    ||
                    encontrada.getCitaOrigen()
                            .getSucursal() == null
                    ||
                    encontrada.getCitaOrigen()
                            .getSucursal()
                            .getIdSucursal() == null
                    ||
                    !Objects.equals(
                            encontrada.getCitaOrigen()
                                    .getSucursal()
                                    .getIdSucursal(),
                            idSucursal
                    )) {

                throw new IllegalStateException(
                        "La solicitud de seguimiento pendiente "
                                + "corresponde a otra sucursal."
                );
            }
        }


        return solicitud;
    }


    // =====================================================
    // CREAR SOLICITUD
    // =====================================================

    @Transactional
    public SolicitudSeguimiento crearSolicitud(
            Long idCita,
            Long idMedico,
            Long idSucursal,
            String motivo,
            String observaciones
    ) {

        // =================================================
        // VALIDAR CITA / CONSULTA / MÉDICO
        // =================================================

        DatosSeguimiento datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );


        // =================================================
        // VALIDAR MOTIVO
        // =================================================

        String motivoLimpio =
                limpiarMotivo(
                        motivo
                );


        // =================================================
        // VALIDAR OBSERVACIONES
        // =================================================

        String observacionesLimpias =
                limpiarObservaciones(
                        observaciones
                );


        // =================================================
        // EVITAR DUPLICADO
        // =================================================

        boolean yaExistePendiente =
                solicitudSeguimientoRepository
                        .existsByConsultaMedicaIdConsultaMedicaAndEstado(
                                datos.consultaMedica()
                                        .getIdConsultaMedica(),

                                SolicitudSeguimiento
                                        .EstadoSeguimiento
                                        .PENDIENTE_AGENDAMIENTO
                        );


        if (yaExistePendiente) {

            throw new IllegalStateException(
                    "La consulta ya tiene una solicitud "
                            + "de seguimiento pendiente de agendamiento."
            );
        }


        // =================================================
        // CREAR
        // =================================================

        SolicitudSeguimiento solicitud =
                new SolicitudSeguimiento();


        /*
         * Las relaciones se obtienen desde la BD.
         *
         * No confiamos en IDs de médico, consulta,
         * paciente o sucursal enviados por el HTML.
         */

        solicitud.setCitaOrigen(
                datos.cita()
        );


        solicitud.setConsultaMedica(
                datos.consultaMedica()
        );


        solicitud.setMedico(
                datos.medico()
        );


        solicitud.setMotivo(
                motivoLimpio
        );


        solicitud.setObservaciones(
                observacionesLimpias
        );


        solicitud.setEstado(
                SolicitudSeguimiento
                        .EstadoSeguimiento
                        .PENDIENTE_AGENDAMIENTO
        );


        solicitud.validar();


        solicitud =
                solicitudSeguimientoRepository
                        .saveAndFlush(
                                solicitud
                        );


        // =================================================
        // VERIFICAR GUARDADO
        // =================================================

        if (solicitud.getIdSolicitudSeguimiento() == null) {

            throw new IllegalStateException(
                    "No fue posible registrar correctamente "
                            + "la solicitud de seguimiento."
            );
        }


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoriaCreacion(
                solicitud,
                datos.medico()
        );


        return solicitud;
    }


    // =====================================================
    // BUSCAR SOLICITUD SEGURA
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public SolicitudSeguimiento buscarSolicitudDelMedico(
            Long idSolicitud,
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idSolicitud,
                "solicitud de seguimiento"
        );


        validarId(
                idMedico,
                "médico"
        );


        validarId(
                idSucursal,
                "sucursal"
        );


        /*
         * Primero comprobamos que la sesión representa
         * realmente a un médico válido.
         */

        medicoService
                .validarMedicoAutenticado(
                        idMedico,
                        idSucursal
                );


        return solicitudSeguimientoRepository
                .findByIdSolicitudSeguimientoAndMedicoIdUsuarioAndCitaOrigenSucursalIdSucursal(
                        idSolicitud,
                        idMedico,
                        idSucursal
                )
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "La solicitud de seguimiento no existe, "
                                                + "no pertenece al médico autenticado "
                                                + "o corresponde a otra sucursal."
                                )
                );
    }


    // =====================================================
    // OBTENER DATOS VÁLIDOS
    // =====================================================

    private DatosSeguimiento obtenerDatosValidos(
            Long idCita,
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idCita,
                "cita"
        );


        validarId(
                idMedico,
                "médico"
        );


        validarId(
                idSucursal,
                "sucursal"
        );


        // =================================================
        // MÉDICO
        // =================================================

        Usuario medico =
                medicoService
                        .validarMedicoAutenticado(
                                idMedico,
                                idSucursal
                        );


        // =================================================
        // CITA SEGURA
        // =================================================

        Cita cita =
                medicoService
                        .buscarCitaDelMedico(
                                idCita,
                                idMedico,
                                idSucursal
                        );


        // =================================================
        // ESTADO
        // =================================================

        if (!cita.estaEvaluadaPendienteCierre()) {

            throw new IllegalStateException(
                    "Solo una cita evaluada y pendiente "
                            + "de cierre puede generar "
                            + "una solicitud de seguimiento."
            );
        }


        // =================================================
        // CONSULTA
        // =================================================

        ConsultaMedica consulta =
                consultaMedicaRepository
                        .findByCitaIdCita(
                                cita.getIdCita()
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "La cita no tiene una "
                                                        + "consulta médica registrada."
                                        )
                        );


        // =================================================
        // CONSULTA FINALIZADA
        // =================================================

        if (!consulta.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica debe estar "
                            + "finalizada antes de solicitar "
                            + "seguimiento."
            );
        }


        // =================================================
        // PROPIETARIO DE CONSULTA
        // =================================================

        if (
                consulta.getMedico() == null
                        ||
                        consulta.getMedico()
                                .getIdUsuario() == null
                        ||
                        !Objects.equals(
                                consulta.getMedico()
                                        .getIdUsuario(),
                                medico.getIdUsuario()
                        )
        ) {

            throw new IllegalStateException(
                    "La consulta médica no pertenece "
                            + "al médico autenticado."
            );
        }


        // =================================================
        // PACIENTE
        // =================================================

        if (cita.getPaciente() == null
                ||
                cita.getPaciente()
                        .getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La cita no tiene un paciente válido."
            );
        }


        return new DatosSeguimiento(
                cita,
                consulta,
                medico
        );
    }


    // =====================================================
    // MOTIVO
    // =====================================================

    private String limpiarMotivo(
            String motivo
    ) {

        if (motivo == null
                ||
                motivo.isBlank()) {

            throw new IllegalStateException(
                    "El motivo del seguimiento es obligatorio."
            );
        }


        String valor =
                motivo.trim();


        if (valor.length() > 2000) {

            throw new IllegalStateException(
                    "El motivo del seguimiento no puede "
                            + "superar los 2000 caracteres."
            );
        }


        return valor;
    }


    // =====================================================
    // OBSERVACIONES
    // =====================================================

    private String limpiarObservaciones(
            String observaciones
    ) {

        if (observaciones == null
                ||
                observaciones.isBlank()) {

            return null;
        }


        String valor =
                observaciones.trim();


        if (valor.length() > 3000) {

            throw new IllegalStateException(
                    "Las observaciones no pueden superar "
                            + "los 3000 caracteres."
            );
        }


        return valor;
    }


    // =====================================================
    // VALIDAR ID
    // =====================================================

    private void validarId(
            Long id,
            String nombre
    ) {

        if (id == null
                ||
                id <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de "
                            + nombre
                            + " no es válido."
            );
        }
    }


    // =====================================================
    // AUDITORÍA
    // =====================================================

    private void registrarAuditoriaCreacion(
            SolicitudSeguimiento solicitud,
            Usuario medico
    ) {

        String nombreRol =
                medico.getRol() != null
                        ? medico.getRol()
                        .getNombreRol()
                        : "Médico";


        Long idSucursal =
                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getIdSucursal()
                        : null;


        String nombreSucursal =
                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getNombreSucursal()
                        : null;


        auditoriaService.registrar(
                medico.getIdUsuario(),

                medico.getNombreUsuario(),

                nombreRol,

                idSucursal,

                nombreSucursal,

                MODULO_AUDITORIA,

                "SEGUIMIENTO_SOLICITADO",

                "SOLICITUD_SEGUIMIENTO",

                solicitud.getIdSolicitudSeguimiento(),

                "Se solicitó seguimiento para la cita #"
                        + solicitud.getCitaOrigen()
                        .getIdCita()
                        + ". Estado: PENDIENTE_AGENDAMIENTO."
        );
    }


    // =====================================================
    // DATOS INTERNOS
    // =====================================================

    private record DatosSeguimiento(
            Cita cita,
            ConsultaMedica consultaMedica,
            Usuario medico
    ) {
    }
}