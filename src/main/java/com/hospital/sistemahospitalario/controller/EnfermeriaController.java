package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.SignoVital;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import com.hospital.sistemahospitalario.service.EnfermeriaService;
import com.hospital.sistemahospitalario.service.SignoVitalService;
import com.hospital.sistemahospitalario.service.AuditoriaService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.validation.BindingResult;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * =========================================================
 * CONTROLLER: Enfermería
 * =========================================================
 *
 * CU-07: Toma de Signos Vitales.
 *
 * Permite:
 *
 * - Visualizar pacientes presentes.
 * - Visualizar pacientes en toma de signos.
 * - Llamar pacientes.
 * - Abrir formulario de signos vitales.
 * - Registrar signos vitales.
 *
 * SEGURIDAD POR SUCURSAL:
 *
 * - El enfermero solamente visualiza citas
 *   pertenecientes a su sucursal.
 *
 * - No puede llamar pacientes de otra sucursal.
 *
 * - No puede abrir la toma de signos de una cita
 *   perteneciente a otra sucursal.
 *
 * =========================================================
 */
@Controller
public class EnfermeriaController {

    // =====================================================
    // SERVICIOS / REPOSITORIES
    // =====================================================

    private final EnfermeriaService enfermeriaService;

    private final SignoVitalService signoVitalService;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public EnfermeriaController(
            EnfermeriaService enfermeriaService,
            SignoVitalService signoVitalService,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {

        this.enfermeriaService =
                enfermeriaService;

        this.signoVitalService =
                signoVitalService;

        this.usuarioRepository =
                usuarioRepository;

        this.auditoriaService =
                auditoriaService;
    }

    // =====================================================
    // OBTENER SUCURSAL DESDE SESIÓN
    // =====================================================

    private Long obtenerIdSucursal(
            HttpSession session
    ) {

        Object idSucursalSesion =
                session.getAttribute(
                        "idSucursalUsuario"
                );

        if (!(idSucursalSesion instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "No fue posible identificar la sucursal "
                            + "del usuario autenticado."
            );
        }

        return numero.longValue();
    }

    // =====================================================
    // PANEL DE ENFERMERÍA
    // =====================================================

    @GetMapping("/enfermeria")
    public String mostrarPanel(
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // OBTENER SUCURSAL DEL ENFERMERO
            // =============================================

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            // =============================================
            // PACIENTES DE ESA SUCURSAL
            // =============================================

            List<Cita> pacientesPresentes =
                    enfermeriaService
                            .listarPacientesPresentes(
                                    idSucursal
                            );

            List<Cita> pacientesEnSignos =
                    enfermeriaService
                            .listarPacientesEnSignosVitales(
                                    idSucursal
                            );

            // =============================================
            // ENVIAR DATOS A LA VISTA
            // =============================================

            model.addAttribute(
                    "pacientesPresentes",
                    pacientesPresentes
            );

            model.addAttribute(
                    "pacientesEnSignos",
                    pacientesEnSignos
            );

            return "enfermeria/panel";

        } catch (IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/login";
        }
    }

    // =====================================================
    // LLAMAR PACIENTE
    // CU-07 PASO 1
    // =====================================================

    @PostMapping(
            "/enfermeria/citas/{idCita}/llamar"
    )
    public String llamarPaciente(
            @PathVariable Long idCita,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // OBTENER SUCURSAL
            // =============================================

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            // =============================================
            // LLAMAR PACIENTE DE LA MISMA SUCURSAL
            // =============================================

            Cita cita =
                    enfermeriaService
                            .llamarPaciente(
                                    idCita,
                                    idSucursal
                            );

            registrarAuditoriaEnfermeria(
                    session,
                    "LLAMAR_PACIENTE",
                    cita,
                    "Se llamó al paciente para toma de signos vitales "
                            + "de la cita #"
                            + cita.getIdCita()
                            + "."
            );

            String nombrePaciente =
                    cita.getPaciente() != null
                            ? cita.getPaciente()
                            .getNombreCompleto()
                            : "Paciente";

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Paciente "
                            + nombrePaciente
                            + " llamado correctamente para toma "
                            + "de signos vitales."
            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return "redirect:/enfermeria";
    }

    // =====================================================
    // MOSTRAR FORMULARIO DE SIGNOS VITALES
    // CU-07 PASOS 2 Y 3
    // =====================================================

    @GetMapping(
            "/enfermeria/citas/{idCita}/signos"
    )
    public String mostrarFormularioSignosVitales(
            @PathVariable Long idCita,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // OBTENER SUCURSAL
            // =============================================

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            // =============================================
            // BUSCAR CITA DENTRO DE LA SUCURSAL
            // =============================================

            Cita cita =
                    enfermeriaService
                            .buscarCitaParaSignosVitales(
                                    idCita,
                                    idSucursal
                            );

            // =============================================
            // EVITAR DUPLICADOS
            // =============================================

            if (signoVitalService
                    .existenSignosVitales(
                            idCita
                    )) {

                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "Los signos vitales de esta cita "
                                + "ya fueron registrados."
                );

                return "redirect:/enfermeria";
            }

            // =============================================
            // CREAR FORMULARIO
            // =============================================

            SignoVital signoVital =
                    new SignoVital();

            // =============================================
            // ENVIAR DATOS
            // =============================================

            model.addAttribute(
                    "cita",
                    cita
            );

            model.addAttribute(
                    "signoVital",
                    signoVital
            );

            return "enfermeria/signos";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/enfermeria";
        }
    }

    // =====================================================
    // REGISTRAR SIGNOS VITALES
    // CU-07
    // =====================================================

    @PostMapping(
            "/enfermeria/citas/{idCita}/signos"
    )
    public String registrarSignosVitales(

            @PathVariable Long idCita,

            @Valid
            SignoVital signoVital,

            BindingResult bindingResult,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        // =================================================
        // OBTENER SUCURSAL
        // =================================================

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/login";
        }

        // =================================================
        // RECUPERAR CITA DE LA MISMA SUCURSAL
        // =================================================

        Cita cita;

        try {

            cita =
                    enfermeriaService
                            .buscarCitaParaSignosVitales(
                                    idCita,
                                    idSucursal
                            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/enfermeria";
        }

        // =================================================
        // VALIDACIONES DEL FORMULARIO
        // =================================================

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "cita",
                    cita
            );

            model.addAttribute(
                    "signoVital",
                    signoVital
            );

            return "enfermeria/signos";
        }

        // =================================================
        // OBTENER ID DEL ENFERMERO DESDE SESIÓN
        // =================================================

        Object idUsuarioSesion =
                session.getAttribute(
                        "idUsuario"
                );

        if (!(idUsuarioSesion instanceof Number numero)
                || numero.longValue() <= 0) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La sesión del usuario no es válida. "
                            + "Por favor, inicie sesión nuevamente."
            );

            return "redirect:/login";
        }

        Long idEnfermero =
                numero.longValue();

        // =================================================
        // BUSCAR ENFERMERO
        // =================================================

        Usuario enfermero =
                usuarioRepository
                        .findById(
                                idEnfermero
                        )
                        .orElse(null);

        if (enfermero == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No fue posible identificar al "
                            + "empleado de enfermería."
            );

            return "redirect:/login";
        }

        // =================================================
        // VALIDAR ROL ENFERMERO
        // =================================================

        if (enfermero.getRol() == null
                || enfermero.getRol()
                .getNombreRol() == null
                || !enfermero.getRol()
                .getNombreRol()
                .trim()
                .equalsIgnoreCase(
                        "Enfermero"
                )) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario autenticado no tiene "
                            + "permisos de Enfermería."
            );

            return "redirect:/";
        }

        // =================================================
        // VALIDAR QUE EL ENFERMERO PERTENEZCA
        // A LA MISMA SUCURSAL DE LA SESIÓN
        // =================================================

        if (enfermero.getSucursal() == null
                || enfermero.getSucursal()
                .getIdSucursal() == null
                || !enfermero.getSucursal()
                .getIdSucursal()
                .equals(idSucursal)) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario autenticado no pertenece "
                            + "a la sucursal de la sesión."
            );

            return "redirect:/login";
        }

        // =================================================
        // REGISTRAR SIGNOS
        // =================================================

        try {

            SignoVital registro =
                    signoVitalService
                            .registrarSignosVitales(
                                    idCita,
                                    enfermero,
                                    signoVital
                            );

            registrarAuditoriaEnfermeria(
                    session,
                    "REGISTRAR_SIGNOS_VITALES",
                    cita,
                    "Se registraron los signos vitales de la cita #"
                            + idCita
                            + (Boolean.TRUE.equals(
                            registro.getEsEmergencia()
                    )
                            ? " con alerta de emergencia."
                            : ".")
            );

            // =============================================
            // MENSAJE SEGÚN EMERGENCIA
            // =============================================

            String nombrePaciente =
                    cita.getPaciente() != null
                            ? cita.getPaciente()
                            .getNombreCompleto()
                            : "Paciente";

            if (Boolean.TRUE.equals(
                    registro.getEsEmergencia()
            )) {

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "Signos vitales de emergencia registrados "
                                + "para paciente "
                                + nombrePaciente
                                + ". El paciente debe pasar "
                                + "directamente a consulta médica."
                );

            } else {

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "Signos vitales del paciente "
                                + nombrePaciente
                                + " registrados correctamente. "
                                + "El paciente puede regresar "
                                + "a la sala de espera."
                );
            }

            return "redirect:/enfermeria";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "cita",
                    cita
            );

            model.addAttribute(
                    "signoVital",
                    signoVital
            );

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "enfermeria/signos";
        }
    }


    // =====================================================
    // AUDITORÍA DE ENFERMERÍA
    // =====================================================

    private void registrarAuditoriaEnfermeria(
            HttpSession session,
            String accion,
            Cita cita,
            String descripcion
    ) {

        Long idUsuario = obtenerLongSesion(
                session,
                "idUsuario"
        );

        String nombreUsuario = obtenerTextoSesion(
                session,
                "nombreUsuario",
                null
        );

        String rol = obtenerTextoSesion(
                session,
                "rolUsuario",
                "Enfermero"
        );

        Long idSucursal = obtenerLongSesion(
                session,
                "idSucursalUsuario"
        );

        String nombreSucursal = obtenerTextoSesion(
                session,
                "nombreSucursalUsuario",
                "Sin sucursal"
        );

        auditoriaService.registrar(
                idUsuario,
                nombreUsuario,
                rol,
                idSucursal,
                nombreSucursal,
                "ENFERMERIA",
                accion,
                "CITA",
                cita != null ? cita.getIdCita() : null,
                descripcion
        );
    }

    private Long obtenerLongSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null) {
            return null;
        }

        Object valor = session.getAttribute(
                nombreAtributo
        );

        if (valor instanceof Number) {
            return ((Number) valor).longValue();
        }

        if (valor != null) {
            try {
                return Long.valueOf(
                        valor.toString()
                );
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        return null;
    }

    private String obtenerTextoSesion(
            HttpSession session,
            String nombreAtributo,
            String valorPredeterminado
    ) {

        if (session == null) {
            return valorPredeterminado;
        }

        Object valor = session.getAttribute(
                nombreAtributo
        );

        if (valor == null
                || valor.toString().isBlank()) {

            return valorPredeterminado;
        }

        return valor.toString().trim();
    }
}
