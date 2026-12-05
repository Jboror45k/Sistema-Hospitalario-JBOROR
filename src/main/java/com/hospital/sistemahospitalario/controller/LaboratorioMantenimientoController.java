
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Laboratorio;
import com.hospital.sistemahospitalario.service.LaboratorioMantenimientoService;

import jakarta.servlet.http.HttpSession;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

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
 * CU-14 - CONTROLLER: MANTENIMIENTO DE LABORATORIOS
 * =========================================================
 *
 * Administración del catálogo de laboratorios.
 *
 * - Listar y buscar.
 * - Crear y editar.
 * - Activar y desactivar.
 * - Mostrar validaciones.
 *
 * Las reglas de negocio y auditoría se encuentran
 * en LaboratorioMantenimientoServiceImpl.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/laboratorios")
public class LaboratorioMantenimientoController {

    private static final String RUTA_LISTADO =
            "redirect:/admin/laboratorios";

    private final LaboratorioMantenimientoService laboratorioService;

    public LaboratorioMantenimientoController(
            LaboratorioMantenimientoService laboratorioService
    ) {
        this.laboratorioService = laboratorioService;
    }

    // =====================================================
    // LISTADO CON FILTROS Y PAGINACIÓN
    // =====================================================

    @GetMapping
    public String listar(
            @RequestParam(required = false) String buscar,
            @RequestParam(required = false) Boolean estado,
            @RequestParam(defaultValue = "0") int pagina,
            Model model
    ) {

        // =================================================
        // EVITAR PÁGINAS NEGATIVAS
        // =================================================

        int numeroPagina = Math.max(0, pagina);

        // =================================================
        // CONSULTAR LABORATORIOS
        // =================================================

        Page<Laboratorio> laboratorios =
                laboratorioService.buscarParaMantenimiento(
                        buscar,
                        estado,
                        PageRequest.of(
                                numeroPagina,
                                10,
                                Sort.by("nombre").ascending()
                        )
                );

        // =================================================
        // EVITAR PÁGINAS FUERA DEL RANGO DISPONIBLE
        // =================================================
        //
        // Ejemplo:
        //
        // Si solamente existe una página y alguien solicita
        // pagina=1, regresamos a la página disponible.
        //
        // Así evitamos mostrar:
        //
        // Página 2 de 1
        //
        // =================================================

        if (laboratorios.getTotalPages() > 0
                && numeroPagina >= laboratorios.getTotalPages()) {

            numeroPagina = laboratorios.getTotalPages() - 1;

            laboratorios =
                    laboratorioService.buscarParaMantenimiento(
                            buscar,
                            estado,
                            PageRequest.of(
                                    numeroPagina,
                                    10,
                                    Sort.by("nombre").ascending()
                            )
                    );
        }

        // =================================================
        // ENVIAR INFORMACIÓN A LA VISTA
        // =================================================

        model.addAttribute("laboratorios", laboratorios);
        model.addAttribute("buscar", buscar);
        model.addAttribute("estadoFiltro", estado);

        return "admin/laboratorios/listado";
    }

    // =====================================================
    // FORMULARIO DE CREACIÓN
    // =====================================================
    //
    // IMPORTANTE:
    //
    // Este método permite acceder a:
    //
    // /admin/laboratorios/nuevo
    //
    // Es utilizado por el botón:
    //
    // Nuevo laboratorio
    //
    // =====================================================

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute(
                "laboratorio",
                new Laboratorio()
        );

        model.addAttribute(
                "modoEdicion",
                false
        );

        return "admin/laboratorios/formulario";
    }

    // =====================================================
    // GUARDAR
    // =====================================================

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            laboratorioService.crearParaMantenimiento(
                    nombre,
                    descripcion,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El laboratorio ha sido creado exitosamente."
            );

            return RUTA_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            redirectAttributes.addFlashAttribute(
                    "nombreAnterior",
                    nombre
            );

            redirectAttributes.addFlashAttribute(
                    "descripcionAnterior",
                    descripcion
            );

            return "redirect:/admin/laboratorios/nuevo";
        }
    }

    // =====================================================
    // FORMULARIO DE EDICIÓN
    // =====================================================

    @GetMapping("/editar/{idLaboratorio}")
    public String editar(
            @PathVariable Long idLaboratorio,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        return laboratorioService.buscarPorId(idLaboratorio)
                .map(laboratorio -> {

                    model.addAttribute("laboratorio", laboratorio);
                    model.addAttribute("modoEdicion", true);

                    return "admin/laboratorios/formulario";

                })
                .orElseGet(() -> {

                    redirectAttributes.addFlashAttribute(
                            "error",
                            "El laboratorio seleccionado no existe."
                    );

                    return RUTA_LISTADO;
                });
    }

    // =====================================================
    // ACTUALIZAR
    // =====================================================

    @PostMapping("/actualizar/{idLaboratorio}")
    public String actualizar(
            @PathVariable Long idLaboratorio,
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            laboratorioService.actualizarParaMantenimiento(
                    idLaboratorio,
                    nombre,
                    descripcion,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El laboratorio ha sido actualizado correctamente."
            );

            return RUTA_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return "redirect:/admin/laboratorios/editar/"
                    + idLaboratorio;
        }
    }

    // =====================================================
    // DESACTIVAR
    // =====================================================

    @PostMapping("/desactivar/{idLaboratorio}")
    public String desactivar(
            @PathVariable Long idLaboratorio,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            laboratorioService.desactivarParaMantenimiento(
                    idLaboratorio,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El laboratorio ha sido desactivado correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return RUTA_LISTADO;
    }

    // =====================================================
    // REACTIVAR
    // =====================================================

    @PostMapping("/reactivar/{idLaboratorio}")
    public String reactivar(
            @PathVariable Long idLaboratorio,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            laboratorioService.reactivarParaMantenimiento(
                    idLaboratorio,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El laboratorio ha sido reactivado correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return RUTA_LISTADO;
    }

    // =====================================================
    // OBTENER ADMINISTRADOR DE LA SESIÓN
    // =====================================================

    private Long obtenerIdAdministrador(HttpSession session) {

        Object valor = session.getAttribute("idUsuario");

        if (!(valor instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "Su sesión administrativa no es válida."
            );
        }

        return numero.longValue();
    }
}
