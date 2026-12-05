package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.ResultadoLaboratorio;
import com.hospital.sistemahospitalario.service.ResultadoLaboratorioService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/usuarios/laboratorio-validacion")
public class LaboratorioSupervisorController {

    // =====================================================
    // SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_NOMBRE_COMPLETO =
            "nombreCompleto";

    private static final String SESION_NOMBRE_USUARIO =
            "nombreUsuario";

    private static final String SESION_ROL =
            "rolUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String SESION_NOMBRE_SUCURSAL =
            "nombreSucursalUsuario";

    private static final String ROL_ADMINISTRADOR =
            "Administrador";


    // =====================================================
    // SERVICE
    // =====================================================

    private final ResultadoLaboratorioService
            resultadoLaboratorioService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public LaboratorioSupervisorController(
            ResultadoLaboratorioService resultadoLaboratorioService
    ) {

        this.resultadoLaboratorioService =
                resultadoLaboratorioService;
    }


    // =====================================================
    // BANDEJA
    // =====================================================

    @GetMapping
    public String mostrarBandeja(
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            DatosSesionAdministrador datosSesion =
                    obtenerSesionAdministrador(
                            session
                    );


            // =============================================
            // PENDIENTES DE VALIDACIÓN
            // =============================================

            List<ResultadoLaboratorio> resultados =
                    resultadoLaboratorioService
                            .listarPendientesValidacion(
                                    datosSesion.idUsuario(),
                                    datosSesion.idSucursal()
                            );


            // =============================================
            // RESULTADOS PUBLICADOS
            // =============================================

            List<ResultadoLaboratorio> resultadosPublicados =
                    resultadoLaboratorioService
                            .listarPublicadosParaSupervisor(
                                    datosSesion.idUsuario(),
                                    datosSesion.idSucursal()
                            );


            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "resultados",
                    resultados
            );

            model.addAttribute(
                    "resultadosPublicados",
                    resultadosPublicados
            );

            model.addAttribute(
                    "cantidadPendientes",
                    resultados.size()
            );

            model.addAttribute(
                    "cantidadPublicados",
                    resultadosPublicados.size()
            );

            agregarDatosSesionVista(
                    session,
                    model
            );

            return "usuarios/laboratorio-validacion";

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            ex.getMessage()
                    );

            return "redirect:/usuarios";
        }
    }


    // =====================================================
    // VALIDAR RESULTADO
    // =====================================================

    @PostMapping(
            "/resultados/{idResultadoLaboratorio}/validar"
    )
    public String validarResultado(
            @PathVariable
            Long idResultadoLaboratorio,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        try {

            DatosSesionAdministrador datosSesion =
                    obtenerSesionAdministrador(
                            session
                    );

            resultadoLaboratorioService
                    .validarPorSupervisor(
                            idResultadoLaboratorio,
                            datosSesion.idUsuario(),
                            datosSesion.idSucursal()
                    );

            redirectAttributes
                    .addFlashAttribute(
                            "mensaje",
                            "Resultado validado exitosamente."
                    );

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            ex.getMessage()
                    );
        }

        return "redirect:/usuarios/laboratorio-validacion";
    }


    // =====================================================
    // AUTORIZAR CORRECCIÓN
    // =====================================================

    @PostMapping(
            "/resultados/{idResultadoLaboratorio}/autorizar-correccion"
    )
    public String autorizarCorreccion(
            @PathVariable
            Long idResultadoLaboratorio,

            @RequestParam("motivo")
            String motivo,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        try {

            DatosSesionAdministrador datosSesion =
                    obtenerSesionAdministrador(
                            session
                    );

            resultadoLaboratorioService
                    .autorizarCorreccionResultadoPublicado(
                            idResultadoLaboratorio,
                            datosSesion.idUsuario(),
                            datosSesion.idSucursal(),
                            motivo
                    );

            redirectAttributes
                    .addFlashAttribute(
                            "mensaje",
                            "Corrección autorizada exitosamente. "
                                    + "El resultado debe ser corregido, "
                                    + "validado y publicado nuevamente."
                    );

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "error",
                            ex.getMessage()
                    );
        }

        return "redirect:/usuarios/laboratorio-validacion";
    }


    // =====================================================
    // DATOS PARA LA VISTA
    // =====================================================

    private void agregarDatosSesionVista(
            HttpSession session,
            Model model
    ) {

        model.addAttribute(
                "nombreCompleto",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_COMPLETO
                )
        );

        model.addAttribute(
                "nombreUsuario",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_USUARIO
                )
        );

        model.addAttribute(
                "rolUsuario",
                obtenerTextoSesion(
                        session,
                        SESION_ROL
                )
        );

        model.addAttribute(
                "nombreSucursal",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_SUCURSAL
                )
        );
    }


    // =====================================================
    // VALIDAR SESIÓN
    // =====================================================

    private DatosSesionAdministrador
    obtenerSesionAdministrador(
            HttpSession session
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "Debe iniciar sesión para continuar."
            );
        }

        Object idUsuarioSesion =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

        Object idSucursalSesion =
                session.getAttribute(
                        SESION_ID_SUCURSAL
                );

        Object rolSesion =
                session.getAttribute(
                        SESION_ROL
                );


        // =============================================
        // USUARIO
        // =============================================

        if (!(idUsuarioSesion instanceof Number)) {

            throw new IllegalStateException(
                    "La sesión del usuario no es válida."
            );
        }


        // =============================================
        // ROL
        // =============================================

        if (!(rolSesion instanceof String rol)
                ||
                rol.isBlank()
                ||
                !ROL_ADMINISTRADOR
                        .equalsIgnoreCase(
                                rol.trim()
                        )) {

            throw new IllegalStateException(
                    "No tiene autorización para administrar "
                            + "resultados de laboratorio."
            );
        }


        // =============================================
        // SUCURSAL
        // =============================================

        if (!(idSucursalSesion instanceof Number)) {

            throw new IllegalStateException(
                    "El Administrador debe tener una "
                            + "sucursal asignada."
            );
        }


        Long idUsuario =
                ((Number) idUsuarioSesion)
                        .longValue();

        Long idSucursal =
                ((Number) idSucursalSesion)
                        .longValue();


        if (idUsuario <= 0) {

            throw new IllegalStateException(
                    "El usuario de la sesión no es válido."
            );
        }


        if (idSucursal <= 0) {

            throw new IllegalStateException(
                    "La sucursal de la sesión no es válida."
            );
        }


        return new DatosSesionAdministrador(
                idUsuario,
                idSucursal
        );
    }


    // =====================================================
    // TEXTO DE SESIÓN
    // =====================================================

    private String obtenerTextoSesion(
            HttpSession session,
            String atributo
    ) {

        if (session == null
                ||
                atributo == null
                ||
                atributo.isBlank()) {

            return "";
        }

        Object valor =
                session.getAttribute(
                        atributo
                );

        if (valor == null) {

            return "";
        }

        return valor
                .toString()
                .trim();
    }


    // =====================================================
    // DATOS INTERNOS
    // =====================================================

    private record DatosSesionAdministrador(
            Long idUsuario,
            Long idSucursal
    ) {
    }
}