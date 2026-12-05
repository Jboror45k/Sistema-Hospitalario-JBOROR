package com.hospital.sistemahospitalario.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * =========================================================
 * CONTROLADOR: Portal público
 * =========================================================
 * Muestra la página principal del Sistema Hospitalario.
 *
 * También comprueba si existe una sesión activa de paciente
 * para personalizar las opciones del encabezado.
 *
 * Autor: José Boror
 * =========================================================
 */
@Controller
public class PortalController {

    private static final String SESION_ID_PACIENTE =
            "idPaciente";

    private static final String SESION_NOMBRE_PACIENTE =
            "nombrePaciente";

    private static final String SESION_USUARIO_PACIENTE =
            "nombreUsuarioPaciente";

    /**
     * Muestra la página principal del portal.
     *
     * URL:
     * http://localhost:8080/
     */
    @GetMapping("/")
    public String mostrarPortal(
            HttpSession session,
            Model model
    ) {

        Object valorIdPaciente =
                session.getAttribute(
                        SESION_ID_PACIENTE
                );

        boolean sesionPacienteActiva =
                valorIdPaciente instanceof Number numero
                        && numero.longValue() > 0;

        /*
         * Informa a portal.html si el paciente
         * inició sesión.
         */
        model.addAttribute(
                "sesionPacienteActiva",
                sesionPacienteActiva
        );

        /*
         * Cuando existe una sesión activa, se envían
         * los datos necesarios para mostrarlos
         * en el encabezado del portal.
         */
        if (sesionPacienteActiva) {

            String nombrePaciente =
                    obtenerTextoSesion(
                            session,
                            SESION_NOMBRE_PACIENTE,
                            "Paciente"
                    );

            String nombreUsuario =
                    obtenerTextoSesion(
                            session,
                            SESION_USUARIO_PACIENTE,
                            ""
                    );

            model.addAttribute(
                    "nombrePaciente",
                    nombrePaciente
            );

            model.addAttribute(
                    "nombreUsuarioPaciente",
                    nombreUsuario
            );
        }

        return "portal";
    }

    /**
     * Obtiene de forma segura un texto guardado
     * dentro de la sesión.
     */
    private String obtenerTextoSesion(
            HttpSession session,
            String nombreAtributo,
            String valorPredeterminado
    ) {

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (valor instanceof String texto
                && !texto.isBlank()) {

            return texto.trim();
        }

        return valorPredeterminado;
    }
}