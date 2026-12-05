
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Medicamento;
import com.hospital.sistemahospitalario.service.MedicamentoMantenimientoService;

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

/**
 * =========================================================
 * CU-14 - CONTROLLER: MANTENIMIENTO DE MEDICAMENTOS
 * =========================================================
 *
 * Administración del catálogo general de medicamentos.
 *
 * FUNCIONALIDADES:
 *
 * - Listar medicamentos y buscar por filtros.
 * - Paginación.
 * - Crear medicamentos.
 * - Editar medicamentos.
 * - Activar y desactivar.
 * - Mostrar validaciones y mensajes.
 *
 * SEGURIDAD:
 *
 * - Obtiene el Administrador desde la sesión.
 * - El servicio verifica permisos desde PostgreSQL.
 * - Las operaciones se registran en auditoría.
 *
 * COMPATIBILIDAD:
 *
 * - No modifica el CU-11 de Farmacia.
 * - No elimina recetas ni despachos.
 * - No modifica inventarios por sucursal.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/medicamentos")
public class MedicamentoMantenimientoController {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String RUTA_LISTADO =
            "redirect:/admin/medicamentos";

    private static final String VISTA_LISTADO =
            "admin/medicamentos/listado";

    private static final String VISTA_FORMULARIO =
            "admin/medicamentos/formulario";

    // =====================================================
    // SERVICE
    // =====================================================

    private final MedicamentoMantenimientoService medicamentoService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public MedicamentoMantenimientoController(
            MedicamentoMantenimientoService medicamentoService
    ) {
        this.medicamentoService = medicamentoService;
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

        int numeroPagina = Math.max(0, pagina);

        Page<Medicamento> medicamentos =
                medicamentoService.listar(
                        buscar,
                        estado,
                        PageRequest.of(
                                numeroPagina,
                                10,
                                Sort.by("nombreMedicamento").ascending()
                        )
                );

        // Evitar páginas fuera del rango disponible.

        if (medicamentos.getTotalPages() > 0
                && numeroPagina >= medicamentos.getTotalPages()) {

            numeroPagina = medicamentos.getTotalPages() - 1;

            medicamentos = medicamentoService.listar(
                    buscar,
                    estado,
                    PageRequest.of(
                            numeroPagina,
                            10,
                            Sort.by("nombreMedicamento").ascending()
                    )
            );
        }

        model.addAttribute("medicamentos", medicamentos);
        model.addAttribute("buscar", buscar);
        model.addAttribute("estadoFiltro", estado);

        return VISTA_LISTADO;
    }

    // =====================================================
    // FORMULARIO DE CREACIÓN
    // =====================================================

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        if (!model.containsAttribute("medicamento")) {
            model.addAttribute(
                    "medicamento",
                    new Medicamento()
            );
        }

        model.addAttribute("modoEdicion", false);

        return VISTA_FORMULARIO;
    }

    // =====================================================
    // GUARDAR MEDICAMENTO
    // =====================================================

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam(required = false) String nombreMedicamento,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String precio,
            @RequestParam(required = false) String unidad,
            @RequestParam(required = false) String stockMinimo,
            @RequestParam(defaultValue = "false") Boolean controlado,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Medicamento medicamento = prepararMedicamento(
                    nombreMedicamento,
                    descripcion,
                    precio,
                    unidad,
                    stockMinimo,
                    controlado
            );

            medicamentoService.crear(
                    medicamento,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El medicamento ha sido creado exitosamente."
            );

            return RUTA_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            conservarFormulario(
                    redirectAttributes,
                    nombreMedicamento,
                    descripcion,
                    precio,
                    unidad,
                    stockMinimo,
                    controlado
            );

            return "redirect:/admin/medicamentos/nuevo";
        }
    }

    // =====================================================
    // FORMULARIO DE EDICIÓN
    // =====================================================

    @GetMapping("/editar/{idMedicamento}")
    public String editar(
            @PathVariable Long idMedicamento,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Medicamento medicamento =
                    medicamentoService.buscarPorId(idMedicamento);

            model.addAttribute("medicamento", medicamento);
            model.addAttribute("modoEdicion", true);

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
    // ACTUALIZAR MEDICAMENTO
    // =====================================================

    @PostMapping("/actualizar/{idMedicamento}")
    public String actualizar(
            @PathVariable Long idMedicamento,
            @RequestParam(required = false) String nombreMedicamento,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String precio,
            @RequestParam(required = false) String unidad,
            @RequestParam(required = false) String stockMinimo,
            @RequestParam(defaultValue = "false") Boolean controlado,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Medicamento medicamento = prepararMedicamento(
                    nombreMedicamento,
                    descripcion,
                    precio,
                    unidad,
                    stockMinimo,
                    controlado
            );

            medicamentoService.actualizar(
                    idMedicamento,
                    medicamento,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El medicamento ha sido actualizado correctamente."
            );

            return RUTA_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            conservarFormulario(
                    redirectAttributes,
                    nombreMedicamento,
                    descripcion,
                    precio,
                    unidad,
                    stockMinimo,
                    controlado
            );

            return "redirect:/admin/medicamentos/editar/"
                    + idMedicamento;
        }
    }

    // =====================================================
    // DESACTIVAR MEDICAMENTO
    // =====================================================

    @PostMapping("/desactivar/{idMedicamento}")
    public String desactivar(
            @PathVariable Long idMedicamento,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            medicamentoService.desactivar(
                    idMedicamento,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El medicamento ha sido desactivado correctamente."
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
    // REACTIVAR MEDICAMENTO
    // =====================================================

    @PostMapping("/reactivar/{idMedicamento}")
    public String reactivar(
            @PathVariable Long idMedicamento,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            medicamentoService.activar(
                    idMedicamento,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El medicamento ha sido reactivado correctamente."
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
    // PREPARAR DATOS DEL MEDICAMENTO
    // =====================================================

    private Medicamento prepararMedicamento(
            String nombreMedicamento,
            String descripcion,
            String precio,
            String unidad,
            String stockMinimo,
            Boolean controlado
    ) {

        Medicamento medicamento = new Medicamento();

        medicamento.setNombreMedicamento(nombreMedicamento);
        medicamento.setDescripcion(descripcion);
        medicamento.setUnidad(unidad);
        medicamento.setControlado(
                Boolean.TRUE.equals(controlado)
        );

        // Convertir precio.

        if (precio != null && !precio.isBlank()) {

            try {

                medicamento.setPrecio(
                        new BigDecimal(precio.trim())
                );

            } catch (NumberFormatException ex) {

                throw new IllegalArgumentException(
                        "Debe ingresar un precio numérico válido."
                );
            }
        }

        // Convertir stock mínimo opcional.

        if (stockMinimo != null && !stockMinimo.isBlank()) {

            try {

                medicamento.setStockMinimo(
                        Integer.valueOf(stockMinimo.trim())
                );

            } catch (NumberFormatException ex) {

                throw new IllegalArgumentException(
                        "El stock mínimo debe ser un número entero válido."
                );
            }
        }

        return medicamento;
    }

    // =====================================================
    // CONSERVAR DATOS SI FALLA UNA VALIDACIÓN
    // =====================================================

    private void conservarFormulario(
            RedirectAttributes redirectAttributes,
            String nombreMedicamento,
            String descripcion,
            String precio,
            String unidad,
            String stockMinimo,
            Boolean controlado
    ) {

        redirectAttributes.addFlashAttribute(
                "nombreAnterior",
                nombreMedicamento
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
                "unidadAnterior",
                unidad
        );

        redirectAttributes.addFlashAttribute(
                "stockMinimoAnterior",
                stockMinimo
        );

        redirectAttributes.addFlashAttribute(
                "controladoAnterior",
                Boolean.TRUE.equals(controlado)
        );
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
