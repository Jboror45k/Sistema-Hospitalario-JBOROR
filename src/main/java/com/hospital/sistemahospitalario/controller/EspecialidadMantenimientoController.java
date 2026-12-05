
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Especialidad;
import com.hospital.sistemahospitalario.service.EspecialidadService;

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

import java.util.Optional;

/**
 * =========================================================
 * CONTROLLER: EspecialidadMantenimientoController
 * =========================================================
 *
 * CU-14 - Mantenimiento de Catálogos del Sistema.
 *
 * Permite al Administrador:
 *
 * - Consultar especialidades.
 * - Buscar por nombre.
 * - Filtrar por estado.
 * - Listar con paginación.
 * - Crear especialidades.
 * - Actualizar especialidades.
 * - Desactivar especialidades.
 * - Reactivar especialidades.
 *
 * SEGURIDAD:
 *
 * Las rutas /admin/especialidades/** están protegidas
 * mediante AdministradorInterceptor.
 *
 * Las operaciones de escritura también validan
 * al administrador desde PostgreSQL en el Service.
 *
 * No modifica los controladores de CU-03 y CU-13.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/especialidades")
public class EspecialidadMantenimientoController {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final int TAMANO_PAGINA = 10;

    private static final String VISTA_LISTADO =
            "admin/especialidades/listado";

    private static final String VISTA_FORMULARIO =
            "admin/especialidades/formulario";

    private static final String REDIRECCION_LISTADO =
            "redirect:/admin/especialidades";

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    // =====================================================
    // SERVICE
    // =====================================================

    private final EspecialidadService especialidadService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public EspecialidadMantenimientoController(
            EspecialidadService especialidadService
    ) {
        this.especialidadService = especialidadService;
    }

    // =====================================================
    // CU-14 - LISTAR ESPECIALIDADES
    // =====================================================

    @GetMapping
    public String listar(
            @RequestParam(
                    name = "nombre",
                    required = false
            )
            String nombre,

            @RequestParam(
                    name = "estado",
                    required = false
            )
            Boolean estado,

            @RequestParam(
                    name = "pagina",
                    defaultValue = "0"
            )
            int pagina,

            Model model
    ) {

        // Evitar números de página negativos.
        if (pagina < 0) {
            pagina = 0;
        }

        Pageable pageable = PageRequest.of(
                pagina,
                TAMANO_PAGINA,
                Sort.by(
                        Sort.Direction.ASC,
                        "nombreEspecialidad"
                )
        );

        Page<Especialidad> resultado =
                especialidadService.buscarParaMantenimiento(
                        nombre,
                        estado,
                        pageable
                );

        // Si el usuario solicita una página inexistente,
        // regresamos a la primera página.
        if (resultado.getTotalPages() > 0
                && pagina >= resultado.getTotalPages()) {

            pagina = 0;

            pageable = PageRequest.of(
                    pagina,
                    TAMANO_PAGINA,
                    Sort.by(
                            Sort.Direction.ASC,
                            "nombreEspecialidad"
                    )
            );

            resultado =
                    especialidadService.buscarParaMantenimiento(
                            nombre,
                            estado,
                            pageable
                    );
        }

        model.addAttribute(
                "especialidades",
                resultado.getContent()
        );

        model.addAttribute(
                "paginaActual",
                pagina
        );

        model.addAttribute(
                "totalPaginas",
                resultado.getTotalPages()
        );

        model.addAttribute(
                "totalRegistros",
                resultado.getTotalElements()
        );

        model.addAttribute(
                "nombreFiltro",
                nombre == null ? "" : nombre
        );

        model.addAttribute(
                "estadoFiltro",
                estado
        );

        return VISTA_LISTADO;
    }

    // =====================================================
    // CU-14 - FORMULARIO DE CREACIÓN
    // =====================================================

    @GetMapping("/nueva")
    public String mostrarFormularioCreacion(
            Model model
    ) {

        if (!model.containsAttribute("especialidad")) {

            model.addAttribute(
                    "especialidad",
                    new Especialidad()
            );
        }

        model.addAttribute(
                "modoEdicion",
                false
        );

        model.addAttribute(
                "tituloFormulario",
                "Nueva especialidad"
        );

        return VISTA_FORMULARIO;
    }

    // =====================================================
    // CU-14 - CREAR ESPECIALIDAD
    // =====================================================

    @PostMapping("/crear")
    public String crear(
            @RequestParam("nombreEspecialidad")
            String nombre,

            @RequestParam("descripcion")
            String descripcion,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            Especialidad especialidad =
                    especialidadService.crearParaMantenimiento(
                            nombre,
                            descripcion,
                            idAdministrador
                    );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La especialidad "
                            + especialidad.getNombreEspecialidad()
                            + " fue registrada correctamente."
            );

            return REDIRECCION_LISTADO;

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            Especialidad formulario = new Especialidad();

            formulario.setNombreEspecialidad(nombre);
            formulario.setDescripcion(descripcion);

            redirectAttributes.addFlashAttribute(
                    "especialidad",
                    formulario
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/admin/especialidades/nueva";
        }
    }

    // =====================================================
    // CU-14 - FORMULARIO DE EDICIÓN
    // =====================================================

    @GetMapping("/editar/{idEspecialidad}")
    public String mostrarFormularioEdicion(
            @PathVariable Long idEspecialidad,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (idEspecialidad == null || idEspecialidad <= 0) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El identificador de la especialidad no es válido."
            );

            return REDIRECCION_LISTADO;
        }

        Optional<Especialidad> encontrada =
                especialidadService.buscarPorId(idEspecialidad);

        if (encontrada.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "La especialidad seleccionada no existe."
            );

            return REDIRECCION_LISTADO;
        }

        if (!model.containsAttribute("especialidad")) {

            model.addAttribute(
                    "especialidad",
                    encontrada.get()
            );
        }

        model.addAttribute(
                "modoEdicion",
                true
        );

        model.addAttribute(
                "tituloFormulario",
                "Editar especialidad"
        );

        return VISTA_FORMULARIO;
    }

    // =====================================================
    // CU-14 - ACTUALIZAR ESPECIALIDAD
    // =====================================================

    @PostMapping("/actualizar/{idEspecialidad}")
    public String actualizar(
            @PathVariable Long idEspecialidad,

            @RequestParam("nombreEspecialidad")
            String nombre,

            @RequestParam("descripcion")
            String descripcion,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            Especialidad especialidad =
                    especialidadService.actualizarParaMantenimiento(
                            idEspecialidad,
                            nombre,
                            descripcion,
                            idAdministrador
                    );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La especialidad "
                            + especialidad.getNombreEspecialidad()
                            + " fue actualizada correctamente."
            );

            return REDIRECCION_LISTADO;

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            Especialidad formulario = new Especialidad();

            formulario.setIdEspecialidad(idEspecialidad);
            formulario.setNombreEspecialidad(nombre);
            formulario.setDescripcion(descripcion);

            redirectAttributes.addFlashAttribute(
                    "especialidad",
                    formulario
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/admin/especialidades/editar/"
                    + idEspecialidad;
        }
    }

    // =====================================================
    // CU-14 - DESACTIVAR ESPECIALIDAD
    // =====================================================

    @PostMapping("/desactivar/{idEspecialidad}")
    public String desactivar(
            @PathVariable Long idEspecialidad,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            especialidadService.desactivarParaMantenimiento(
                    idEspecialidad,
                    idAdministrador
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La especialidad fue desactivada correctamente."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return REDIRECCION_LISTADO;
    }

    // =====================================================
    // CU-14 - REACTIVAR ESPECIALIDAD
    // =====================================================

    @PostMapping("/reactivar/{idEspecialidad}")
    public String reactivar(
            @PathVariable Long idEspecialidad,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            especialidadService.reactivarParaMantenimiento(
                    idEspecialidad,
                    idAdministrador
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La especialidad fue reactivada correctamente."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return REDIRECCION_LISTADO;
    }

    // =====================================================
    // CU-14 - OBTENER ADMINISTRADOR DE LA SESIÓN
    // =====================================================

    /**
     * El AdministradorInterceptor ya verifica el rol
     * antes de permitir el acceso a estas rutas.
     *
     * Aquí obtenemos el ID real del usuario.
     *
     * El Service vuelve a validar sus permisos
     * directamente contra PostgreSQL.
     */
    private Long obtenerIdAdministrador(
            HttpSession session
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "La sesión del administrador no es válida."
            );
        }

        Object valor =
                session.getAttribute(SESION_ID_USUARIO);

        if (!(valor instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "La sesión administrativa ha expirado."
            );
        }

        return numero.longValue();
    }
}
