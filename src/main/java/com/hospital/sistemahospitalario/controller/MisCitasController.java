package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.service.CitaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * =========================================================
 * CONTROLADOR: Mis Citas
 * =========================================================
 *
 * Permite al paciente autenticado consultar únicamente
 * sus propias citas.
 *
 * Se utiliza como salida del:
 *
 * CU-04 - Pago en Línea con Tarjeta.
 *
 * Ruta:
 *
 * /citas/mis-citas
 *
 * Seguridad:
 *
 * - Requiere sesión de paciente.
 * - Obtiene el id del paciente desde HttpSession.
 * - Nunca recibe el id del paciente desde la URL.
 * - Solamente consulta citas pertenecientes al usuario
 *   autenticado.
 * =========================================================
 */
@Controller
public class MisCitasController {

    /**
     * Nombre utilizado durante el inicio de sesión
     * para almacenar el identificador del paciente.
     */
    private static final String SESION_ID_PACIENTE =
            "idPaciente";

    private final CitaService citaService;

    /**
     * Inyección del servicio.
     */
    public MisCitasController(
            CitaService citaService
    ) {

        this.citaService =
                citaService;
    }

    /**
     * =====================================================
     * MOSTRAR MIS CITAS
     * =====================================================
     *
     * GET:
     *
     * /citas/mis-citas
     */
    @GetMapping("/citas/mis-citas")
    public String mostrarMisCitas(
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        /*
         * =================================================
         * 1. VALIDAR SESIÓN
         * =================================================
         */

        Long idPaciente =
                obtenerIdPaciente(
                        session
                );

        if (idPaciente == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión para consultar sus citas."
            );

            return "redirect:/login";
        }

        /*
         * =================================================
         * 2. ACTUALIZAR CITAS VENCIDAS
         * =================================================
         *
         * Si alguna cita pendiente agotó sus cinco minutos,
         * se actualiza antes de mostrar el listado.
         */
        citaService.expirarCitasPendientes();

        /*
         * =================================================
         * 3. CONSULTAR CITAS DEL PACIENTE
         * =================================================
         */

        List<Cita> citas =
                citaService.listarPorPaciente(
                        idPaciente
                );

        /*
         * =================================================
         * 4. ENVIAR INFORMACIÓN A THYMELEAF
         * =================================================
         */

        model.addAttribute(
                "citas",
                citas
        );

        model.addAttribute(
                "cantidadCitas",
                citas.size()
        );

        return "citas/mis-citas";
    }

    /**
     * =====================================================
     * OBTENER PACIENTE AUTENTICADO
     * =====================================================
     */
    private Long obtenerIdPaciente(
            HttpSession session
    ) {

        if (session == null) {

            return null;
        }

        Object valor =
                session.getAttribute(
                        SESION_ID_PACIENTE
                );

        if (valor instanceof Long idPaciente) {

            return idPaciente;
        }

        if (valor instanceof Integer idPaciente) {

            return idPaciente.longValue();
        }

        return null;
    }
}