
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.SucursalRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Sucursal
 * =========================================================
 * Contiene la lógica relacionada con las sucursales
 * del Sistema Hospitalario.
 *
 * Se utiliza en:
 * - CU-01: Administración de usuarios.
 * - CU-03: Agendamiento de citas.
 *
 * =========================================================
 * CU-14 - MANTENIMIENTO DE CATÁLOGOS
 * =========================================================
 *
 * Se agregan operaciones administrativas para:
 *
 * - Consultar sucursales con filtros y paginación.
 * - Crear nuevas sucursales.
 * - Actualizar sus datos.
 * - Mantener bloqueada la desactivación por seguridad.
 * - Reactivar sucursales.
 * - Registrar auditoría.
 *
 * Las operaciones administrativas verifican al usuario
 * Administrador directamente contra PostgreSQL.
 *
 * Se mantienen los métodos originales.
 *
 * =========================================================
 */
@Service
public class SucursalServiceImpl
        implements SucursalService {

    // =====================================================
    // CU-14 - CONSTANTES
    // =====================================================

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String MODULO_AUDITORIA =
            "CATALOGOS";

    // =====================================================
    // REPOSITORIOS Y SERVICIOS
    // =====================================================

    private final SucursalRepository sucursalRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    /**
     * Spring Boot inyecta automáticamente el repositorio.
     *
     * CU-14 también necesita validar administradores
     * y registrar auditoría.
     */
    public SucursalServiceImpl(
            SucursalRepository sucursalRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {
        this.sucursalRepository = sucursalRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // MÉTODOS ORIGINALES - CU-01 / CU-03
    // =====================================================

    /**
     * Obtiene todas las sucursales registradas,
     * incluyendo activas e inactivas.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Sucursal> listarTodas() {
        return sucursalRepository.findAll();
    }

    /**
     * Obtiene únicamente las sucursales activas,
     * ordenadas alfabéticamente.
     *
     * Se utilizará en el paso 1 del wizard
     * para agendar citas.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Sucursal> listarActivas() {

        return sucursalRepository
                .findByEstadoTrueOrderByNombreSucursalAsc();
    }

    /**
     * Busca una sucursal por su identificador.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Sucursal> buscarPorId(
            Long idSucursal
    ) {
        return sucursalRepository.findById(idSucursal);
    }

    /**
     * Guarda una sucursal nueva o actualiza
     * una sucursal existente.
     *
     * Se conserva para los casos de uso anteriores.
     */
    @Override
    @Transactional
    public Sucursal guardar(
            Sucursal sucursal
    ) {
        return sucursalRepository.save(sucursal);
    }

    // =====================================================
    // CU-14 - LISTADO ADMINISTRATIVO
    // =====================================================

    /**
     * Busca sucursales por nombre y estado.
     *
     * Si no se proporciona nombre, se utiliza
     * una cadena vacía para mostrar todas.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<Sucursal> buscarParaMantenimiento(
            String nombre,
            Boolean estado,
            Pageable pageable
    ) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "La paginación es obligatoria."
            );
        }

        String nombreFiltro =
                nombre == null ? "" : nombre.trim();

        return sucursalRepository.buscarParaMantenimiento(
                nombreFiltro,
                estado,
                pageable
        );
    }

    // =====================================================
    // CU-14 - CREAR SUCURSAL
    // =====================================================

    @Override
    @Transactional
    public Sucursal crearParaMantenimiento(
            String nombre,
            String direccion,
            String telefono,
            String descripcion,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Sucursal sucursal = new Sucursal();

        sucursal.setNombreSucursal(nombre);
        sucursal.setDireccion(direccion);
        sucursal.setTelefono(telefono);
        sucursal.setDescripcion(descripcion);
        sucursal.setEstado(true);

        // Validar y normalizar los datos.
        sucursal.validarParaMantenimiento();

        // Evitar nombres duplicados.
        if (sucursalRepository
                .existsByNombreSucursalIgnoreCase(
                        sucursal.getNombreSucursal()
                )) {

            throw new IllegalStateException(
                    "Ya existe una sucursal con ese nombre."
            );
        }

        Sucursal guardada =
                sucursalRepository.saveAndFlush(sucursal);

        registrarAuditoria(
                administrador,
                "SUCURSAL_CREADA",
                guardada,
                "Se creó la sucursal: "
                        + guardada.getNombreSucursal()
        );

        return guardada;
    }

    // =====================================================
    // CU-14 - ACTUALIZAR SUCURSAL
    // =====================================================

    @Override
    @Transactional
    public Sucursal actualizarParaMantenimiento(
            Long idSucursal,
            String nombre,
            String direccion,
            String telefono,
            String descripcion,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Sucursal sucursal =
                obtenerSucursal(idSucursal);

        // Guardar los valores anteriores para auditoría.
        String nombreAnterior =
                sucursal.getNombreSucursal();

        String direccionAnterior =
                sucursal.getDireccion();

        String telefonoAnterior =
                sucursal.getTelefono();

        String descripcionAnterior =
                sucursal.getDescripcion();

        sucursal.setNombreSucursal(nombre);
        sucursal.setDireccion(direccion);
        sucursal.setTelefono(telefono);
        sucursal.setDescripcion(descripcion);

        sucursal.validarParaMantenimiento();

        if (sucursalRepository
                .existsByNombreSucursalIgnoreCaseAndIdSucursalNot(
                        sucursal.getNombreSucursal(),
                        idSucursal
                )) {

            throw new IllegalStateException(
                    "Otra sucursal ya utiliza ese nombre."
            );
        }

        Sucursal actualizada =
                sucursalRepository.saveAndFlush(sucursal);

        registrarAuditoria(
                administrador,
                "SUCURSAL_ACTUALIZADA",
                actualizada,
                "Se actualizó la sucursal ID "
                        + actualizada.getIdSucursal()
                        + ". Nombre anterior: " + nombreAnterior
                        + ". Nombre nuevo: "
                        + actualizada.getNombreSucursal()
                        + ". Dirección anterior: "
                        + direccionAnterior
                        + ". Dirección nueva: "
                        + actualizada.getDireccion()
                        + ". Teléfono anterior: "
                        + telefonoAnterior
                        + ". Teléfono nuevo: "
                        + actualizada.getTelefono()
                        + ". Descripción anterior: "
                        + descripcionAnterior
                        + ". Descripción nueva: "
                        + actualizada.getDescripcion()
        );

        return actualizada;
    }

    // =====================================================
    // CU-14 - DESACTIVAR SUCURSAL
    // =====================================================

    /**
     * La desactivación de sucursales permanece bloqueada
     * para evitar afectar citas, usuarios, médicos,
     * farmacia y demás operaciones hospitalarias.
     *
     * No se elimina ni modifica ninguna sucursal.
     *
     * Este bloqueo corresponde al mantenimiento CU-14.
     */
    @Override
    @Transactional
    public void desactivarParaMantenimiento(
            Long idSucursal,
            Long idAdministrador
    ) {

        throw new IllegalStateException(
                "La desactivación de sucursales está bloqueada por seguridad operativa."
        );
    }

    // =====================================================
    // CU-14 - REACTIVAR SUCURSAL
    // =====================================================

    @Override
    @Transactional
    public void reactivarParaMantenimiento(
            Long idSucursal,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Sucursal sucursal =
                obtenerSucursal(idSucursal);

        if (sucursal.estaActiva()) {
            throw new IllegalStateException(
                    "La sucursal ya se encuentra activa."
            );
        }

        sucursal.validarParaMantenimiento();

        sucursal.activar();

        sucursalRepository.saveAndFlush(sucursal);

        registrarAuditoria(
                administrador,
                "SUCURSAL_REACTIVADA",
                sucursal,
                "Se reactivó la sucursal: "
                        + sucursal.getNombreSucursal()
        );
    }

    // =====================================================
    // CU-14 - CONSULTAR SUCURSAL
    // =====================================================

    private Sucursal obtenerSucursal(
            Long idSucursal
    ) {

        if (idSucursal == null || idSucursal <= 0) {
            throw new IllegalArgumentException(
                    "El identificador de la sucursal no es válido."
            );
        }

        return sucursalRepository.findById(idSucursal)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "La sucursal seleccionada no existe."
                        )
                );
    }

    // =====================================================
    // CU-14 - VALIDAR ADMINISTRADOR DESDE POSTGRESQL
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

        if (!Boolean.TRUE.equals(
                administrador.getEstado()
        )) {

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
                    "No tiene permisos para mantener sucursales."
            );
        }

        if (administrador.getSucursal() == null
                || administrador.getSucursal().getIdSucursal() == null
                || !Boolean.TRUE.equals(
                administrador.getSucursal().getEstado()
        )) {

            throw new IllegalStateException(
                    "El administrador no tiene "
                            + "una sucursal activa asignada."
            );
        }

        return administrador;
    }

    // =====================================================
    // CU-14 - REGISTRAR AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario administrador,
            String accion,
            Sucursal sucursal,
            String descripcion
    ) {

        /*
         * Evitar exceder la longitud admitida
         * por la descripción de la bitácora.
         */
        String descripcionSegura =
                descripcion == null
                        ? ""
                        : descripcion.length() > 1000
                        ? descripcion.substring(0, 1000)
                        : descripcion;

        auditoriaService.registrar(
                administrador.getIdUsuario(),
                administrador.getNombreUsuario(),
                administrador.getRol().getNombreRol(),
                administrador.getSucursal().getIdSucursal(),
                administrador.getSucursal().getNombreSucursal(),
                MODULO_AUDITORIA,
                accion,
                "SUCURSAL",
                sucursal.getIdSucursal(),
                descripcionSegura
        );
    }
}
