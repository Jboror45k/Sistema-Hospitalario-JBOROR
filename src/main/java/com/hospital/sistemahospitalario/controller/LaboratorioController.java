package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.ResultadoLaboratorio;

import com.hospital.sistemahospitalario.service.LaboratorioService;
import com.hospital.sistemahospitalario.service.ResultadoLaboratorioService;

import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * =========================================================
 * CONTROLLER: Laboratorio
 * =========================================================
 *
 * CU-09 - Gestión de Laboratorio
 *
 * Permite al Laboratorista:
 *
 * - Visualizar órdenes de su sucursal.
 * - Filtrar por estado.
 * - Filtrar por paciente.
 * - Filtrar por médico.
 * - Consultar el detalle de una orden.
 * - Visualizar monto total.
 * - Visualizar cada examen y su monto.
 * - Registrar resultados.
 * - Marcar manualmente "Fuera de Rango".
 * - Publicar resultados individualmente.
 *
 * SEGURIDAD:
 *
 * /laboratorio/**
 *
 * está protegido además mediante LaboratorioInterceptor.
 *
 * LaboratorioService vuelve a validar:
 *
 * - Usuario.
 * - Rol Laboratorista.
 * - Estado activo.
 * - Sucursal.
 * - Orden.
 * - Estado de la orden.
 *
 * =========================================================
 */
@Controller
public class LaboratorioController {

    // =====================================================
    // SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String SESION_NOMBRE_COMPLETO =
            "nombreCompleto";

    private static final String SESION_NOMBRE_USUARIO =
            "nombreUsuario";

    private static final String SESION_NOMBRE_SUCURSAL =
            "nombreSucursalUsuario";

    private static final String MENSAJE_SESION_EXPIRADA =
            "Su sesión ha expirado por inactividad. "
                    + "Por favor, inicie sesión nuevamente.";

    // =====================================================
    // SERVICES
    // =====================================================

    private final LaboratorioService
            laboratorioService;

    private final ResultadoLaboratorioService
            resultadoLaboratorioService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public LaboratorioController(
            LaboratorioService laboratorioService,
            ResultadoLaboratorioService resultadoLaboratorioService
    ) {

        this.laboratorioService =
                laboratorioService;

        this.resultadoLaboratorioService =
                resultadoLaboratorioService;
    }

    // =====================================================
    // CU-09
    // PANEL DE ÓRDENES
    // =====================================================

    @GetMapping("/laboratorio")
    public String mostrarPanel(
            @RequestParam(
                    name = "estado",
                    required = false
            )
            String estado,

            @RequestParam(
                    name = "paciente",
                    required = false
            )
            String paciente,

            @RequestParam(
                    name = "medico",
                    required = false
            )
            String medico,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idLaboratorista =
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
            // ESTADO
            // =============================================

            OrdenLaboratorio.EstadoOrdenLaboratorio
                    estadoFiltro =
                    convertirEstado(
                            estado
                    );

            // =============================================
            // CONSULTAR ÓRDENES
            // =============================================

            List<OrdenLaboratorio> ordenes =
                    laboratorioService
                            .listarOrdenes(
                                    idLaboratorista,
                                    idSucursal,
                                    estadoFiltro,
                                    paciente,
                                    medico
                            );

            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "ordenes",
                    ordenes
            );

            model.addAttribute(
                    "estadosOrden",
                    OrdenLaboratorio
                            .EstadoOrdenLaboratorio
                            .values()
            );

            model.addAttribute(
                    "filtroEstado",
                    estado
            );

            model.addAttribute(
                    "filtroPaciente",
                    paciente
            );

            model.addAttribute(
                    "filtroMedico",
                    medico
            );

            agregarDatosCabecera(
                    session,
                    model
            );

            return "laboratorio/panel";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );

            return "redirect:/login";
        }
    }

    // =====================================================
    // CU-09
    // DETALLE DE ORDEN
    // =====================================================

    @GetMapping(
            "/laboratorio/ordenes/{idOrden}"
    )
    public String mostrarDetalleOrden(
            @PathVariable Long idOrden,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idLaboratorista =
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
            // ORDEN
            // =============================================

            OrdenLaboratorio orden =
                    laboratorioService
                            .buscarOrdenSegura(
                                    idOrden,
                                    idLaboratorista,
                                    idSucursal
                            );

            // =============================================
            // EXÁMENES
            // =============================================

            List<DetalleOrdenLaboratorio> detalles =
                    laboratorioService
                            .listarDetallesOrden(
                                    idOrden,
                                    idLaboratorista,
                                    idSucursal
                            );

            // =============================================
            // MONTO TOTAL
            // =============================================

            BigDecimal montoTotal =
                    laboratorioService
                            .calcularMontoTotal(
                                    idOrden,
                                    idLaboratorista,
                                    idSucursal
                            );

            // =============================================
            // RESULTADOS EXISTENTES
            // =============================================

            List<ResultadoLaboratorio> resultados =
                    resultadoLaboratorioService
                            .listarResultadosOrden(
                                    idOrden,
                                    idLaboratorista,
                                    idSucursal
                            );

            // =============================================
            // RESULTADO POR DETALLE
            //
            // Facilita mucho el HTML.
            // =============================================

            Map<Long, ResultadoLaboratorio>
                    resultadosPorDetalle =
                    new LinkedHashMap<>();

            for (
                    ResultadoLaboratorio resultado
                    : resultados
            ) {

                if (resultado.getDetalleOrdenLaboratorio()
                        != null
                        &&
                        resultado
                                .getDetalleOrdenLaboratorio()
                                .getIdDetalleOrdenLaboratorio()
                                != null) {

                    resultadosPorDetalle.put(
                            resultado
                                    .getDetalleOrdenLaboratorio()
                                    .getIdDetalleOrdenLaboratorio(),
                            resultado
                    );
                }
            }

            // =============================================
            // ESTADO DE PROCESAMIENTO
            // =============================================

            boolean puedeProcesar =
                    !orden.isOrdenExterna()
                            &&
                            orden.estaEnProceso();

            boolean pagoPendiente =
                    !orden.isOrdenExterna()
                            &&
                            orden.estaPendiente();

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
                    "resultados",
                    resultados
            );

            model.addAttribute(
                    "resultadosPorDetalle",
                    resultadosPorDetalle
            );

            model.addAttribute(
                    "montoTotal",
                    montoTotal
            );

            model.addAttribute(
                    "puedeProcesar",
                    puedeProcesar
            );

            model.addAttribute(
                    "pagoPendiente",
                    pagoPendiente
            );

            model.addAttribute(
                    "fechaActual",
                    LocalDate.now()
            );

            agregarDatosCabecera(
                    session,
                    model
            );

            return "laboratorio/detalle";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );

            return "redirect:/laboratorio";
        }
    }

    // =====================================================
    // CU-09
    // GUARDAR RESULTADO
    // =====================================================

    @PostMapping(
            "/laboratorio/ordenes/{idOrden}/examenes/{idDetalle}/resultado"
    )
    public String guardarResultado(
            @PathVariable Long idOrden,
            @PathVariable Long idDetalle,

            @RequestParam(
                    name = "valorResultado"
            )
            String valorResultado,

            @RequestParam(
                    name = "unidadResultado",
                    required = false
            )
            String unidadResultado,

            @RequestParam(
                    name = "fechaResultado"
            )
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate fechaResultado,

            @RequestParam(
                    name = "fueraRango",
                    required = false,
                    defaultValue = "false"
            )
            boolean fueraRango,

            @RequestParam(
                    name = "observacionesResultado",
                    required = false
            )
            String observacionesResultado,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idLaboratorista =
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
            // GUARDAR
            // =============================================

            resultadoLaboratorioService
                    .guardarResultado(
                            idOrden,
                            idDetalle,
                            idLaboratorista,
                            idSucursal,
                            valorResultado,
                            unidadResultado,
                            fechaResultado,
                            fueraRango,
                            observacionesResultado
                    );

            // =============================================
            // MENSAJE REQUERIDO
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeExito",
                            "Resultado guardado exitosamente."
                    );

            // =============================================
            // FA02
            // FUERA DE RANGO
            // =============================================

            if (fueraRango) {

                redirectAttributes
                        .addFlashAttribute(
                                "mensajeAdvertencia",
                                "Los resultados están fuera del rango "
                                        + "de referencia normal. "
                                        + "Requiere revisión."
                        );
            }

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );
        }

        return "redirect:/laboratorio/ordenes/"
                + idOrden;
    }

    // =====================================================
    // CU-09
    // PUBLICAR RESULTADO INDIVIDUAL
    // =====================================================

    @PostMapping(
            "/laboratorio/resultados/{idResultado}/publicar"
    )
    public String publicarResultado(
            @PathVariable Long idResultado,

            @RequestParam(
                    name = "idOrden"
            )
            Long idOrden,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idLaboratorista =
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
            // PUBLICAR
            // =============================================

            resultadoLaboratorioService
                    .publicarResultado(
                            idResultado,
                            idLaboratorista,
                            idSucursal
                    );

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeExito",
                            "Resultado publicado exitosamente."
                    );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );
        }

        return "redirect:/laboratorio/ordenes/"
                + idOrden;
    }

    // =====================================================
    // CONVERTIR ESTADO DEL FILTRO
    // =====================================================

    private OrdenLaboratorio.EstadoOrdenLaboratorio
    convertirEstado(
            String estado
    ) {

        if (estado == null
                ||
                estado.isBlank()) {

            return null;
        }

        String valor =
                estado
                        .trim()
                        .toUpperCase(
                                Locale.ROOT
                        );

        try {

            return OrdenLaboratorio
                    .EstadoOrdenLaboratorio
                    .valueOf(
                            valor
                    );

        } catch (
                IllegalArgumentException ex
        ) {

            throw new IllegalArgumentException(
                    "El estado seleccionado para la "
                            + "orden de laboratorio no es válido."
            );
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
                    MENSAJE_SESION_EXPIRADA
            );
        }

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (!(valor instanceof Number numero)
                ||
                numero.longValue() <= 0) {

            throw new IllegalStateException(
                    MENSAJE_SESION_EXPIRADA
            );
        }

        return numero.longValue();
    }

    // =====================================================
    // DATOS DE CABECERA
    // =====================================================

    private void agregarDatosCabecera(
            HttpSession session,
            Model model
    ) {

        model.addAttribute(
                "nombreLaboratorista",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_COMPLETO
                )
        );

        model.addAttribute(
                "usuarioLaboratorista",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_USUARIO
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
    // TEXTO DE SESIÓN
    // =====================================================

    private String obtenerTextoSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null) {

            return "";
        }

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (valor == null) {

            return "";
        }

        return valor
                .toString()
                .trim();
    }
}