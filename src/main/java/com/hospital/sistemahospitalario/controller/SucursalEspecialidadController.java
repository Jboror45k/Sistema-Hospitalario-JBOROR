package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.SucursalEspecialidad;
import com.hospital.sistemahospitalario.service.EspecialidadService;
import com.hospital.sistemahospitalario.service.SucursalEspecialidadService;
import com.hospital.sistemahospitalario.service.SucursalService;

import jakarta.servlet.http.HttpSession;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * =========================================================
 * CONTROLADOR: SucursalEspecialidad
 * =========================================================
 *
 * CU-13 - Configuración de Sedes y Especialidades.
 *
 * Permite al Administrador:
 *
 * - Listar asignaciones.
 * - Filtrar por ID.
 * - Crear nuevas asignaciones.
 * - Desactivar asignaciones.
 * - Reactivar asignaciones.
 *
 * Todas las operaciones utilizan la sesión administrativa
 * y la lógica crítica se valida nuevamente en el Service.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/branch-specialty")
public class SucursalEspecialidadController {

    private static final String SESION_ID_ADMINISTRADOR =
            "idAdministrador";

    private static final String SESION_NOMBRE_ADMINISTRADOR =
            "nombreAdministrador";


    private final SucursalEspecialidadService
            sucursalEspecialidadService;

    private final SucursalService
            sucursalService;

    private final EspecialidadService
            especialidadService;


    /**
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */
    public SucursalEspecialidadController(
            SucursalEspecialidadService
                    sucursalEspecialidadService,
            SucursalService sucursalService,
            EspecialidadService especialidadService
    ) {

        this.sucursalEspecialidadService =
                sucursalEspecialidadService;

        this.sucursalService =
                sucursalService;

        this.especialidadService =
                especialidadService;
    }


    /**
     * =====================================================
     * LISTAR / FILTRAR
     * =====================================================
     *
     * Permite mostrar todas las asignaciones o filtrar
     * mediante el ID de la relación.
     */
    @GetMapping
    public String listar(

            @RequestParam(
                    name = "pagina",
                    defaultValue = "0"
            )
            int pagina,

            @RequestParam(
                    name = "id",
                    required = false
            )
            Long id,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        Long idAdministrador =
                obtenerIdAdministrador(
                        session
                );


        if (idAdministrador == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión como administrador "
                            + "para ingresar a este módulo."
            );

            return "redirect:/login";
        }


        if (pagina < 0) {

            pagina = 0;
        }


        Pageable pageable =
                PageRequest.of(
                        pagina,
                        10
                );


        Page<SucursalEspecialidad> paginaAsignaciones;


        if (id != null) {

            paginaAsignaciones =
                    sucursalEspecialidadService
                            .buscarPorId(
                                    id,
                                    pageable
                            );

        } else {

            paginaAsignaciones =
                    sucursalEspecialidadService
                            .listar(
                                    pageable
                            );
        }


        model.addAttribute(
                "paginaAsignaciones",
                paginaAsignaciones
        );


        model.addAttribute(
                "idFiltro",
                id
        );


        agregarDatosAdministrador(
                model,
                session
        );


        return "branch-specialty/lista";
    }


    /**
     * =====================================================
     * MOSTRAR FORMULARIO
     * =====================================================
     */
    @GetMapping("/create")
    public String mostrarFormulario(

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        Long idAdministrador =
                obtenerIdAdministrador(
                        session
                );


        if (idAdministrador == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión como administrador "
                            + "para ingresar a este módulo."
            );

            return "redirect:/login";
        }


        cargarCatalogos(
                model
        );


        agregarDatosAdministrador(
                model,
                session
        );


        return "branch-specialty/formulario";
    }


    /**
     * =====================================================
     * CREAR / ASIGNAR
     * =====================================================
     */
    @PostMapping("/create")
    public String asignar(

            @RequestParam(
                    name = "idSucursal",
                    required = false
            )
            Long idSucursal,

            @RequestParam(
                    name = "idEspecialidad",
                    required = false
            )
            Long idEspecialidad,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        Long idAdministrador =
                obtenerIdAdministrador(
                        session
                );


        if (idAdministrador == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión como administrador "
                            + "para realizar esta operación."
            );

            return "redirect:/login";
        }


        /**
         * =================================================
         * VALIDACIÓN DEL FORMULARIO
         * =================================================
         */

        if (idSucursal == null) {

            model.addAttribute(
                    "mensajeError",
                    "Debe seleccionar una sede."
            );

            model.addAttribute(
                    "idSucursalSeleccionada",
                    null
            );

            model.addAttribute(
                    "idEspecialidadSeleccionada",
                    idEspecialidad
            );

            cargarCatalogos(
                    model
            );

            agregarDatosAdministrador(
                    model,
                    session
            );

            return "branch-specialty/formulario";
        }


        if (idEspecialidad == null) {

            model.addAttribute(
                    "mensajeError",
                    "Debe seleccionar una especialidad."
            );

            model.addAttribute(
                    "idSucursalSeleccionada",
                    idSucursal
            );

            model.addAttribute(
                    "idEspecialidadSeleccionada",
                    null
            );

            cargarCatalogos(
                    model
            );

            agregarDatosAdministrador(
                    model,
                    session
            );

            return "branch-specialty/formulario";
        }


        try {

            sucursalEspecialidadService
                    .asignar(
                            idSucursal,
                            idEspecialidad,
                            idAdministrador
                    );


            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Especialidad asignada a la sede correctamente."
            );


            return "redirect:/branch-specialty";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );


            model.addAttribute(
                    "idSucursalSeleccionada",
                    idSucursal
            );


            model.addAttribute(
                    "idEspecialidadSeleccionada",
                    idEspecialidad
            );


            cargarCatalogos(
                    model
            );


            agregarDatosAdministrador(
                    model,
                    session
            );


            return "branch-specialty/formulario";
        }
    }


    /**
     * =====================================================
     * DESACTIVAR
     * =====================================================
     */
    @PostMapping("/desactivar/{id}")
    public String desactivar(

            @PathVariable
            Long id,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        Long idAdministrador =
                obtenerIdAdministrador(
                        session
                );


        if (idAdministrador == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión como administrador "
                            + "para realizar esta operación."
            );

            return "redirect:/login";
        }


        try {

            sucursalEspecialidadService
                    .desactivar(
                            id,
                            idAdministrador
                    );


            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La asignación fue eliminada correctamente."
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


        return "redirect:/branch-specialty";
    }


    /**
     * =====================================================
     * REACTIVAR
     * =====================================================
     */
    @PostMapping("/reactivar/{id}")
    public String reactivar(

            @PathVariable
            Long id,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        Long idAdministrador =
                obtenerIdAdministrador(
                        session
                );


        if (idAdministrador == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión como administrador "
                            + "para realizar esta operación."
            );

            return "redirect:/login";
        }


        try {

            sucursalEspecialidadService
                    .reactivar(
                            id,
                            idAdministrador
                    );


            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La asignación fue reactivada correctamente."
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


        return "redirect:/branch-specialty";
    }


    /**
     * =====================================================
     * CARGAR CATÁLOGOS
     * =====================================================
     *
     * El CU-13 solamente permite seleccionar:
     *
     * - sucursales activas;
     * - especialidades activas.
     */
    private void cargarCatalogos(
            Model model
    ) {

        model.addAttribute(
                "sucursales",
                sucursalService.listarActivas()
        );


        model.addAttribute(
                "especialidades",
                especialidadService.listarActivas()
        );
    }


    /**
     * =====================================================
     * DATOS DEL ADMINISTRADOR
     * =====================================================
     */
    private void agregarDatosAdministrador(
            Model model,
            HttpSession session
    ) {

        model.addAttribute(
                "nombreAdministrador",
                session != null
                        ? session.getAttribute(
                        SESION_NOMBRE_ADMINISTRADOR
                )
                        : null
        );
    }


    /**
     * =====================================================
     * OBTENER ADMINISTRADOR
     * =====================================================
     */
    private Long obtenerIdAdministrador(
            HttpSession session
    ) {

        if (session == null) {

            return null;
        }


        Object valor =
                session.getAttribute(
                        SESION_ID_ADMINISTRADOR
                );


        if (valor instanceof Number numero) {

            long id =
                    numero.longValue();


            return id > 0
                    ? id
                    : null;
        }


        if (valor instanceof String texto
                && !texto.isBlank()) {

            try {

                long id =
                        Long.parseLong(
                                texto.trim()
                        );


                return id > 0
                        ? id
                        : null;

            } catch (
                    NumberFormatException ignored
            ) {

                return null;
            }
        }


        return null;
    }
}