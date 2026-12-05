package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.CobroConsultaDTO;
import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Pago;
import com.hospital.sistemahospitalario.service.CobroConsultaService;
import com.hospital.sistemahospitalario.service.AuditoriaService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * =========================================================
 * CONTROLADOR: Cobro de Consulta
 * =========================================================
 *
 * CU-06 - Cobro de Consulta en Caja.
 *
 * Responsabilidades:
 *
 * - Mostrar la pantalla de caja.
 * - Buscar cita por número.
 * - Buscar citas por DPI.
 * - Mostrar detalle.
 * - Registrar cobro.
 * - Mostrar comprobante.
 *
 * SEGURIDAD POR SUCURSAL:
 *
 * - El cajero solamente puede consultar citas
 *   pertenecientes a su sucursal.
 *
 * - No puede cobrar citas de otra sucursal.
 *
 * - No puede consultar comprobantes de otra sucursal.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/caja")
public class CobroConsultaController {

    // =====================================================
    // SERVICE
    // =====================================================

    private final CobroConsultaService
            cobroConsultaService;

    private final AuditoriaService
            auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public CobroConsultaController(
            CobroConsultaService cobroConsultaService,
            AuditoriaService auditoriaService
    ) {

        this.cobroConsultaService =
                cobroConsultaService;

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

    @GetMapping("/cobro-consulta")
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

            return "caja/cobro-consulta";

        } catch (IllegalStateException ex) {

            return "redirect:/login";
        }
    }

    // =====================================================
    // BUSCAR POR NÚMERO DE CITA
    // =====================================================

    @GetMapping("/cobro-consulta/buscar-cita")
    public String buscarPorNumeroCita(

            @RequestParam(
                    name = "numeroCita",
                    required = false
            )
            Long numeroCita,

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

        // =================================================
        // VALIDACIÓN
        // =================================================

        if (numeroCita == null
                || numeroCita <= 0) {

            model.addAttribute(
                    "error",
                    "Debe ingresar un número de cita válido."
            );

            return "caja/cobro-consulta";
        }

        // =================================================
        // BUSCAR CITA EN LA SUCURSAL
        // =================================================

        Optional<Cita> cita =
                cobroConsultaService
                        .buscarCitaPendientePorNumero(
                                numeroCita,
                                idSucursal
                        );

        if (cita.isEmpty()) {

            model.addAttribute(
                    "error",
                    "No se encontraron citas pendientes de pago "
                            + "en su sucursal para el criterio ingresado."
            );

            return "caja/cobro-consulta";
        }

        // =================================================
        // CITA ENCONTRADA
        // =================================================

        Cita citaEncontrada =
                cita.get();

        CobroConsultaDTO dto =
                crearDtoParaCita(
                        citaEncontrada
                );

        model.addAttribute(
                "cita",
                citaEncontrada
        );

        model.addAttribute(
                "cobroConsultaDTO",
                dto
        );

        return "caja/cobro-consulta";
    }

    // =====================================================
    // BUSCAR POR DPI
    // =====================================================

    @GetMapping("/cobro-consulta/buscar-dpi")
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

        try {

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            List<Cita> citas =
                    cobroConsultaService
                            .buscarCitasPendientesPorDpi(
                                    dpi,
                                    idSucursal
                            );

            if (citas.isEmpty()) {

                model.addAttribute(
                        "error",
                        "No se encontraron citas pendientes de pago "
                                + "en su sucursal para el criterio ingresado."
                );

                return "caja/cobro-consulta";
            }

            // =============================================
            // UNA SOLA CITA
            // =============================================

            if (citas.size() == 1) {

                Cita cita =
                        citas.get(0);

                model.addAttribute(
                        "cita",
                        cita
                );

                model.addAttribute(
                        "cobroConsultaDTO",
                        crearDtoParaCita(
                                cita
                        )
                );

                return "caja/cobro-consulta";
            }

            // =============================================
            // VARIAS CITAS
            // =============================================

            model.addAttribute(
                    "citasPendientes",
                    citas
            );

            return "caja/cobro-consulta";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "error",
                    ex.getMessage()
            );

            return "caja/cobro-consulta";
        }
    }

    // =====================================================
    // SELECCIONAR CITA
    // =====================================================

    @GetMapping("/cobro-consulta/seleccionar/{idCita}")
    public String seleccionarCita(

            @PathVariable
            Long idCita,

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

        Optional<Cita> cita =
                cobroConsultaService
                        .buscarCitaPendientePorNumero(
                                idCita,
                                idSucursal
                        );

        if (cita.isEmpty()) {

            model.addAttribute(
                    "error",
                    "La cita seleccionada no está pendiente "
                            + "de pago o no pertenece a su sucursal."
            );

            return "caja/cobro-consulta";
        }

        Cita citaSeleccionada =
                cita.get();

        model.addAttribute(
                "cita",
                citaSeleccionada
        );

        model.addAttribute(
                "cobroConsultaDTO",
                crearDtoParaCita(
                        citaSeleccionada
                )
        );

        return "caja/cobro-consulta";
    }

    // =====================================================
    // REGISTRAR PAGO
    // =====================================================

    @PostMapping("/cobro-consulta/registrar")
    public String registrarCobro(

            @ModelAttribute
            CobroConsultaDTO cobroConsultaDTO,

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
                    cobroConsultaService
                            .registrarCobro(
                                    cobroConsultaDTO,
                                    idSucursal
                            );

            // =============================================
            // PAGO RECHAZADO
            // =============================================

            if (pago.estaRechazado()) {

                Optional<Cita> cita =
                        cobroConsultaService
                                .buscarCitaPendientePorNumero(
                                        cobroConsultaDTO
                                                .getIdCita(),
                                        idSucursal
                                );

                cita.ifPresent(
                        value ->
                                model.addAttribute(
                                        "cita",
                                        value
                                )
                );

                // Nuevo UUID para permitir otro intento.
                cobroConsultaDTO
                        .setUuidIdempotencia(
                                UUID.randomUUID()
                                        .toString()
                        );

                model.addAttribute(
                        "cobroConsultaDTO",
                        cobroConsultaDTO
                );

                model.addAttribute(
                        "error",
                        "La transacción con tarjeta fue rechazada "
                                + "por el banco. Solicite al paciente "
                                + "otro método de pago."
                );

                registrarAuditoriaCobro(
                        session,
                        pago,
                        "COBRO_RECHAZADO",
                        "Se registró un intento de cobro rechazado "
                                + "para la cita #"
                                + obtenerIdCitaPago(
                                pago,
                                cobroConsultaDTO
                        )
                                + "."
                );

                return "caja/cobro-consulta";
            }

            // =============================================
            // PAGO APROBADO
            // =============================================

            registrarAuditoriaCobro(
                    session,
                    pago,
                    "COBRO_APROBADO",
                    "Se registró correctamente el cobro "
                            + "de la cita #"
                            + obtenerIdCitaPago(
                            pago,
                            cobroConsultaDTO
                    )
                            + ". Transacción: "
                            + pago.getNumeroTransaccion()
                            + "."
            );

            return "redirect:/caja/comprobante/"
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
            // RECUPERAR CITA SIN SALIR DE LA SUCURSAL
            // =============================================

            if (cobroConsultaDTO != null
                    && cobroConsultaDTO
                    .getIdCita() != null) {

                cobroConsultaService
                        .buscarCitaPendientePorNumero(
                                cobroConsultaDTO
                                        .getIdCita(),
                                idSucursal
                        )
                        .ifPresent(
                                cita ->
                                        model.addAttribute(
                                                "cita",
                                                cita
                                        )
                        );
            }

            model.addAttribute(
                    "cobroConsultaDTO",
                    cobroConsultaDTO
            );

            return "caja/cobro-consulta";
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
                cobroConsultaService
                        .buscarPorNumeroTransaccion(
                                numeroTransaccion,
                                idSucursal
                        );

        if (pago.isEmpty()
                || !pago.get().estaAprobado()) {

            model.addAttribute(
                    "error",
                    "No se encontró un comprobante válido "
                            + "para esta sucursal."
            );

            prepararPantallaInicial(
                    model
            );

            return "caja/cobro-consulta";
        }

        model.addAttribute(
                "pago",
                pago.get()
        );

        return "caja/comprobante-pago";
    }

    // =====================================================
    // NUEVO COBRO
    // =====================================================

    @GetMapping("/nuevo-cobro")
    public String nuevoCobro() {

        return "redirect:/caja/cobro-consulta";
    }

    // =====================================================
    // AUDITORÍA DE CAJA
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
                "PAGO",
                pago != null
                        ? pago.getIdPago()
                        : null,
                descripcion
        );
    }

    private Long obtenerIdCitaPago(
            Pago pago,
            CobroConsultaDTO cobroConsultaDTO
    ) {

        if (pago != null
                && pago.getCita() != null
                && pago.getCita().getIdCita() != null) {

            return pago.getCita()
                    .getIdCita();
        }

        if (cobroConsultaDTO != null) {

            return cobroConsultaDTO
                    .getIdCita();
        }

        return null;
    }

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

        if (valor instanceof String
                && !((String) valor).isBlank()) {

            return ((String) valor).trim();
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

        if (valor instanceof Number) {

            long resultado =
                    ((Number) valor).longValue();

            if (resultado > 0) {

                return resultado;
            }
        }

        return null;
    }

    // =====================================================
    // PREPARAR PANTALLA
    // =====================================================

    private void prepararPantallaInicial(
            Model model
    ) {

        if (!model.containsAttribute(
                "cobroConsultaDTO"
        )) {

            CobroConsultaDTO dto =
                    new CobroConsultaDTO();

            dto.setUuidIdempotencia(
                    UUID.randomUUID()
                            .toString()
            );

            model.addAttribute(
                    "cobroConsultaDTO",
                    dto
            );
        }
    }

    // =====================================================
    // CREAR DTO PARA CITA
    // =====================================================

    private CobroConsultaDTO crearDtoParaCita(
            Cita cita
    ) {

        CobroConsultaDTO dto =
                new CobroConsultaDTO();

        dto.setIdCita(
                cita.getIdCita()
        );

        dto.setUuidIdempotencia(
                UUID.randomUUID()
                        .toString()
        );

        return dto;
    }
}
