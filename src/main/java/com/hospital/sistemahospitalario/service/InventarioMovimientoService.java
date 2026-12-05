
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.InventarioFarmacia;
import com.hospital.sistemahospitalario.model.Medicamento;
import com.hospital.sistemahospitalario.model.MovimientoInventario;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.InventarioFarmaciaRepository;
import com.hospital.sistemahospitalario.repository.MedicamentoRepository;
import com.hospital.sistemahospitalario.repository.MovimientoInventarioRepository;
import com.hospital.sistemahospitalario.repository.SucursalRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * =========================================================
 * SERVICE: InventarioMovimientoService
 * =========================================================
 *
 * CU-14 - INVENTARIO DE MEDICAMENTOS
 *
 * Permite:
 *
 * - Registrar entradas por compra.
 * - Registrar salidas por ajuste.
 * - Transferir medicamentos entre sucursales.
 * - Ajustar existencias por inventario físico.
 * - Registrar la bitácora de movimientos.
 * - Registrar auditoría general.
 *
 * Seguridad:
 *
 * - Valida al Administrador contra PostgreSQL.
 * - Verifica que el usuario, rol y sucursal estén activos.
 * - Valida medicamentos y sucursales activos.
 * - Evita cantidades negativas.
 *
 * Integridad:
 *
 * - Todas las modificaciones son transaccionales.
 * - Utiliza el @Version de InventarioFarmacia.
 * - No modifica el servicio de despacho del CU-11.
 *
 * =========================================================
 */
@Service
public class InventarioMovimientoService {

    // =====================================================
    // REPOSITORIES Y SERVICIOS
    // =====================================================

    private final InventarioFarmaciaRepository inventarioRepository;

    private final MovimientoInventarioRepository movimientoRepository;

    private final MedicamentoRepository medicamentoRepository;

    private final SucursalRepository sucursalRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public InventarioMovimientoService(
            InventarioFarmaciaRepository inventarioRepository,
            MovimientoInventarioRepository movimientoRepository,
            MedicamentoRepository medicamentoRepository,
            SucursalRepository sucursalRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {
        this.inventarioRepository = inventarioRepository;
        this.movimientoRepository = movimientoRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.sucursalRepository = sucursalRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // ENTRADA POR COMPRA
    // =====================================================

    @Transactional
    public MovimientoInventario registrarEntrada(
            Long idUsuario,
            Long idMedicamento,
            Long idSucursal,
            Integer cantidad,
            String motivo
    ) {
        Usuario administrador = validarAdministrador(idUsuario);

        Medicamento medicamento = validarMedicamento(idMedicamento);

        Sucursal sucursal = validarSucursal(idSucursal);

        validarCantidad(cantidad);
        validarMotivo(motivo);

        InventarioFarmacia inventario =
                buscarOCrearInventario(medicamento, sucursal);

        int anterior = inventario.getStockActual();

        int posterior;

        try {
            posterior = Math.addExact(anterior, cantidad);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "La cantidad supera el límite permitido."
            );
        }

        inventario.setStockActual(posterior);

        inventarioRepository.saveAndFlush(inventario);

        return guardarMovimiento(
                administrador,
                medicamento,
                sucursal,
                null,
                MovimientoInventario.TipoMovimiento.ENTRADA_COMPRA,
                cantidad,
                motivo,
                anterior,
                posterior,
                null,
                null
        );
    }

    // =====================================================
    // SALIDA POR AJUSTE
    // =====================================================

    @Transactional
    public MovimientoInventario registrarSalida(
            Long idUsuario,
            Long idMedicamento,
            Long idSucursal,
            Integer cantidad,
            String motivo
    ) {
        Usuario administrador = validarAdministrador(idUsuario);

        Medicamento medicamento = validarMedicamento(idMedicamento);

        Sucursal sucursal = validarSucursal(idSucursal);

        validarCantidad(cantidad);
        validarMotivo(motivo);

        InventarioFarmacia inventario =
                buscarInventarioActivo(idMedicamento, idSucursal);

        int anterior = inventario.getStockActual();

        validarStockSuficiente(anterior, cantidad);

        int posterior = anterior - cantidad;

        inventario.setStockActual(posterior);

        inventarioRepository.saveAndFlush(inventario);

        return guardarMovimiento(
                administrador,
                medicamento,
                sucursal,
                null,
                MovimientoInventario.TipoMovimiento.SALIDA_AJUSTE,
                cantidad,
                motivo,
                anterior,
                posterior,
                null,
                null
        );
    }

    // =====================================================
    // TRANSFERENCIA ENTRE SUCURSALES
    // =====================================================

    @Transactional
    public MovimientoInventario transferir(
            Long idUsuario,
            Long idMedicamento,
            Long idSucursalOrigen,
            Long idSucursalDestino,
            Integer cantidad,
            String motivo
    ) {
        Usuario administrador = validarAdministrador(idUsuario);

        Medicamento medicamento = validarMedicamento(idMedicamento);

        Sucursal origen = validarSucursal(idSucursalOrigen);

        Sucursal destino = validarSucursal(idSucursalDestino);

        validarCantidad(cantidad);
        validarMotivo(motivo);

        if (Objects.equals(
                origen.getIdSucursal(),
                destino.getIdSucursal()
        )) {
            throw new IllegalArgumentException(
                    "La sucursal origen y destino deben ser diferentes."
            );
        }

        InventarioFarmacia inventarioOrigen =
                buscarInventarioActivo(
                        idMedicamento,
                        idSucursalOrigen
                );

        InventarioFarmacia inventarioDestino =
                buscarOCrearInventario(
                        medicamento,
                        destino
                );

        int anteriorOrigen =
                inventarioOrigen.getStockActual();

        int anteriorDestino =
                inventarioDestino.getStockActual();

        validarStockSuficiente(anteriorOrigen, cantidad);

        int posteriorOrigen = anteriorOrigen - cantidad;

        int posteriorDestino;

        try {
            posteriorDestino = Math.addExact(
                    anteriorDestino,
                    cantidad
            );
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "La cantidad supera el límite permitido."
            );
        }

        // Descontar de la sede origen.
        inventarioOrigen.setStockActual(posteriorOrigen);

        // Sumar a la sede destino.
        inventarioDestino.setStockActual(posteriorDestino);

        // Ambas operaciones pertenecen a la misma
        // transacción: si alguna falla, se revierten.
        inventarioRepository.saveAndFlush(inventarioOrigen);

        inventarioRepository.saveAndFlush(inventarioDestino);

        return guardarMovimiento(
                administrador,
                medicamento,
                origen,
                destino,
                MovimientoInventario.TipoMovimiento.TRANSFERENCIA,
                cantidad,
                motivo,
                anteriorOrigen,
                posteriorOrigen,
                anteriorDestino,
                posteriorDestino
        );
    }

    // =====================================================
    // AJUSTE POR INVENTARIO FÍSICO
    // =====================================================

    @Transactional
    public MovimientoInventario ajustarInventarioFisico(
            Long idUsuario,
            Long idMedicamento,
            Long idSucursal,
            Integer nuevoStock,
            String motivo
    ) {
        Usuario administrador = validarAdministrador(idUsuario);

        Medicamento medicamento = validarMedicamento(idMedicamento);

        Sucursal sucursal = validarSucursal(idSucursal);

        if (nuevoStock == null || nuevoStock < 0) {
            throw new IllegalArgumentException(
                    "El stock físico no puede ser negativo."
            );
        }

        validarMotivo(motivo);

        InventarioFarmacia inventario =
                buscarInventarioActivo(
                        idMedicamento,
                        idSucursal
                );

        int anterior = inventario.getStockActual();

        if (anterior == nuevoStock) {
            throw new IllegalArgumentException(
                    "El stock físico coincide con las existencias actuales."
            );
        }

        long diferencia = Math.abs((long) nuevoStock - anterior);

        if (diferencia > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "La diferencia de inventario supera el límite permitido."
            );
        }

        int cantidadMovimiento = (int) diferencia;

        inventario.setStockActual(nuevoStock);

        inventarioRepository.saveAndFlush(inventario);

        return guardarMovimiento(
                administrador,
                medicamento,
                sucursal,
                null,
                MovimientoInventario.TipoMovimiento.AJUSTE_INVENTARIO_FISICO,
                cantidadMovimiento,
                motivo,
                anterior,
                nuevoStock,
                null,
                null
        );
    }

    // =====================================================
    // VALIDAR ADMINISTRADOR CONTRA POSTGRESQL
    // =====================================================

    private Usuario validarAdministrador(Long idUsuario) {

        if (idUsuario == null || idUsuario <= 0) {
            throw new SecurityException(
                    "Debe iniciar sesión como Administrador."
            );
        }

        Usuario usuario = usuarioRepository
                .findByIdUsuario(idUsuario)
                .orElseThrow(() ->
                        new SecurityException(
                                "El usuario no existe."
                        )
                );

        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new SecurityException(
                    "El usuario se encuentra inactivo."
            );
        }

        if (usuario.getRol() == null
                || !Boolean.TRUE.equals(usuario.getRol().getActivo())
                || !"Administrador".equalsIgnoreCase(
                usuario.getRol().getNombreRol()
        )) {
            throw new SecurityException(
                    "No tiene permisos para modificar el inventario."
            );
        }

        if (usuario.getSucursal() == null
                || !Boolean.TRUE.equals(
                usuario.getSucursal().getEstado()
        )) {
            throw new SecurityException(
                    "El administrador no tiene una sucursal activa."
            );
        }

        return usuario;
    }

    // =====================================================
    // VALIDAR MEDICAMENTO
    // =====================================================

    private Medicamento validarMedicamento(Long idMedicamento) {

        if (idMedicamento == null || idMedicamento <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un medicamento."
            );
        }

        return medicamentoRepository
                .findByIdMedicamentoAndEstadoTrue(idMedicamento)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El medicamento no existe o está inactivo."
                        )
                );
    }

    // =====================================================
    // VALIDAR SUCURSAL
    // =====================================================

    private Sucursal validarSucursal(Long idSucursal) {

        if (idSucursal == null || idSucursal <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una sucursal."
            );
        }

        Sucursal sucursal = sucursalRepository
                .findById(idSucursal)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "La sucursal no existe."
                        )
                );

        if (!sucursal.estaActiva()) {
            throw new IllegalArgumentException(
                    "La sucursal se encuentra inactiva."
            );
        }

        return sucursal;
    }

    // =====================================================
    // VALIDAR CANTIDAD
    // =====================================================

    private void validarCantidad(Integer cantidad) {

        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor a cero."
            );
        }
    }

    // =====================================================
    // VALIDAR MOTIVO
    // =====================================================

    private void validarMotivo(String motivo) {

        if (motivo == null
                || motivo.trim().length() < 10
                || motivo.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "El motivo debe contener entre 10 y 1000 caracteres."
            );
        }
    }

    // =====================================================
    // VALIDAR STOCK SUFICIENTE
    // =====================================================

    private void validarStockSuficiente(
            int stockActual,
            int cantidad
    ) {
        if (cantidad > stockActual) {
            throw new IllegalArgumentException(
                    "Stock insuficiente. El stock actual es "
                            + stockActual + " unidades."
            );
        }
    }

    // =====================================================
    // BUSCAR INVENTARIO ACTIVO
    // =====================================================

    private InventarioFarmacia buscarInventarioActivo(
            Long idMedicamento,
            Long idSucursal
    ) {
        return inventarioRepository
                .findByMedicamentoIdMedicamentoAndSucursalIdSucursalAndEstadoTrue(
                        idMedicamento,
                        idSucursal
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No existe inventario activo para este "
                                        + "medicamento en la sucursal."
                        )
                );
    }

    // =====================================================
    // BUSCAR O CREAR INVENTARIO
    // =====================================================

    private InventarioFarmacia buscarOCrearInventario(
            Medicamento medicamento,
            Sucursal sucursal
    ) {
        return inventarioRepository
                .findByMedicamentoIdMedicamentoAndSucursalIdSucursal(
                        medicamento.getIdMedicamento(),
                        sucursal.getIdSucursal()
                )
                .map(inventario -> {

                    if (!Boolean.TRUE.equals(inventario.getEstado())) {
                        throw new IllegalArgumentException(
                                "El inventario está inactivo. "
                                        + "Debe reactivarse antes de continuar."
                        );
                    }

                    return inventario;
                })
                .orElseGet(() -> {

                    InventarioFarmacia inventario =
                            new InventarioFarmacia();

                    inventario.setMedicamento(medicamento);

                    inventario.setSucursal(sucursal);

                    inventario.setStockActual(0);

                    inventario.setStockMinimo(
                            medicamento.getStockMinimo() != null
                                    ? medicamento.getStockMinimo()
                                    : 0
                    );

                    inventario.setEstado(true);

                    return inventarioRepository.saveAndFlush(
                            inventario
                    );
                });
    }

    // =====================================================
    // GUARDAR MOVIMIENTO Y AUDITORÍA
    // =====================================================

    private MovimientoInventario guardarMovimiento(
            Usuario administrador,
            Medicamento medicamento,
            Sucursal origen,
            Sucursal destino,
            MovimientoInventario.TipoMovimiento tipo,
            Integer cantidad,
            String motivo,
            Integer anteriorOrigen,
            Integer posteriorOrigen,
            Integer anteriorDestino,
            Integer posteriorDestino
    ) {
        MovimientoInventario movimiento =
                new MovimientoInventario(
                        medicamento,
                        origen,
                        destino,
                        tipo,
                        cantidad,
                        motivo.trim(),
                        administrador,
                        anteriorOrigen,
                        posteriorOrigen,
                        anteriorDestino,
                        posteriorDestino
                );

        MovimientoInventario guardado =
                movimientoRepository.saveAndFlush(movimiento);

        String descripcion =
                "Medicamento: " + medicamento.getNombreMedicamento()
                        + ". Tipo: " + tipo
                        + ". Cantidad: " + cantidad
                        + ". Origen: " + origen.getNombreSucursal()
                        + (destino != null
                        ? ". Destino: " + destino.getNombreSucursal()
                        : "")
                        + ". Stock origen: "
                        + anteriorOrigen + " -> " + posteriorOrigen
                        + (destino != null
                        ? ". Stock destino: "
                        + anteriorDestino + " -> " + posteriorDestino
                        : "")
                        + ". Motivo: " + motivo.trim();

        auditoriaService.registrar(
                administrador.getIdUsuario(),
                administrador.getNombreUsuario(),
                administrador.getRol().getNombreRol(),
                administrador.getSucursal().getIdSucursal(),
                administrador.getSucursal().getNombreSucursal(),
                "INVENTARIO_MEDICAMENTOS",
                tipo.name(),
                "MovimientoInventario",
                guardado.getIdMovimiento(),
                descripcion
        );

        return guardado;
    }
}
