package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.NotificacionLaboratorio;
import com.hospital.sistemahospitalario.service.NotificacionLaboratorioService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/medico/laboratorio/notificaciones")
public class NotificacionLaboratorioController {

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String SESION_NOMBRE_COMPLETO =
            "nombreCompleto";

    private static final String SESION_NOMBRE_USUARIO =
            "nombreUsuario";


    private final NotificacionLaboratorioService
            notificacionLaboratorioService;


    public NotificacionLaboratorioController(
            NotificacionLaboratorioService notificacionLaboratorioService
    ) {

        this.notificacionLaboratorioService =
                notificacionLaboratorioService;
    }


    // =====================================================
    // MOSTRAR NOTIFICACIONES
    // =====================================================

    @GetMapping
    public String mostrarNotificaciones(
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            SESION_ID_USUARIO
                    );

            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            SESION_ID_SUCURSAL
                    );


            List<NotificacionLaboratorio> notificaciones =
                    notificacionLaboratorioService
                            .listarRecientes(
                                    idMedico,
                                    idSucursal
                            );


            long cantidadNoLeidas =
                    notificacionLaboratorioService
                            .contarNoLeidas(
                                    idMedico,
                                    idSucursal
                            );


            model.addAttribute(
                    "notificaciones",
                    notificaciones
            );

            model.addAttribute(
                    "cantidadNoLeidas",
                    cantidadNoLeidas
            );

            model.addAttribute(
                    "nombreMedico",
                    obtenerTextoSesion(
                            session,
                            SESION_NOMBRE_COMPLETO,
                            "Médico"
                    )
            );

            model.addAttribute(
                    "usuarioMedico",
                    obtenerTextoSesion(
                            session,
                            SESION_NOMBRE_USUARIO,
                            ""
                    )
            );


            return "medico/notificaciones-laboratorio";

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
    // VER NOTIFICACIÓN
    // =====================================================

    @PostMapping("/{idNotificacion}/ver")
    public String verNotificacion(
            @PathVariable Long idNotificacion,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            SESION_ID_USUARIO
                    );

            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            SESION_ID_SUCURSAL
                    );


            NotificacionLaboratorio notificacion =
                    notificacionLaboratorioService
                            .marcarComoLeida(
                                    idNotificacion,
                                    idMedico,
                                    idSucursal
                            );


            Long idOrden =
                    notificacion
                            .getOrdenLaboratorio()
                            .getIdOrdenLaboratorio();


            return "redirect:/medico/laboratorio/ordenes/"
                    + idOrden;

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

            return "redirect:/medico/laboratorio/notificaciones";
        }
    }


    // =====================================================
    // OBTENER ID
    // =====================================================

    private Long obtenerIdSesion(
            HttpSession session,
            String atributo
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "Su sesión ha expirado. "
                            + "Inicie sesión nuevamente."
            );
        }


        Object valor =
                session.getAttribute(
                        atributo
                );


        if (valor instanceof Number numero) {

            long id =
                    numero.longValue();

            if (id > 0) {

                return id;
            }
        }


        /*
         * Protección adicional por si algún login
         * almacenó el ID como texto.
         */
        if (valor != null) {

            try {

                long id =
                        Long.parseLong(
                                valor.toString()
                        );

                if (id > 0) {

                    return id;
                }

            } catch (NumberFormatException ignored) {
            }
        }


        throw new IllegalStateException(
                "La información de sesión no es válida."
        );
    }


    // =====================================================
    // TEXTO DE SESIÓN
    // =====================================================

    private String obtenerTextoSesion(
            HttpSession session,
            String atributo,
            String valorDefecto
    ) {

        if (session == null) {

            return valorDefecto;
        }


        Object valor =
                session.getAttribute(
                        atributo
                );


        if (valor == null
                ||
                valor.toString().isBlank()) {

            return valorDefecto;
        }


        return valor
                .toString()
                .trim();
    }
}