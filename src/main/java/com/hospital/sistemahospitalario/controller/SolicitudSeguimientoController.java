package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.SolicitudSeguimiento;
import com.hospital.sistemahospitalario.service.SolicitudSeguimientoService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;


/**
 * =========================================================
 * CONTROLLER: SolicitudSeguimientoController
 * =========================================================
 *
 * CU-08 - FA02
 *
 * Permite al médico:
 *
 * - Abrir el formulario de seguimiento.
 * - Registrar motivo.
 * - Registrar observaciones opcionales.
 * - Crear una solicitud pendiente.
 * - Detectar si ya existe una solicitud pendiente.
 * - Continuar posteriormente con el agendamiento.
 * - Consultar la solicitud creada.
 *
 * Toda la seguridad real se valida nuevamente
 * en SolicitudSeguimientoService.
 *
 * =========================================================
 */
@Controller
public class SolicitudSeguimientoController {


    // =====================================================
    // SERVICE
    // =====================================================

    private final SolicitudSeguimientoService
            solicitudSeguimientoService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public SolicitudSeguimientoController(
            SolicitudSeguimientoService solicitudSeguimientoService
    ) {

        this.solicitudSeguimientoService =
                solicitudSeguimientoService;
    }


    // =====================================================
    // MOSTRAR FORMULARIO
    // =====================================================

    @GetMapping(
            "/medico/citas/{idCita}/seguimiento"
    )
    public String mostrarFormulario(
            @PathVariable Long idCita,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            "idUsuario"
                    );


            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            "idSucursalUsuario"
                    );


            // =============================================
            // VALIDAR CITA
            // =============================================

            Cita cita =
                    solicitudSeguimientoService
                            .prepararCitaParaSeguimiento(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );


            // =============================================
            // BUSCAR SOLICITUD PENDIENTE
            //
            // Si existe, NO se crea otra.
            //
            // El HTML utilizará este atributo para
            // mostrar el botón que continúa con CU-12.
            // =============================================

            Optional<SolicitudSeguimiento>
                    solicitudPendienteOptional =
                    solicitudSeguimientoService
                            .buscarSolicitudPendiente(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );


            SolicitudSeguimiento solicitudPendiente =
                    solicitudPendienteOptional
                            .orElse(
                                    null
                            );


            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "cita",
                    cita
            );


            model.addAttribute(
                    "solicitudPendiente",
                    solicitudPendiente
            );


            /*
             * Atributo sencillo para Thymeleaf.
             *
             * Así el HTML no necesita realizar
             * lógica complicada.
             */
            model.addAttribute(
                    "tieneSolicitudPendiente",
                    solicitudPendiente != null
            );


            agregarDatosMedico(
                    session,
                    model
            );


            return "medico/seguimiento";


        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );


            return "redirect:/medico";
        }
    }


    // =====================================================
    // CREAR SOLICITUD
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/seguimiento"
    )
    public String crearSolicitud(
            @PathVariable Long idCita,

            @RequestParam(
                    name = "motivo",
                    required = false
            )
            String motivo,

            @RequestParam(
                    name = "observaciones",
                    required = false
            )
            String observaciones,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            "idUsuario"
                    );


            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            "idSucursalUsuario"
                    );


            // =============================================
            // COMPROBAR SI YA EXISTE UNA SOLICITUD
            //
            // Aunque el HTML oculte el botón de creación,
            // el backend vuelve a comprobarlo.
            // =============================================

            Optional<SolicitudSeguimiento>
                    solicitudPendiente =
                    solicitudSeguimientoService
                            .buscarSolicitudPendiente(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );


            if (solicitudPendiente.isPresent()) {

                /*
                 * En lugar de generar error y volver
                 * al formulario, enviamos al médico
                 * directamente a la solicitud que ya existe.
                 */

                redirectAttributes
                        .addFlashAttribute(
                                "mensajeExito",
                                "La consulta ya tiene una solicitud "
                                        + "de seguimiento pendiente. "
                                        + "Puede continuar con el agendamiento."
                        );


                return "redirect:/medico/seguimientos/"
                        + solicitudPendiente
                        .get()
                        .getIdSolicitudSeguimiento();
            }


            // =============================================
            // CREAR SOLICITUD
            // =============================================

            SolicitudSeguimiento solicitud =
                    solicitudSeguimientoService
                            .crearSolicitud(
                                    idCita,
                                    idMedico,
                                    idSucursal,
                                    motivo,
                                    observaciones
                            );


            // =============================================
            // MENSAJE ÉXITO
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeExito",
                            "Solicitud de seguimiento creada "
                                    + "correctamente. Quedó pendiente "
                                    + "de agendamiento."
                    );


            return "redirect:/medico/seguimientos/"
                    + solicitud.getIdSolicitudSeguimiento();


        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            // =============================================
            // MENSAJE ERROR
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );


            // =============================================
            // CONSERVAR FORMULARIO
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "motivoIngresado",
                            motivo
                    );


            redirectAttributes
                    .addFlashAttribute(
                            "observacionesIngresadas",
                            observaciones
                    );


            return "redirect:/medico/citas/"
                    + idCita
                    + "/seguimiento";
        }
    }


    // =====================================================
    // VER SOLICITUD
    // =====================================================

    @GetMapping(
            "/medico/seguimientos/{idSolicitud}"
    )
    public String verSolicitud(
            @PathVariable Long idSolicitud,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            "idUsuario"
                    );


            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            "idSucursalUsuario"
                    );


            // =============================================
            // BUSCAR SOLICITUD SEGURA
            // =============================================

            SolicitudSeguimiento solicitud =
                    solicitudSeguimientoService
                            .buscarSolicitudDelMedico(
                                    idSolicitud,
                                    idMedico,
                                    idSucursal
                            );


            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "solicitud",
                    solicitud
            );


            agregarDatosMedico(
                    session,
                    model
            );


            return "medico/seguimiento-creado";


        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );


            return "redirect:/medico";
        }
    }


    // =====================================================
    // OBTENER ID DESDE SESIÓN
    // =====================================================

    private Long obtenerIdSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "La sesión del usuario no es válida."
            );
        }


        Object valor =
                session.getAttribute(
                        nombreAtributo
                );


        if (valor == null) {

            throw new IllegalStateException(
                    "La sesión ha expirado. "
                            + "Debe iniciar sesión nuevamente."
            );
        }


        if (valor instanceof Long valorLong) {

            if (valorLong <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }


            return valorLong;
        }


        if (valor instanceof Number numero) {

            long resultado =
                    numero.longValue();


            if (resultado <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }


            return resultado;
        }


        try {

            long resultado =
                    Long.parseLong(
                            valor.toString()
                    );


            if (resultado <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }


            return resultado;


        } catch (NumberFormatException ex) {

            throw new IllegalStateException(
                    "La información de sesión no es válida."
            );
        }
    }


    // =====================================================
    // DATOS MÉDICO PARA HTML
    // =====================================================

    private void agregarDatosMedico(
            HttpSession session,
            Model model
    ) {

        Object nombre =
                session.getAttribute(
                        "nombreCompleto"
                );


        Object usuario =
                session.getAttribute(
                        "nombreUsuario"
                );


        model.addAttribute(
                "nombreMedico",
                nombre != null
                        ? nombre.toString()
                        : "Médico"
        );


        model.addAttribute(
                "usuarioMedico",
                usuario != null
                        ? usuario.toString()
                        : ""
        );
    }
}