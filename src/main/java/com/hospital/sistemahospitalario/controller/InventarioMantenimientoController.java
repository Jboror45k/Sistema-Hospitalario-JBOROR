
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.InventarioFarmacia;
import com.hospital.sistemahospitalario.model.MovimientoInventario;

import com.hospital.sistemahospitalario.repository.MedicamentoRepository;
import com.hospital.sistemahospitalario.repository.MovimientoInventarioRepository;
import com.hospital.sistemahospitalario.repository.SucursalRepository;

import com.hospital.sistemahospitalario.service.InventarioMantenimientoService;
import com.hospital.sistemahospitalario.service.InventarioMovimientoService;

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

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * =========================================================
 * CU-14 - CONTROLLER: MANTENIMIENTO DE INVENTARIO
 * =========================================================
 *
 * Administra el inventario de medicamentos por sucursal.
 *
 * Funcionalidades:
 * - Listar inventarios con filtros y paginación.
 * - Mostrar alertas de stock bajo.
 * - Registrar entradas y salidas.
 * - Transferir existencias entre sucursales.
 * - Realizar ajustes por inventario físico.
 * - Modificar el stock mínimo.
 * - Activar y desactivar inventarios.
 * - Consultar movimientos y resumen mensual.
 *
 * SEGURIDAD:
 * - Rutas protegidas por AdministradorInterceptor.
 * - ID del administrador obtenido de la sesión.
 * - Servicios validan permisos contra PostgreSQL.
 *
 * INTEGRIDAD:
 * - No modifica directamente las existencias.
 * - Utiliza servicios transaccionales.
 * - No modifica el CU-11.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/admin/inventario")
public class InventarioMantenimientoController {

    // =====================================================
    // RUTAS Y VISTAS
    // =====================================================

    private static final String RUTA_LISTADO =
            "redirect:/admin/inventario";

    private static final String RUTA_MOVIMIENTO =
            "redirect:/admin/inventario/movimiento";

    private static final String VISTA_LISTADO =
            "admin/inventario/listado";

    private static final String VISTA_MOVIMIENTO =
            "admin/inventario/formulario-movimiento";

    private static final String VISTA_HISTORIAL =
            "admin/inventario/historial";

    // =====================================================
    // SERVICIOS Y REPOSITORIOS
    // =====================================================

    private final InventarioMantenimientoService mantenimientoService;

    private final InventarioMovimientoService movimientoService;

    private final MovimientoInventarioRepository movimientoRepository;

    private final MedicamentoRepository medicamentoRepository;

    private final SucursalRepository sucursalRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public InventarioMantenimientoController(
            InventarioMantenimientoService mantenimientoService,
            InventarioMovimientoService movimientoService,
            MovimientoInventarioRepository movimientoRepository,
            MedicamentoRepository medicamentoRepository,
            SucursalRepository sucursalRepository
    ) {
        this.mantenimientoService = mantenimientoService;
        this.movimientoService = movimientoService;
        this.movimientoRepository = movimientoRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.sucursalRepository = sucursalRepository;
    }

    // =====================================================
    // LISTADO GENERAL
    // =====================================================

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long idSucursal,
            @RequestParam(required = false) String buscar,
            @RequestParam(required = false) Boolean estado,
            @RequestParam(defaultValue = "0") int pagina,
            Model model
    ) {

        int numeroPagina = Math.max(0, pagina);

        Page<InventarioFarmacia> inventarios =
                mantenimientoService.listar(
                        idSucursal,
                        buscar,
                        estado,
                        PageRequest.of(
                                numeroPagina,
                                10,
                                Sort.by(
                                        "sucursal.nombreSucursal",
                                        "medicamento.nombreMedicamento"
                                ).ascending()
                        )
                );

        // Evitar páginas fuera del rango disponible.

        if (inventarios.getTotalPages() > 0
                && numeroPagina >= inventarios.getTotalPages()) {

            numeroPagina = inventarios.getTotalPages() - 1;

            inventarios = mantenimientoService.listar(
                    idSucursal,
                    buscar,
                    estado,
                    PageRequest.of(
                            numeroPagina,
                            10,
                            Sort.by(
                                    "sucursal.nombreSucursal",
                                    "medicamento.nombreMedicamento"
                            ).ascending()
                    )
            );
        }

        model.addAttribute("inventarios", inventarios);

        model.addAttribute(
                "sucursales",
                sucursalRepository.findByEstadoTrueOrderByNombreSucursalAsc()
        );

        model.addAttribute("sucursalFiltro", idSucursal);
        model.addAttribute("buscar", buscar);
        model.addAttribute("estadoFiltro", estado);

        model.addAttribute(
                "alertasStock",
                mantenimientoService.consultarStockBajo(idSucursal)
        );

        return VISTA_LISTADO;
    }

    // =====================================================
    // FORMULARIO DE MOVIMIENTOS
    // =====================================================

    @GetMapping("/movimiento")
    public String formularioMovimiento(Model model) {

        model.addAttribute(
                "medicamentos",
                medicamentoRepository.findByEstadoTrueOrderByNombreMedicamentoAsc()
        );

        model.addAttribute(
                "sucursales",
                sucursalRepository.findByEstadoTrueOrderByNombreSucursalAsc()
        );

        model.addAttribute(
                "tiposMovimiento",
                new MovimientoInventario.TipoMovimiento[]{
                        MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA,
                        MovimientoInventario.TipoMovimiento.SALIDA_AJUSTE,
                        MovimientoInventario.TipoMovimiento.TRANSFERENCIA,
                        MovimientoInventario.TipoMovimiento.AJUSTE_INVENTARIO_FISICO
                }
        );

        return VISTA_MOVIMIENTO;
    }

    // =====================================================
    // REGISTRAR MOVIMIENTO
    // =====================================================

    @PostMapping("/movimiento/guardar")
    public String guardarMovimiento(
            @RequestParam(required = false)
            MovimientoInventario.TipoMovimiento tipoMovimiento,

            @RequestParam(required = false)
            Long idMedicamento,

            @RequestParam(required = false)
            Long idSucursalOrigen,

            @RequestParam(required = false)
            Long idSucursalDestino,

            @RequestParam(required = false)
            Integer cantidad,

            @RequestParam(required = false)
            Integer nuevoStock,

            @RequestParam(required = false)
            String motivo,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idAdministrador =
                    obtenerIdAdministrador(session);

            if (tipoMovimiento == null) {
                throw new IllegalArgumentException(
                        "Debe seleccionar un tipo de movimiento."
                );
            }

            switch (tipoMovimiento) {

                case ENTRADA_COMPRA ->

                        movimientoService.registrarEntrada(
                                idAdministrador,
                                idMedicamento,
                                idSucursalOrigen,
                                cantidad,
                                motivo
                        );

                case SALIDA_AJUSTE ->

                        movimientoService.registrarSalida(
                                idAdministrador,
                                idMedicamento,
                                idSucursalOrigen,
                                cantidad,
                                motivo
                        );

                case TRANSFERENCIA ->

                        movimientoService.transferir(
                                idAdministrador,
                                idMedicamento,
                                idSucursalOrigen,
                                idSucursalDestino,
                                cantidad,
                                motivo
                        );

                case AJUSTE_INVENTARIO_FISICO ->

                        movimientoService.ajustarInventarioFisico(
                                idAdministrador,
                                idMedicamento,
                                idSucursalOrigen,
                                nuevoStock,
                                motivo
                        );


                // =================================================
                // CU-11 - PROTEGER DESPACHOS DE FARMACIA
                // =================================================
                // Los despachos únicamente pueden registrarse
                // desde el servicio del farmacéutico.
                // =================================================

                case SALIDA_DESPACHO ->
                        throw new SecurityException(
                                "Los despachos solo pueden registrarse desde Farmacia."
                        );

            }

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El movimiento de inventario se registró correctamente."
            );

            return RUTA_LISTADO;

        } catch (SecurityException ex) {

            return "redirect:/acceso-denegado";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            // Conservar la información básica del formulario.

            redirectAttributes.addFlashAttribute(
                    "tipoAnterior",
                    tipoMovimiento
            );

            redirectAttributes.addFlashAttribute(
                    "medicamentoAnterior",
                    idMedicamento
            );

            redirectAttributes.addFlashAttribute(
                    "origenAnterior",
                    idSucursalOrigen
            );

            redirectAttributes.addFlashAttribute(
                    "destinoAnterior",
                    idSucursalDestino
            );

            redirectAttributes.addFlashAttribute(
                    "cantidadAnterior",
                    cantidad
            );

            redirectAttributes.addFlashAttribute(
                    "nuevoStockAnterior",
                    nuevoStock
            );

            redirectAttributes.addFlashAttribute(
                    "motivoAnterior",
                    motivo
            );

            return RUTA_MOVIMIENTO;
        }
    }

    // =====================================================
    // ACTUALIZAR STOCK MÍNIMO
    // =====================================================

    @PostMapping("/stock-minimo/{idInventario}")
    public String actualizarStockMinimo(
            @PathVariable Long idInventario,
            @RequestParam(required = false) Integer stockMinimo,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            mantenimientoService.actualizarStockMinimo(
                    idInventario,
                    stockMinimo,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El stock mínimo fue actualizado correctamente."
            );

        } catch (SecurityException ex) {

            return "redirect:/acceso-denegado";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return RUTA_LISTADO;
    }

    // =====================================================
    // DESACTIVAR INVENTARIO
    // =====================================================

    @PostMapping("/desactivar/{idInventario}")
    public String desactivar(
            @PathVariable Long idInventario,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            mantenimientoService.desactivar(
                    idInventario,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El inventario fue desactivado correctamente."
            );

        } catch (SecurityException ex) {

            return "redirect:/acceso-denegado";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return RUTA_LISTADO;
    }

    // =====================================================
    // REACTIVAR INVENTARIO
    // =====================================================

    @PostMapping("/activar/{idInventario}")
    public String activar(
            @PathVariable Long idInventario,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            mantenimientoService.activar(
                    idInventario,
                    obtenerIdAdministrador(session)
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "El inventario fue reactivado correctamente."
            );

        } catch (SecurityException ex) {

            return "redirect:/acceso-denegado";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return RUTA_LISTADO;
    }

    // =====================================================
    // HISTORIAL DE MOVIMIENTOS
    // =====================================================

    @GetMapping("/historial")
    public String historial(
            @RequestParam(required = false) Long idSucursal,
            @RequestParam(required = false) Long idMedicamento,
            @RequestParam(required = false)
            MovimientoInventario.TipoMovimiento tipo,

            @RequestParam(required = false) String mes,
            @RequestParam(defaultValue = "0") int pagina,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        YearMonth periodo;

        try {

            periodo = mes == null || mes.isBlank()
                    ? YearMonth.now()
                    : YearMonth.parse(mes);

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El mes seleccionado no es válido."
            );

            return "redirect:/admin/inventario/historial";
        }

        LocalDateTime inicio =
                periodo.atDay(1).atStartOfDay();

        LocalDateTime fin =
                periodo.plusMonths(1).atDay(1).atStartOfDay();

        int numeroPagina = Math.max(0, pagina);

        // =================================================
        // CU-14 - HISTORIAL CON FILTROS
        //
        // CORRECCIÓN:
        // El repositorio ahora recibe indicadores booleanos
        // para controlar los filtros opcionales.
        //
        // Esto evita utilizar comprobaciones IS NULL
        // que provocaban errores de tipos en PostgreSQL.
        // =================================================

        Page<MovimientoInventario> movimientos =
                movimientoRepository.buscarMovimientos(
                        idSucursal,
                        idSucursal != null,
                        idMedicamento,
                        idMedicamento != null,
                        tipo,
                        tipo != null,
                        inicio,
                        fin,
                        PageRequest.of(
                                numeroPagina,
                                10,
                                Sort.by(
                                        Sort.Direction.DESC,
                                        "fechaMovimiento"
                                )
                        )
                );

        // Evitar páginas fuera del rango disponible.

        if (movimientos.getTotalPages() > 0
                && numeroPagina >= movimientos.getTotalPages()) {

            numeroPagina = movimientos.getTotalPages() - 1;

            movimientos = movimientoRepository.buscarMovimientos(
                    idSucursal,
                    idSucursal != null,
                    idMedicamento,
                    idMedicamento != null,
                    tipo,
                    tipo != null,
                    inicio,
                    fin,
                    PageRequest.of(
                            numeroPagina,
                            10,
                            Sort.by(
                                    Sort.Direction.DESC,
                                    "fechaMovimiento"
                            )
                    )
            );
        }

        // =================================================
        // CU-14 - RESUMEN MENSUAL
        //
        // CORRECCIÓN:
        // Se indica explícitamente si corresponde
        // aplicar el filtro por sucursal.
        // =================================================

        List<Object[]> resumen =
                movimientoRepository.obtenerResumenMensual(
                        inicio,
                        fin,
                        idSucursal,
                        idSucursal != null
                );

        model.addAttribute("movimientos", movimientos);
        model.addAttribute("resumen", resumen);

        model.addAttribute(
                "sucursales",
                sucursalRepository.findByEstadoTrueOrderByNombreSucursalAsc()
        );

        model.addAttribute(
                "medicamentos",
                medicamentoRepository.findByEstadoTrueOrderByNombreMedicamentoAsc()
        );

        model.addAttribute(
                "tiposMovimiento",
                MovimientoInventario.TipoMovimiento.values()
        );

        model.addAttribute("sucursalFiltro", idSucursal);
        model.addAttribute("medicamentoFiltro", idMedicamento);
        model.addAttribute("tipoFiltro", tipo);
        model.addAttribute("mes", periodo.toString());

        return VISTA_HISTORIAL;
    }

    // =====================================================
    // OBTENER ID DEL ADMINISTRADOR DESDE LA SESIÓN
    // =====================================================

    private Long obtenerIdAdministrador(HttpSession session) {

        Object valor = session.getAttribute("idUsuario");

        if (!(valor instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new SecurityException(
                    "La sesión administrativa no es válida."
            );
        }

        return numero.longValue();
    }
}
