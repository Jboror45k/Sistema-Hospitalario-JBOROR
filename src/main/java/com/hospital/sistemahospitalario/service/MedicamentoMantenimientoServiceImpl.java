
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Medicamento;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.MedicamentoRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * =========================================================
 * CU-14 - IMPLEMENTACIÓN: MANTENIMIENTO DE MEDICAMENTOS
 * =========================================================
 *
 * Administra el catálogo general de medicamentos.
 *
 * REGLAS DE NEGOCIO:
 *
 * - Nombre obligatorio, máximo 200 caracteres.
 * - Descripción obligatoria, máximo 500 caracteres.
 * - Precio obligatorio, mayor a cero, precisión (10,2).
 * - Unidad obligatoria, máximo 50 caracteres.
 * - Stock mínimo opcional y no negativo.
 * - Medicamentos controlados identificados.
 * - Estado inicial activo.
 * - Validación de nombres duplicados.
 * - Desactivación lógica.
 *
 * SEGURIDAD:
 *
 * - Valida al Administrador desde PostgreSQL.
 * - Verifica usuario, rol y sucursal activos.
 * - Registra las operaciones en auditoría.
 * - Utiliza transacciones.
 *
 * COMPATIBILIDAD:
 *
 * - No modifica servicios del CU-11.
 * - No elimina recetas médicas.
 * - No elimina despachos históricos.
 * - No modifica existencias de InventarioFarmacia.
 * - No modifica directamente precios históricos.
 *
 * =========================================================
 */
@Service
public class MedicamentoMantenimientoServiceImpl
        implements MedicamentoMantenimientoService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String MODULO_AUDITORIA =
            "CATALOGOS";

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final MedicamentoRepository medicamentoRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public MedicamentoMantenimientoServiceImpl(
            MedicamentoRepository medicamentoRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {

        this.medicamentoRepository = medicamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // LISTADO ADMINISTRATIVO
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Page<Medicamento> listar(
            String busqueda,
            Boolean estado,
            Pageable pageable
    ) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "La paginación es obligatoria."
            );
        }

        String filtro = busqueda == null
                ? ""
                : busqueda.trim().toLowerCase(java.util.Locale.ROOT);

        return medicamentoRepository.buscarCatalogo(
                filtro,
                estado,
                estado != null,
                pageable
        );
    }

    // =====================================================
    // BUSCAR POR IDENTIFICADOR
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Medicamento buscarPorId(
            Long idMedicamento
    ) {

        return obtenerMedicamento(idMedicamento);
    }

    // =====================================================
    // CREAR MEDICAMENTO
    // =====================================================

    @Override
    @Transactional
    public Medicamento crear(
            Medicamento medicamento,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        if (medicamento == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del medicamento."
            );
        }

        validarDatos(medicamento);

        validarNombreDuplicado(
                medicamento.getNombreMedicamento(),
                null
        );

        Medicamento nuevo = new Medicamento();

        copiarDatos(medicamento, nuevo);

        nuevo.setEstado(true);

        Medicamento guardado =
                medicamentoRepository.saveAndFlush(nuevo);

        registrarAuditoria(
                administrador,
                "MEDICAMENTO_CREADO",
                guardado,
                "Se creó el medicamento: "
                        + guardado.getNombreMedicamento()
        );

        return guardado;
    }

    // =====================================================
    // ACTUALIZAR MEDICAMENTO
    // =====================================================

    @Override
    @Transactional
    public Medicamento actualizar(
            Long idMedicamento,
            Medicamento medicamento,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Medicamento existente =
                obtenerMedicamento(idMedicamento);

        if (medicamento == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del medicamento."
            );
        }

        validarDatos(medicamento);

        if (existente.estaActivo()) {

            validarNombreDuplicado(
                    medicamento.getNombreMedicamento(),
                    idMedicamento
            );
        }

        // Conservar los valores anteriores para auditoría.

        String nombreAnterior =
                existente.getNombreMedicamento();

        BigDecimal precioAnterior =
                existente.getPrecio();

        String unidadAnterior =
                existente.getUnidad();

        Boolean controladoAnterior =
                existente.getControlado();

        Integer stockMinimoAnterior =
                existente.getStockMinimo();

        // Actualizar únicamente campos permitidos.

        copiarDatos(medicamento, existente);

        // El estado no se modifica desde este método.

        Medicamento actualizado =
                medicamentoRepository.saveAndFlush(existente);

        registrarAuditoria(
                administrador,
                "MEDICAMENTO_ACTUALIZADO",
                actualizado,
                "Se actualizó el medicamento. "
                        + "Nombre anterior: " + nombreAnterior
                        + ". Nombre nuevo: "
                        + actualizado.getNombreMedicamento()
                        + ". Precio anterior: Q" + precioAnterior
                        + ". Precio nuevo: Q" + actualizado.getPrecio()
                        + ". Unidad anterior: " + unidadAnterior
                        + ". Unidad nueva: " + actualizado.getUnidad()
                        + ". Controlado anterior: " + controladoAnterior
                        + ". Controlado nuevo: " + actualizado.getControlado()
                        + ". Stock mínimo anterior: " + stockMinimoAnterior
                        + ". Stock mínimo nuevo: " + actualizado.getStockMinimo()
        );

        return actualizado;
    }

    // =====================================================
    // DESACTIVAR MEDICAMENTO
    // =====================================================

    @Override
    @Transactional
    public void desactivar(
            Long idMedicamento,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Medicamento medicamento =
                obtenerMedicamento(idMedicamento);

        if (!medicamento.estaActivo()) {
            throw new IllegalStateException(
                    "El medicamento ya se encuentra inactivo."
            );
        }

        medicamento.setEstado(false);

        medicamentoRepository.saveAndFlush(medicamento);

        registrarAuditoria(
                administrador,
                "MEDICAMENTO_DESACTIVADO",
                medicamento,
                "Se desactivó el medicamento: "
                        + medicamento.getNombreMedicamento()
        );
    }

    // =====================================================
    // REACTIVAR MEDICAMENTO
    // =====================================================

    @Override
    @Transactional
    public void activar(
            Long idMedicamento,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Medicamento medicamento =
                obtenerMedicamento(idMedicamento);

        if (medicamento.estaActivo()) {
            throw new IllegalStateException(
                    "El medicamento ya se encuentra activo."
            );
        }

        validarDatos(medicamento);

        validarNombreDuplicado(
                medicamento.getNombreMedicamento(),
                idMedicamento
        );

        medicamento.setEstado(true);

        medicamentoRepository.saveAndFlush(medicamento);

        registrarAuditoria(
                administrador,
                "MEDICAMENTO_REACTIVADO",
                medicamento,
                "Se reactivó el medicamento: "
                        + medicamento.getNombreMedicamento()
        );
    }

    // =====================================================
    // OBTENER MEDICAMENTO
    // =====================================================

    private Medicamento obtenerMedicamento(
            Long idMedicamento
    ) {

        if (idMedicamento == null || idMedicamento <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del medicamento no es válido."
            );
        }

        return medicamentoRepository.findById(idMedicamento)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "El medicamento seleccionado no existe."
                        )
                );
    }

    // =====================================================
    // VALIDAR DATOS DEL MEDICAMENTO
    // =====================================================

    private void validarDatos(
            Medicamento medicamento
    ) {

        String nombre = medicamento.getNombreMedicamento();

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del medicamento es obligatorio."
            );
        }

        nombre = nombre.trim();

        if (nombre.length() > 200) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar los 200 caracteres."
            );
        }

        medicamento.setNombreMedicamento(nombre);

        String descripcion = medicamento.getDescripcion();

        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException(
                    "La descripción del medicamento es obligatoria."
            );
        }

        descripcion = descripcion.trim();

        if (descripcion.length() > 500) {
            throw new IllegalArgumentException(
                    "La descripción no puede superar los 500 caracteres."
            );
        }

        medicamento.setDescripcion(descripcion);

        BigDecimal precio = medicamento.getPrecio();

        if (precio == null
                || precio.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El precio debe ser mayor a 0."
            );
        }

        BigDecimal precioNormalizado;

        try {
            precioNormalizado = precio.setScale(2);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "El precio permite máximo 2 decimales."
            );
        }

        if (precioNormalizado.precision() > 10) {
            throw new IllegalArgumentException(
                    "El precio supera la precisión permitida (10,2)."
            );
        }

        medicamento.setPrecio(precioNormalizado);

        String unidad = medicamento.getUnidad();

        if (unidad == null || unidad.isBlank()) {
            throw new IllegalArgumentException(
                    "La unidad es obligatoria."
            );
        }

        unidad = unidad.trim();

        if (unidad.length() > 50) {
            throw new IllegalArgumentException(
                    "La unidad no puede superar los 50 caracteres."
            );
        }

        medicamento.setUnidad(unidad);

        Integer stockMinimo = medicamento.getStockMinimo();

        if (stockMinimo != null && stockMinimo < 0) {
            throw new IllegalArgumentException(
                    "El stock mínimo no puede ser negativo."
            );
        }

        if (medicamento.getControlado() == null) {
            medicamento.setControlado(false);
        }
    }

    // =====================================================
    // COPIAR CAMPOS PERMITIDOS
    // =====================================================

    private void copiarDatos(
            Medicamento origen,
            Medicamento destino
    ) {

        destino.setNombreMedicamento(
                origen.getNombreMedicamento()
        );

        destino.setDescripcion(
                origen.getDescripcion()
        );

        destino.setPrecio(
                origen.getPrecio()
        );

        destino.setUnidad(
                origen.getUnidad()
        );

        destino.setStockMinimo(
                origen.getStockMinimo()
        );

        destino.setControlado(
                origen.getControlado()
        );
    }

    // =====================================================
    // VALIDAR NOMBRES DUPLICADOS
    // =====================================================

    private void validarNombreDuplicado(
            String nombre,
            Long idMedicamento
    ) {

        boolean duplicado;

        // Se conserva la restricción UNIQUE existente
        // en PostgreSQL, incluso para registros inactivos.

        if (idMedicamento == null) {

            duplicado = medicamentoRepository
                    .existsByNombreMedicamentoIgnoreCase(nombre);

        } else {

            duplicado = medicamentoRepository
                    .findByNombreMedicamentoIgnoreCase(nombre)
                    .filter(m ->
                            !m.getIdMedicamento().equals(idMedicamento)
                    )
                    .isPresent();
        }

        if (duplicado) {
            throw new IllegalStateException(
                    "Ya existe un registro con el nombre "
                            + nombre
                            + " en este catálogo."
            );
        }
    }

    // =====================================================
    // VALIDAR ADMINISTRADOR DESDE POSTGRESQL
    // =====================================================

    private Usuario validarAdministrador(
            Long idAdministrador
    ) {

        if (idAdministrador == null || idAdministrador <= 0) {
            throw new IllegalStateException(
                    "No existe una sesión administrativa válida."
            );
        }

        Usuario administrador =
                usuarioRepository.findById(idAdministrador)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "El administrador no existe."
                                )
                        );

        if (!Boolean.TRUE.equals(administrador.getEstado())) {
            throw new IllegalStateException(
                    "El administrador está inactivo."
            );
        }

        if (administrador.getRol() == null
                || administrador.getRol().getNombreRol() == null
                || !ROL_ADMINISTRADOR.equalsIgnoreCase(
                administrador.getRol().getNombreRol()
        )) {

            throw new IllegalStateException(
                    "No tiene permisos para mantener medicamentos."
            );
        }

        if (administrador.getSucursal() == null
                || administrador.getSucursal().getIdSucursal() == null
                || !Boolean.TRUE.equals(
                administrador.getSucursal().getEstado()
        )) {

            throw new IllegalStateException(
                    "El administrador no tiene una sucursal activa asignada."
            );
        }

        return administrador;
    }

    // =====================================================
    // REGISTRAR AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario administrador,
            String accion,
            Medicamento medicamento,
            String descripcion
    ) {

        auditoriaService.registrar(
                administrador.getIdUsuario(),
                administrador.getNombreUsuario(),
                administrador.getRol().getNombreRol(),
                administrador.getSucursal().getIdSucursal(),
                administrador.getSucursal().getNombreSucursal(),
                MODULO_AUDITORIA,
                accion,
                "MEDICAMENTO",
                medicamento.getIdMedicamento(),
                descripcion
        );
    }
}
