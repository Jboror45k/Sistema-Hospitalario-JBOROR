
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.ExamenLaboratorio;
import com.hospital.sistemahospitalario.model.Laboratorio;

import com.hospital.sistemahospitalario.repository.LaboratorioRepository;

import com.hospital.sistemahospitalario.service.ExamenLaboratorioMantenimientoService;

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

import java.math.BigDecimal;
import java.util.List;

/**
 * =========================================================
 * CU-14 - CONTROLLER: MANTENIMIENTO DE EXÁMENES
 * =========================================================
 *
 * Sistema Hospitalario Jboror.
 *
 * Administración del catálogo de exámenes.
 *
 * - Listar y buscar.
 * - Filtrar por estado.
 * - Paginar resultados.
 * - Crear y editar.
 * - Seleccionar laboratorio activo.
 * - Activar y desactivar.
 * - Mostrar validaciones.
 *
 * SEGURIDAD:
 *
 * - Rutas administrativas bajo /admin.
 * - Identificador del administrador desde la sesión.
 * - Validación de administrador en el servicio.
 *
 * AUDITORÍA:
 *
 * Las operaciones se registran mediante
 * ExamenLaboratorioMantenimientoServiceImpl.
 *
 * COMPATIBILIDAD:
 *
 * No modifica controladores de los CU-08,
 * CU-09 ni CU-10.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/examenes-laboratorio")
public class ExamenLaboratorioMantenimientoController {

    // =====================================================
    // RUTAS
    // =====================================================

    private static final String RUTA_LISTADO =
            "redirect:/admin/examenes-laboratorio";

    private static final String VISTA_LISTADO =
            "admin/examenes-laboratorio/listado";

    private static final String VISTA_FORMULARIO =
            "admin/examenes-laboratorio/formulario";

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final ExamenLaboratorioMantenimientoService examenService;

    private final LaboratorioRepository laboratorioRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ExamenLaboratorioMantenimientoController(
            ExamenLaboratorioMantenimientoService examenService,
            LaboratorioRepository laboratorioRepository
    ) {

        this.examenService = examenService;
        this.laboratorioRepository = laboratorioRepository;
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
        // CONSULTAR EXÁMENES
        // =================================================

        Page<ExamenLaboratorio> examenes =
                examenService.listar(
                        buscar,
                        estado,
                        PageRequest.of(
                                numeroPagina,
                                10,
                                Sort.by("nombre").ascending()
                        )
                );

        // =================================================
        // CORREGIR PÁGINAS FUERA DEL RANGO
        // =================================================

        if (examenes.getTotalPages() > 0
                && numeroPagina >= examenes.getTotalPages()) {

            numeroPagina = examenes.getTotalPages() - 1;

            examenes =
                    examenService.listar(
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
        // INFORMACIÓN PARA THYMELEAF
        // =================================================

        model.addAttribute("examenes", examenes);
        model.addAttribute("buscar", buscar);
        model.addAttribute("estadoFiltro", estado);

        return VISTA_LISTADO;
    }

    // =====================================================
    // FORMULARIO DE CREACIÓN
    // =====================================================

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute(
                "examen",
                new ExamenLaboratorio()
        );

        model.addAttribute(
                "modoEdicion",
                false
        );

        cargarLaboratoriosActivos(model);

        return VISTA_FORMULARIO;
    }

    // =====================================================
    // GUARDAR NUEVO EXAMEN
    // =====================================================

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam String codigo,
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String precio,
            @RequestParam(required = false) String unidadMedida,
            @RequestParam(required = false) String rangoReferencia,
            @RequestParam(required = false) Long idLaboratorio,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            BigDecimal precioValidado =
                    convertirPrecio(precio);

            ExamenLaboratorio examen =
                    examenService.crear(
                            codigo,
                            nombre,
                            descripcion,
                            precioValidado,
                            unidadMedida,
                            rangoReferencia,
                            idLaboratorio,
                            idAdministrador
                    );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El registro "
                            + examen.getNombre()
                            + " ha sido creado exitosamente."
            );

            return RUTA_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            conservarDatosFormulario(
                    redirectAttributes,
                    codigo,
                    nombre,
                    descripcion,
                    precio,
                    unidadMedida,
                    rangoReferencia,
                    idLaboratorio
            );

            return "redirect:/admin/examenes-laboratorio/nuevo";
        }
    }

    // =====================================================
    // FORMULARIO DE EDICIÓN
    // =====================================================

    @GetMapping("/editar/{idExamenLaboratorio}")
    public String editar(
            @PathVariable Long idExamenLaboratorio,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            ExamenLaboratorio examen =
                    examenService.buscarPorId(
                            idExamenLaboratorio
                    );

            model.addAttribute("examen", examen);

            model.addAttribute(
                    "modoEdicion",
                    true
            );

            cargarLaboratoriosActivos(model);

            return VISTA_FORMULARIO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return RUTA_LISTADO;
        }
    }

    // =====================================================
    // ACTUALIZAR EXAMEN
    // =====================================================

    @PostMapping("/actualizar/{idExamenLaboratorio}")
    public String actualizar(
            @PathVariable Long idExamenLaboratorio,
            @RequestParam String codigo,
            @RequestParam String nombre,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String precio,
            @RequestParam(required = false) String unidadMedida,
            @RequestParam(required = false) String rangoReferencia,
            @RequestParam(required = false) Long idLaboratorio,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            BigDecimal precioValidado =
                    convertirPrecio(precio);

            ExamenLaboratorio examen =
                    examenService.actualizar(
                            idExamenLaboratorio,
                            codigo,
                            nombre,
                            descripcion,
                            precioValidado,
                            unidadMedida,
                            rangoReferencia,
                            idLaboratorio,
                            idAdministrador
                    );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El registro "
                            + examen.getNombre()
                            + " ha sido actualizado correctamente."
            );

            return RUTA_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            conservarDatosFormulario(
                    redirectAttributes,
                    codigo,
                    nombre,
                    descripcion,
                    precio,
                    unidadMedida,
                    rangoReferencia,
                    idLaboratorio
            );

            return "redirect:/admin/examenes-laboratorio/editar/"
                    + idExamenLaboratorio;
        }
    }

    // =====================================================
    // DESACTIVAR EXAMEN
    //
    // No elimina el registro de PostgreSQL.
    // =====================================================

    @PostMapping("/desactivar/{idExamenLaboratorio}")
    public String desactivar(
            @PathVariable Long idExamenLaboratorio,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            examenService.desactivar(
                    idExamenLaboratorio,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El examen ha sido desactivado correctamente."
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
    // REACTIVAR EXAMEN
    // =====================================================

    @PostMapping("/reactivar/{idExamenLaboratorio}")
    public String reactivar(
            @PathVariable Long idExamenLaboratorio,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            examenService.activar(
                    idExamenLaboratorio,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El examen ha sido reactivado correctamente."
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
    // OBTENER LABORATORIOS ACTIVOS
    //
    // CU-14:
    // El desplegable solo debe permitir seleccionar
    // laboratorios que se encuentren activos.
    // =====================================================

    private void cargarLaboratoriosActivos(
            Model model
    ) {

        List<Laboratorio> laboratorios =
                laboratorioRepository
                        .findByEstadoTrueOrderByNombreAsc();

        model.addAttribute(
                "laboratorios",
                laboratorios
        );
    }

    // =====================================================
    // CONVERTIR Y VALIDAR PRECIO
    // =====================================================

    private BigDecimal convertirPrecio(
            String precio
    ) {

        if (precio == null || precio.isBlank()) {

            throw new IllegalArgumentException(
                    "El precio del examen es obligatorio."
            );
        }

        try {

            return new BigDecimal(precio.trim());

        } catch (NumberFormatException ex) {

            throw new IllegalArgumentException(
                    "Debe ingresar un precio numérico válido."
            );
        }
    }

    // =====================================================
    // CONSERVAR DATOS EN CASO DE ERROR
    //
    // Permite que el formulario recupere lo escrito
    // cuando una validación no se cumple.
    // =====================================================

    private void conservarDatosFormulario(
            RedirectAttributes redirectAttributes,
            String codigo,
            String nombre,
            String descripcion,
            String precio,
            String unidadMedida,
            String rangoReferencia,
            Long idLaboratorio
    ) {

        redirectAttributes.addFlashAttribute(
                "codigoAnterior",
                codigo
        );

        redirectAttributes.addFlashAttribute(
                "nombreAnterior",
                nombre
        );

        redirectAttributes.addFlashAttribute(
                "descripcionAnterior",
                descripcion
        );

        redirectAttributes.addFlashAttribute(
                "precioAnterior",
                precio
        );

        redirectAttributes.addFlashAttribute(
                "unidadMedidaAnterior",
                unidadMedida
        );

        redirectAttributes.addFlashAttribute(
                "rangoReferenciaAnterior",
                rangoReferencia
        );

        redirectAttributes.addFlashAttribute(
                "laboratorioAnterior",
                idLaboratorio
        );
    }

    // =====================================================
    // OBTENER ADMINISTRADOR DE LA SESIÓN
    // =====================================================

    private Long obtenerIdAdministrador(
            HttpSession session
    ) {

        Object valor =
                session.getAttribute("idUsuario");

        if (!(valor instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "Su sesión administrativa no es válida."
            );
        }

        return numero.longValue();
    }
}
