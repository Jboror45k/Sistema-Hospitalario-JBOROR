package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.EstadoCitaCatalogo;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.EstadoCitaCatalogoRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CU-14 - IMPLEMENTACIÓN: CATÁLOGO DE ESTADOS DE CITA
 * =========================================================
 *
 * Permite mantener la información administrativa
 * de los estados de cita del Sistema Hospitalario.
 *
 * SEGURIDAD:
 *
 * - Valida al Administrador desde PostgreSQL.
 * - Verifica que el usuario y su sucursal estén activos.
 * - Evita códigos y nombres duplicados.
 * - Protege los códigos internos del enum.
 * - Registra los cambios en auditoría.
 *
 * COMPATIBILIDAD:
 *
 * - No modifica la entidad Cita.java.
 * - No altera las transiciones de los CU anteriores.
 * - No elimina estados utilizados por el sistema.
 *
 * =========================================================
 */
@Service
public class EstadoCitaCatalogoServiceImpl
        implements EstadoCitaCatalogoService {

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

    private final EstadoCitaCatalogoRepository estadoRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public EstadoCitaCatalogoServiceImpl(
            EstadoCitaCatalogoRepository estadoRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {
        this.estadoRepository = estadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // LISTAR TODOS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<EstadoCitaCatalogo> listarTodos() {

        return estadoRepository.findAllByOrderByNombreAsc();
    }

    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<EstadoCitaCatalogo> buscarPorId(
            Long idEstadoCita
    ) {

        if (idEstadoCita == null || idEstadoCita <= 0) {
            return Optional.empty();
        }

        return estadoRepository.findById(idEstadoCita);
    }

    // =====================================================
    // BUSCAR POR CÓDIGO
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<EstadoCitaCatalogo> buscarPorCodigo(
            Cita.EstadoCita codigo
    ) {

        if (codigo == null) {
            return Optional.empty();
        }

        return estadoRepository.findByCodigo(codigo);
    }

    // =====================================================
    // INICIALIZAR LOS 12 ESTADOS
    // =====================================================
    //
    // Solo se insertan los códigos faltantes.
    //
    // No se sobrescriben las descripciones editadas.
    // No se modifican los estados de citas existentes.
    //
    // =====================================================

    @Override
    @Transactional
    public void inicializarEstados() {

        Arrays.stream(Cita.EstadoCita.values())
                .forEach(codigo -> {

                    if (estadoRepository.existsByCodigo(codigo)) {
                        return;
                    }

                    EstadoCitaCatalogo estado =
                            new EstadoCitaCatalogo();

                    estado.setCodigo(codigo);

                    estado.setNombre(
                            generarNombreVisible(codigo)
                    );

                    estado.setDescripcion(
                            generarDescripcion(codigo)
                    );

                    estadoRepository.save(estado);
                });
    }

    // =====================================================
    // ACTUALIZAR INFORMACIÓN ADMINISTRATIVA
    // =====================================================

    @Override
    @Transactional
    public EstadoCitaCatalogo actualizarParaMantenimiento(
            Long idEstadoCita,
            String nombre,
            String descripcion,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        if (idEstadoCita == null || idEstadoCita <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del estado no es válido."
            );
        }

        EstadoCitaCatalogo estado =
                estadoRepository.findById(idEstadoCita)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "El estado de cita no existe."
                                )
                        );

        String nombreLimpio = limpiarObligatorio(
                nombre,
                "El nombre del estado es obligatorio."
        );

        if (nombreLimpio.length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar 100 caracteres."
            );
        }

        String descripcionLimpia =
                descripcion == null
                        ? null
                        : descripcion.trim();

        if (descripcionLimpia != null
                && descripcionLimpia.length() > 500) {

            throw new IllegalArgumentException(
                    "La descripción no puede superar 500 caracteres."
            );
        }

        if (estadoRepository
                .existsByNombreIgnoreCaseAndIdEstadoCitaNot(
                        nombreLimpio,
                        idEstadoCita
                )) {

            throw new IllegalStateException(
                    "Otro estado de cita ya utiliza ese nombre."
            );
        }

        String nombreAnterior = estado.getNombre();
        String descripcionAnterior = estado.getDescripcion();

        estado.setNombre(nombreLimpio);
        estado.setDescripcion(descripcionLimpia);

        EstadoCitaCatalogo actualizado =
                estadoRepository.saveAndFlush(estado);

        registrarAuditoria(
                administrador,
                actualizado,
                "ESTADO_CITA_ACTUALIZADO",
                "Se actualizó el estado "
                        + actualizado.getCodigo()
                        + ". Nombre anterior: " + nombreAnterior
                        + ". Nombre nuevo: " + nombreLimpio
                        + ". Descripción anterior: " + descripcionAnterior
                        + ". Descripción nueva: " + descripcionLimpia
        );

        return actualizado;
    }

    // =====================================================
    // GENERAR NOMBRE VISIBLE
    // =====================================================

    private String generarNombreVisible(
            Cita.EstadoCita codigo
    ) {

        return switch (codigo) {

            case PENDIENTE_PAGO -> "Pendiente de pago";
            case PAGADA -> "Pagada";
            case PACIENTE_PRESENTE -> "Paciente presente";
            case SIGNOS_VITALES -> "Signos vitales";
            case ESPERA_CONSULTA -> "Espera de consulta";
            case CONSULTA_MEDICA -> "Consulta médica";
            case EVALUADA_PENDIENTE_CIERRE ->
                    "Evaluada pendiente de cierre";
            case ATENCION_FINALIZADA -> "Atención finalizada";
            case NO_ASISTIO -> "No asistió";
            case CANCELADA -> "Cancelada";
            case EXPIRADA -> "Expirada";
            case ATENDIDA -> "Atendida";
        };
    }

    // =====================================================
    // GENERAR DESCRIPCIÓN INICIAL
    // =====================================================

    private String generarDescripcion(
            Cita.EstadoCita codigo
    ) {

        return switch (codigo) {

            case PENDIENTE_PAGO ->
                    "La cita está pendiente de pago.";

            case PAGADA ->
                    "El pago de la cita fue confirmado.";

            case PACIENTE_PRESENTE ->
                    "El paciente llegó a recepción.";

            case SIGNOS_VITALES ->
                    "El paciente está en toma de signos vitales.";

            case ESPERA_CONSULTA ->
                    "El paciente espera la consulta médica.";

            case CONSULTA_MEDICA ->
                    "El médico inició la consulta.";

            case EVALUADA_PENDIENTE_CIERRE ->
                    "La evaluación terminó y está pendiente de cierre.";

            case ATENCION_FINALIZADA ->
                    "La atención médica fue finalizada.";

            case NO_ASISTIO ->
                    "El paciente no asistió al llamado.";

            case CANCELADA ->
                    "La cita fue cancelada.";

            case EXPIRADA ->
                    "El plazo para realizar el pago venció.";

            case ATENDIDA ->
                    "Estado anterior conservado por compatibilidad.";
        };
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
                    "No tiene permisos para administrar estados de cita."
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
    // LIMPIAR CAMPOS OBLIGATORIOS
    // =====================================================

    private String limpiarObligatorio(
            String valor,
            String mensaje
    ) {

        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }

        return valor.trim();
    }

    // =====================================================
    // REGISTRAR AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario administrador,
            EstadoCitaCatalogo estado,
            String accion,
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
                "ESTADO_CITA",
                estado.getIdEstadoCita(),
                descripcion

        );
    }
}