
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Rol;
import com.hospital.sistemahospitalario.service.AuditoriaService;
import com.hospital.sistemahospitalario.service.RolService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * =========================================================
 * CU-14 - CONTROLLER: MANTENIMIENTO DE ROLES
 * =========================================================
 *
 * Permite al Administrador:
 *
 * - Listar roles.
 * - Buscar por nombre.
 * - Crear roles.
 * - Editar roles.
 * - Desactivar roles.
 * - Reactivar roles.
 *
 * Seguridad:
 * - AdministradorInterceptor.
 * - Validación adicional de sesión.
 * - Reglas de protección en RolServiceImpl.
 *
 * Auditoría:
 * - Registra las operaciones realizadas.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/roles")
public class RolController {

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private final RolService rolService;
    private final AuditoriaService auditoriaService;

    public RolController(
            RolService rolService,
            AuditoriaService auditoriaService
    ) {
        this.rolService = rolService;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // LISTAR Y BUSCAR ROLES
    // =====================================================

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "") String busqueda,
            HttpSession session,
            Model modelo
    ) {

        String texto = busqueda == null
                ? ""
                : busqueda.trim();

        int numeroPagina = Math.max(0, pagina);

        Pageable pageable = PageRequest.of(
                numeroPagina,
                10,
                Sort.by("nombreRol").ascending()
        );

        Page<Rol> resultados;

        if (texto.isEmpty()) {
            resultados = rolService.listarPaginado(pageable);
        } else {
            resultados = rolService.buscarPorNombre(
                    texto,
                    pageable
            );
        }

        modelo.addAttribute("paginaRoles", resultados);
        modelo.addAttribute("busqueda", texto);
        modelo.addAttribute("paginaActual", numeroPagina);

        agregarDatosAdministrador(modelo, session);

        return "admin/roles/listado";
    }

    // =====================================================
    // MOSTRAR FORMULARIO DE CREACIÓN
    // =====================================================

    @GetMapping("/nuevo")
    public String nuevo(
            HttpSession session,
            Model modelo
    ) {

        Rol rol = new Rol();
        rol.setActivo(true);

        modelo.addAttribute("rol", rol);
        modelo.addAttribute("modoEdicion", false);

        agregarDatosAdministrador(modelo, session);

        return "admin/roles/formulario";
    }

    // =====================================================
    // MOSTRAR FORMULARIO DE EDICIÓN
    // =====================================================

    @GetMapping("/editar/{idRol}")
    public String editar(
            @PathVariable Long idRol,
            HttpSession session,
            Model modelo,
            RedirectAttributes redirect
    ) {

        Rol rol = rolService.buscarPorId(idRol)
                .orElse(null);

        if (rol == null) {
            redirect.addFlashAttribute(
                    "mensajeError",
                    "El rol solicitado no existe."
            );
            return "redirect:/admin/roles";
        }

        modelo.addAttribute("rol", rol);
        modelo.addAttribute("modoEdicion", true);

        agregarDatosAdministrador(modelo, session);

        return "admin/roles/formulario";
    }

    // =====================================================
    // CREAR O ACTUALIZAR
    // =====================================================

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("rol") Rol rol,
            BindingResult resultado,
            HttpSession session,
            Model modelo,
            RedirectAttributes redirect
    ) {

        boolean modoEdicion = rol.getIdRol() != null;

        if (resultado.hasErrors()) {

            modelo.addAttribute("modoEdicion", modoEdicion);
            agregarDatosAdministrador(modelo, session);

            return "admin/roles/formulario";
        }

        try {

            Rol rolGuardado = rolService.guardar(rol);

            registrarAuditoria(
                    session,
                    modoEdicion ? "EDITAR_ROL" : "CREAR_ROL",
                    rolGuardado,
                    modoEdicion
                            ? "Se actualizó el rol "
                            + rolGuardado.getNombreRol() + "."
                            : "Se creó el rol "
                            + rolGuardado.getNombreRol() + "."
            );

            redirect.addFlashAttribute(
                    "mensajeExito",
                    modoEdicion
                            ? "El rol fue actualizado correctamente."
                            : "El rol fue creado exitosamente."
            );

            return "redirect:/admin/roles";

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            resultado.reject("rol.error", ex.getMessage());

            modelo.addAttribute(
                    "mensajeErrorFormulario",
                    ex.getMessage()
            );

            modelo.addAttribute("modoEdicion", modoEdicion);
            agregarDatosAdministrador(modelo, session);

            return "admin/roles/formulario";
        }
    }

    // =====================================================
    // DESACTIVACIÓN LÓGICA
    // =====================================================

    @PostMapping("/desactivar/{idRol}")
    public String desactivar(
            @PathVariable Long idRol,
            HttpSession session,
            RedirectAttributes redirect
    ) {

        try {

            Rol rol = rolService.buscarPorId(idRol)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "El rol solicitado no existe."
                            )
                    );

            rolService.desactivar(idRol);

            registrarAuditoria(
                    session,
                    "DESACTIVAR_ROL",
                    rol,
                    "Se desactivó el rol "
                            + rol.getNombreRol() + "."
            );

            redirect.addFlashAttribute(
                    "mensajeExito",
                    "El rol fue desactivado correctamente."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            redirect.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return "redirect:/admin/roles";
    }

    // =====================================================
    // REACTIVACIÓN
    // =====================================================

    @PostMapping("/reactivar/{idRol}")
    public String reactivar(
            @PathVariable Long idRol,
            HttpSession session,
            RedirectAttributes redirect
    ) {

        try {

            Rol rol = rolService.buscarPorId(idRol)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "El rol solicitado no existe."
                            )
                    );

            rolService.reactivar(idRol);

            registrarAuditoria(
                    session,
                    "REACTIVAR_ROL",
                    rol,
                    "Se reactivó el rol "
                            + rol.getNombreRol() + "."
            );

            redirect.addFlashAttribute(
                    "mensajeExito",
                    "El rol fue reactivado correctamente."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            redirect.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return "redirect:/admin/roles";
    }

    // =====================================================
    // AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            HttpSession session,
            String accion,
            Rol rol,
            String descripcion
    ) {

        Long idUsuario = obtenerLong(
                session.getAttribute("idUsuario")
        );

        String nombreUsuario = obtenerTexto(
                session.getAttribute("nombreUsuario")
        );

        Long idSucursal = obtenerLong(
                session.getAttribute("idSucursalUsuario")
        );

        String nombreSucursal = obtenerTexto(
                session.getAttribute("nombreSucursalUsuario")
        );

        auditoriaService.registrar(
                idUsuario,
                nombreUsuario,
                ROL_ADMINISTRADOR,
                idSucursal,
                nombreSucursal != null
                        ? nombreSucursal
                        : "Sin sucursal",
                "CATALOGO_ROLES",
                accion,
                "ROL",
                rol.getIdRol(),
                descripcion
        );
    }

    // =====================================================
    // DATOS DEL ADMINISTRADOR
    // =====================================================

    private void agregarDatosAdministrador(
            Model modelo,
            HttpSession session
    ) {

        modelo.addAttribute(
                "nombreAdministrador",
                session.getAttribute("nombreCompleto")
        );
    }

    private Long obtenerLong(Object valor) {

        if (valor instanceof Number numero) {
            return numero.longValue();
        }

        return null;
    }

    private String obtenerTexto(Object valor) {

        if (valor == null) {
            return null;
        }

        String texto = valor.toString().trim();

        return texto.isEmpty() ? null : texto;
    }
}
