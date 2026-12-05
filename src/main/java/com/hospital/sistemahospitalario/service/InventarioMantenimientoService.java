
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.InventarioFarmacia;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.InventarioFarmaciaRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * =========================================================
 * SERVICE: InventarioMantenimientoService
 * =========================================================
 *
 * CU-14 - MANTENIMIENTO DE INVENTARIO
 *
 * Funcionalidades:
 * - Listar inventarios con filtros y paginación.
 * - Consultar inventario por ID.
 * - Consultar alertas de stock mínimo.
 * - Configurar stock mínimo por sucursal.
 * - Activar y desactivar inventarios.
 * - Registrar auditoría de modificaciones.
 *
 * Seguridad:
 * - Valida al Administrador contra PostgreSQL.
 * - Verifica usuario, rol y sucursal activos.
 *
 * Integridad:
 * - No modifica directamente el stock actual.
 * - No elimina físicamente registros.
 * - Conserva los inventarios utilizados por CU-11.
 *
 * =========================================================
 */
@Service
public class InventarioMantenimientoService {

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final InventarioFarmaciaRepository inventarioRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public InventarioMantenimientoService(
            InventarioFarmaciaRepository inventarioRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {
        this.inventarioRepository = inventarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // LISTAR INVENTARIOS
    // =====================================================

    @Transactional(readOnly = true)
    public Page<InventarioFarmacia> listar(
            Long idSucursal,
            String busqueda,
            Boolean estado,
            Pageable pageable
    ) {

        String texto = busqueda == null
                ? ""
                : busqueda.trim().toLowerCase(Locale.ROOT);

        return inventarioRepository.buscarParaMantenimiento(
                idSucursal,
                texto,
                estado,
                estado != null,
                pageable
        );
    }

    // =====================================================
    // CONSULTAR INVENTARIO POR ID
    // =====================================================

    @Transactional(readOnly = true)
    public InventarioFarmacia buscarPorId(Long idInventario) {

        if (idInventario == null || idInventario <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un inventario válido."
            );
        }

        return inventarioRepository.findById(idInventario)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El registro de inventario no existe."
                        )
                );
    }

    // =====================================================
    // CONSULTAR ALERTAS DE STOCK MÍNIMO
    // =====================================================

    @Transactional(readOnly = true)
    public List<InventarioFarmacia> consultarStockBajo(
            Long idSucursal
    ) {
        return inventarioRepository.buscarStockBajo(idSucursal);
    }

    // =====================================================
    // ACTUALIZAR STOCK MÍNIMO
    // =====================================================

    @Transactional
    public void actualizarStockMinimo(
            Long idInventario,
            Integer nuevoMinimo,
            Long idAdministrador
    ) {

        Usuario administrador = validarAdministrador(idAdministrador);

        if (nuevoMinimo == null || nuevoMinimo < 0) {
            throw new IllegalArgumentException(
                    "El stock mínimo debe ser cero o mayor."
            );
        }

        InventarioFarmacia inventario = buscarPorId(idInventario);

        validarRegistroParaMantenimiento(inventario);

        int anterior = inventario.getStockMinimo();

        if (anterior == nuevoMinimo) {
            return;
        }

        inventario.setStockMinimo(nuevoMinimo);
        inventarioRepository.saveAndFlush(inventario);

        registrarAuditoria(
                administrador,
                inventario,
                "ACTUALIZAR_STOCK_MINIMO",
                "Stock mínimo actualizado de "
                        + anterior + " a " + nuevoMinimo + "."
        );
    }

    // =====================================================
    // DESACTIVAR INVENTARIO
    // =====================================================

    @Transactional
    public void desactivar(
            Long idInventario,
            Long idAdministrador
    ) {

        Usuario administrador = validarAdministrador(idAdministrador);

        InventarioFarmacia inventario = buscarPorId(idInventario);

        if (!Boolean.TRUE.equals(inventario.getEstado())) {
            throw new IllegalStateException(
                    "El inventario ya está inactivo."
            );
        }

        // Evitar desactivar inventarios con existencias.
        if (inventario.getStockActual() > 0) {
            throw new IllegalStateException(
                    "No puede desactivar el inventario porque "
                            + "todavía tiene existencias. Stock actual: "
                            + inventario.getStockActual()
            );
        }

        inventario.setEstado(false);
        inventarioRepository.saveAndFlush(inventario);

        registrarAuditoria(
                administrador,
                inventario,
                "DESACTIVAR_INVENTARIO",
                "Inventario desactivado con stock cero."
        );
    }

    // =====================================================
    // REACTIVAR INVENTARIO
    // =====================================================

    @Transactional
    public void activar(
            Long idInventario,
            Long idAdministrador
    ) {

        Usuario administrador = validarAdministrador(idAdministrador);

        InventarioFarmacia inventario = buscarPorId(idInventario);

        if (Boolean.TRUE.equals(inventario.getEstado())) {
            throw new IllegalStateException(
                    "El inventario ya está activo."
            );
        }

        validarRegistroParaMantenimiento(inventario);

        inventario.setEstado(true);
        inventarioRepository.saveAndFlush(inventario);

        registrarAuditoria(
                administrador,
                inventario,
                "ACTIVAR_INVENTARIO",
                "Inventario reactivado correctamente."
        );
    }

    // =====================================================
    // VALIDAR ADMINISTRADOR CONTRA POSTGRESQL
    // =====================================================

    private Usuario validarAdministrador(Long idAdministrador) {

        if (idAdministrador == null || idAdministrador <= 0) {
            throw new SecurityException(
                    "Debe iniciar sesión como Administrador."
            );
        }

        Usuario usuario = usuarioRepository
                .findByIdUsuario(idAdministrador)
                .orElseThrow(() ->
                        new SecurityException(
                                "El administrador no existe."
                        )
                );

        if (!Boolean.TRUE.equals(usuario.getEstado())) {
            throw new SecurityException(
                    "La cuenta administrativa está inactiva."
            );
        }

        if (usuario.getRol() == null
                || !Boolean.TRUE.equals(usuario.getRol().getActivo())
                || !"Administrador".equalsIgnoreCase(
                usuario.getRol().getNombreRol()
        )) {
            throw new SecurityException(
                    "No tiene permisos para administrar inventarios."
            );
        }

        if (usuario.getSucursal() == null
                || !usuario.getSucursal().estaActiva()) {
            throw new SecurityException(
                    "El administrador no tiene una sucursal activa."
            );
        }

        return usuario;
    }

    // =====================================================
    // VALIDAR RELACIONES DEL INVENTARIO
    // =====================================================

    private void validarRegistroParaMantenimiento(
            InventarioFarmacia inventario
    ) {

        if (inventario.getMedicamento() == null
                || !inventario.getMedicamento().estaActivo()) {
            throw new IllegalStateException(
                    "El medicamento está inactivo o no existe."
            );
        }

        if (inventario.getSucursal() == null
                || !inventario.getSucursal().estaActiva()) {
            throw new IllegalStateException(
                    "La sucursal está inactiva o no existe."
            );
        }
    }

    // =====================================================
    // REGISTRAR AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario administrador,
            InventarioFarmacia inventario,
            String accion,
            String descripcion
    ) {

        String detalle =
                "Medicamento: "
                        + inventario.getMedicamento().getNombreMedicamento()
                        + ". Sucursal afectada: "
                        + inventario.getSucursal().getNombreSucursal()
                        + ". " + descripcion;

        auditoriaService.registrar(
                administrador.getIdUsuario(),
                administrador.getNombreUsuario(),
                administrador.getRol().getNombreRol(),
                administrador.getSucursal().getIdSucursal(),
                administrador.getSucursal().getNombreSucursal(),
                "INVENTARIO_MEDICAMENTOS",
                accion,
                "InventarioFarmacia",
                inventario.getIdInventarioFarmacia(),
                detalle
        );
    }
}
