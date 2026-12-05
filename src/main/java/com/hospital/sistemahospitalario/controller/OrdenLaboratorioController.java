package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.ExamenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.ResultadoLaboratorio;
import com.hospital.sistemahospitalario.service.OrdenLaboratorioService;
import com.hospital.sistemahospitalario.service.ResultadoLaboratorioService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * =========================================================
 * CONTROLLER: OrdenLaboratorioController
 * =========================================================
 *
 * CU-08 - FA01
 * CU-09 - FA01
 *
 * Permite al médico:
 *
 * - Abrir el formulario de laboratorio.
 * - Seleccionar exámenes.
 * - Registrar observaciones.
 * - Indicar si la orden es interna o externa.
 * - Crear una orden.
 * - Consultar la orden recién creada.
 *
 * La seguridad real NO depende del HTML.
 *
 * OrdenLaboratorioService vuelve a validar:
 *
 * - Médico.
 * - Sucursal.
 * - Cita.
 * - Estado.
 * - Consulta finalizada.
 * - Exámenes activos.
 *
 * =========================================================
 */
@Controller
public class OrdenLaboratorioController {

    // =====================================================
    // CONSTANTES DE SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String SESION_NOMBRE_COMPLETO =
            "nombreCompleto";

    private static final String SESION_NOMBRE_USUARIO =
            "nombreUsuario";

    // =====================================================
    // SERVICE
    // =====================================================

    private final OrdenLaboratorioService
            ordenLaboratorioService;

    private final ResultadoLaboratorioService
            resultadoLaboratorioService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public OrdenLaboratorioController(
            OrdenLaboratorioService ordenLaboratorioService,
            ResultadoLaboratorioService resultadoLaboratorioService
    ) {

        this.ordenLaboratorioService =
                ordenLaboratorioService;

        this.resultadoLaboratorioService =
                resultadoLaboratorioService;
    }

    // =====================================================
    // MOSTRAR FORMULARIO
    // =====================================================

    @GetMapping(
            "/medico/citas/{idCita}/laboratorio"
    )
    public String mostrarFormularioLaboratorio(
            @PathVariable Long idCita,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            SESION_ID_USUARIO
                    );

            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            SESION_ID_SUCURSAL
                    );

            // =============================================
            // VALIDAR CITA
            // =============================================

            Cita cita =
                    ordenLaboratorioService
                            .prepararCitaParaOrden(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // CATÁLOGO
            // =============================================

            List<ExamenLaboratorio> examenes =
                    ordenLaboratorioService
                            .listarExamenesActivos();

            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "cita",
                    cita
            );

            model.addAttribute(
                    "examenes",
                    examenes
            );

            /*
             * Si no venimos de un error previo,
             * dejamos la orden como INTERNA por defecto.
             *
             * Los FlashAttributes enviados después de un
             * error ya forman parte del Model.
             */
            if (!model.containsAttribute(
                    "ordenExternaSeleccionada"
            )) {

                model.addAttribute(
                        "ordenExternaSeleccionada",
                        false
                );
            }

            agregarDatosMedico(
                    session,
                    model
            );

            return "medico/laboratorio";

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );

            return "redirect:/medico";
        }
    }

    // =====================================================
    // CREAR ORDEN
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/laboratorio"
    )
    public String crearOrdenLaboratorio(
            @PathVariable Long idCita,

            @RequestParam(
                    name = "idsExamenes",
                    required = false
            )
            List<Long> idsExamenes,

            @RequestParam(
                    name = "observaciones",
                    required = false
            )
            String observaciones,

            // =============================================
            // CU-09 - FA01
            // ORDEN EXTERNA
            //
            // Un checkbox desmarcado no se envía en HTTP.
            // Por eso usamos defaultValue = "false".
            // =============================================

            @RequestParam(
                    name = "ordenExterna",
                    required = false,
                    defaultValue = "false"
            )
            boolean ordenExterna,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            SESION_ID_USUARIO
                    );

            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            SESION_ID_SUCURSAL
                    );

            // =============================================
            // CREAR ORDEN
            // =============================================

            OrdenLaboratorio orden =
                    ordenLaboratorioService
                            .crearOrden(
                                    idCita,
                                    idMedico,
                                    idSucursal,
                                    idsExamenes,
                                    observaciones,
                                    ordenExterna
                            );

            // =============================================
            // MENSAJE DE ÉXITO
            // =============================================

            String tipoOrden =
                    orden.isOrdenExterna()
                            ? "externa"
                            : "interna";

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeExito",
                            "Orden de laboratorio "
                                    + orden.getNumeroOrden()
                                    + " creada correctamente como orden "
                                    + tipoOrden
                                    + "."
                    );

            // =============================================
            // REDIRECCIÓN A DETALLE
            // =============================================

            return "redirect:/medico/laboratorio/ordenes/"
                    + orden.getIdOrdenLaboratorio();

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            // =============================================
            // MENSAJE DE ERROR
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );

            // =============================================
            // CONSERVAR OBSERVACIONES
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "observacionesIngresadas",
                            observaciones
                    );

            // =============================================
            // CONSERVAR EXÁMENES
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "idsExamenesSeleccionados",
                            idsExamenes
                    );

            // =============================================
            // CU-09 - FA01
            // CONSERVAR ORDEN EXTERNA
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "ordenExternaSeleccionada",
                            ordenExterna
                    );

            return "redirect:/medico/citas/"
                    + idCita
                    + "/laboratorio";
        }
    }

    // =====================================================
    // HISTORIAL DE ÓRDENES DEL MÉDICO
    // =====================================================

    @GetMapping(
            "/medico/laboratorio/ordenes"
    )
    public String listarOrdenesLaboratorio(
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            SESION_ID_USUARIO
                    );

            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            SESION_ID_SUCURSAL
                    );

            // =============================================
            // HISTORIAL SEGURO
            // =============================================

            List<OrdenLaboratorio> ordenes =
                    ordenLaboratorioService
                            .listarOrdenesDelMedico(
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "ordenes",
                    ordenes
            );

            agregarDatosMedico(
                    session,
                    model
            );

            return "medico/ordenes-laboratorio";

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );

            return "redirect:/medico";
        }
    }

    // =====================================================
    // VER ORDEN
    // =====================================================

    @GetMapping(
            "/medico/laboratorio/ordenes/{idOrden}"
    )
    public String verOrdenLaboratorio(
            @PathVariable Long idOrden,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            SESION_ID_USUARIO
                    );

            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            SESION_ID_SUCURSAL
                    );

            // =============================================
            // ORDEN SEGURA
            // =============================================

            OrdenLaboratorio orden =
                    ordenLaboratorioService
                            .buscarOrdenDelMedico(
                                    idOrden,
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // EXÁMENES DE LA ORDEN
            // =============================================

            List<DetalleOrdenLaboratorio> detalles =
                    ordenLaboratorioService
                            .listarDetallesOrden(
                                    idOrden,
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // RESULTADOS PUBLICADOS
            // =============================================

            List<ResultadoLaboratorio> resultadosPublicados =
                    resultadoLaboratorioService
                            .listarResultadosPublicadosParaMedico(
                                    idOrden,
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "orden",
                    orden
            );

            model.addAttribute(
                    "detalles",
                    detalles
            );

            model.addAttribute(
                    "resultadosPublicados",
                    resultadosPublicados
            );

            agregarDatosMedico(
                    session,
                    model
            );

            return "medico/orden-laboratorio";

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );

            return "redirect:/medico";
        }
    }

    // =====================================================
    // OBTENER ID DE SESIÓN
    // =====================================================

    private Long obtenerIdSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "Su sesión ha expirado por inactividad. "
                            + "Por favor, inicie sesión nuevamente."
            );
        }

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (valor == null) {

            throw new IllegalStateException(
                    "Su sesión ha expirado por inactividad. "
                            + "Por favor, inicie sesión nuevamente."
            );
        }

        if (valor instanceof Long valorLong) {

            if (valorLong <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }

            return valorLong;
        }

        if (valor instanceof Number numero) {

            long resultado =
                    numero.longValue();

            if (resultado <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }

            return resultado;
        }

        try {

            long resultado =
                    Long.parseLong(
                            valor.toString()
                    );

            if (resultado <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }

            return resultado;

        } catch (NumberFormatException ex) {

            throw new IllegalStateException(
                    "La información de sesión no es válida."
            );
        }
    }

    // =====================================================
    // DATOS DEL MÉDICO PARA CABECERA HTML
    // =====================================================

    private void agregarDatosMedico(
            HttpSession session,
            Model model
    ) {

        Object nombre =
                session.getAttribute(
                        SESION_NOMBRE_COMPLETO
                );

        Object usuario =
                session.getAttribute(
                        SESION_NOMBRE_USUARIO
                );

        model.addAttribute(
                "nombreMedico",
                nombre != null
                        ? nombre.toString()
                        : "Médico"
        );

        model.addAttribute(
                "usuarioMedico",
                usuario != null
                        ? usuario.toString()
                        : ""
        );
    }
}
