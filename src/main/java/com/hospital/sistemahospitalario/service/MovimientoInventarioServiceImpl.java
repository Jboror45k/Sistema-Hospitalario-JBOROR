
package com.hospital.sistemahospitalario.service.impl;

import com.hospital.sistemahospitalario.model.InventarioFarmacia;
import com.hospital.sistemahospitalario.model.Medicamento;
import com.hospital.sistemahospitalario.model.MovimientoInventario;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.InventarioFarmaciaRepository;
import com.hospital.sistemahospitalario.repository.MedicamentoRepository;
import com.hospital.sistemahospitalario.repository.MovimientoInventarioRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import com.hospital.sistemahospitalario.service.AuditoriaService;
import com.hospital.sistemahospitalario.service.MovimientoInventarioService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * =========================================================
 * SERVICE IMPL: MovimientoInventarioService
 * =========================================================
 *
 * CU-15 - Bitácora de Movimientos de Inventario.
 *
 * Responsabilidades:
 *
 * - Validar usuario, rol y sucursal.
 * - Registrar movimientos manuales.
 * - Validar inventario disponible.
 * - Actualizar existencias.
 * - Evitar stock negativo.
 * - Guardar historial con stock anterior y posterior.
 * - Aplicar control de concurrencia optimista.
 * - Consultar bitácora con filtros.
 * - Activar y desactivar registros históricos.
 * - Registrar auditoría.
 *
 * IMPORTANTE:
 *
 * - El stock siempre se consulta en PostgreSQL.
 * - No se confía en cantidades de inventario del HTML.
 * - El movimiento y el inventario usan una transacción.
 * - El despacho automático sigue perteneciendo al CU-11.
 * - Cambiar estado de un registro no altera el stock.
 *
 * =========================================================
 */
@Service
public class MovimientoInventarioServiceImpl
        implements MovimientoInventarioService {

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final MovimientoInventarioRepository movimientoRepository;

    private final InventarioFarmaciaRepository inventarioRepository;

    private final MedicamentoRepository medicamentoRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public MovimientoInventarioServiceImpl(
            MovimientoInventarioRepository movimientoRepository,
            InventarioFarmaciaRepository inventarioRepository,
            MedicamentoRepository medicamentoRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {
        this.movimientoRepository = movimientoRepository;
        this.inventarioRepository = inventarioRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // CONSULTAR BITÁCORA
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Page<MovimientoInventario> buscarMovimientos(
            Long idUsuario,
            Long idSucursal,
            Long idMedicamento,
            MovimientoInventario.TipoMovimiento tipo,
            String numeroReferencia,
            Long idUsuarioResponsable,
            Boolean estado,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin,
            Pageable pageable
    ) {

        Usuario usuario = validarUsuario(idUsuario);

        validarAccesoSucursal(usuario, idSucursal);

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "La paginación es obligatoria."
            );
        }

        if (fechaInicio == null || fechaFin == null
                || !fechaInicio.isBefore(fechaFin)) {

            throw new IllegalArgumentException(
                    "Debe indicar un rango de fechas válido."
            );
        }

        Long sucursalConsulta = esAdministrador(usuario)
                ? idSucursal
                : usuario.getSucursal().getIdSucursal();

        String referencia = numeroReferencia == null
                ? ""
                : numeroReferencia.trim().toLowerCase();

        return movimientoRepository.buscarBitacoraCu15(
                sucursalConsulta,
                sucursalConsulta != null,
                idMedicamento,
                idMedicamento != null,
                tipo,
                tipo != null,
                referencia,
                !referencia.isBlank(),
                idUsuarioResponsable,
                idUsuarioResponsable != null,
                estado,
                estado != null,
                fechaInicio,
                fechaFin,
                pageable
        );
    }

    // =====================================================
    // CONSULTAR DETALLE
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public MovimientoInventario buscarPorId(
            Long idMovimiento,
            Long idUsuario
    ) {

        Usuario usuario = validarUsuario(idUsuario);

        if (idMovimiento == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el movimiento."
            );
        }

        if (esAdministrador(usuario)) {

            return movimientoRepository.findByIdMovimiento(
                    idMovimiento
            ).orElseThrow(() -> new IllegalStateException(
                    "No se encontró el movimiento."
            ));
        }

        return movimientoRepository.buscarDetallePorSucursal(
                idMovimiento,
                usuario.getSucursal().getIdSucursal()
        ).orElseThrow(() -> new IllegalStateException(
                "No se encontró el movimiento en su sucursal."
        ));
    }

    // =====================================================
    // REGISTRAR MOVIMIENTO
    // =====================================================

    @Override
    @Transactional
    public MovimientoInventario registrarMovimiento(
            Long idUsuario,
            Long idMedicamento,
            Long idSucursal,
            MovimientoInventario.TipoMovimiento tipo,
            Integer cantidad,
            BigDecimal costoUnitario,
            String numeroReferencia,
            String motivo
    ) {

        // =================================================
        // VALIDAR USUARIO Y SUCURSAL
        // =================================================

        Usuario usuario = validarUsuario(idUsuario);

        validarAccesoSucursal(usuario, idSucursal);

        if (idSucursal == null || idMedicamento == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar medicamento y sucursal."
            );
        }

        // =================================================
        // VALIDAR TIPO
        // =================================================

        validarTipoManual(usuario, tipo);

        // =================================================
        // VALIDAR CANTIDAD
        // =================================================

        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser un número entero positivo."
            );
        }

        // =================================================
        // VALIDAR COSTO Y MOTIVO
        // =================================================

        validarCosto(tipo, costoUnitario);

        String motivoValidado = prepararMotivo(tipo, motivo);

        String referenciaValidada = prepararReferencia(
                numeroReferencia
        );

        // =================================================
        // CONSULTAR MEDICAMENTO REAL
        // =================================================

        Medicamento medicamento = medicamentoRepository
                .findById(idMedicamento)
                .orElseThrow(() -> new IllegalStateException(
                        "El medicamento no existe."
                ));

        if (!medicamento.estaActivo()) {
            throw new IllegalStateException(
                    "El medicamento está inactivo."
            );
        }

        // =================================================
        // CONSULTAR INVENTARIO ACTIVO
        // =================================================

        InventarioFarmacia inventario = inventarioRepository
                .findByMedicamentoIdMedicamentoAndSucursalIdSucursalAndEstadoTrue(
                        idMedicamento,
                        idSucursal
                )
                .orElseThrow(() -> new IllegalStateException(
                        "No existe inventario activo para este medicamento "
                                + "en la sucursal seleccionada."
                ));

        // =================================================
        // CALCULAR STOCK
        // =================================================

        int stockAnterior = inventario.getStockActual();

        int stockNuevo;

        if (esEntrada(tipo)) {

            try {
                stockNuevo = Math.addExact(
                        stockAnterior,
                        cantidad
                );
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException(
                        "La cantidad supera el límite permitido de stock."
                );
            }

        } else {

            if (!inventario.tieneStockSuficiente(cantidad)) {

                throw new IllegalStateException(
                        "Stock insuficiente. Stock actual: "
                                + stockAnterior
                                + ". No se puede registrar una salida de "
                                + cantidad + " unidades."
                );
            }

            stockNuevo = stockAnterior - cantidad;
        }

        // =================================================
        // ACTUALIZAR INVENTARIO
        // =================================================
        // @Version protege las actualizaciones concurrentes.
        // La transacción revertirá ambas operaciones
        // si falla el guardado.
        // =================================================

        inventario.setStockActual(stockNuevo);

        inventarioRepository.saveAndFlush(inventario);

        // =================================================
        // CREAR MOVIMIENTO HISTÓRICO
        // =================================================

        MovimientoInventario movimiento =
                new MovimientoInventario(
                        medicamento,
                        inventario.getSucursal(),
                        null,
                        tipo,
                        cantidad,
                        motivoValidado,
                        usuario,
                        stockAnterior,
                        stockNuevo,
                        null,
                        null
                );

        if (tipo == MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA) {
            movimiento.setCostoUnitario(costoUnitario);
        }

        movimiento.setNumeroReferencia(referenciaValidada);

        MovimientoInventario guardado =
                movimientoRepository.saveAndFlush(movimiento);

        // =================================================
        // AUDITORÍA
        // =================================================

        auditoriaService.registrar(
                usuario.getIdUsuario(),
                usuario.getNombreUsuario(),
                usuario.getRol().getNombreRol(),
                inventario.getSucursal().getIdSucursal(),
                inventario.getSucursal().getNombreSucursal(),
                "FARMACIA",
                "REGISTRAR_MOVIMIENTO",
                "MovimientoInventario",
                guardado.getIdMovimiento(),
                "Movimiento de inventario. Medicamento: "
                        + medicamento.getNombreMedicamento()
                        + ". Tipo: " + tipo
                        + ". Cantidad: " + cantidad
                        + ". Stock anterior: " + stockAnterior
                        + ". Stock nuevo: " + stockNuevo
        );

        return guardado;
    }

    // =====================================================
    // CAMBIAR ESTADO DEL MOVIMIENTO
    // =====================================================

    @Override
    @Transactional
    public void cambiarEstado(
            Long idMovimiento,
            Long idUsuario,
            boolean activar
    ) {

        Usuario usuario = validarUsuario(idUsuario);

        MovimientoInventario movimiento =
                buscarPorId(idMovimiento, idUsuario);

        if (activar) {
            movimiento.activar();
        } else {
            movimiento.desactivar();
        }

        movimientoRepository.saveAndFlush(movimiento);

        auditoriaService.registrar(
                usuario.getIdUsuario(),
                usuario.getNombreUsuario(),
                usuario.getRol().getNombreRol(),
                movimiento.getSucursalOrigen().getIdSucursal(),
                movimiento.getSucursalOrigen().getNombreSucursal(),
                "FARMACIA",
                activar ? "ACTIVAR_MOVIMIENTO" : "DESACTIVAR_MOVIMIENTO",
                "MovimientoInventario",
                movimiento.getIdMovimiento(),
                "Cambio de estado del registro histórico. "
                        + "No modifica existencias de inventario."
        );
    }

    // =====================================================
    // VALIDAR USUARIO
    // =====================================================

    private Usuario validarUsuario(Long idUsuario) {

        if (idUsuario == null) {
            throw new IllegalStateException(
                    "Debe iniciar sesión."
            );
        }

        Usuario usuario = usuarioRepository
                .findByIdUsuario(idUsuario)
                .orElseThrow(() -> new IllegalStateException(
                        "El usuario no existe."
                ));

        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new IllegalStateException(
                    "El usuario está inactivo."
            );
        }

        if (usuario.getRol() == null
                || usuario.getRol().getNombreRol() == null) {

            throw new IllegalStateException(
                    "El usuario no tiene un rol válido."
            );
        }

        if (!esAdministrador(usuario) && !esFarmaceutico(usuario)) {
            throw new IllegalStateException(
                    "No tiene permisos para administrar "
                            + "movimientos de farmacia."
            );
        }

        if (!esAdministrador(usuario)
                && (usuario.getSucursal() == null
                || usuario.getSucursal().getIdSucursal() == null)) {

            throw new IllegalStateException(
                    "El usuario no tiene una sucursal asignada."
            );
        }

        return usuario;
    }

    // =====================================================
    // VALIDAR ACCESO A SUCURSAL
    // =====================================================

    private void validarAccesoSucursal(
            Usuario usuario,
            Long idSucursal
    ) {

        if (esAdministrador(usuario)) {
            return;
        }

        Long sucursalUsuario =
                usuario.getSucursal().getIdSucursal();

        if (idSucursal != null
                && !sucursalUsuario.equals(idSucursal)) {

            throw new IllegalStateException(
                    "No tiene permisos para consultar "
                            + "otra sucursal."
            );
        }
    }

    // =====================================================
    // VALIDAR TIPO DE MOVIMIENTO MANUAL
    // =====================================================

    private void validarTipoManual(
            Usuario usuario,
            MovimientoInventario.TipoMovimiento tipo
    ) {

        if (tipo == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar el tipo de movimiento."
            );
        }

        switch (tipo) {

            case ENTRADA_COMPRA:
            case DEVOLUCION:
            case VENTA:
            case RECLAMO:
                break;

            case AJUSTE_POSITIVO:
            case AJUSTE_NEGATIVO:

                if (!esAdministrador(usuario)) {
                    throw new IllegalStateException(
                            "Los ajustes de inventario requieren "
                                    + "permisos de Administrador."
                    );
                }
                break;

            default:
                throw new IllegalArgumentException(
                        "Este tipo de movimiento no puede "
                                + "registrarse desde el CU-15."
                );
        }
    }

    // =====================================================
    // IDENTIFICAR ENTRADA DE INVENTARIO
    // =====================================================

    private boolean esEntrada(
            MovimientoInventario.TipoMovimiento tipo
    ) {

        return tipo == MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA
                || tipo == MovimientoInventario.TipoMovimiento.DEVOLUCION
                || tipo == MovimientoInventario.TipoMovimiento.AJUSTE_POSITIVO;
    }

    // =====================================================
    // VALIDAR COSTO UNITARIO
    // =====================================================

    private void validarCosto(
            MovimientoInventario.TipoMovimiento tipo,
            BigDecimal costo
    ) {

        if (tipo != MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA) {
            return;
        }

        if (costo == null) {
            throw new IllegalArgumentException(
                    "El costo unitario es obligatorio para compras."
            );
        }

        if (costo.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El costo unitario debe ser mayor a cero."
            );
        }

        if (costo.scale() > 2) {
            throw new IllegalArgumentException(
                    "El costo unitario debe tener máximo 2 decimales."
            );
        }

        if (costo.precision() - costo.scale() > 8) {
            throw new IllegalArgumentException(
                    "El costo unitario excede el límite permitido."
            );
        }
    }

    // =====================================================
    // VALIDAR MOTIVO / NOTAS
    // =====================================================

    private String prepararMotivo(
            MovimientoInventario.TipoMovimiento tipo,
            String motivo
    ) {

        String texto = motivo == null ? "" : motivo.trim();

        if (tipo == MovimientoInventario.TipoMovimiento.VENTA) {
            return "Venta de medicamento registrada.";
        }

        if (tipo == MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA
                && texto.isBlank()) {

            return "Compra de medicamento registrada.";
        }

        if (tipo == MovimientoInventario.TipoMovimiento.DEVOLUCION
                || tipo == MovimientoInventario.TipoMovimiento.RECLAMO
                || tipo == MovimientoInventario.TipoMovimiento.AJUSTE_POSITIVO
                || tipo == MovimientoInventario.TipoMovimiento.AJUSTE_NEGATIVO) {

            if (texto.length() < 10 || texto.length() > 1000) {
                throw new IllegalArgumentException(
                        "El motivo debe contener entre 10 y 500 caracteres."
                );
            }
        }

        if (texto.length() < 10 || texto.length() > 1000) {
            throw new IllegalArgumentException(
                    "El motivo debe contener entre 10 y 1000 caracteres."
            );
        }

        return texto;
    }

    // =====================================================
    // NORMALIZAR REFERENCIA
    // =====================================================

    private String prepararReferencia(String referencia) {

        if (referencia == null || referencia.isBlank()) {
            return null;
        }

        String texto = referencia.trim();

        if (texto.length() > 100) {
            throw new IllegalArgumentException(
                    "El número de referencia no puede superar "
                            + "100 caracteres."
            );
        }

        return texto;
    }

    // =====================================================
    // VERIFICAR ROL
    // =====================================================

    private boolean esAdministrador(Usuario usuario) {

        return usuario.getRol().getNombreRol()
                .trim().equalsIgnoreCase("Administrador");
    }

    private boolean esFarmaceutico(Usuario usuario) {

        return usuario.getRol().getNombreRol()
                .trim().equalsIgnoreCase("Farmacéutico");
    }
}
