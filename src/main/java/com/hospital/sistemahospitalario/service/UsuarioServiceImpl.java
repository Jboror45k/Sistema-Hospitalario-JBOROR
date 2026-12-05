package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.RegistroExternoDTO;
import com.hospital.sistemahospitalario.model.Especialidad;
import com.hospital.sistemahospitalario.model.Rol;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.repository.EspecialidadRepository;
import com.hospital.sistemahospitalario.repository.RolRepository;
import com.hospital.sistemahospitalario.repository.SucursalRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.hospital.sistemahospitalario.model.SucursalEspecialidad;
import com.hospital.sistemahospitalario.repository.SucursalEspecialidadRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Usuario
 * =========================================================
 * Contiene la lógica para administrar los usuarios del
 * Sistema Hospitalario.
 *
 * Incluye:
 * - CU-01: Mantenimiento de usuarios internos.
 * - CU-02: Registro de usuarios externos.
 * - CU-03: Agendamiento de citas.
 * =========================================================
 */
@Service
public class UsuarioServiceImpl implements UsuarioService {

    private static final String ROL_MEDICO =
            "Médico";

    private static final String ROL_PACIENTE =
            "Paciente";

    /**
     * RN-CU01-01:
     * El criterio de búsqueda no puede superar 25 caracteres.
     */
    private static final int LONGITUD_MAXIMA_BUSQUEDA = 25;

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final SucursalRepository sucursalRepository;
    private final EspecialidadRepository especialidadRepository;
    private final SucursalEspecialidadRepository sucursalEspecialidadRepository;
    private final PasswordEncoder passwordEncoder;

    // AUDITORÍA
    private final AuditoriaService auditoriaService;

    /**
     * Spring Boot inyecta automáticamente los repositorios
     * y el codificador BCrypt.
     */
    public UsuarioServiceImpl(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            SucursalRepository sucursalRepository,
            EspecialidadRepository especialidadRepository,
            SucursalEspecialidadRepository sucursalEspecialidadRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService
    ) {
        this.usuarioRepository =
                usuarioRepository;

        this.rolRepository =
                rolRepository;

        this.sucursalRepository =
                sucursalRepository;

        this.especialidadRepository =
                especialidadRepository;

        this.passwordEncoder =
                passwordEncoder;

        this.auditoriaService =
                auditoriaService;

        this.sucursalEspecialidadRepository =
                sucursalEspecialidadRepository;
    }

    /**
     * Obtiene todos los usuarios con paginación.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<Usuario> listarUsuarios(
            Pageable pageable
    ) {
        return usuarioRepository.findAll(pageable);
    }

    /**
     * Busca usuarios por nombre, usuario,
     * correo electrónico o DPI.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<Usuario> buscarUsuarios(
            String busqueda,
            Pageable pageable
    ) {

        if (busqueda == null
                || busqueda.trim().isEmpty()) {

            return usuarioRepository.findAll(
                    pageable
            );
        }

        return usuarioRepository.buscarUsuarios(
                busqueda.trim(),
                pageable
        );
    }

    /**
     * =====================================================
     * CU-01 - RN-CU01-01
     * BÚSQUEDA DE USUARIOS POR CAMPO
     * =====================================================
     *
     * Permite filtrar por:
     *
     * - ID.
     * - Nombre.
     * - Usuario.
     * - Correo electrónico.
     * - DPI.
     * - NIT.
     * - Rol.
     * - Sucursal.
     *
     * La validación se realiza también en servidor para no
     * confiar únicamente en el maxlength del HTML.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<Usuario> buscarUsuarios(
            String campo,
            String busqueda,
            Pageable pageable
    ) {

        String criterio =
                busqueda == null
                        ? ""
                        : busqueda.trim();

        /*
         * FA02:
         * Si no existe criterio, se muestran todos
         * los usuarios nuevamente.
         */
        if (criterio.isEmpty()) {

            return listarUsuarios(
                    pageable
            );
        }

        /*
         * RN-CU01-01:
         * Máximo 25 caracteres.
         */
        if (criterio.length()
                > LONGITUD_MAXIMA_BUSQUEDA) {

            throw new IllegalArgumentException(
                    "El campo de búsqueda no puede "
                            + "exceder los 25 caracteres."
            );
        }

        String campoNormalizado =
                campo == null
                        ? ""
                        : campo.trim().toLowerCase();

        return switch (campoNormalizado) {

            case "id" ->
                    buscarPorIdPaginado(
                            criterio,
                            pageable
                    );

            case "nombre" ->
                    usuarioRepository
                            .buscarPorNombre(
                                    criterio,
                                    pageable
                            );

            case "usuario" ->
                    usuarioRepository
                            .buscarPorNombreUsuario(
                                    criterio,
                                    pageable
                            );

            case "correo" ->
                    usuarioRepository
                            .buscarPorCorreoElectronico(
                                    criterio,
                                    pageable
                            );

            case "dpi" ->
                    usuarioRepository
                            .buscarPorDpi(
                                    criterio,
                                    pageable
                            );

            case "nit" ->
                    usuarioRepository
                            .buscarPorNit(
                                    criterio,
                                    pageable
                            );

            case "rol" ->
                    usuarioRepository
                            .buscarPorRol(
                                    criterio,
                                    pageable
                            );

            case "sucursal" ->
                    usuarioRepository
                            .buscarPorSucursal(
                                    criterio,
                                    pageable
                            );

            default ->
                    throw new IllegalArgumentException(
                            "El campo de filtro seleccionado "
                                    + "no es válido."
                    );
        };
    }

    /**
     * Convierte el criterio del filtro ID en Long.
     *
     * Si el texto no es un número válido, devuelve una
     * página vacía en lugar de provocar un error del sistema.
     */
    private Page<Usuario> buscarPorIdPaginado(
            String criterio,
            Pageable pageable
    ) {

        try {

            Long idUsuario =
                    Long.valueOf(
                            criterio
                    );

            if (idUsuario <= 0) {

                return Page.empty(
                        pageable
                );
            }

            return usuarioRepository
                    .buscarPorIdUsuario(
                            idUsuario,
                            pageable
                    );

        } catch (NumberFormatException ex) {

            return Page.empty(
                    pageable
            );
        }
    }


    /**
     * Busca un usuario por su identificador.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorId(
            Long idUsuario
    ) {

        if (idUsuario == null) {
            return Optional.empty();
        }

        return usuarioRepository.findById(
                idUsuario
        );
    }

    /**
     * Obtiene los médicos activos que pertenecen a una
     * sucursal y especialidad determinadas.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Usuario>
    listarMedicosPorSucursalYEspecialidad(
            Long idSucursal,
            Long idEspecialidad
    ) {

        if (idSucursal == null
                || idEspecialidad == null) {

            return List.of();
        }

        return usuarioRepository
                .buscarMedicosPorSucursalYEspecialidad(
                        idSucursal,
                        idEspecialidad,
                        ROL_MEDICO
                );
    }

    /**
     * =====================================================
     * GUARDAR USUARIO INTERNO
     * =====================================================
     * Registra un usuario nuevo o actualiza uno existente.
     *
     * Esta implementación:
     *
     * - Cifra las contraseñas nuevas con BCrypt.
     * - Conserva el hash actual cuando no se cambia.
     * - Evita cifrar nuevamente una contraseña ya cifrada.
     * - Valida usuario, correo y DPI duplicados.
     * - Exige especialidad para usuarios con rol Médico.
     * - Elimina la especialidad para roles no médicos.
     * - Conserva el estado durante la edición.
     */
    @Override
    @Transactional
    public Usuario guardar(
            Usuario datosFormulario
    ) {

        if (datosFormulario == null) {

            throw new IllegalArgumentException(
                    "Los datos del usuario son obligatorios."
            );
        }

        boolean esNuevo =
                datosFormulario.getIdUsuario() == null;

        Usuario usuarioGuardado;

        if (esNuevo) {

            usuarioGuardado =
                    new Usuario();

            usuarioGuardado.setEstado(true);

        } else {

            usuarioGuardado =
                    usuarioRepository
                            .findById(
                                    datosFormulario
                                            .getIdUsuario()
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "El usuario que intenta editar "
                                                    + "no existe."
                                    )
                            );
        }

        String nombreCompleto =
                limpiarCampoObligatorio(
                        datosFormulario
                                .getNombreCompleto(),
                        "El nombre completo es obligatorio."
                );

        String nombreUsuario =
                limpiarCampoObligatorio(
                        datosFormulario
                                .getNombreUsuario(),
                        "El nombre de usuario es obligatorio."
                );

        String correoElectronico =
                limpiarCampoObligatorio(
                        datosFormulario
                                .getCorreoElectronico(),
                        "El correo electrónico es obligatorio."
                ).toLowerCase();

        String dpi =
                limpiarCampoOpcional(
                        datosFormulario.getDpi()
                );

        String telefono =
                limpiarCampoOpcional(
                        datosFormulario.getTelefono()
                );

        String nit =
                limpiarCampoOpcional(
                        datosFormulario.getNit()
                );

        String numeroSeguro =
                limpiarCampoOpcional(
                        datosFormulario
                                .getNumeroSeguro()
                );

        Rol rolSeleccionado =
                buscarRolSeleccionado(
                        datosFormulario
                );

        Sucursal sucursalSeleccionada =
                buscarSucursalSeleccionada(
                        datosFormulario
                );

        Especialidad especialidadSeleccionada =
                buscarEspecialidadSeleccionada(
                        datosFormulario
                );

        boolean esMedico =
                rolSeleccionado.getNombreRol() != null
                        && rolSeleccionado
                        .getNombreRol()
                        .trim()
                        .equalsIgnoreCase(
                                ROL_MEDICO
                        );

        if (esMedico
                && especialidadSeleccionada == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una especialidad "
                            + "para el usuario con rol Médico."
            );
        }

        if (!esMedico) {
            especialidadSeleccionada = null;
        }

        validarNombreUsuarioDuplicado(
                usuarioGuardado,
                nombreUsuario,
                esNuevo
        );

        validarCorreoDuplicado(
                usuarioGuardado,
                correoElectronico,
                esNuevo
        );

        validarDpiDuplicado(
                usuarioGuardado,
                dpi,
                esNuevo
        );

        usuarioGuardado.setNombreCompleto(
                nombreCompleto
        );

        usuarioGuardado.setNombreUsuario(
                nombreUsuario
        );

        usuarioGuardado.setCorreoElectronico(
                correoElectronico
        );

        usuarioGuardado.setDpi(
                dpi
        );

        usuarioGuardado.setTelefono(
                telefono
        );

        usuarioGuardado.setNit(
                nit
        );

        usuarioGuardado.setNumeroSeguro(
                numeroSeguro
        );

        usuarioGuardado.setRol(
                rolSeleccionado
        );

        usuarioGuardado.setSucursal(
                sucursalSeleccionada
        );

        usuarioGuardado.setEspecialidad(
                especialidadSeleccionada
        );

        actualizarContrasena(
                usuarioGuardado,
                datosFormulario.getContrasena(),
                esNuevo
        );

        if (esNuevo) {
            usuarioGuardado.setEstado(true);
        }

        // =====================================================
// CU-01 / CU-13
// ASOCIAR ESPECIALIDAD A LA SUCURSAL DEL MÉDICO
// =====================================================

        if (esMedico) {

            if (!Boolean.TRUE.equals(sucursalSeleccionada.getEstado())
                    || !Boolean.TRUE.equals(especialidadSeleccionada.getEstado())) {

                throw new IllegalStateException(
                        "La sucursal y la especialidad deben estar activas."
                );
            }

            var relacionExistente =
                    sucursalEspecialidadRepository
                            .findBySucursalIdSucursalAndEspecialidadIdEspecialidad(
                                    sucursalSeleccionada.getIdSucursal(),
                                    especialidadSeleccionada.getIdEspecialidad()
                            );

            if (relacionExistente.isPresent()) {

                if (!relacionExistente.get().estaActiva()) {

                    throw new IllegalStateException(
                            "La especialidad está desactivada en esta sucursal. "
                                    + "Debe reactivarla desde el CU-13."
                    );
                }

            } else {

                SucursalEspecialidad nuevaRelacion =
                        new SucursalEspecialidad(
                                sucursalSeleccionada,
                                especialidadSeleccionada
                        );

                sucursalEspecialidadRepository.saveAndFlush(
                        nuevaRelacion
                );
            }
        }

// =====================================================
// GUARDAR USUARIO
// =====================================================

        return usuarioRepository.save(
                usuarioGuardado

        );
    }

    /**
     * Administra la contraseña al crear o editar.
     */
    private void actualizarContrasena(
            Usuario usuarioGuardado,
            String contrasenaFormulario,
            boolean esNuevo
    ) {

        String contrasenaIngresada =
                contrasenaFormulario == null
                        ? ""
                        : contrasenaFormulario.trim();

        if (esNuevo) {

            if (contrasenaIngresada.isBlank()) {

                throw new IllegalArgumentException(
                        "La contraseña es obligatoria "
                                + "para registrar un usuario."
                );
            }

            usuarioGuardado.setContrasena(
                    passwordEncoder.encode(
                            contrasenaIngresada
                    )
            );

            return;
        }

        String hashActual =
                usuarioGuardado.getContrasena();

        if (contrasenaIngresada.isBlank()) {
            return;
        }

        if (Objects.equals(
                contrasenaIngresada,
                hashActual
        )) {
            return;
        }

        if (hashActual != null
                && !hashActual.isBlank()) {

            try {

                if (passwordEncoder.matches(
                        contrasenaIngresada,
                        hashActual
                )) {
                    return;
                }

            } catch (IllegalArgumentException ignored) {
            }
        }

        if (pareceHashBCrypt(
                contrasenaIngresada
        )) {

            throw new IllegalArgumentException(
                    "La contraseña enviada no es válida."
            );
        }

        usuarioGuardado.setContrasena(
                passwordEncoder.encode(
                        contrasenaIngresada
                )
        );
    }

    /**
     * Comprueba si un texto parece ser un hash BCrypt.
     */
    private boolean pareceHashBCrypt(
            String valor
    ) {

        return valor != null
                && valor.matches(
                "^\\$2[aby]\\$\\d{2}\\$.*"
        );
    }

    /**
     * Valida el nombre de usuario duplicado.
     */
    private void validarNombreUsuarioDuplicado(
            Usuario usuarioActual,
            String nombreUsuario,
            boolean esNuevo
    ) {

        boolean cambioNombreUsuario =
                esNuevo
                        || usuarioActual
                        .getNombreUsuario() == null
                        || !usuarioActual
                        .getNombreUsuario()
                        .equalsIgnoreCase(
                                nombreUsuario
                        );

        if (cambioNombreUsuario
                && usuarioRepository
                .existsByNombreUsuario(
                        nombreUsuario
                )) {

            throw new IllegalArgumentException(
                    "El nombre de usuario ya está registrado."
            );
        }
    }

    /**
     * Valida el correo electrónico duplicado.
     */
    private void validarCorreoDuplicado(
            Usuario usuarioActual,
            String correoElectronico,
            boolean esNuevo
    ) {

        boolean cambioCorreo =
                esNuevo
                        || usuarioActual
                        .getCorreoElectronico() == null
                        || !usuarioActual
                        .getCorreoElectronico()
                        .equalsIgnoreCase(
                                correoElectronico
                        );

        if (cambioCorreo
                && usuarioRepository
                .existsByCorreoElectronico(
                        correoElectronico
                )) {

            throw new IllegalArgumentException(
                    "El correo electrónico ya está registrado."
            );
        }
    }

    /**
     * Valida el DPI duplicado.
     */
    private void validarDpiDuplicado(
            Usuario usuarioActual,
            String dpi,
            boolean esNuevo
    ) {

        if (dpi == null) {
            return;
        }

        boolean cambioDpi =
                esNuevo
                        || usuarioActual.getDpi() == null
                        || !usuarioActual
                        .getDpi()
                        .equals(dpi);

        if (cambioDpi
                && usuarioRepository.existsByDpi(
                dpi
        )) {

            throw new IllegalArgumentException(
                    "El DPI ya está registrado."
            );
        }
    }

    /**
     * Busca el rol seleccionado.
     */

    /**
     * Busca el rol seleccionado.
     *
     * CU-14:
     * Impide asignar roles inactivos a los usuarios.
     *
     * La validación se realiza contra PostgreSQL
     * para no confiar únicamente en el formulario.
     */
    private Rol buscarRolSeleccionado(
            Usuario usuario
    ) {

        if (usuario.getRol() == null
                || usuario.getRol().getIdRol() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un rol."
            );
        }

        Rol rolSeleccionado = rolRepository
                .findById(
                        usuario.getRol().getIdRol()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El rol seleccionado no existe."
                        )
                );

        // =============================================
        // CU-14 - VALIDAR ESTADO DEL ROL
        // =============================================

        if (!Boolean.TRUE.equals(
                rolSeleccionado.getActivo()
        )) {

            throw new IllegalArgumentException(
                    "No se puede asignar un rol inactivo."
            );
        }

        return rolSeleccionado;
    }


    /**
     * Busca la sucursal seleccionada.
     */
    private Sucursal buscarSucursalSeleccionada(
            Usuario usuario
    ) {

        if (usuario.getSucursal() == null
                || usuario.getSucursal()
                .getIdSucursal() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una sucursal."
            );
        }

        return sucursalRepository
                .findById(
                        usuario.getSucursal()
                                .getIdSucursal()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "La sucursal seleccionada no existe."
                        )
                );
    }

    /**
     * Busca la especialidad seleccionada.
     */
    private Especialidad buscarEspecialidadSeleccionada(
            Usuario usuario
    ) {

        if (usuario.getEspecialidad() == null
                || usuario.getEspecialidad()
                .getIdEspecialidad() == null) {

            return null;
        }

        return especialidadRepository
                .findById(
                        usuario.getEspecialidad()
                                .getIdEspecialidad()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "La especialidad seleccionada no existe."
                        )
                );
    }

    /**
     * =====================================================
     * REGISTRO PÚBLICO DE PACIENTES
     * =====================================================
     */
    @Override
    @Transactional
    public Usuario registrarUsuarioExterno(
            RegistroExternoDTO registro
    ) {

        if (registro == null) {

            throw new IllegalArgumentException(
                    "Los datos del registro son obligatorios."
            );
        }

        String nombreCompleto =
                limpiarCampoObligatorio(
                        registro.getNombreCompleto(),
                        "El nombre completo es obligatorio."
                );

        String dpi =
                limpiarCampoObligatorio(
                        registro.getDpi(),
                        "El DPI es obligatorio."
                );

        String nit =
                limpiarCampoOpcional(
                        registro.getNit()
                );

        String telefono =
                limpiarCampoObligatorio(
                        registro.getTelefono(),
                        "El teléfono es obligatorio."
                );

        String correoElectronico =
                limpiarCampoObligatorio(
                        registro.getCorreoElectronico(),
                        "El correo electrónico es obligatorio."
                ).toLowerCase();

        String nombreUsuario =
                limpiarCampoObligatorio(
                        registro.getNombreUsuario(),
                        "El nombre de usuario es obligatorio."
                );

        String contrasena =
                registro.getContrasena();

        String confirmarContrasena =
                registro.getConfirmarContrasena();

        String numeroSeguro =
                limpiarCampoOpcional(
                        registro.getNumeroSeguro()
                );

        if (contrasena == null
                || contrasena.isBlank()) {

            throw new IllegalArgumentException(
                    "La contraseña es obligatoria."
            );
        }

        if (!contrasena.equals(
                confirmarContrasena
        )) {

            throw new IllegalArgumentException(
                    "La contraseña y su confirmación "
                            + "no coinciden."
            );
        }

        if (usuarioRepository.existsByDpi(dpi)) {

            throw new IllegalArgumentException(
                    "Ya existe una cuenta registrada "
                            + "con este número de DPI. "
                            + "Si ya tiene cuenta, inicie sesión."
            );
        }

        if (usuarioRepository
                .existsByCorreoElectronico(
                        correoElectronico
                )) {

            throw new IllegalArgumentException(
                    "Ya existe una cuenta registrada "
                            + "con este correo electrónico."
            );
        }

        if (usuarioRepository
                .existsByNombreUsuario(
                        nombreUsuario
                )) {

            throw new IllegalArgumentException(
                    "El nombre de usuario ya está registrado."
            );
        }

        Rol rolPaciente =
                buscarRolPaciente();

        Sucursal sucursalPredeterminada =
                buscarSucursalActiva();

        Usuario paciente =
                new Usuario();

        paciente.setNombreCompleto(
                nombreCompleto
        );

        paciente.setDpi(
                dpi
        );

        paciente.setNit(
                nit
        );

        paciente.setTelefono(
                telefono
        );

        paciente.setNumeroSeguro(
                numeroSeguro
        );

        paciente.setCorreoElectronico(
                correoElectronico
        );

        paciente.setNombreUsuario(
                nombreUsuario
        );

        paciente.setContrasena(
                passwordEncoder.encode(
                        contrasena
                )
        );

        paciente.setEstado(true);
        paciente.setRol(rolPaciente);
        paciente.setSucursal(
                sucursalPredeterminada
        );

        paciente.setEspecialidad(null);

        Usuario pacienteGuardado =
                usuarioRepository.save(
                        paciente
                );


        // =================================================
        // AUDITORÍA
        // REGISTRO PÚBLICO DE PACIENTE
        // =================================================

        auditoriaService.registrar(
                pacienteGuardado.getIdUsuario(),
                pacienteGuardado.getNombreUsuario(),
                pacienteGuardado.getRol() != null
                        ? pacienteGuardado.getRol().getNombreRol()
                        : ROL_PACIENTE,
                pacienteGuardado.getSucursal() != null
                        ? pacienteGuardado.getSucursal().getIdSucursal()
                        : null,
                pacienteGuardado.getSucursal() != null
                        ? pacienteGuardado.getSucursal().getNombreSucursal()
                        : "Sin sucursal",
                "USUARIOS",
                "REGISTRO_PACIENTE",
                "USUARIO",
                pacienteGuardado.getIdUsuario(),
                "Paciente registrado mediante el portal público."
        );


        return pacienteGuardado;
    }

    /**
     * Busca el rol Paciente.
     */
    private Rol buscarRolPaciente() {

        return rolRepository.findAll()
                .stream()
                .filter(rol ->
                        rol.getNombreRol() != null
                                && rol.getNombreRol()
                                .trim()
                                .equalsIgnoreCase(
                                        ROL_PACIENTE
                                )
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No existe el rol Paciente "
                                        + "en la base de datos."
                        )
                );
    }

    /**
     * Obtiene la primera sucursal activa.
     */
    private Sucursal buscarSucursalActiva() {

        return sucursalRepository.findAll()
                .stream()
                .filter(sucursal ->
                        Boolean.TRUE.equals(
                                sucursal.getEstado()
                        )
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No existe ninguna sucursal activa "
                                        + "para asignar al paciente."
                        )
                );
    }

    /**
     * Realiza el borrado lógico de un usuario.
     */
    @Override
    @Transactional
    public void eliminar(
            Long idUsuario
    ) {

        Usuario usuario =
                usuarioRepository
                        .findById(idUsuario)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "El usuario solicitado no existe."
                                )
                        );

        usuario.setEstado(false);

        usuarioRepository.save(usuario);
    }

    /**
     * Reactiva un usuario previamente desactivado.
     */
    @Override
    @Transactional
    public void reactivar(
            Long idUsuario
    ) {

        Usuario usuario =
                usuarioRepository
                        .findById(idUsuario)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "El usuario solicitado no existe."
                                )
                        );

        usuario.setEstado(true);

        usuarioRepository.save(usuario);
    }

    /**
     * Verifica si el nombre de usuario existe.
     */
    @Override
    @Transactional(readOnly = true)
    public boolean existeNombreUsuario(
            String nombreUsuario
    ) {

        if (nombreUsuario == null
                || nombreUsuario.trim().isEmpty()) {

            return false;
        }

        return usuarioRepository
                .existsByNombreUsuario(
                        nombreUsuario.trim()
                );
    }

    /**
     * Verifica si el correo electrónico existe.
     */
    @Override
    @Transactional(readOnly = true)
    public boolean existeCorreoElectronico(
            String correoElectronico
    ) {

        if (correoElectronico == null
                || correoElectronico.trim().isEmpty()) {

            return false;
        }

        return usuarioRepository
                .existsByCorreoElectronico(
                        correoElectronico
                                .trim()
                                .toLowerCase()
                );
    }

    /**
     * Verifica si el DPI existe.
     */
    @Override
    @Transactional(readOnly = true)
    public boolean existeDpi(
            String dpi
    ) {

        if (dpi == null
                || dpi.trim().isEmpty()) {

            return false;
        }

        return usuarioRepository.existsByDpi(
                dpi.trim()
        );
    }

    /**
     * Convierte un campo obligatorio en texto limpio.
     */
    private String limpiarCampoObligatorio(
            String valor,
            String mensajeError
    ) {

        if (valor == null
                || valor.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    mensajeError
            );
        }

        return valor.trim()
                .replaceAll("\\s+", " ");
    }

    /**
     * Convierte un campo opcional vacío en null.
     */
    private String limpiarCampoOpcional(
            String valor
    ) {

        if (valor == null
                || valor.trim().isEmpty()) {

            return null;
        }

        return valor.trim();
    }
}
