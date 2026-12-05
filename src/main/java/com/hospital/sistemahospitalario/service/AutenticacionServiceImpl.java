package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Autenticación
 * =========================================================
 *
 * Gestiona:
 *
 * - Usuario.
 * - Contraseña BCrypt.
 * - Estado activo.
 * - Rol.
 * - Intentos fallidos.
 * - Bloqueo después de 5 intentos.
 * - Bloqueo durante 15 minutos.
 * - Desbloqueo automático.
 * - Reinicio de intentos al iniciar sesión correctamente.
 *
 * =========================================================
 */
@Service
public class AutenticacionServiceImpl
        implements AutenticacionService {

    // =====================================================
    // ROLES
    // =====================================================

    private static final String ROL_PACIENTE =
            "Paciente";

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String ROL_ADMIN =
            "Admin";


    // =====================================================
    // SEGURIDAD DEL LOGIN
    // =====================================================

    private static final int MAX_INTENTOS_FALLIDOS =
            5;

    private static final int MINUTOS_BLOQUEO =
            15;


    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder;

    private final AuditoriaService auditoriaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public AutenticacionServiceImpl(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService
    ) {

        this.usuarioRepository =
                usuarioRepository;

        this.passwordEncoder =
                passwordEncoder;

        this.auditoriaService =
                auditoriaService;
    }


    // =====================================================
    // AUTENTICACIÓN GENERAL
    // =====================================================

    @Override
    @Transactional(
            noRollbackFor = {
                    IllegalArgumentException.class,
                    IllegalStateException.class
            }
    )
    public Usuario autenticarUsuario(
            String nombreUsuario,
            String contrasena
    ) {

        // =================================================
        // VALIDAR CAMPOS
        // =================================================

        validarCredencialesObligatorias(
                nombreUsuario,
                contrasena
        );


        // =================================================
        // BUSCAR USUARIO
        // =================================================

        Usuario usuario =
                buscarUsuarioPorNombre(
                        nombreUsuario
                );


        // =================================================
        // VALIDAR CUENTA ACTIVA
        // =================================================

        validarCuentaActiva(
                usuario
        );


        // =================================================
        // VALIDAR BLOQUEO TEMPORAL
        // =================================================

        validarBloqueoTemporal(
                usuario
        );


        // =================================================
        // VALIDAR CONTRASEÑA
        // =================================================

        boolean contrasenaCorrecta =
                contrasenaCoincide(
                        contrasena,
                        usuario.getContrasena()
                );


        if (!contrasenaCorrecta) {

            registrarIntentoFallido(
                    usuario
            );
        }


        // =================================================
        // LOGIN CORRECTO
        // REINICIAR CONTADOR
        // =================================================

        reiniciarIntentosFallidos(
                usuario
        );


        // =================================================
        // VALIDAR ROL
        // =================================================

        validarRolAsignado(
                usuario
        );


        return usuario;
    }


    // =====================================================
    // AUTENTICAR PACIENTE
    // =====================================================

    @Override
    @Transactional(
            noRollbackFor = {
                    IllegalArgumentException.class,
                    IllegalStateException.class
            }
    )
    public Usuario autenticarPaciente(
            String nombreUsuario,
            String contrasena
    ) {

        Usuario usuario =
                autenticarUsuario(
                        nombreUsuario,
                        contrasena
                );


        if (!tieneRolPaciente(
                usuario
        )) {

            throw new IllegalStateException(
                    "El inicio de sesión está disponible "
                            + "únicamente para pacientes."
            );
        }


        return usuario;
    }


    // =====================================================
    // AUTENTICAR ADMINISTRADOR
    // =====================================================

    @Override
    @Transactional(
            noRollbackFor = {
                    IllegalArgumentException.class,
                    IllegalStateException.class
            }
    )
    public Usuario autenticarAdministrador(
            String nombreUsuario,
            String contrasena
    ) {

        Usuario usuario =
                autenticarUsuario(
                        nombreUsuario,
                        contrasena
                );


        if (!tieneRolAdministrador(
                usuario
        )) {

            throw new IllegalStateException(
                    "No tiene permisos administrativos "
                            + "para ingresar a este módulo."
            );
        }


        return usuario;
    }


    // =====================================================
    // BUSCAR PACIENTE POR DPI
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPacientePorDpi(
            String dpi
    ) {

        if (dpi == null
                || !dpi.trim()
                .matches("\\d{13}")) {

            throw new IllegalArgumentException(
                    "El DPI debe contener exactamente "
                            + "13 dígitos."
            );
        }


        String dpiLimpio =
                dpi.trim();


        return usuarioRepository
                .findByDpi(
                        dpiLimpio
                )
                .filter(
                        this::tieneRolPaciente
                );
    }


    // =====================================================
    // VALIDAR CREDENCIALES OBLIGATORIAS
    // =====================================================

    private void validarCredencialesObligatorias(
            String nombreUsuario,
            String contrasena
    ) {

        if (nombreUsuario == null
                || nombreUsuario
                .trim()
                .isEmpty()) {

            throw new IllegalArgumentException(
                    "El nombre de usuario es obligatorio."
            );
        }


        if (contrasena == null
                || contrasena.isBlank()) {

            throw new IllegalArgumentException(
                    "La contraseña es obligatoria."
            );
        }
    }


    // =====================================================
    // BUSCAR USUARIO
    // =====================================================

    private Usuario buscarUsuarioPorNombre(
            String nombreUsuario
    ) {

        String usuarioLimpio =
                nombreUsuario.trim();


        return usuarioRepository
                .findByNombreUsuarioIgnoreCase(
                        usuarioLimpio
                )
                .orElseThrow(
                        () ->
                                new IllegalArgumentException(
                                        "Usuario o contraseña incorrectos."
                                )
                );
    }


    // =====================================================
    // VALIDAR CUENTA ACTIVA
    // =====================================================

    private void validarCuentaActiva(
            Usuario usuario
    ) {

        if (!Boolean.TRUE.equals(
                usuario.getEstado()
        )) {

            throw new IllegalStateException(
                    "La cuenta se encuentra inactiva."
            );
        }
    }


    // =====================================================
    // VALIDAR BLOQUEO TEMPORAL
    // =====================================================

    private void validarBloqueoTemporal(
            Usuario usuario
    ) {

        LocalDateTime bloqueadoHasta =
                usuario.getBloqueadoHasta();


        if (bloqueadoHasta == null) {

            return;
        }


        LocalDateTime ahora =
                LocalDateTime.now();


        // =================================================
        // TODAVÍA ESTÁ BLOQUEADO
        // =================================================

        if (ahora.isBefore(
                bloqueadoHasta
        )) {

            long segundosRestantes =
                    Duration
                            .between(
                                    ahora,
                                    bloqueadoHasta
                            )
                            .getSeconds();


            long minutosRestantes =
                    (segundosRestantes + 59) / 60;


            throw new IllegalStateException(
                    "La cuenta se encuentra bloqueada "
                            + "temporalmente. Intente nuevamente "
                            + "en aproximadamente "
                            + minutosRestantes
                            + " minuto(s)."
            );
        }


        // =================================================
        // BLOQUEO VENCIDO
        // DESBLOQUEAR AUTOMÁTICAMENTE
        // =================================================

        usuario.setIntentosFallidos(
                0
        );


        usuario.setBloqueadoHasta(
                null
        );


        usuarioRepository.saveAndFlush(
                usuario
        );


        // =================================================
        // AUDITORÍA
        // CUENTA DESBLOQUEADA
        // =================================================

        auditoriaService.registrar(
                usuario.getIdUsuario(),
                usuario.getNombreUsuario(),
                usuario.getRol() != null
                        ? usuario.getRol().getNombreRol()
                        : null,
                usuario.getSucursal() != null
                        ? usuario.getSucursal().getIdSucursal()
                        : null,
                usuario.getSucursal() != null
                        ? usuario.getSucursal().getNombreSucursal()
                        : "Sin sucursal",
                "LOGIN",
                "CUENTA_DESBLOQUEADA",
                "USUARIO",
                usuario.getIdUsuario(),
                "Cuenta desbloqueada automáticamente al finalizar "
                        + "el período de bloqueo."
        );
    }


    // =====================================================
    // REGISTRAR INTENTO FALLIDO
    // =====================================================

    private void registrarIntentoFallido(
            Usuario usuario
    ) {

        int intentosActuales =
                usuario.getIntentosFallidos() == null
                        ? 0
                        : usuario.getIntentosFallidos();


        int nuevosIntentos =
                intentosActuales + 1;


        usuario.setIntentosFallidos(
                nuevosIntentos
        );


        // =================================================
        // AUDITORÍA
        // LOGIN FALLIDO
        // =================================================

        auditoriaService.registrar(
                usuario.getIdUsuario(),
                usuario.getNombreUsuario(),
                usuario.getRol() != null
                        ? usuario.getRol().getNombreRol()
                        : null,
                usuario.getSucursal() != null
                        ? usuario.getSucursal().getIdSucursal()
                        : null,
                usuario.getSucursal() != null
                        ? usuario.getSucursal().getNombreSucursal()
                        : "Sin sucursal",
                "LOGIN",
                "LOGIN_FALLIDO",
                "USUARIO",
                usuario.getIdUsuario(),
                "Intento de inicio de sesión fallido. Intento número "
                        + nuevosIntentos
                        + "."
        );


        // =================================================
        // QUINTO INTENTO
        // BLOQUEAR DURANTE 15 MINUTOS
        // =================================================

        if (nuevosIntentos
                >= MAX_INTENTOS_FALLIDOS) {

            LocalDateTime bloqueadoHasta =
                    LocalDateTime
                            .now()
                            .plusMinutes(
                                    MINUTOS_BLOQUEO
                            );


            usuario.setBloqueadoHasta(
                    bloqueadoHasta
            );


            usuarioRepository.saveAndFlush(
                    usuario
            );


            // =============================================
            // AUDITORÍA
            // CUENTA BLOQUEADA
            // =============================================

            auditoriaService.registrar(
                    usuario.getIdUsuario(),
                    usuario.getNombreUsuario(),
                    usuario.getRol() != null
                            ? usuario.getRol().getNombreRol()
                            : null,
                    usuario.getSucursal() != null
                            ? usuario.getSucursal().getIdSucursal()
                            : null,
                    usuario.getSucursal() != null
                            ? usuario.getSucursal().getNombreSucursal()
                            : "Sin sucursal",
                    "LOGIN",
                    "CUENTA_BLOQUEADA",
                    "USUARIO",
                    usuario.getIdUsuario(),
                    "Cuenta bloqueada durante "
                            + MINUTOS_BLOQUEO
                            + " minutos por superar los "
                            + MAX_INTENTOS_FALLIDOS
                            + " intentos fallidos permitidos."
            );


            throw new IllegalStateException(
                    "La cuenta ha sido bloqueada durante "
                            + MINUTOS_BLOQUEO
                            + " minutos por superar los "
                            + MAX_INTENTOS_FALLIDOS
                            + " intentos fallidos permitidos."
            );
        }


        // =================================================
        // GUARDAR INTENTO
        // =================================================

        usuarioRepository.saveAndFlush(
                usuario
        );


        int intentosRestantes =
                MAX_INTENTOS_FALLIDOS
                        - nuevosIntentos;


        throw new IllegalArgumentException(
                "Usuario o contraseña incorrectos. "
                        + "Intentos restantes: "
                        + intentosRestantes
                        + "."
        );
    }


    // =====================================================
    // REINICIAR INTENTOS
    // LOGIN CORRECTO
    // =====================================================

    private void reiniciarIntentosFallidos(
            Usuario usuario
    ) {

        int intentos =
                usuario.getIntentosFallidos() == null
                        ? 0
                        : usuario.getIntentosFallidos();


        if (intentos == 0
                && usuario.getBloqueadoHasta() == null) {

            return;
        }


        usuario.setIntentosFallidos(
                0
        );


        usuario.setBloqueadoHasta(
                null
        );


        usuarioRepository.saveAndFlush(
                usuario
        );
    }


    // =====================================================
    // COMPARAR CONTRASEÑA BCrypt
    // =====================================================

    private boolean contrasenaCoincide(
            String contrasenaIngresada,
            String contrasenaGuardada
    ) {

        if (contrasenaIngresada == null
                || contrasenaIngresada.isBlank()
                || contrasenaGuardada == null
                || contrasenaGuardada.isBlank()) {

            return false;
        }


        try {

            return passwordEncoder.matches(
                    contrasenaIngresada,
                    contrasenaGuardada
            );

        } catch (
                IllegalArgumentException ex
        ) {

            return false;
        }
    }


    // =====================================================
    // VALIDAR ROL
    // =====================================================

    private void validarRolAsignado(
            Usuario usuario
    ) {

        if (usuario == null
                || usuario.getRol() == null
                || usuario.getRol()
                .getNombreRol() == null
                || usuario.getRol()
                .getNombreRol()
                .isBlank()) {

            throw new IllegalStateException(
                    "El usuario no tiene un rol asignado."
            );
        }
    }


    // =====================================================
    // PACIENTE
    // =====================================================

    private boolean tieneRolPaciente(
            Usuario usuario
    ) {

        return tieneRol(
                usuario,
                ROL_PACIENTE
        );
    }


    // =====================================================
    // ADMINISTRADOR
    // =====================================================

    private boolean tieneRolAdministrador(
            Usuario usuario
    ) {

        return tieneRol(
                usuario,
                ROL_ADMINISTRADOR
        )
                ||
                tieneRol(
                        usuario,
                        ROL_ADMIN
                );
    }


    // =====================================================
    // COMPARAR ROL
    // =====================================================

    private boolean tieneRol(
            Usuario usuario,
            String nombreRolEsperado
    ) {

        return usuario != null
                &&
                usuario.getRol() != null
                &&
                usuario.getRol()
                        .getNombreRol() != null
                &&
                usuario.getRol()
                        .getNombreRol()
                        .trim()
                        .equalsIgnoreCase(
                                nombreRolEsperado
                        );
    }
}