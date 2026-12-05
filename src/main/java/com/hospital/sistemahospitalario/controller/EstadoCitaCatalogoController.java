package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.EstadoCitaCatalogo;
import com.hospital.sistemahospitalario.service.EstadoCitaCatalogoService;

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
import java.util.Optional;

/**
 * =========================================================
 * CU-14 - CONTROLLER: ESTADOS DE CITA
 * =========================================================
 *
 * Permite al Administrador:
 *
 * - Consultar los estados de cita.
 * - Buscar por nombre o código.
 * - Editar nombres visibles y descripciones.
 *
 * SEGURIDAD:
 *
 * - AdministradorInterceptor protege /admin/**.
 * - El Service valida al Administrador en PostgreSQL.
 * - Los cambios se registran en auditoría.
 *
 * COMPATIBILIDAD:
 *
 * - No modifica el enum Cita.EstadoCita.
 * - No altera las transiciones hospitalarias.
 * - No permite eliminar estados.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/estados-cita")
public class EstadoCitaCatalogoController {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String VISTA_LISTADO =
            "admin/estados-cita/listado";

    private static final String VISTA_FORMULARIO =
            "admin/estados-cita/formulario";

    private static final String REDIRECCION_LISTADO =
            "redirect:/admin/estados-cita";

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    // =====================================================
    // SERVICE
    // =====================================================

    private final EstadoCitaCatalogoService estadoCitaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public EstadoCitaCatalogoController(
            EstadoCitaCatalogoService estadoCitaService
    ) {
        this.estadoCitaService = estadoCitaService;
    }

    // =====================================================
    // LISTAR Y BUSCAR
    // =====================================================

    @GetMapping
    public String listar(
            @RequestParam(
                    name = "buscar",
                    required = false
            )
            String buscar,
            Model model
    ) {

        List<EstadoCitaCatalogo> estados =
                estadoCitaService.listarTodos();

        if (buscar != null && !buscar.isBlank()) {

            String filtro = buscar.trim().toLowerCase();

            estados = estados.stream()
                    .filter(estado ->
                            estado.getNombre().toLowerCase()
                                    .contains(filtro)
                                    ||
                                    estado.getCodigo().name()
                                            .toLowerCase()
                                            .contains(filtro)
                    )
                    .toList();
        }

        model.addAttribute("estados", estados);

        model.addAttribute(
                "buscar",
                buscar == null ? "" : buscar
        );

        model.addAttribute("totalRegistros", estados.size());

        return VISTA_LISTADO;
    }

    // =====================================================
    // FORMULARIO DE EDICIÓN
    // =====================================================

    @GetMapping("/editar/{idEstadoCita}")
    public String mostrarFormularioEdicion(
            @PathVariable Long idEstadoCita,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        Optional<EstadoCitaCatalogo> encontrado =
                estadoCitaService.buscarPorId(idEstadoCita);

        if (encontrado.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El estado de cita seleccionado no existe."
            );

            return REDIRECCION_LISTADO;
        }

        model.addAttribute(
                "estadoCita",
                encontrado.get()
        );

        return VISTA_FORMULARIO;
    }

    // =====================================================
    // ACTUALIZAR INFORMACIÓN ADMINISTRATIVA
    // =====================================================

    @PostMapping("/actualizar/{idEstadoCita}")
    public String actualizar(
            @PathVariable Long idEstadoCita,
            @RequestParam("nombre") String nombre,
            @RequestParam(
                    name = "descripcion",
                    required = false
            )
            String descripcion,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            EstadoCitaCatalogo actualizado =
                    estadoCitaService.actualizarParaMantenimiento(
                            idEstadoCita,
                            nombre,
                            descripcion,
                            idAdministrador
                    );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El estado "
                            + actualizado.getNombre()
                            + " fue actualizado correctamente."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/admin/estados-cita/editar/"
                    + idEstadoCita;
        }

        return REDIRECCION_LISTADO;
    }

    // =====================================================
    // OBTENER ADMINISTRADOR DE LA SESIÓN
    // =====================================================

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