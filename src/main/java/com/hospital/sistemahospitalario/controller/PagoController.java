package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.PagoDTO;
import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.Pago;
import com.hospital.sistemahospitalario.model.Pago.EstadoPago;
import com.hospital.sistemahospitalario.service.CitaService;
import com.hospital.sistemahospitalario.service.PagoService;
import com.hospital.sistemahospitalario.service.AuditoriaService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.hospital.sistemahospitalario.service.CorreoService;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * =========================================================
 * CONTROLADOR: Pago
 * =========================================================
 * Gestiona el:
 *
 * CU-04 - Pago en Línea con Tarjeta.
 *
 * Funciones:
 *
 * - Mostrar formulario de pago.
 * - Validar sesión del paciente.
 * - Procesar el pago.
 * - Mostrar errores de pasarela.
 * - Mostrar comprobante.
 * - Impedir acceso a citas de otros pacientes.
 * =========================================================
 */
@Controller
public class PagoController {

    private final PagoService pagoService;
    private final CitaService citaService;
    private final CorreoService correoService;
    private final AuditoriaService auditoriaService;
    public PagoController(
            PagoService pagoService,
            CitaService citaService,
            CorreoService correoService,
            AuditoriaService auditoriaService
    ) {

        this.pagoService =
                pagoService;

        this.citaService =
                citaService;

        this.correoService =
                correoService;

        this.auditoriaService =
                auditoriaService;
    }

    /**
     * =====================================================
     * MOSTRAR FORMULARIO DE PAGO
     * =====================================================
     *
     * URL:
     *
     * /pagos/cita/{idCita}
     */
    @GetMapping("/pagos/cita/{idCita}")
    public String mostrarFormularioPago(
            @PathVariable Long idCita,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        Long idPaciente =
                obtenerIdPaciente(
                        session
                );

        if (idPaciente == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión para realizar el pago."
            );

            return "redirect:/login";
        }

        /*
         * Primero libera cualquier reserva que haya
         * vencido mientras el usuario navegaba.
         */
        citaService.expirarCitasPendientes();

        Optional<Cita> citaOptional =
                citaService.buscarPorIdYPaciente(
                        idCita,
                        idPaciente
                );

        if (citaOptional.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La cita indicada no existe o no pertenece al paciente."
            );

            return "redirect:/citas/agendar";
        }

        Cita cita =
                citaOptional.get();

        /*
         * Una cita ya pagada no debe volver a mostrar
         * el formulario.
         */
        if (EstadoCita.PAGADA.equals(
                cita.getEstado()
        )) {

            return "redirect:/pagos/cita/"
                    + idCita
                    + "/confirmacion";
        }

        /*
         * Solo las citas pendientes pueden pagarse.
         */
        if (!EstadoCita.PENDIENTE_PAGO.equals(
                cita.getEstado()
        )) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    obtenerMensajeEstadoNoPagable(
                            cita
                    )
            );

            return "redirect:/citas/agendar";
        }

        /*
         * La cita debe tener un monto definido.
         */
        if (!cita.tieneMontoConsultaValido()) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La cita no tiene un monto de consulta válido."
            );

            return "redirect:/citas/agendar";
        }

        PagoDTO pagoDTO =
                new PagoDTO();

        /*
         * UUID nuevo para aplicar idempotencia.
         */
        pagoDTO.setUuidIdempotencia(
                UUID.randomUUID().toString()
        );

        prepararModeloPago(
                model,
                cita,
                pagoDTO
        );

        return "pago/formulario";
    }

    /**
     * =====================================================
     * PROCESAR PAGO
     * =====================================================
     */
    @PostMapping("/pagos/cita/{idCita}")
    public String procesarPago(
            @PathVariable Long idCita,
            @Valid
            @ModelAttribute("pagoDTO")
            PagoDTO pagoDTO,
            BindingResult bindingResult,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        Long idPaciente =
                obtenerIdPaciente(
                        session
                );

        if (idPaciente == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Su sesión ha expirado. "
                            + "Por favor, inicie sesión nuevamente."
            );

            return "redirect:/login";
        }

        Optional<Cita> citaOptional =
                citaService.buscarPorIdYPaciente(
                        idCita,
                        idPaciente
                );

        if (citaOptional.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La cita indicada no existe o no pertenece al paciente."
            );

            return "redirect:/citas/agendar";
        }

        Cita cita =
                citaOptional.get();

        /*
         * Si las anotaciones de PagoDTO detectaron errores,
         * regresamos al formulario.
         *
         * Aquí todavía NO se consumió el UUID porque el
         * PagoService nunca fue ejecutado.
         */
        if (bindingResult.hasErrors()) {

            prepararModeloPago(
                    model,
                    cita,
                    pagoDTO
            );

            return "pago/formulario";
        }

        try {

            Pago pago =
                    pagoService.procesarPago(
                            idCita,
                            idPaciente,
                            pagoDTO
                    );

            /*
             * =============================================
             * PAGO APROBADO
             * =============================================
             */
            if (EstadoPago.APROBADO.equals(
                    pago.getEstado()
            )) {

                /*
                 * =============================================
                 * ENVIAR COMPROBANTE POR CORREO
                 * =============================================
                 *
                 * El pago ya fue aprobado y guardado.
                 *
                 * Si el correo falla, NO se revierte el pago.
                 * CorreoService realiza automáticamente
                 * los reintentos configurados.
                 */
                try {

                    correoService.enviarComprobantePago(
                            cita,
                            pago
                    );

                    redirectAttributes.addFlashAttribute(
                            "correoEnviado",
                            true
                    );

                } catch (Exception ex) {

                    /*
                     * El pago continúa siendo válido aunque
                     * el correo no haya podido enviarse.
                     */
                    redirectAttributes.addFlashAttribute(
                            "correoEnviado",
                            false
                    );

                    redirectAttributes.addFlashAttribute(
                            "errorCorreo",
                            "El pago fue realizado correctamente, "
                                    + "pero no fue posible enviar el "
                                    + "comprobante por correo electrónico."
                    );

                    System.err.println(
                            "Error enviando comprobante de la cita #"
                                    + idCita
                                    + ": "
                                    + ex.getMessage()
                    );
                }

                registrarAuditoriaPago(
                        session,
                        pago,
                        "PAGO_APROBADO",
                        "Pago en línea aprobado para la cita #"
                                + idCita
                                + ". Transacción: "
                                + pago.getNumeroTransaccion()
                                + "."
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "¡Pago realizado exitosamente! Número de "
                                + "transacción: "
                                + pago.getNumeroTransaccion()
                                + ". Su cita ha sido confirmada."
                );

                return "redirect:/pagos/cita/"
                        + idCita
                        + "/confirmacion";
            }

            /*
             * =============================================
             * PAGO RECHAZADO
             * =============================================
             */
            if (EstadoPago.RECHAZADO.equals(
                    pago.getEstado()
            )) {

                registrarAuditoriaPago(
                        session,
                        pago,
                        "PAGO_RECHAZADO",
                        "Pago en línea rechazado para la cita #"
                                + idCita
                                + "."
                );

                model.addAttribute(
                        "errorPasarela",
                        "La transacción con tarjeta fue rechazada "
                                + "por el banco. Por favor, verifique "
                                + "los datos de su tarjeta o intente "
                                + "con una tarjeta diferente."
                );
            }

            /*
             * =============================================
             * ERROR DE PROCESAMIENTO
             * =============================================
             */
            else if (EstadoPago.ERROR_PROCESAMIENTO.equals(
                    pago.getEstado()
            )) {

                registrarAuditoriaPago(
                        session,
                        pago,
                        "ERROR_PROCESAMIENTO",
                        "Error de procesamiento en pago en línea "
                                + "para la cita #"
                                + idCita
                                + "."
                );

                model.addAttribute(
                        "errorPasarela",
                        "El pago no pudo ser procesado. "
                                + "Por favor, intente nuevamente "
                                + "o utilice otra tarjeta."
                );
            }

            /*
             * =============================================
             * ERROR DE COMUNICACIÓN
             * =============================================
             */
            else if (EstadoPago.ERROR_COMUNICACION.equals(
                    pago.getEstado()
            )) {

                registrarAuditoriaPago(
                        session,
                        pago,
                        "ERROR_COMUNICACION",
                        "Error de comunicación con la pasarela "
                                + "durante el pago de la cita #"
                                + idCita
                                + "."
                );

                model.addAttribute(
                        "errorPasarela",
                        "Error de comunicación con la pasarela "
                                + "de pago. Intente nuevamente "
                                + "en unos minutos."
                );
            }

            /*
             * IMPORTANTE:
             *
             * El intento anterior ya fue almacenado en pagos.
             *
             * Para permitir un nuevo intento debemos crear
             * una nueva clave de idempotencia.
             */
            pagoDTO.setUuidIdempotencia(
                    UUID.randomUUID().toString()
            );

            /*
             * Limpia los datos sensibles antes de volver
             * a pintar el formulario.
             *
             * No queremos regresar CVV ni número completo
             * al HTML después de un intento.
             */
            pagoDTO.setNumeroTarjeta(
                    ""
            );

            pagoDTO.setCvv(
                    ""
            );

            prepararModeloPago(
                    model,
                    cita,
                    pagoDTO
            );

            return "pago/formulario";

        } catch (IllegalArgumentException ex) {

            /*
             * Errores como:
             *
             * - Luhn inválido
             * - MM/AA inválido
             * - tarjeta vencida
             */
            model.addAttribute(
                    "errorPasarela",
                    ex.getMessage()
            );

            prepararModeloPago(
                    model,
                    cita,
                    pagoDTO
            );

            return "pago/formulario";

        } catch (IllegalStateException ex) {

            /*
             * Si la cita expiró mientras el usuario estaba
             * llenando el formulario, se manda a la pantalla
             * especial de expiración.
             */
            if (ex.getMessage() != null
                    && ex.getMessage()
                    .toLowerCase()
                    .contains(
                            "expir"
                    )) {

                redirectAttributes.addFlashAttribute(
                        "error",
                        "El tiempo para confirmar su cita ha expirado. "
                                + "El horario seleccionado ha sido liberado."
                );

                return "redirect:/citas/agendar";
            }

            model.addAttribute(
                    "errorPasarela",
                    ex.getMessage()
            );

            prepararModeloPago(
                    model,
                    cita,
                    pagoDTO
            );

            return "pago/formulario";
        }
    }

    /**
     * =====================================================
     * COMPROBANTE DE PAGO
     * =====================================================
     */
    @GetMapping("/pagos/cita/{idCita}/confirmacion")
    public String mostrarConfirmacion(
            @PathVariable Long idCita,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        Long idPaciente =
                obtenerIdPaciente(
                        session
                );

        if (idPaciente == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión para consultar el comprobante."
            );

            return "redirect:/login";
        }

        Optional<Cita> citaOptional =
                citaService.buscarPorIdYPaciente(
                        idCita,
                        idPaciente
                );

        if (citaOptional.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La cita indicada no existe o no pertenece al paciente."
            );

            return "redirect:/citas/agendar";
        }

        Cita cita =
                citaOptional.get();

        Optional<Pago> pagoOptional =
                pagoService.buscarPagoAprobado(
                        idCita,
                        idPaciente
                );

        if (pagoOptional.isEmpty()) {

            /*
             * Si todavía está pendiente, vuelve a pago.
             */
            if (EstadoCita.PENDIENTE_PAGO.equals(
                    cita.getEstado()
            )) {

                return "redirect:/pagos/cita/"
                        + idCita;
            }

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se encontró un comprobante de pago "
                            + "aprobado para esta cita."
            );

            return "redirect:/citas/agendar";
        }

        model.addAttribute(
                "cita",
                cita
        );

        model.addAttribute(
                "pago",
                pagoOptional.get()
        );

        return "pago/confirmacion";
    }

    // =====================================================
    // AUDITORÍA DE PAGO EN LÍNEA
    // =====================================================

    private void registrarAuditoriaPago(
            HttpSession session,
            Pago pago,
            String accion,
            String descripcion
    ) {

        auditoriaService.registrar(
                obtenerLongSesion(session, "idUsuario", "idPaciente"),
                obtenerTextoSesion(
                        session,
                        "nombreUsuario",
                        "nombreUsuarioPaciente",
                        null
                ),
                obtenerTextoSesion(
                        session,
                        "rolUsuario",
                        null,
                        "Paciente"
                ),
                obtenerLongSesion(
                        session,
                        "idSucursalUsuario",
                        null
                ),
                obtenerTextoSesion(
                        session,
                        "nombreSucursalUsuario",
                        null,
                        "Sin sucursal"
                ),
                "PAGO_EN_LINEA",
                accion,
                "PAGO",
                pago != null ? pago.getIdPago() : null,
                descripcion
        );
    }

    private Long obtenerLongSesion(
            HttpSession session,
            String atributoPrincipal,
            String atributoAlterno
    ) {

        if (session == null) {
            return null;
        }

        Object valor = session.getAttribute(atributoPrincipal);

        if (valor == null && atributoAlterno != null) {
            valor = session.getAttribute(atributoAlterno);
        }

        if (valor instanceof Number) {
            return ((Number) valor).longValue();
        }

        if (valor != null) {
            try {
                return Long.valueOf(valor.toString());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }

    private String obtenerTextoSesion(
            HttpSession session,
            String atributoPrincipal,
            String atributoAlterno,
            String valorPredeterminado
    ) {

        if (session == null) {
            return valorPredeterminado;
        }

        Object valor = session.getAttribute(atributoPrincipal);

        if (valor == null && atributoAlterno != null) {
            valor = session.getAttribute(atributoAlterno);
        }

        if (valor == null || valor.toString().isBlank()) {
            return valorPredeterminado;
        }

        return valor.toString().trim();
    }

    /**
     * =====================================================
     * PREPARAR MODELO DEL FORMULARIO
     * =====================================================
     */
    private void prepararModeloPago(
            Model model,
            Cita cita,
            PagoDTO pagoDTO
    ) {

        model.addAttribute(
                "cita",
                cita
        );

        model.addAttribute(
                "pagoDTO",
                pagoDTO
        );

        /*
         * Calculamos los segundos restantes también en
         * servidor.
         *
         * JavaScript después utilizará este valor para
         * mostrar el temporizador.
         */
        long segundosRestantes =
                calcularSegundosRestantes(
                        cita
                );

        model.addAttribute(
                "segundosRestantes",
                segundosRestantes
        );
    }

    /**
     * Calcula el tiempo que queda antes de que la reserva
     * expire.
     */
    private long calcularSegundosRestantes(
            Cita cita
    ) {

        if (cita == null
                || cita.getFechaLimitePago() == null) {

            return 0;
        }

        long segundos =
                Duration.between(
                                LocalDateTime.now(),
                                cita.getFechaLimitePago()
                        )
                        .getSeconds();

        return Math.max(
                segundos,
                0
        );
    }

    /**
     * Obtiene el paciente autenticado.
     */
    private Long obtenerIdPaciente(
            HttpSession session
    ) {

        if (session == null) {
            return null;
        }

        Object idPaciente =
                session.getAttribute(
                        "idPaciente"
                );

        if (idPaciente instanceof Long) {

            return (Long) idPaciente;
        }

        if (idPaciente instanceof Integer) {

            return ((Integer) idPaciente)
                    .longValue();
        }

        if (idPaciente != null) {

            try {

                return Long.valueOf(
                        idPaciente.toString()
                );

            } catch (NumberFormatException ignored) {

                return null;
            }
        }

        return null;
    }

    /**
     * Mensaje según el estado actual de la cita.
     */
    /**
     * =====================================================
     * MENSAJE SEGÚN ESTADO NO PAGABLE
     * =====================================================
     *
     * Retorna un mensaje adecuado cuando una cita
     * ya no puede ser pagada debido a su estado actual.
     */
    private String obtenerMensajeEstadoNoPagable(
            Cita cita
    ) {

        if (cita == null
                || cita.getEstado() == null) {

            return "La cita no se encuentra disponible para pago.";
        }

        return switch (
                cita.getEstado()
                ) {

            // =================================================
            // CU-03 / CU-04
            // =================================================

            case EXPIRADA ->
                    "El tiempo para confirmar su cita ha expirado. "
                            + "El horario seleccionado fue liberado.";

            case CANCELADA ->
                    "La cita se encuentra cancelada.";

            case PENDIENTE_PAGO ->
                    "La cita se encuentra pendiente de pago.";

            case PAGADA ->
                    "La cita ya se encuentra pagada.";

            // =================================================
            // CU-05
            // =================================================

            case PACIENTE_PRESENTE ->
                    "La llegada del paciente ya fue registrada. "
                            + "La cita ya no se encuentra disponible "
                            + "para pago.";

            // =================================================
            // CU-07
            // =================================================

            case SIGNOS_VITALES ->
                    "La cita ya se encuentra en proceso "
                            + "de toma de signos vitales.";

            case ESPERA_CONSULTA ->
                    "La toma de signos vitales ya fue completada. "
                            + "La cita se encuentra en espera "
                            + "de consulta médica.";

            // =================================================
            // CU-08
            // =================================================

            case CONSULTA_MEDICA ->
                    "La cita ya se encuentra en consulta médica "
                            + "y no está disponible para pago.";

            case EVALUADA_PENDIENTE_CIERRE ->
                    "La consulta médica ya fue evaluada. "
                            + "La atención se encuentra pendiente "
                            + "de cierre.";

            case ATENCION_FINALIZADA ->
                    "La atención médica de esta cita "
                            + "ya fue finalizada.";

            case NO_ASISTIO ->
                    "La cita fue marcada como No Asistió "
                            + "y se encuentra cerrada.";

            // =================================================
            // ESTADO ANTERIOR
            // =================================================

            case ATENDIDA ->
                    "La cita ya fue atendida.";
        };
    }
    }