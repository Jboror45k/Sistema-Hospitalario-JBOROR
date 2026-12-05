package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.AgendarCitaDTO;
import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.service.CitaService;
import com.hospital.sistemahospitalario.service.ConfirmacionCitaService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import org.springframework.web.multipart.MultipartFile;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * =========================================================
 * CONTROLADOR: Confirmación de cita
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 * CU-05 - FA04 Nueva Cita Walk-in.
 *
 * Se encarga de:
 *
 * - Confirmar citas del paciente autenticado.
 * - Confirmar citas Walk-in creadas por Recepción.
 * - Validar el motivo de consulta.
 * - Recibir documento PDF opcional.
 * - Delegar la operación transaccional.
 * - Limpiar el wizard al finalizar.
 *
 * FLUJO NORMAL:
 *
 * Paciente -> CU-03 -> CU-04 Pago en línea.
 *
 * FLUJO WALK-IN:
 *
 * Recepcionista -> CU-05 -> CU-03 reutilizado
 * -> regreso a Recepción.
 *
 * IMPORTANTE:
 *
 * En un Walk-in NO se modifica la identidad del
 * recepcionista autenticado.
 *
 * El paciente objetivo se conserva separadamente en:
 *
 * idPacienteWalkIn
 *
 * =========================================================
 */
@Controller
@RequestMapping("/citas")
public class ConfirmacionCitaController {

    // =====================================================
    // SESIÓN DEL PACIENTE NORMAL
    // =====================================================

    private static final String SESION_ID_PACIENTE =
            "idPaciente";


    // =====================================================
    // CU-05 - CONTEXTO WALK-IN
    // =====================================================

    private static final String SESION_ID_PACIENTE_WALKIN =
            "idPacienteWalkIn";

    private static final String SESION_MODO_WALKIN =
            "modoWalkIn";


    // =====================================================
    // USUARIO INTERNO AUTENTICADO
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ROL_USUARIO =
            "rolUsuario";

    private static final String ROL_RECEPCIONISTA =
            "Recepcionista";


    // =====================================================
    // WIZARD
    // =====================================================

    private static final String SESION_WIZARD =
            "agendarCitaDTO";


    // =====================================================
    // SERVICIOS
    // =====================================================

    /**
     * Ejecuta la creación transaccional completa
     * de la cita.
     */
    private final ConfirmacionCitaService
            confirmacionCitaService;


    /**
     * Se conserva para la compatibilidad de la ruta:
     *
     * /citas/pendiente-pago/{idCita}
     */
    private final CitaService
            citaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ConfirmacionCitaController(
            ConfirmacionCitaService confirmacionCitaService,
            CitaService citaService
    ) {

        this.confirmacionCitaService =
                confirmacionCitaService;

        this.citaService =
                citaService;
    }


    // =====================================================
    // CONFIRMAR CITA
    // =====================================================

    /**
     * =====================================================
     * CONFIRMAR CITA
     * =====================================================
     *
     * Soporta:
     *
     * 1. CU-03:
     *    Paciente autenticado.
     *
     * 2. CU-05 / FA04:
     *    Recepcionista autenticado creando una cita
     *    Walk-in para un paciente existente.
     */
    @PostMapping("/confirmar")
    public String confirmarCita(

            @SessionAttribute(
                    name = "agendarCitaDTO",
                    required = false
            )
            AgendarCitaDTO agendarCitaDTO,

            @RequestParam(
                    name = "motivoConsulta",
                    required = false
            )
            String motivoConsulta,

            @RequestParam(
                    name = "documento",
                    required = false
            )
            MultipartFile documento,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        // =================================================
        // DETERMINAR TIPO DE AGENDAMIENTO
        // =================================================

        boolean modoWalkIn =
                esContextoWalkInValido(
                        session
                );


        // =================================================
        // RESOLVER PACIENTE OBJETIVO
        // =================================================

        Long idPaciente =
                modoWalkIn

                        ? obtenerIdPacienteWalkIn(
                        session
                )

                        : obtenerIdPacienteSesion(
                        session
                );


        // =================================================
        // PACIENTE NO DISPONIBLE
        // =================================================

        if (idPaciente == null
                || idPaciente <= 0) {

            /*
             * Si existe una sesión de recepcionista pero
             * ya no existe el paciente Walk-in significa
             * que el contexto temporal se perdió.
             */
            if (esRecepcionistaAutenticado(
                    session
            )) {

                limpiarWizard(
                        session
                );

                limpiarContextoWalkIn(
                        session
                );

                redirectAttributes
                        .addFlashAttribute(
                                "mensajeError",
                                "La sesión de la cita Walk-in "
                                        + "ya no es válida. "
                                        + "Busque nuevamente al paciente."
                        );

                return "redirect:/recepcion";
            }


            /*
             * Flujo CU-03 normal sin paciente autenticado.
             */
            limpiarWizard(
                    session
            );

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            "Debe iniciar sesión para "
                                    + "agendar una cita."
                    );

            return "redirect:/login";
        }


        // =================================================
        // VALIDAR WIZARD
        // =================================================

        if (agendarCitaDTO == null) {

            if (modoWalkIn) {

                redirectAttributes
                        .addFlashAttribute(
                                "mensajeError",
                                "La sesión de agendamiento "
                                        + "Walk-in venció. "
                                        + "Debe iniciar nuevamente."
                        );

                return "redirect:/recepcion";
            }


            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            "La sesión de agendamiento venció. "
                                    + "Debe iniciar nuevamente."
                    );

            return "redirect:/citas/agendar";
        }


        // =================================================
        // VALIDAR MOTIVO
        // =================================================

        String motivoLimpio =
                motivoConsulta == null
                        ? ""
                        : motivoConsulta.trim();


        // =================================================
        // MÍNIMO 10 CARACTERES
        // =================================================

        if (motivoLimpio.length() < 10) {

            agendarCitaDTO.setMotivoConsulta(
                    motivoConsulta
            );

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            "El motivo de consulta debe "
                                    + "contener al menos "
                                    + "10 caracteres."
                    );

            return "redirect:/citas/paso5";
        }


        // =================================================
        // MÁXIMO 2000 CARACTERES
        // =================================================

        if (motivoLimpio.length() > 2000) {

            agendarCitaDTO.setMotivoConsulta(
                    motivoConsulta
            );

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            "El motivo de consulta no puede "
                                    + "superar los 2000 caracteres."
                    );

            return "redirect:/citas/paso5";
        }


        // =================================================
        // GUARDAR MOTIVO NORMALIZADO
        // =================================================

        agendarCitaDTO.setMotivoConsulta(
                motivoLimpio
        );


        try {

            // =================================================
            // CONFIRMACIÓN TRANSACCIONAL
            // =================================================
            //
            // El mismo servicio se reutiliza tanto para
            // CU-03 como para CU-05.
            //
            // La diferencia únicamente es qué paciente
            // recibe la cita.
            // =================================================

            Cita citaCreada =
                    confirmacionCitaService
                            .confirmarCita(
                                    idPaciente,
                                    agendarCitaDTO
                                            .getIdSucursal(),
                                    agendarCitaDTO
                                            .getIdEspecialidad(),
                                    agendarCitaDTO
                                            .getIdMedico(),
                                    agendarCitaDTO
                                            .getIdDisponibilidad(),
                                    agendarCitaDTO
                                            .getMotivoConsulta(),
                                    documento
                            );


            // =================================================
            // LIMPIAR WIZARD
            // =================================================
            //
            // Solo se limpia si TODA la transacción terminó
            // correctamente.
            // =================================================

            limpiarWizard(
                    session
            );


            // =================================================
            // CU-05 - WALK-IN
            // =================================================

            if (modoWalkIn) {

                /*
                 * Ya no necesitamos conservar el paciente
                 * Walk-in porque la cita fue creada.
                 */
                limpiarContextoWalkIn(
                        session
                );


                /*
                 * El recepcionista permanece autenticado.
                 *
                 * NO eliminamos:
                 *
                 * idUsuario
                 * rolUsuario
                 * nombreCompleto
                 * sucursal
                 *
                 * etc.
                 */


                redirectAttributes
                        .addFlashAttribute(
                                "mensajeExito",
                                "La cita Walk-in #"
                                        + citaCreada.getIdCita()
                                        + " fue creada correctamente. "
                                        + "Busque la cita para continuar "
                                        + "con el proceso de recepción."
                        );


                /*
                 * FA04 exige regresar a Recepción después
                 * de completar el agendamiento.
                 */
                return "redirect:/recepcion";
            }


            // =================================================
            // CU-03 NORMAL -> CU-04
            // =================================================

            return "redirect:/pagos/cita/"
                    + citaCreada.getIdCita();


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            // =================================================
            // ERROR TRANSACCIONAL
            // =================================================
            //
            // Spring habrá realizado rollback.
            //
            // NO limpiamos:
            //
            // - wizard
            // - idPacienteWalkIn
            // - modoWalkIn
            //
            // para que el usuario pueda corregir el problema
            // y volver a intentarlo.
            // =================================================

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            ex.getMessage()
                    );


            return "redirect:/citas/paso5";
        }
    }


    // =====================================================
    // RUTA ANTIGUA PENDIENTE DE PAGO
    // =====================================================

    /**
     * =====================================================
     * COMPATIBILIDAD CON URL ANTIGUA
     * =====================================================
     *
     * Solo aplica al flujo de paciente normal.
     */
    @GetMapping("/pendiente-pago/{idCita}")
    public String redirigirPendienteAPago(

            @PathVariable
            Long idCita,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        // =================================================
        // VALIDAR PACIENTE NORMAL
        // =================================================

        Long idPaciente =
                obtenerIdPacienteSesion(
                        session
                );


        if (idPaciente == null) {

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            "Debe iniciar sesión para "
                                    + "realizar el pago."
                    );

            return "redirect:/login";
        }


        // =================================================
        // VALIDAR PROPIEDAD
        // =================================================

        boolean citaPertenecePaciente =
                citaService
                        .buscarPorIdYPaciente(
                                idCita,
                                idPaciente
                        )
                        .isPresent();


        if (!citaPertenecePaciente) {

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            "La cita indicada no existe "
                                    + "o no pertenece al paciente."
                    );

            return "redirect:/citas/agendar";
        }


        // =================================================
        // REDIRECCIÓN CU-04
        // =================================================

        return "redirect:/pagos/cita/"
                + idCita;
    }


    // =====================================================
    // OBTENER PACIENTE CU-03
    // =====================================================

    /**
     * Obtiene el paciente autenticado del flujo normal.
     */
    private Long obtenerIdPacienteSesion(
            HttpSession session
    ) {

        return obtenerLongSesion(
                session,
                SESION_ID_PACIENTE
        );
    }


    // =====================================================
    // OBTENER PACIENTE WALK-IN
    // =====================================================

    /**
     * Obtiene el paciente seleccionado por Recepción.
     */
    private Long obtenerIdPacienteWalkIn(
            HttpSession session
    ) {

        return obtenerLongSesion(
                session,
                SESION_ID_PACIENTE_WALKIN
        );
    }


    // =====================================================
    // VALIDAR CONTEXTO WALK-IN
    // =====================================================

    /**
     * Un contexto Walk-in únicamente es válido cuando:
     *
     * - existe sesión;
     * - modoWalkIn = true;
     * - existe idPacienteWalkIn;
     * - existe un usuario interno autenticado;
     * - el rol es Recepcionista.
     */
    private boolean esContextoWalkInValido(
            HttpSession session
    ) {

        if (!esRecepcionistaAutenticado(
                session
        )) {

            return false;
        }


        Object modo =
                session.getAttribute(
                        SESION_MODO_WALKIN
                );


        if (!Boolean.TRUE.equals(
                modo
        )) {

            return false;
        }


        Long idPacienteWalkIn =
                obtenerIdPacienteWalkIn(
                        session
                );


        return idPacienteWalkIn != null
                && idPacienteWalkIn > 0;
    }


    // =====================================================
    // VALIDAR RECEPCIONISTA
    // =====================================================

    private boolean esRecepcionistaAutenticado(
            HttpSession session
    ) {

        if (session == null) {

            return false;
        }


        Long idUsuario =
                obtenerLongSesion(
                        session,
                        SESION_ID_USUARIO
                );


        if (idUsuario == null
                || idUsuario <= 0) {

            return false;
        }


        Object rolSesion =
                session.getAttribute(
                        SESION_ROL_USUARIO
                );


        if (!(rolSesion instanceof String rol)
                || rol.isBlank()) {

            return false;
        }


        return ROL_RECEPCIONISTA
                .equalsIgnoreCase(
                        rol.trim()
                );
    }


    // =====================================================
    // OBTENER LONG DE SESIÓN
    // =====================================================

    /**
     * Lee de forma segura identificadores almacenados como:
     *
     * - Long
     * - Integer
     * - Number
     * - String numérico
     */
    private Long obtenerLongSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null
                || nombreAtributo == null
                || nombreAtributo.isBlank()) {

            return null;
        }


        Object valor =
                session.getAttribute(
                        nombreAtributo
                );


        // =================================================
        // NUMBER
        // =================================================

        if (valor instanceof Number numero) {

            long resultado =
                    numero.longValue();

            return resultado > 0
                    ? resultado
                    : null;
        }


        // =================================================
        // STRING
        // =================================================

        if (valor instanceof String texto
                && !texto.isBlank()) {

            try {

                long resultado =
                        Long.parseLong(
                                texto.trim()
                        );

                return resultado > 0
                        ? resultado
                        : null;

            } catch (
                    NumberFormatException ignored
            ) {

                return null;
            }
        }


        return null;
    }


    // =====================================================
    // LIMPIAR WIZARD
    // =====================================================

    private void limpiarWizard(
            HttpSession session
    ) {

        if (session == null) {

            return;
        }


        session.removeAttribute(
                SESION_WIZARD
        );
    }


    // =====================================================
    // LIMPIAR CONTEXTO WALK-IN
    // =====================================================

    /**
     * Elimina únicamente los datos temporales del Walk-in.
     *
     * NO cierra la sesión del recepcionista.
     */
    private void limpiarContextoWalkIn(
            HttpSession session
    ) {

        if (session == null) {

            return;
        }


        session.removeAttribute(
                SESION_ID_PACIENTE_WALKIN
        );

        session.removeAttribute(
                SESION_MODO_WALKIN
        );
    }
}