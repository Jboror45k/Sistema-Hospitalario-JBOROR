package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.CobroLaboratorioDTO;
import com.hospital.sistemahospitalario.dto.OrdenLaboratorioCobroDTO;
import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.Pago;
import com.hospital.sistemahospitalario.service.AuditoriaService;
import com.hospital.sistemahospitalario.service.CobroLaboratorioService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * =========================================================
 * CONTROLADOR: Cobro de Laboratorio
 * =========================================================
 *
 * CU-10 - Cobro de Laboratorio en Caja.
 *
 * Responsabilidades:
 *
 * - Mostrar pantalla de cobro de laboratorio.
 * - Buscar órdenes pendientes por número.
 * - Buscar órdenes pendientes por DPI.
 * - Mostrar resultados de búsqueda.
 * - Seleccionar una orden.
 * - Mostrar detalle de exámenes.
 * - Mostrar total calculado por servidor.
 * - Registrar el pago.
 * - Manejar pagos rechazados.
 * - Mostrar comprobante.
 * - Registrar auditoría.
 *
 * SEGURIDAD:
 *
 * Todas las operaciones se restringen a la sucursal
 * del cajero autenticado.
 *
 * El Controller NO calcula el monto de los exámenes.
 * Ese cálculo siempre se delega al Service.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/caja/cobro-laboratorio")
public class CobroLaboratorioController {

    // =====================================================
    // SERVICES
    // =====================================================

    private final CobroLaboratorioService
            cobroLaboratorioService;

    private final AuditoriaService
            auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public CobroLaboratorioController(
            CobroLaboratorioService cobroLaboratorioService,
            AuditoriaService auditoriaService
    ) {

        this.cobroLaboratorioService =
                cobroLaboratorioService;

        this.auditoriaService =
                auditoriaService;
    }

    // =====================================================
    // OBTENER SUCURSAL DEL CAJERO
    // =====================================================

    private Long obtenerIdSucursal(
            HttpSession session
    ) {

        Object idSucursalSesion =
                session.getAttribute(
                        "idSucursalUsuario"
                );

        if (!(idSucursalSesion instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "No fue posible identificar la sucursal "
                            + "del cajero autenticado."
            );
        }

        return numero.longValue();
    }

    // =====================================================
    // PANTALLA PRINCIPAL
    // =====================================================

    @GetMapping
    public String mostrarPantallaCobro(
            HttpSession session,
            Model model
    ) {

        try {

            obtenerIdSucursal(
                    session
            );

            prepararPantallaInicial(
                    model
            );

            return "caja/cobro-laboratorio";

        } catch (IllegalStateException ex) {

            return "redirect:/login";
        }
    }

    // =====================================================
    // BUSCAR POR NÚMERO DE ORDEN
    // =====================================================

    @GetMapping("/buscar-orden")
    public String buscarPorNumeroOrden(

            @RequestParam(
                    name = "numeroOrden",
                    required = false
            )
            String numeroOrden,

            HttpSession session,

            Model model
    ) {

        prepararPantallaInicial(
                model
        );

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (IllegalStateException ex) {

            return "redirect:/login";
        }

        try {

            Optional<OrdenLaboratorio> orden =
                    cobroLaboratorioService
                            .buscarOrdenPendientePorNumero(
                                    numeroOrden,
                                    idSucursal
                            );

            if (orden.isEmpty()) {

                model.addAttribute(
                        "error",
                        "No se encontraron órdenes de laboratorio "
                                + "pendientes de pago. Verifique el DPI "
                                + "o número de orden e intente de nuevo."
                );

                return "caja/cobro-laboratorio";
            }

            cargarOrdenSeleccionada(
                    orden.get(),
                    idSucursal,
                    crearDtoParaOrden(
                            orden.get()
                    ),
                    model
            );

            return "caja/cobro-laboratorio";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "error",
                    ex.getMessage()
            );

            return "caja/cobro-laboratorio";
        }
    }

    // =====================================================
    // BUSCAR POR DPI
    // =====================================================

    @GetMapping("/buscar-dpi")
    public String buscarPorDpi(

            @RequestParam(
                    name = "dpi",
                    required = false
            )
            String dpi,

            HttpSession session,

            Model model
    ) {

        prepararPantallaInicial(
                model
        );

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (IllegalStateException ex) {

            return "redirect:/login";
        }

        try {

            List<OrdenLaboratorio> ordenes =
                    cobroLaboratorioService
                            .buscarOrdenesPendientesPorDpi(
                                    dpi,
                                    idSucursal
                            );

            // =============================================
            // NINGUNA ORDEN
            // FA01
            // =============================================

            if (ordenes.isEmpty()) {

                model.addAttribute(
                        "error",
                        "No se encontraron órdenes de laboratorio "
                                + "pendientes de pago. Verifique el DPI "
                                + "o número de orden e intente de nuevo."
                );

                return "caja/cobro-laboratorio";
            }

            // =============================================
            // UNA SOLA ORDEN
            // =============================================

            if (ordenes.size() == 1) {

                OrdenLaboratorio orden =
                        ordenes.get(0);

                cargarOrdenSeleccionada(
                        orden,
                        idSucursal,
                        crearDtoParaOrden(
                                orden
                        ),
                        model
                );

                return "caja/cobro-laboratorio";
            }

            // =============================================
            // VARIAS ÓRDENES
            // =============================================

            List<OrdenLaboratorioCobroDTO> resultados =
                    crearResultadosBusqueda(
                            ordenes,
                            idSucursal
                    );

            model.addAttribute(
                    "ordenesPendientes",
                    resultados
            );

            return "caja/cobro-laboratorio";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "error",
                    ex.getMessage()
            );

            return "caja/cobro-laboratorio";
        }
    }

    // =====================================================
    // SELECCIONAR ORDEN
    // =====================================================

    @GetMapping("/seleccionar/{idOrdenLaboratorio}")
    public String seleccionarOrden(

            @PathVariable
            Long idOrdenLaboratorio,

            HttpSession session,

            Model model
    ) {

        prepararPantallaInicial(
                model
        );

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (IllegalStateException ex) {

            return "redirect:/login";
        }

        try {

            Optional<OrdenLaboratorio> orden =
                    cobroLaboratorioService
                            .buscarOrdenPendientePorId(
                                    idOrdenLaboratorio,
                                    idSucursal
                            );

            if (orden.isEmpty()) {

                model.addAttribute(
                        "error",
                        "La orden de laboratorio seleccionada "
                                + "no está pendiente de pago o no "
                                + "pertenece a su sucursal."
                );

                return "caja/cobro-laboratorio";
            }

            OrdenLaboratorio ordenSeleccionada =
                    orden.get();

            cargarOrdenSeleccionada(
                    ordenSeleccionada,
                    idSucursal,
                    crearDtoParaOrden(
                            ordenSeleccionada
                    ),
                    model
            );

            return "caja/cobro-laboratorio";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "error",
                    ex.getMessage()
            );

            return "caja/cobro-laboratorio";
        }
    }

    // =====================================================
    // REGISTRAR COBRO
    // =====================================================

    @PostMapping("/registrar")
    public String registrarCobro(

            @ModelAttribute
            CobroLaboratorioDTO cobroLaboratorioDTO,

            HttpSession session,

            Model model
    ) {

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (IllegalStateException ex) {

            return "redirect:/login";
        }

        try {

            Pago pago =
                    cobroLaboratorioService
                            .registrarCobro(
                                    cobroLaboratorioDTO,
                                    idSucursal
                            );

            // =============================================
            // PAGO RECHAZADO
            // FA04
            // =============================================

            if (pago.estaRechazado()) {

                Optional<OrdenLaboratorio> orden =
                        cobroLaboratorioService
                                .buscarOrdenPendientePorId(
                                        cobroLaboratorioDTO
                                                .getIdOrdenLaboratorio(),
                                        idSucursal
                                );

                /*
                 * Nuevo UUID.
                 *
                 * El intento rechazado ya quedó guardado,
                 * por lo que un nuevo intento necesita
                 * una nueva clave de idempotencia.
                 */
                cobroLaboratorioDTO
                        .setUuidIdempotencia(
                                UUID.randomUUID()
                                        .toString()
                        );

                model.addAttribute(
                        "error",
                        "La transacción con tarjeta fue rechazada "
                                + "por el banco. Solicite al paciente "
                                + "otro método de pago."
                );

                if (orden.isPresent()) {

                    cargarOrdenSeleccionada(
                            orden.get(),
                            idSucursal,
                            cobroLaboratorioDTO,
                            model
                    );

                } else {

                    prepararPantallaInicial(
                            model
                    );
                }

                registrarAuditoriaCobro(
                        session,
                        pago,
                        "COBRO_LABORATORIO_RECHAZADO",
                        "Se registró un intento de cobro "
                                + "de laboratorio rechazado para la orden "
                                + obtenerNumeroOrdenPago(
                                pago
                        )
                                + "."
                );

                return "caja/cobro-laboratorio";
            }

            // =============================================
            // PAGO APROBADO
            // =============================================

            registrarAuditoriaCobro(
                    session,
                    pago,
                    "COBRO_LABORATORIO_APROBADO",
                    "Se registró correctamente el cobro "
                            + "de laboratorio para la orden "
                            + obtenerNumeroOrdenPago(
                            pago
                    )
                            + ". Transacción: "
                            + pago.getNumeroTransaccion()
                            + "."
            );

            return "redirect:/caja/cobro-laboratorio/comprobante/"
                    + pago.getNumeroTransaccion();

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "error",
                    ex.getMessage()
            );

            // =============================================
            // RECUPERAR ORDEN PARA NO PERDER LA PANTALLA
            // =============================================

            if (cobroLaboratorioDTO != null
                    && cobroLaboratorioDTO
                    .getIdOrdenLaboratorio() != null) {

                Optional<OrdenLaboratorio> orden =
                        cobroLaboratorioService
                                .buscarOrdenPendientePorId(
                                        cobroLaboratorioDTO
                                                .getIdOrdenLaboratorio(),
                                        idSucursal
                                );

                if (orden.isPresent()) {

                    try {

                        cargarOrdenSeleccionada(
                                orden.get(),
                                idSucursal,
                                cobroLaboratorioDTO,
                                model
                        );

                    } catch (
                            IllegalArgumentException
                            | IllegalStateException ignored
                    ) {

                        /*
                         * Se conserva el mensaje original
                         * que provocó el error del cobro.
                         */
                    }
                }
            }

            if (!model.containsAttribute(
                    "cobroLaboratorioDTO"
            )) {

                model.addAttribute(
                        "cobroLaboratorioDTO",
                        cobroLaboratorioDTO
                );
            }

            return "caja/cobro-laboratorio";
        }
    }

    // =====================================================
    // COMPROBANTE
    // =====================================================

    @GetMapping("/comprobante/{numeroTransaccion}")
    public String mostrarComprobante(

            @PathVariable
            String numeroTransaccion,

            HttpSession session,

            Model model
    ) {

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (IllegalStateException ex) {

            return "redirect:/login";
        }

        Optional<Pago> pago =
                cobroLaboratorioService
                        .buscarPorNumeroTransaccion(
                                numeroTransaccion,
                                idSucursal
                        );

        if (pago.isEmpty()
                || !pago.get().estaAprobado()
                || !pago.get().esPagoLaboratorio()) {

            model.addAttribute(
                    "error",
                    "No se encontró un comprobante válido "
                            + "de laboratorio para esta sucursal."
            );

            prepararPantallaInicial(
                    model
            );

            return "caja/cobro-laboratorio";
        }

        Pago pagoEncontrado =
                pago.get();

        Long idOrdenLaboratorio =
                pagoEncontrado
                        .getOrdenLaboratorio()
                        .getIdOrdenLaboratorio();

        try {

            List<DetalleOrdenLaboratorio> detalles =
                    cobroLaboratorioService
                            .listarDetallesOrden(
                                    idOrdenLaboratorio,
                                    idSucursal
                            );

            model.addAttribute(
                    "pago",
                    pagoEncontrado
            );

            model.addAttribute(
                    "detalles",
                    detalles
            );

            model.addAttribute(
                    "cantidadExamenes",
                    detalles.size()
            );

            /*
             * El mensaje solicitado por el flujo normal
             * de CU-10 se muestra junto al comprobante.
             */
            String nombrePaciente =
                    pagoEncontrado
                            .getCita()
                            .getPaciente()
                            .getNombreCompleto();

            model.addAttribute(
                    "mensaje",
                    "¡Pago de laboratorio registrado exitosamente! "
                            + "Paciente: "
                            + nombrePaciente
                            + ". La orden ha sido actualizada "
                            + "a estado 'En proceso'."
            );

            return "caja/comprobante-laboratorio";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "error",
                    ex.getMessage()
            );

            prepararPantallaInicial(
                    model
            );

            return "caja/cobro-laboratorio";
        }
    }

    // =====================================================
    // NUEVO COBRO
    // =====================================================

    @GetMapping("/nuevo-cobro")
    public String nuevoCobro() {

        return "redirect:/caja/cobro-laboratorio";
    }

    // =====================================================
    // CARGAR ORDEN SELECCIONADA
    // =====================================================

    /**
     * Prepara toda la información necesaria para
     * mostrar el formulario de pago.
     */
    private void cargarOrdenSeleccionada(
            OrdenLaboratorio orden,
            Long idSucursal,
            CobroLaboratorioDTO cobroLaboratorioDTO,
            Model model
    ) {

        List<DetalleOrdenLaboratorio> detalles =
                cobroLaboratorioService
                        .listarDetallesOrden(
                                orden.getIdOrdenLaboratorio(),
                                idSucursal
                        );

        BigDecimal montoTotal =
                cobroLaboratorioService
                        .calcularMontoTotal(
                                orden.getIdOrdenLaboratorio(),
                                idSucursal
                        );

        model.addAttribute(
                "orden",
                orden
        );

        model.addAttribute(
                "detalles",
                detalles
        );

        model.addAttribute(
                "cantidadExamenes",
                detalles.size()
        );

        model.addAttribute(
                "montoTotal",
                montoTotal
        );

        model.addAttribute(
                "cobroLaboratorioDTO",
                cobroLaboratorioDTO
        );
    }

    // =====================================================
    // CREAR RESULTADOS DE BÚSQUEDA
    // =====================================================

    /**
     * Convierte las órdenes encontradas en los datos
     * que necesita visualizar el cajero.
     *
     * El monto sigue siendo calculado por el Service.
     */
    private List<OrdenLaboratorioCobroDTO>
    crearResultadosBusqueda(
            List<OrdenLaboratorio> ordenes,
            Long idSucursal
    ) {

        List<OrdenLaboratorioCobroDTO> resultados =
                new ArrayList<>();

        for (
                OrdenLaboratorio orden
                : ordenes
        ) {

            List<DetalleOrdenLaboratorio> detalles =
                    cobroLaboratorioService
                            .listarDetallesOrden(
                                    orden.getIdOrdenLaboratorio(),
                                    idSucursal
                            );

            BigDecimal montoTotal =
                    cobroLaboratorioService
                            .calcularMontoTotal(
                                    orden.getIdOrdenLaboratorio(),
                                    idSucursal
                            );

            OrdenLaboratorioCobroDTO resultado =
                    new OrdenLaboratorioCobroDTO(
                            orden.getIdOrdenLaboratorio(),
                            orden.getNumeroOrden(),
                            orden.getCita()
                                    .getPaciente()
                                    .getNombreCompleto(),
                            orden.getCita()
                                    .getPaciente()
                                    .getDpi(),
                            detalles.size(),
                            orden.getFechaHoraCreacion(),
                            montoTotal,
                            orden.getCita()
                                    .getSucursal()
                                    .getNombreSucursal()
                    );

            resultados.add(
                    resultado
            );
        }

        return resultados;
    }

    // =====================================================
    // PREPARAR PANTALLA INICIAL
    // =====================================================

    private void prepararPantallaInicial(
            Model model
    ) {

        if (!model.containsAttribute(
                "cobroLaboratorioDTO"
        )) {

            CobroLaboratorioDTO dto =
                    new CobroLaboratorioDTO();

            dto.setUuidIdempotencia(
                    UUID.randomUUID()
                            .toString()
            );

            model.addAttribute(
                    "cobroLaboratorioDTO",
                    dto
            );
        }
    }

    // =====================================================
    // CREAR DTO PARA ORDEN
    // =====================================================

    private CobroLaboratorioDTO crearDtoParaOrden(
            OrdenLaboratorio orden
    ) {

        CobroLaboratorioDTO dto =
                new CobroLaboratorioDTO();

        dto.setIdOrdenLaboratorio(
                orden.getIdOrdenLaboratorio()
        );

        dto.setUuidIdempotencia(
                UUID.randomUUID()
                        .toString()
        );

        return dto;
    }

    // =====================================================
    // AUDITORÍA
    // =====================================================

    private void registrarAuditoriaCobro(
            HttpSession session,
            Pago pago,
            String accion,
            String descripcion
    ) {

        Long idUsuario =
                obtenerLongSesion(
                        session,
                        "idUsuario"
                );

        String nombreUsuario =
                obtenerTextoSesion(
                        session,
                        "nombreUsuario",
                        null
                );

        String rol =
                obtenerTextoSesion(
                        session,
                        "rolUsuario",
                        "Cajero"
                );

        Long idSucursal =
                obtenerLongSesion(
                        session,
                        "idSucursalUsuario"
                );

        String nombreSucursal =
                obtenerTextoSesion(
                        session,
                        "nombreSucursalUsuario",
                        "Sin sucursal"
                );

        auditoriaService.registrar(
                idUsuario,
                nombreUsuario,
                rol,
                idSucursal,
                nombreSucursal,
                "CAJA",
                accion,
                "ORDEN_LABORATORIO",
                obtenerIdOrdenPago(
                        pago
                ),
                descripcion
        );
    }

    // =====================================================
    // OBTENER ID DE ORDEN DESDE EL PAGO
    // =====================================================

    private Long obtenerIdOrdenPago(
            Pago pago
    ) {

        if (pago == null
                || pago.getOrdenLaboratorio() == null) {

            return null;
        }

        return pago
                .getOrdenLaboratorio()
                .getIdOrdenLaboratorio();
    }

    // =====================================================
    // OBTENER NÚMERO DE ORDEN DESDE EL PAGO
    // =====================================================

    private String obtenerNumeroOrdenPago(
            Pago pago
    ) {

        if (pago == null
                || pago.getOrdenLaboratorio() == null
                || pago.getOrdenLaboratorio()
                .getNumeroOrden() == null) {

            return "desconocida";
        }

        return pago
                .getOrdenLaboratorio()
                .getNumeroOrden();
    }

    // =====================================================
    // UTILIDADES DE SESIÓN
    // =====================================================

    private String obtenerTextoSesion(
            HttpSession session,
            String nombreAtributo,
            String valorPredeterminado
    ) {

        if (session == null) {

            return valorPredeterminado;
        }

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (valor instanceof String texto
                && !texto.isBlank()) {

            return texto.trim();
        }

        return valorPredeterminado;
    }

    private Long obtenerLongSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null) {

            return null;
        }

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (valor instanceof Number numero) {

            long resultado =
                    numero.longValue();

            if (resultado > 0) {

                return resultado;
            }
        }

        return null;
    }
}