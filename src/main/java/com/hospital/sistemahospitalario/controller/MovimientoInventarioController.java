
package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.InventarioFarmacia;
import com.hospital.sistemahospitalario.model.MovimientoInventario;
import com.hospital.sistemahospitalario.model.Medicamento;
import com.hospital.sistemahospitalario.model.Sucursal;

import com.hospital.sistemahospitalario.repository.InventarioFarmaciaRepository;
import com.hospital.sistemahospitalario.repository.MedicamentoRepository;
import com.hospital.sistemahospitalario.repository.SucursalRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;
import com.hospital.sistemahospitalario.service.MovimientoInventarioService;

import jakarta.servlet.http.HttpSession;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * =========================================================
 * CU-15 - CONTROLLER: BITÁCORA DE INVENTARIO
 * =========================================================
 *
 * Funcionalidades:
 *
 * - Consultar movimientos con filtros.
 * - Registrar nuevos movimientos manuales.
 * - Consultar detalle del movimiento.
 * - Activar y desactivar registros.
 * - Preparar la consulta de inventario por sucursal.
 *
 * Seguridad:
 *
 * - Utiliza idUsuario de la sesión.
 * - Valida permisos mediante el Service.
 * - El Farmacéutico solo utiliza su sucursal.
 * - El Administrador puede consultar otras sucursales.
 * - El despacho automático NO se crea desde HTML.
 *
 * CU-15 - INTEGRACIÓN DE SUCURSALES:
 *
 * - Recupera sucursales activas desde PostgreSQL.
 * - El Administrador puede elegir una sucursal activa.
 * - El Farmacéutico solamente recibe su sucursal.
 * - Las operaciones críticas vuelven a validarse
 *   contra PostgreSQL dentro del Service.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/movimientos-inventario")
public class MovimientoInventarioController {

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final MovimientoInventarioService movimientoService;

    private final MedicamentoRepository medicamentoRepository;

    private final InventarioFarmaciaRepository inventarioRepository;

    /**
     * CU-15:
     * Obtiene las sucursales activas del sistema.
     */
    private final SucursalRepository sucursalRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public MovimientoInventarioController(
            MovimientoInventarioService movimientoService,
            MedicamentoRepository medicamentoRepository,
            InventarioFarmaciaRepository inventarioRepository,
            SucursalRepository sucursalRepository
    ) {

        this.movimientoService = movimientoService;

        this.medicamentoRepository = medicamentoRepository;

        this.inventarioRepository = inventarioRepository;

        this.sucursalRepository = sucursalRepository;
    }

    // =====================================================
    // LISTADO DE MOVIMIENTOS
    // =====================================================

    @GetMapping
    public String listado(
            @RequestParam(required = false) Long idSucursal,
            @RequestParam(required = false) Long idMedicamento,

            @RequestParam(required = false)
            MovimientoInventario.TipoMovimiento tipo,

            @RequestParam(required = false) String referencia,

            @RequestParam(required = false)
            Long idUsuarioResponsable,

            @RequestParam(required = false) Boolean estado,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fechaFin,

            @RequestParam(defaultValue = "0") int page,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        Long idUsuario = obtenerUsuarioSesion(session);

        if (idUsuario == null) {
            return "redirect:/login-interno";
        }

        try {

            // =================================================
            // CU-15 - VERIFICAR SUCURSAL AUTORIZADA
            // =================================================

            Long sucursalFiltro = resolverSucursalListado(
                    session,
                    idSucursal
            );

            // =================================================
            // VALIDAR RANGO DE FECHAS
            // =================================================

            LocalDate inicio = fechaInicio != null
                    ? fechaInicio
                    : LocalDate.now().withDayOfMonth(1);

            LocalDate fin = fechaFin != null
                    ? fechaFin
                    : LocalDate.now();

            if (fin.isBefore(inicio)) {

                throw new IllegalArgumentException(
                        "La fecha final no puede ser anterior a la inicial."
                );
            }

            LocalDateTime desde = inicio.atStartOfDay();

            LocalDateTime hasta = fin.plusDays(1).atStartOfDay();

            // =================================================
            // CONSULTAR MOVIMIENTOS
            // =================================================

            Page<MovimientoInventario> movimientos =
                    movimientoService.buscarMovimientos(
                            idUsuario,
                            sucursalFiltro,
                            idMedicamento,
                            tipo,
                            referencia,
                            idUsuarioResponsable,
                            estado,
                            desde,
                            hasta,
                            PageRequest.of(
                                    Math.max(page, 0),
                                    20,
                                    Sort.by(
                                            Sort.Direction.DESC,
                                            "fechaMovimiento"
                                    )
                            )
                    );

            model.addAttribute(
                    "movimientos",
                    movimientos
            );

            // =================================================
            // CONSERVAR FILTROS
            // =================================================

            model.addAttribute("idSucursal", sucursalFiltro);

            model.addAttribute("idMedicamento", idMedicamento);

            model.addAttribute("tipoSeleccionado", tipo);

            model.addAttribute("referencia", referencia);

            model.addAttribute(
                    "idUsuarioResponsable",
                    idUsuarioResponsable
            );

            model.addAttribute("estadoSeleccionado", estado);

            model.addAttribute("fechaInicio", inicio);

            model.addAttribute("fechaFin", fin);

            // =================================================
            // TIPOS DE MOVIMIENTO
            // =================================================

            model.addAttribute(
                    "tipos",
                    MovimientoInventario.TipoMovimiento.values()
            );

            // =================================================
            // MEDICAMENTOS
            // =================================================

            model.addAttribute(
                    "medicamentos",
                    medicamentoRepository.findAll()
            );

            // =================================================
            // CU-15 - SUCURSALES DISPONIBLES
            // =================================================

            model.addAttribute(
                    "sucursales",
                    obtenerSucursalesAutorizadas(session)
            );

            model.addAttribute(
                    "esAdministrador",
                    esAdministrador(session)
            );

            return "movimientos-inventario/listado";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return "redirect:/portal";
        }
    }

    // =====================================================
    // FORMULARIO DE NUEVO MOVIMIENTO
    // =====================================================

    @GetMapping("/nuevo")
    public String nuevo(
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        Long idUsuario = obtenerUsuarioSesion(session);

        if (idUsuario == null) {
            return "redirect:/login-interno";
        }

        try {

            // =================================================
            // VALIDAR PERMISOS CON EL SERVICE
            // =================================================

            movimientoService.buscarMovimientos(
                    idUsuario,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    LocalDate.now().atStartOfDay(),
                    LocalDate.now().plusDays(1).atStartOfDay(),
                    PageRequest.of(0, 1)
            );

            // =================================================
            // MEDICAMENTOS
            // =================================================

            List<Medicamento> medicamentos =
                    medicamentoRepository.findAll();

            model.addAttribute(
                    "medicamentos",
                    medicamentos
            );

            // =================================================
            // CU-15 - SUCURSALES
            // =================================================

            List<Sucursal> sucursales =
                    obtenerSucursalesAutorizadas(session);

            if (sucursales.isEmpty()) {

                throw new IllegalStateException(
                        "No se encontró una sucursal activa "
                                + "autorizada para este usuario."
                );
            }

            model.addAttribute(
                    "sucursales",
                    sucursales
            );

            model.addAttribute(
                    "esAdministrador",
                    esAdministrador(session)
            );

            // =================================================
            // CU-15 - TIPOS PERMITIDOS POR ROL
            // =================================================

            if (esAdministrador(session)) {

                model.addAttribute(
                        "tipos",
                        List.of(
                                MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA,
                                MovimientoInventario.TipoMovimiento.DEVOLUCION,
                                MovimientoInventario.TipoMovimiento.VENTA,
                                MovimientoInventario.TipoMovimiento.RECLAMO,
                                MovimientoInventario.TipoMovimiento.AJUSTE_POSITIVO,
                                MovimientoInventario.TipoMovimiento.AJUSTE_NEGATIVO
                        )
                );

            } else {

                model.addAttribute(
                        "tipos",
                        List.of(
                                MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA,
                                MovimientoInventario.TipoMovimiento.DEVOLUCION,
                                MovimientoInventario.TipoMovimiento.VENTA,
                                MovimientoInventario.TipoMovimiento.RECLAMO
                        )
                );
            }

            return "movimientos-inventario/formulario";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return "redirect:/portal";
        }
    }

    // =====================================================
    // GUARDAR NUEVO MOVIMIENTO
    // =====================================================

    @PostMapping("/guardar")
    public String guardar(
            @RequestParam Long idMedicamento,
            @RequestParam Long idSucursal,

            @RequestParam
            MovimientoInventario.TipoMovimiento tipo,

            @RequestParam Integer cantidad,

            @RequestParam(required = false)
            BigDecimal costoUnitario,

            @RequestParam(required = false)
            String numeroReferencia,

            @RequestParam(required = false)
            String motivo,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        Long idUsuario = obtenerUsuarioSesion(session);

        if (idUsuario == null) {
            return "redirect:/login-interno";
        }

        try {

            // =================================================
            // CU-15 - VALIDAR SUCURSAL ANTES DE REGISTRAR
            // =================================================

            validarSucursalRegistro(
                    session,
                    idSucursal
            );

            // =================================================
            // REGISTRAR MEDIANTE EL SERVICE
            // =================================================

            MovimientoInventario movimiento =
                    movimientoService.registrarMovimiento(
                            idUsuario,
                            idMedicamento,
                            idSucursal,
                            tipo,
                            cantidad,
                            costoUnitario,
                            numeroReferencia,
                            motivo
                    );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    "Movimiento registrado exitosamente. "
                            + "Medicamento: "
                            + movimiento.getMedicamento()
                            .getNombreMedicamento()
                            + ". Tipo: "
                            + movimiento.getTipoMovimiento()
                            + ". Cantidad: "
                            + movimiento.getCantidad()
                            + ". Stock actualizado: "
                            + movimiento.getStockPosteriorOrigen()
            );

            return "redirect:/movimientos-inventario";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return "redirect:/movimientos-inventario/nuevo";
        }
    }

    // =====================================================
    // DETALLE DEL MOVIMIENTO
    // =====================================================

    @GetMapping("/ver/{idMovimiento}")
    public String ver(
            @PathVariable Long idMovimiento,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        Long idUsuario = obtenerUsuarioSesion(session);

        if (idUsuario == null) {
            return "redirect:/login-interno";
        }

        try {

            MovimientoInventario movimiento =
                    movimientoService.buscarPorId(
                            idMovimiento,
                            idUsuario
                    );

            model.addAttribute(
                    "movimiento",
                    movimiento
            );

            return "movimientos-inventario/detalle";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return "redirect:/movimientos-inventario";
        }
    }

    // =====================================================
    // ACTIVAR / DESACTIVAR REGISTRO
    // =====================================================

    @PostMapping("/estado/{idMovimiento}")
    public String cambiarEstado(
            @PathVariable Long idMovimiento,
            @RequestParam boolean activar,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        Long idUsuario = obtenerUsuarioSesion(session);

        if (idUsuario == null) {
            return "redirect:/login-interno";
        }

        try {

            movimientoService.cambiarEstado(
                    idMovimiento,
                    idUsuario,
                    activar
            );

            redirectAttributes.addFlashAttribute(
                    "exito",
                    activar
                            ? "Movimiento activado correctamente."
                            : "Movimiento desactivado correctamente."
            );

        } catch (IllegalArgumentException | IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return "redirect:/movimientos-inventario";
    }


    // =====================================================
    // CU-15 - CONSULTAR STOCK REAL DE POSTGRESQL
    // =====================================================
    //
    // Devuelve el stock correspondiente al medicamento
    // y sucursal seleccionados.
    //
    // Seguridad:
    // - Exige usuario autenticado.
    // - Verifica permisos mediante el Service.
    // - No permite consultar otras sucursales.
    // - Solo consulta; no modifica inventario.
    //
    // =====================================================

    @GetMapping("/stock")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> consultarStock(
            @RequestParam Long idMedicamento,
            @RequestParam Long idSucursal,
            HttpSession session
    ) {

        Long idUsuario = obtenerUsuarioSesion(session);

        if (idUsuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error",
                            "Debe iniciar sesión."
                    ));
        }

        try {

            if (idMedicamento <= 0 || idSucursal <= 0) {
                throw new IllegalArgumentException(
                        "Seleccione un medicamento y una sucursal válidos."
                );
            }

            // CU-15 - Verificar que el usuario pueda consultar
// la sucursal solicitada.

            validarSucursalRegistro(session, idSucursal);

            // Verificar permisos contra la base de datos
            // utilizando el Service existente.

            movimientoService.buscarMovimientos(
                    idUsuario,
                    idSucursal,
                    null,
                    null,
                    null,
                    null,
                    null,
                    LocalDate.now().atStartOfDay(),
                    LocalDate.now().plusDays(1).atStartOfDay(),
                    PageRequest.of(0, 1)
            );

            // Consultar solo inventario activo.

            InventarioFarmacia inventario =
                    inventarioRepository
                            .findByMedicamentoIdMedicamentoAndSucursalIdSucursalAndEstadoTrue(
                                    idMedicamento,
                                    idSucursal
                            )
                            .orElse(null);

            if (inventario == null) {

                return ResponseEntity.ok(Map.of(
                        "encontrado", false,
                        "mensaje",
                        "No existe inventario activo de este medicamento en la sucursal."
                ));
            }

            return ResponseEntity.ok(Map.of(
                    "encontrado", true,
                    "stockActual", inventario.getStockActual() != null
                            ? inventario.getStockActual() : 0,
                    "stockMinimo", inventario.getStockMinimo() != null
                            ? inventario.getStockMinimo() : 0
            ));

        } catch (IllegalArgumentException | IllegalStateException ex) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "error",
                            ex.getMessage()
                    ));
        }
    }


    // =====================================================
    // CU-15 - OBTENER SUCURSALES AUTORIZADAS
    // =====================================================
    //
    // Administrador:
    // - Puede visualizar todas las sucursales activas.
    //
    // Farmacéutico:
    // - Únicamente puede visualizar la sucursal
    //   identificada en su sesión.
    //
    // La autorización definitiva se realiza
    // nuevamente en MovimientoInventarioService.
    //
    // =====================================================

    private List<Sucursal> obtenerSucursalesAutorizadas(
            HttpSession session
    ) {

        if (esAdministrador(session)) {

            return sucursalRepository
                    .findByEstadoTrueOrderByNombreSucursalAsc();
        }

        Long idSucursal = obtenerSucursalSesion(session);

        if (idSucursal == null) {

            return List.of();
        }

        return sucursalRepository.findById(idSucursal)
                .filter(sucursal ->
                        Boolean.TRUE.equals(sucursal.getEstado())
                )
                .map(List::of)
                .orElseGet(List::of);
    }

    // =====================================================
    // CU-15 - RESOLVER SUCURSAL EN LISTADO
    // =====================================================

    private Long resolverSucursalListado(
            HttpSession session,
            Long idSucursalSolicitada
    ) {

        if (esAdministrador(session)) {

            return idSucursalSolicitada;
        }

        Long idSucursalUsuario =
                obtenerSucursalSesion(session);

        // El Service aplica igualmente el filtro por
        // sucursal desde la información de PostgreSQL.
        //
        // Si la sesión no tiene el identificador,
        // no permitimos utilizar uno proporcionado
        // libremente desde la URL.

        if (idSucursalUsuario == null) {

            if (idSucursalSolicitada != null) {

                throw new IllegalArgumentException(
                        "No se pudo verificar la sucursal de la sesión."
                );
            }

            return null;
        }

        if (idSucursalSolicitada != null
                && !idSucursalUsuario.equals(idSucursalSolicitada)) {

            throw new IllegalArgumentException(
                    "No tiene autorización para consultar "
                            + "otra sucursal."
            );
        }

        return idSucursalUsuario;
    }

    // =====================================================
    // CU-15 - VALIDAR SUCURSAL DEL REGISTRO
    // =====================================================

    private void validarSucursalRegistro(
            HttpSession session,
            Long idSucursalSolicitada
    ) {

        if (idSucursalSolicitada == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una sucursal."
            );
        }

        Sucursal sucursal =
                sucursalRepository.findById(idSucursalSolicitada)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La sucursal seleccionada no existe."
                                )
                        );

        if (!Boolean.TRUE.equals(sucursal.getEstado())) {

            throw new IllegalStateException(
                    "La sucursal seleccionada está inactiva."
            );
        }

        if (!esAdministrador(session)) {

            Long idSucursalUsuario =
                    obtenerSucursalSesion(session);

            if (idSucursalUsuario == null
                    || !idSucursalUsuario.equals(idSucursalSolicitada)) {

                throw new IllegalArgumentException(
                        "No tiene autorización para registrar "
                                + "movimientos en esta sucursal."
                );
            }
        }

        // El Service verifica nuevamente los permisos
        // reales del usuario contra la base de datos.
    }

    // =====================================================
    // CU-15 - IDENTIFICAR ADMINISTRADOR
    // =====================================================

    private boolean esAdministrador(
            HttpSession session
    ) {

        Object rol = session.getAttribute("rolUsuario");

        return rol instanceof String nombreRol
                && nombreRol.trim()
                .equalsIgnoreCase("Administrador");
    }

    // =====================================================
// CU-15 - OBTENER SUCURSAL DE LA SESIÓN
// =====================================================
//
// Utiliza el mismo atributo definido en LoginController.
// No modifica el login ni la sesión existente.
//
// =====================================================

    private Long obtenerSucursalSesion(
            HttpSession session
    ) {

        Object valor = session.getAttribute(
                LoginController.SESION_ID_SUCURSAL
        );

        if (valor instanceof Number numero) {
            return numero.longValue();
        }

        return null;
    }

    // =====================================================
    // OBTENER USUARIO DE SESIÓN
    // =====================================================

    private Long obtenerUsuarioSesion(
            HttpSession session
    ) {

        Object valor = session.getAttribute("idUsuario");

        if (valor instanceof Long id) {

            return id;
        }

        if (valor instanceof Number numero) {

            return numero.longValue();
        }

        return null;
    }
}
