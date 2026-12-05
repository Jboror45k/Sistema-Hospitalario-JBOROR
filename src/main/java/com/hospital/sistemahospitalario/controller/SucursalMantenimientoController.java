
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.service.SucursalService;

import jakarta.servlet.http.HttpSession;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
 * CONTROLLER: Mantenimiento de Sucursales
 * =========================================================
 *
 * CU-14 - Mantenimiento de Catálogos.
 *
 * Permite al Administrador:
 * - Consultar sucursales.
 * - Buscar y filtrar.
 * - Crear y editar sucursales.
 * - Desactivar y reactivar.
 *
 * El Service valida los permisos y registra auditoría.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/sucursales")
public class SucursalMantenimientoController {

    private static final int TAMANO_PAGINA = 10;

    private static final String VISTA_LISTADO =
            "admin/sucursales/listado";

    private static final String VISTA_FORMULARIO =
            "admin/sucursales/formulario";

    private static final String REDIRECCION_LISTADO =
            "redirect:/admin/sucursales";

    private final SucursalService sucursalService;

    public SucursalMantenimientoController(
            SucursalService sucursalService
    ) {
        this.sucursalService = sucursalService;
    }

    // =====================================================
    // CU-14 - LISTAR Y FILTRAR
    // =====================================================

    @GetMapping
    public String listar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Boolean estado,
            @RequestParam(defaultValue = "0") int pagina,
            Model model
    ) {

        pagina = Math.max(pagina, 0);

        Pageable pageable = PageRequest.of(
                pagina,
                TAMANO_PAGINA,
                Sort.by("nombreSucursal").ascending()
        );

        Page<Sucursal> resultado =
                sucursalService.buscarParaMantenimiento(
                        nombre,
                        estado,
                        pageable
                );

        if (resultado.getTotalPages() > 0
                && pagina >= resultado.getTotalPages()) {

            pagina = 0;

            resultado = sucursalService.buscarParaMantenimiento(
                    nombre,
                    estado,
                    PageRequest.of(
                            0,
                            TAMANO_PAGINA,
                            Sort.by("nombreSucursal").ascending()
                    )
            );
        }

        model.addAttribute("sucursales", resultado.getContent());
        model.addAttribute("paginaActual", pagina);
        model.addAttribute("totalPaginas", resultado.getTotalPages());
        model.addAttribute("totalRegistros", resultado.getTotalElements());
        model.addAttribute("nombreFiltro", nombre == null ? "" : nombre);
        model.addAttribute("estadoFiltro", estado);

        return VISTA_LISTADO;
    }

    // =====================================================
    // CU-14 - FORMULARIO NUEVO
    // =====================================================

    @GetMapping("/nueva")
    public String nueva(Model model) {

        if (!model.containsAttribute("sucursal")) {
            model.addAttribute("sucursal", new Sucursal());
        }

        model.addAttribute("modoEdicion", false);
        model.addAttribute("tituloFormulario", "Nueva sucursal");

        return VISTA_FORMULARIO;
    }

    // =====================================================
    // CU-14 - CREAR
    // =====================================================

    @PostMapping("/crear")
    public String crear(
            @RequestParam String nombreSucursal,
            @RequestParam(required = false) String direccion,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String descripcion,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador = obtenerIdAdministrador(session);

            Sucursal guardada = sucursalService.crearParaMantenimiento(
                    nombreSucursal,
                    direccion,
                    telefono,
                    descripcion,
                    idAdministrador
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La sucursal "
                            + guardada.getNombreSucursal()
                            + " fue registrada correctamente."
            );

            return REDIRECCION_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            Sucursal formulario = new Sucursal();
            formulario.setNombreSucursal(nombreSucursal);
            formulario.setDireccion(direccion);
            formulario.setTelefono(telefono);
            formulario.setDescripcion(descripcion);

            redirectAttributes.addFlashAttribute("sucursal", formulario);
            redirectAttributes.addFlashAttribute(
                    "mensajeError", ex.getMessage()
            );

            return "redirect:/admin/sucursales/nueva";
        }
    }

    // =====================================================
    // CU-14 - FORMULARIO EDITAR
    // =====================================================

    @GetMapping("/editar/{idSucursal}")
    public String editar(
            @PathVariable Long idSucursal,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (idSucursal == null || idSucursal <= 0) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El identificador de la sucursal no es válido."
            );
            return REDIRECCION_LISTADO;
        }

        Sucursal sucursal = sucursalService.buscarPorId(idSucursal)
                .orElse(null);

        if (sucursal == null) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La sucursal seleccionada no existe."
            );
            return REDIRECCION_LISTADO;
        }

        if (!model.containsAttribute("sucursal")) {
            model.addAttribute("sucursal", sucursal);
        }

        model.addAttribute("modoEdicion", true);
        model.addAttribute("tituloFormulario", "Editar sucursal");

        return VISTA_FORMULARIO;
    }

    // =====================================================
    // CU-14 - ACTUALIZAR
    // =====================================================

    @PostMapping("/actualizar/{idSucursal}")
    public String actualizar(
            @PathVariable Long idSucursal,
            @RequestParam String nombreSucursal,
            @RequestParam(required = false) String direccion,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String descripcion,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador = obtenerIdAdministrador(session);

            Sucursal actualizada =
                    sucursalService.actualizarParaMantenimiento(
                            idSucursal,
                            nombreSucursal,
                            direccion,
                            telefono,
                            descripcion,
                            idAdministrador
                    );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La sucursal "
                            + actualizada.getNombreSucursal()
                            + " fue actualizada correctamente."
            );

            return REDIRECCION_LISTADO;

        } catch (IllegalArgumentException | IllegalStateException ex) {

            Sucursal formulario = new Sucursal();
            formulario.setIdSucursal(idSucursal);
            formulario.setNombreSucursal(nombreSucursal);
            formulario.setDireccion(direccion);
            formulario.setTelefono(telefono);
            formulario.setDescripcion(descripcion);

            redirectAttributes.addFlashAttribute("sucursal", formulario);
            redirectAttributes.addFlashAttribute(
                    "mensajeError", ex.getMessage()
            );

            return "redirect:/admin/sucursales/editar/" + idSucursal;
        }
    }

    // =====================================================
    // CU-14 - DESACTIVAR
    // =====================================================

    @PostMapping("/desactivar/{idSucursal}")
    public String desactivar(
            @PathVariable Long idSucursal,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            sucursalService.desactivarParaMantenimiento(
                    idSucursal,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La sucursal fue desactivada correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError", ex.getMessage()
            );
        }

        return REDIRECCION_LISTADO;
    }

    // =====================================================
    // CU-14 - REACTIVAR
    // =====================================================

    @PostMapping("/reactivar/{idSucursal}")
    public String reactivar(
            @PathVariable Long idSucursal,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            sucursalService.reactivarParaMantenimiento(
                    idSucursal,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La sucursal fue reactivada correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError", ex.getMessage()
            );
        }

        return REDIRECCION_LISTADO;
    }

    // =====================================================
    // CU-14 - ADMINISTRADOR DE LA SESIÓN
    // =====================================================

    private Long obtenerIdAdministrador(HttpSession session) {

        if (session == null) {
            throw new IllegalStateException(
                    "La sesión administrativa no es válida."
            );
        }

        Object valor = session.getAttribute("idUsuario");

        if (!(valor instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "La sesión administrativa ha expirado."
            );
        }

        return numero.longValue();
    }
}
