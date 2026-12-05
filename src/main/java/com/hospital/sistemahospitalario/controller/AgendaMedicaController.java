
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.EventoAgenda;
import com.hospital.sistemahospitalario.model.TareaMedica;

import com.hospital.sistemahospitalario.service.EventoAgendaService;
import com.hospital.sistemahospitalario.service.TareaMedicaService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * =========================================================
 * CU-16 - CONTROLLER: AGENDA MÉDICA
 * =========================================================
 *
 * Permite al médico:
 *
 * EVENTOS:
 * - Consultar su calendario.
 * - Crear eventos.
 * - Actualizar eventos.
 * - Eliminar eventos.
 *
 * TAREAS:
 * - Consultar tareas.
 * - Crear tareas.
 * - Completar tareas.
 * - Volver a marcar tareas como pendientes.
 * - Eliminar tareas.
 *
 * SEGURIDAD:
 * - Rutas protegidas mediante MedicoInterceptor.
 * - Identidad obtenida de la sesión.
 * - Validación de médico, rol, sucursal y propiedad
 *   realizada nuevamente en los servicios.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/medico/agenda")
public class AgendaMedicaController {

    // =====================================================
    // CONSTANTES DE SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    // =====================================================
    // SERVICIOS
    // =====================================================

    private final EventoAgendaService eventoAgendaService;

    private final TareaMedicaService tareaMedicaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public AgendaMedicaController(
            EventoAgendaService eventoAgendaService,
            TareaMedicaService tareaMedicaService
    ) {

        this.eventoAgendaService = eventoAgendaService;
        this.tareaMedicaService = tareaMedicaService;
    }

    // =====================================================
    // MOSTRAR CALENDARIO Y TAREAS
    // =====================================================

    @GetMapping
    public String mostrarAgenda(
            HttpSession session,
            Model model
    ) {

        Long idMedico = obtenerIdSesion(
                session,
                SESION_ID_USUARIO
        );

        Long idSucursal = obtenerIdSesion(
                session,
                SESION_ID_SUCURSAL
        );

        model.addAttribute(
                "eventos",
                eventoAgendaService.listarEventos(
                        idMedico,
                        idSucursal
                )
        );

        model.addAttribute(
                "tareas",
                tareaMedicaService.listarTareas(
                        idMedico,
                        idSucursal
                )
        );

        model.addAttribute(
                "totalPendientes",
                tareaMedicaService.contarTareas(
                        idMedico,
                        idSucursal,
                        false
                )
        );

        model.addAttribute(
                "totalCompletadas",
                tareaMedicaService.contarTareas(
                        idMedico,
                        idSucursal,
                        true
                )
        );

        return "medico/agenda";
    }

    // =====================================================
    // CU-16 - CREAR EVENTO
    // =====================================================

    @PostMapping("/eventos/crear")
    public String crearEvento(
            @ModelAttribute EventoAgenda evento,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico = obtenerIdSesion(
                    session,
                    SESION_ID_USUARIO
            );

            Long idSucursal = obtenerIdSesion(
                    session,
                    SESION_ID_SUCURSAL
            );

            eventoAgendaService.crearEvento(
                    idMedico,
                    idSucursal,
                    evento
            );

            agregarExito(
                    redirectAttributes,
                    "El evento médico se registró correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            agregarError(
                    redirectAttributes,
                    ex.getMessage()
            );
        }

        return "redirect:/medico/agenda";
    }

    // =====================================================
    // CU-16 - ACTUALIZAR EVENTO
    // =====================================================

    @PostMapping("/eventos/{idEvento}/actualizar")
    public String actualizarEvento(
            @PathVariable Long idEvento,
            @ModelAttribute EventoAgenda evento,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico = obtenerIdSesion(
                    session,
                    SESION_ID_USUARIO
            );

            Long idSucursal = obtenerIdSesion(
                    session,
                    SESION_ID_SUCURSAL
            );

            eventoAgendaService.actualizarEvento(
                    idEvento,
                    idMedico,
                    idSucursal,
                    evento
            );

            agregarExito(
                    redirectAttributes,
                    "El evento médico se actualizó correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            agregarError(
                    redirectAttributes,
                    ex.getMessage()
            );
        }

        return "redirect:/medico/agenda";
    }

    // =====================================================
    // CU-16 - ELIMINAR EVENTO
    // =====================================================

    @PostMapping("/eventos/{idEvento}/eliminar")
    public String eliminarEvento(
            @PathVariable Long idEvento,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico = obtenerIdSesion(
                    session,
                    SESION_ID_USUARIO
            );

            Long idSucursal = obtenerIdSesion(
                    session,
                    SESION_ID_SUCURSAL
            );

            eventoAgendaService.eliminarEvento(
                    idEvento,
                    idMedico,
                    idSucursal
            );

            agregarExito(
                    redirectAttributes,
                    "El evento médico se eliminó correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            agregarError(
                    redirectAttributes,
                    ex.getMessage()
            );
        }

        return "redirect:/medico/agenda";
    }

    // =====================================================
    // CU-16 - CREAR TAREA
    // =====================================================

    @PostMapping("/tareas/crear")
    public String crearTarea(
            @ModelAttribute TareaMedica tarea,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico = obtenerIdSesion(
                    session,
                    SESION_ID_USUARIO
            );

            Long idSucursal = obtenerIdSesion(
                    session,
                    SESION_ID_SUCURSAL
            );

            tareaMedicaService.crearTarea(
                    idMedico,
                    idSucursal,
                    tarea
            );

            agregarExito(
                    redirectAttributes,
                    "La tarea médica se registró correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            agregarError(
                    redirectAttributes,
                    ex.getMessage()
            );
        }

        return "redirect:/medico/agenda";
    }

    // =====================================================
    // CU-16 - COMPLETAR TAREA
    // =====================================================

    @PostMapping("/tareas/{idTarea}/completar")
    public String completarTarea(
            @PathVariable Long idTarea,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico = obtenerIdSesion(
                    session,
                    SESION_ID_USUARIO
            );

            Long idSucursal = obtenerIdSesion(
                    session,
                    SESION_ID_SUCURSAL
            );

            tareaMedicaService.completarTarea(
                    idTarea,
                    idMedico,
                    idSucursal
            );

            agregarExito(
                    redirectAttributes,
                    "La tarea se marcó como completada."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            agregarError(
                    redirectAttributes,
                    ex.getMessage()
            );
        }

        return "redirect:/medico/agenda";
    }

    // =====================================================
    // CU-16 - MARCAR TAREA COMO PENDIENTE
    // =====================================================

    @PostMapping("/tareas/{idTarea}/pendiente")
    public String marcarPendiente(
            @PathVariable Long idTarea,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico = obtenerIdSesion(
                    session,
                    SESION_ID_USUARIO
            );

            Long idSucursal = obtenerIdSesion(
                    session,
                    SESION_ID_SUCURSAL
            );

            tareaMedicaService.marcarPendiente(
                    idTarea,
                    idMedico,
                    idSucursal
            );

            agregarExito(
                    redirectAttributes,
                    "La tarea se marcó nuevamente como pendiente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            agregarError(
                    redirectAttributes,
                    ex.getMessage()
            );
        }

        return "redirect:/medico/agenda";
    }

    // =====================================================
    // CU-16 - ELIMINAR TAREA
    // =====================================================

    @PostMapping("/tareas/{idTarea}/eliminar")
    public String eliminarTarea(
            @PathVariable Long idTarea,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico = obtenerIdSesion(
                    session,
                    SESION_ID_USUARIO
            );

            Long idSucursal = obtenerIdSesion(
                    session,
                    SESION_ID_SUCURSAL
            );

            tareaMedicaService.eliminarTarea(
                    idTarea,
                    idMedico,
                    idSucursal
            );

            agregarExito(
                    redirectAttributes,
                    "La tarea médica se eliminó correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            agregarError(
                    redirectAttributes,
                    ex.getMessage()
            );
        }

        return "redirect:/medico/agenda";
    }

    // =====================================================
    // VALIDAR ID DE SESIÓN
    // =====================================================

    private Long obtenerIdSesion(
            HttpSession session,
            String atributo
    ) {

        if (session == null) {
            throw new IllegalStateException(
                    "Su sesión ha expirado. Inicie sesión nuevamente."
            );
        }

        Object valor = session.getAttribute(atributo);

        if (!(valor instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "No fue posible validar la sesión del médico."
            );
        }

        return numero.longValue();
    }

    // =====================================================
    // MENSAJES
    // =====================================================

    private void agregarExito(
            RedirectAttributes redirectAttributes,
            String mensaje
    ) {

        redirectAttributes.addFlashAttribute(
                "mensajeExito",
                mensaje
        );
    }

    private void agregarError(
            RedirectAttributes redirectAttributes,
            String mensaje
    ) {

        redirectAttributes.addFlashAttribute(
                "mensajeError",
                mensaje
        );
    }
}
