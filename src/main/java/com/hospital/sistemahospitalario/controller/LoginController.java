package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.LoginDTO;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.service.AutenticacionService;
import com.hospital.sistemahospitalario.service.AuditoriaService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.text.Normalizer;

/**
 * =========================================================
 * CONTROLADOR: Inicio de sesión
 * =========================================================
 *
 * Login único del Sistema Hospitalario Jboror.
 *
 * Detecta automáticamente el rol del usuario y lo dirige
 * al módulo correspondiente.
 *
 * Roles registrados actualmente:
 *
 * - Administrador
 * - Médico
 * - Enfermero
 * - Recepcionista
 * - Cajero
 * - Laboratorista
 * - Farmacéutico
 * - Paciente
 *
 * =========================================================
 */
@Controller
public class LoginController {

    // =====================================================
    // SESIÓN GENERAL
    // =====================================================

    public static final String SESION_ID_USUARIO =
            "idUsuario";

    public static final String SESION_NOMBRE_COMPLETO =
            "nombreCompleto";

    public static final String SESION_NOMBRE_USUARIO =
            "nombreUsuario";

    public static final String SESION_ROL =
            "rolUsuario";

    public static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    public static final String SESION_NOMBRE_SUCURSAL =
            "nombreSucursalUsuario";


    // =====================================================
    // RN-GLOBAL-007
    // =====================================================

    private static final String MENSAJE_SESION_EXPIRADA =
            "Su sesión ha expirado por inactividad. "
                    + "Por favor, inicie sesión nuevamente.";


    // =====================================================
    // SESIÓN DEL PACIENTE
    // =====================================================

    private static final String SESION_ID_PACIENTE =
            "idPaciente";

    private static final String SESION_NOMBRE_PACIENTE =
            "nombrePaciente";

    private static final String SESION_USUARIO_PACIENTE =
            "nombreUsuarioPaciente";


    // =====================================================
    // SESIÓN DEL ADMINISTRADOR
    // =====================================================

    private static final String SESION_ID_ADMINISTRADOR =
            "idAdministrador";

    private static final String SESION_NOMBRE_ADMINISTRADOR =
            "nombreAdministrador";

    private static final String SESION_USUARIO_ADMINISTRADOR =
            "nombreUsuarioAdministrador";

    private static final String SESION_ROL_ADMINISTRADOR =
            "rolAdministrador";


    // =====================================================
    // ROLES
    // =====================================================

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String ROL_MEDICO =
            "Médico";

    private static final String ROL_ENFERMERO =
            "Enfermero";

    private static final String ROL_RECEPCIONISTA =
            "Recepcionista";

    private static final String ROL_CAJERO =
            "Cajero";

    private static final String ROL_LABORATORISTA =
            "Laboratorista";

    private static final String ROL_FARMACEUTICO =
            "Farmacéutico";

    private static final String ROL_PACIENTE =
            "Paciente";


    // =====================================================
    // SERVICIOS
    // =====================================================

    private final AutenticacionService autenticacionService;

    private final AuditoriaService auditoriaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public LoginController(
            AutenticacionService autenticacionService,
            AuditoriaService auditoriaService
    ) {

        this.autenticacionService =
                autenticacionService;

        this.auditoriaService =
                auditoriaService;
    }


    // =====================================================
    // MOSTRAR LOGIN
    // =====================================================

    @GetMapping("/login")
    public String mostrarLogin(

            @RequestParam(
                    name = "dpi",
                    required = false
            )
            String dpi,

            @RequestParam(
                    name = "sesionExpirada",
                    required = false,
                    defaultValue = "false"
            )
            boolean sesionExpirada,

            HttpSession session,

            Model model
    ) {

        Object idUsuario =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

        Object rolUsuario =
                session.getAttribute(
                        SESION_ROL
                );

        if (idUsuario instanceof Number
                &&
                rolUsuario instanceof String rol
                &&
                !rol.isBlank()) {

            return redirigirSegunRol(
                    rol
            );
        }


        if (session.getAttribute(
                SESION_ID_ADMINISTRADOR
        ) != null) {

            return "redirect:/usuarios";
        }


        if (session.getAttribute(
                SESION_ID_PACIENTE
        ) != null) {

            return "redirect:/citas/agendar";
        }


        if (!model.containsAttribute(
                "loginDTO"
        )) {

            model.addAttribute(
                    "loginDTO",
                    new LoginDTO()
            );
        }


        model.addAttribute(
                "dpiVerificado",
                dpi
        );


        // =================================================
        // RN-GLOBAL-007
        // SESIÓN EXPIRADA POR INACTIVIDAD
        // =================================================

        if (sesionExpirada) {

            model.addAttribute(
                    "error",
                    MENSAJE_SESION_EXPIRADA
            );
        }


        return "login";
    }


    // =====================================================
    // PROCESAR LOGIN
    // =====================================================

    @PostMapping("/login")
    public String procesarLogin(

            @Valid
            LoginDTO loginDTO,

            BindingResult bindingResult,

            HttpServletRequest request,

            Model model
    ) {

        // =================================================
        // VALIDAR FORMULARIO
        // =================================================

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "loginDTO",
                    loginDTO
            );

            return "login";
        }


        try {

            // =============================================
            // AUTENTICACIÓN ÚNICA
            // =============================================

            Usuario usuario =
                    autenticacionService
                            .autenticarUsuario(
                                    loginDTO
                                            .getNombreUsuario(),

                                    loginDTO
                                            .getContrasena()
                            );


            // =============================================
            // VALIDAR ROL
            // =============================================

            if (usuario.getRol() == null
                    ||
                    usuario.getRol()
                            .getNombreRol() == null
                    ||
                    usuario.getRol()
                            .getNombreRol()
                            .isBlank()) {

                throw new IllegalStateException(
                        "El usuario no tiene un rol asignado."
                );
            }


            // =============================================
            // ELIMINAR SESIÓN ANTERIOR
            // =============================================

            HttpSession sesionAnterior =
                    request.getSession(
                            false
                    );


            if (sesionAnterior != null) {

                sesionAnterior.invalidate();
            }


            // =============================================
            // CREAR NUEVA SESIÓN
            // =============================================

            HttpSession nuevaSesion =
                    request.getSession(
                            true
                    );


            nuevaSesion.setMaxInactiveInterval(
                    30 * 60
            );


            // =============================================
            // SESIÓN GENERAL
            // =============================================

            guardarSesionGeneral(
                    nuevaSesion,
                    usuario
            );


            // =============================================
            // AUDITORÍA
            // LOGIN EXITOSO
            // =============================================

            auditoriaService.registrar(

                    usuario.getIdUsuario(),

                    usuario.getNombreUsuario(),

                    usuario.getRol()
                            .getNombreRol(),

                    usuario.getSucursal() != null
                            ? usuario.getSucursal()
                            .getIdSucursal()
                            : null,

                    usuario.getSucursal() != null
                            ? usuario.getSucursal()
                            .getNombreSucursal()
                            : "Sin sucursal",

                    "LOGIN",

                    "LOGIN_EXITOSO",

                    "USUARIO",

                    usuario.getIdUsuario(),

                    "Inicio de sesión exitoso."
            );


            // =============================================
            // PACIENTE
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_PACIENTE
            )) {

                guardarSesionPaciente(
                        nuevaSesion,
                        usuario
                );

                return "redirect:/citas/agendar";
            }


            // =============================================
            // ADMINISTRADOR
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_ADMINISTRADOR
            )) {

                guardarSesionAdministrador(
                        nuevaSesion,
                        usuario
                );

                return "redirect:/usuarios";
            }


            // =============================================
            // RECEPCIONISTA
            // CU-05
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_RECEPCIONISTA
            )) {

                return "redirect:/recepcion";
            }


            // =============================================
            // CAJERO
            // CU-06
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_CAJERO
            )) {

                return "redirect:/caja/cobro-consulta";
            }


            // =============================================
            // ENFERMERO
            // CU-07
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_ENFERMERO
            )) {

                return "redirect:/enfermeria";
            }


            // =============================================
            // MÉDICO
            // CU-08
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_MEDICO
            )) {

                return "redirect:/medico";
            }


            // =============================================
            // LABORATORISTA
            // CU-09
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_LABORATORISTA
            )) {

                return "redirect:/laboratorio";
            }


            // =============================================
            // FARMACÉUTICO
            // CU-11 - DESPACHO DE MEDICAMENTOS
            // =============================================

            if (tieneRol(
                    usuario,
                    ROL_FARMACEUTICO
            )) {

                /*
                 * La sesión general ya contiene:
                 *
                 * - idUsuario
                 * - nombreCompleto
                 * - nombreUsuario
                 * - rolUsuario
                 * - idSucursalUsuario
                 * - nombreSucursalUsuario
                 *
                 * FarmaciaInterceptor protegerá /farmacia/**
                 *
                 * DespachoMedicamentoService también vuelve
                 * a validar usuario, rol y sucursal contra
                 * la base de datos antes de modificar stock.
                 */

                return "redirect:/farmacia";
            }


            // =============================================
            // ROL DESCONOCIDO
            // =============================================

            invalidarSesion(
                    nuevaSesion
            );

            throw new IllegalStateException(
                    "El rol asignado al usuario no tiene un módulo disponible."
            );


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "loginDTO",
                    loginDTO
            );

            model.addAttribute(
                    "error",
                    ex.getMessage()
            );

            return "login";
        }
    }


    // =====================================================
    // GUARDAR SESIÓN GENERAL
    // =====================================================

    private void guardarSesionGeneral(
            HttpSession session,
            Usuario usuario
    ) {

        session.setAttribute(
                SESION_ID_USUARIO,
                usuario.getIdUsuario()
        );


        session.setAttribute(
                SESION_NOMBRE_COMPLETO,
                usuario.getNombreCompleto()
        );


        session.setAttribute(
                SESION_NOMBRE_USUARIO,
                usuario.getNombreUsuario()
        );


        session.setAttribute(
                SESION_ROL,
                usuario.getRol()
                        .getNombreRol()
                        .trim()
        );


        // =================================================
        // SUCURSAL
        // =================================================

        if (usuario.getSucursal() != null) {

            session.setAttribute(
                    SESION_ID_SUCURSAL,
                    usuario.getSucursal()
                            .getIdSucursal()
            );

            session.setAttribute(
                    SESION_NOMBRE_SUCURSAL,
                    usuario.getSucursal()
                            .getNombreSucursal()
            );

        } else {

            session.removeAttribute(
                    SESION_ID_SUCURSAL
            );

            session.removeAttribute(
                    SESION_NOMBRE_SUCURSAL
            );
        }
    }


    // =====================================================
    // SESIÓN PACIENTE
    // =====================================================

    private void guardarSesionPaciente(
            HttpSession session,
            Usuario paciente
    ) {

        session.setAttribute(
                SESION_ID_PACIENTE,
                paciente.getIdUsuario()
        );


        session.setAttribute(
                SESION_NOMBRE_PACIENTE,
                paciente.getNombreCompleto()
        );


        session.setAttribute(
                SESION_USUARIO_PACIENTE,
                paciente.getNombreUsuario()
        );
    }


    // =====================================================
    // SESIÓN ADMINISTRADOR
    // =====================================================

    private void guardarSesionAdministrador(
            HttpSession session,
            Usuario administrador
    ) {

        session.setAttribute(
                SESION_ID_ADMINISTRADOR,
                administrador.getIdUsuario()
        );


        session.setAttribute(
                SESION_NOMBRE_ADMINISTRADOR,
                administrador.getNombreCompleto()
        );


        session.setAttribute(
                SESION_USUARIO_ADMINISTRADOR,
                administrador.getNombreUsuario()
        );


        session.setAttribute(
                SESION_ROL_ADMINISTRADOR,
                administrador.getRol()
                        .getNombreRol()
        );
    }


    // =====================================================
    // VALIDAR ROL
    // =====================================================

    private boolean tieneRol(
            Usuario usuario,
            String nombreRolEsperado
    ) {

        return usuario != null
                &&
                usuario.getRol() != null
                &&
                usuario.getRol()
                        .getNombreRol() != null
                &&
                usuario.getRol()
                        .getNombreRol()
                        .trim()
                        .equalsIgnoreCase(
                                nombreRolEsperado
                        );
    }


    // =====================================================
    // REDIRECCIÓN SEGÚN SESIÓN
    // =====================================================

    private String redirigirSegunRol(
            String rol
    ) {

        String rolNormalizado =
                normalizarRol(
                        rol
                );

        return switch (
                rolNormalizado
                ) {

            case "paciente" ->
                    "redirect:/citas/agendar";

            case "administrador",
                 "admin" ->
                    "redirect:/usuarios";

            case "recepcionista" ->
                    "redirect:/recepcion";

            case "cajero" ->
                    "redirect:/caja/cobro-consulta";

            case "enfermero" ->
                    "redirect:/enfermeria";


            // =============================================
            // CU-08
            // =============================================

            case "medico" ->
                    "redirect:/medico";


            // =============================================
            // CU-09
            // =============================================

            case "laboratorista" ->
                    "redirect:/laboratorio";


            // =============================================
            // CU-11
            // FARMACIA
            // =============================================

            case "farmaceutico" ->
                    "redirect:/farmacia";


            default ->
                    "redirect:/";
        };
    }


    // =====================================================
    // NORMALIZAR ROL
    // =====================================================

    private String normalizarRol(
            String texto
    ) {

        if (texto == null) {

            return "";
        }


        String normalizado =
                Normalizer.normalize(
                        texto.trim(),
                        Normalizer.Form.NFD
                );


        return normalizado
                .replaceAll(
                        "\\p{M}",
                        ""
                )
                .toLowerCase();
    }


    // =====================================================
    // INVALIDAR SESIÓN
    // =====================================================

    private void invalidarSesion(
            HttpSession session
    ) {

        if (session != null) {

            try {

                session.invalidate();

            } catch (
                    IllegalStateException ignored
            ) {

                /*
                 * La sesión ya estaba invalidada.
                 */
            }
        }
    }


    // =====================================================
    // CERRAR SESIÓN
    // =====================================================

    @GetMapping("/logout")
    public String cerrarSesion(

            HttpServletRequest request,

            RedirectAttributes redirectAttributes
    ) {

        HttpSession session =
                request.getSession(
                        false
                );


        if (session != null) {

            Object idUsuarioSesion =
                    session.getAttribute(
                            SESION_ID_USUARIO
                    );

            Object nombreUsuarioSesion =
                    session.getAttribute(
                            SESION_NOMBRE_USUARIO
                    );

            Object rolSesion =
                    session.getAttribute(
                            SESION_ROL
                    );

            Object idSucursalSesion =
                    session.getAttribute(
                            SESION_ID_SUCURSAL
                    );

            Object nombreSucursalSesion =
                    session.getAttribute(
                            SESION_NOMBRE_SUCURSAL
                    );

            Long idUsuario =
                    idUsuarioSesion instanceof Number numero
                            ? numero.longValue()
                            : null;

            Long idSucursal =
                    idSucursalSesion instanceof Number numero
                            ? numero.longValue()
                            : null;

            String nombreUsuario =
                    nombreUsuarioSesion != null
                            ? nombreUsuarioSesion.toString()
                            : null;

            String rol =
                    rolSesion != null
                            ? rolSesion.toString()
                            : null;

            String nombreSucursal =
                    nombreSucursalSesion != null
                            ? nombreSucursalSesion.toString()
                            : "Sin sucursal";


            if (idUsuario != null) {

                auditoriaService.registrar(
                        idUsuario,
                        nombreUsuario,
                        rol,
                        idSucursal,
                        nombreSucursal,
                        "LOGIN",
                        "LOGOUT",
                        "USUARIO",
                        idUsuario,
                        "Cierre de sesión exitoso."
                );
            }


            session.invalidate();
        }


        redirectAttributes.addFlashAttribute(
                "mensaje",
                "La sesión se cerró correctamente."
        );


        return "redirect:/";
    }
}