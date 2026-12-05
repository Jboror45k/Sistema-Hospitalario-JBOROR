package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Rol;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.service.AuditoriaService;
import com.hospital.sistemahospitalario.service.EspecialidadService;
import com.hospital.sistemahospitalario.service.RolService;
import com.hospital.sistemahospitalario.service.SucursalService;
import com.hospital.sistemahospitalario.service.UsuarioService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.validation.BindingResult;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;
import java.util.Set;

/**
 * =========================================================
 * CONTROLADOR: Usuario
 * =========================================================
 * Atiende las operaciones del mantenimiento de usuarios:
 *
 * - Listar y buscar usuarios.
 * - Registrar usuarios internos.
 * - Editar usuarios.
 * - Desactivar mediante borrado lógico.
 * - Reactivar usuarios.
 * - Proteger el módulo mediante sesión administrativa.
 *
 * Pertenece al CU-01.
 * =========================================================
 */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    /*
     * Nombres utilizados por LoginController para guardar
     * la sesión administrativa.
     */
    private static final String SESION_ID_ADMINISTRADOR =
            "idAdministrador";

    private static final String SESION_NOMBRE_ADMINISTRADOR =
            "nombreAdministrador";

    private static final String SESION_USUARIO_ADMINISTRADOR =
            "nombreUsuarioAdministrador";

    private static final String SESION_ROL_ADMINISTRADOR =
            "rolAdministrador";


    /*
     * Datos generales de sesión creados por LoginController.
     */
    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String SESION_NOMBRE_SUCURSAL =
            "nombreSucursalUsuario";


    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String ROL_ADMIN =
            "Admin";

    private static final String ROL_MEDICO =
            "Médico";


    // =====================================================
    // SERVICIOS
    // =====================================================

    private final UsuarioService usuarioService;

    private final RolService rolService;

    private final SucursalService sucursalService;

    private final EspecialidadService especialidadService;

    private final Validator validator;

    private final AuditoriaService auditoriaService;


    /**
     * Spring Boot inyecta los servicios y el validador.
     */
    public UsuarioController(
            UsuarioService usuarioService,
            RolService rolService,
            SucursalService sucursalService,
            EspecialidadService especialidadService,
            Validator validator,
            AuditoriaService auditoriaService
    ) {

        this.usuarioService =
                usuarioService;

        this.rolService =
                rolService;

        this.sucursalService =
                sucursalService;

        this.especialidadService =
                especialidadService;

        this.validator =
                validator;

        this.auditoriaService =
                auditoriaService;
    }


    /**
     * =====================================================
     * LISTAR / FILTRAR USUARIOS
     * =====================================================
     * CU-01 - RN-CU01-01
     *
     * Permite listar todos los usuarios o filtrar por:
     *
     * - ID.
     * - Nombre.
     * - Usuario.
     * - Correo electrónico.
     * - DPI.
     * - NIT.
     * - Rol.
     * - Sucursal.
     */
    @GetMapping
    public String listarUsuarios(

            @RequestParam(
                    defaultValue = "0"
            )
            int pagina,

            @RequestParam(
                    defaultValue = "nombre"
            )
            String campo,

            @RequestParam(
                    defaultValue = ""
            )
            String busqueda,

            HttpSession session,
            Model modelo,
            RedirectAttributes redirectAttributes
    ) {

        if (!sesionAdministradorValida(session)) {

            agregarErrorAcceso(
                    redirectAttributes
            );

            return "redirect:/login";
        }

        if (pagina < 0) {
            pagina = 0;
        }

        String campoFiltro =
                campo == null
                        ? "nombre"
                        : campo.trim().toLowerCase();

        String textoBusqueda =
                busqueda == null
                        ? ""
                        : busqueda.trim();

        Pageable pageable =
                PageRequest.of(
                        pagina,
                        10
                );

        Page<Usuario> paginaUsuarios;

        /*
         * FA02:
         * Si no existe criterio de búsqueda,
         * se muestran todos los usuarios.
         */
        if (textoBusqueda.isEmpty()) {

            paginaUsuarios =
                    usuarioService
                            .listarUsuarios(
                                    pageable
                            );

        } else {

            try {

                paginaUsuarios =
                        usuarioService
                                .buscarUsuarios(
                                        campoFiltro,
                                        textoBusqueda,
                                        pageable
                                );

            } catch (IllegalArgumentException ex) {

                /*
                 * RN-CU01-01:
                 * Evita un error 500 ante un campo inválido
                 * o un criterio mayor de 25 caracteres.
                 */
                modelo.addAttribute(
                        "mensajeError",
                        ex.getMessage()
                );

                paginaUsuarios =
                        usuarioService
                                .listarUsuarios(
                                        pageable
                                );
            }
        }

        modelo.addAttribute(
                "paginaUsuarios",
                paginaUsuarios
        );

        /*
         * Conserva el campo seleccionado en el dropdown.
         */
        modelo.addAttribute(
                "campo",
                campoFiltro
        );

        /*
         * Conserva el criterio escrito.
         */
        modelo.addAttribute(
                "busqueda",
                textoBusqueda
        );

        agregarDatosAdministrador(
                modelo,
                session
        );

        return "usuarios/lista";
    }


    /**
     * =====================================================
     * NUEVO USUARIO
     * =====================================================
     * Abre el formulario para registrar un usuario interno.
     */
    @GetMapping("/nuevo")
    public String mostrarFormularioNuevo(
            HttpSession session,
            Model modelo,
            RedirectAttributes redirectAttributes
    ) {

        if (!sesionAdministradorValida(session)) {

            agregarErrorAcceso(
                    redirectAttributes
            );

            return "redirect:/login";
        }

        Usuario usuario =
                new Usuario();

        usuario.setEstado(true);

        modelo.addAttribute(
                "usuario",
                usuario
        );

        modelo.addAttribute(
                "modoEdicion",
                false
        );

        cargarCatalogos(modelo);

        agregarDatosAdministrador(
                modelo,
                session
        );

        return "usuarios/formulario";
    }


    /**
     * =====================================================
     * EDITAR USUARIO
     * =====================================================
     * Abre el formulario para modificar un usuario.
     *
     * La contraseña se coloca vacía para evitar mostrar
     * el hash BCrypt almacenado en PostgreSQL.
     */
    @GetMapping("/editar/{idUsuario}")
    public String mostrarFormularioEditar(
            @PathVariable Long idUsuario,
            HttpSession session,
            Model modelo,
            RedirectAttributes redirectAttributes
    ) {

        if (!sesionAdministradorValida(session)) {

            agregarErrorAcceso(
                    redirectAttributes
            );

            return "redirect:/login";
        }

        Usuario usuario =
                usuarioService
                        .buscarPorId(idUsuario)
                        .orElse(null);

        if (usuario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario solicitado no existe."
            );

            return "redirect:/usuarios";
        }

        /*
         * Nunca se envía el hash de la contraseña
         * hacia el formulario.
         */
        usuario.setContrasena("");

        modelo.addAttribute(
                "usuario",
                usuario
        );

        modelo.addAttribute(
                "modoEdicion",
                true
        );

        cargarCatalogos(modelo);

        agregarDatosAdministrador(
                modelo,
                session
        );

        return "usuarios/formulario";
    }


    /**
     * =====================================================
     * GUARDAR USUARIO
     * =====================================================
     * Registra un usuario nuevo o actualiza uno existente.
     */
    @PostMapping("/guardar")
    public String guardarUsuario(

            @ModelAttribute("usuario")
            Usuario usuario,

            BindingResult resultado,
            HttpSession session,
            Model modelo,
            RedirectAttributes redirectAttributes
    ) {

        if (!sesionAdministradorValida(session)) {

            agregarErrorAcceso(
                    redirectAttributes
            );

            return "redirect:/login";
        }

        boolean modoEdicion =
                usuario.getIdUsuario() != null;

        Usuario usuarioActual =
                null;

        /*
         * En edición se comprueba que el usuario exista.
         */
        if (modoEdicion) {

            usuarioActual =
                    usuarioService
                            .buscarPorId(
                                    usuario.getIdUsuario()
                            )
                            .orElse(null);

            if (usuarioActual == null) {

                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "El usuario que intenta editar "
                                + "no existe."
                );

                return "redirect:/usuarios";
            }
        }

        /*
         * Limpia los campos antes de validarlos.
         */
        limpiarDatosFormulario(usuario);

        /*
         * Al editar, una contraseña vacía significa que
         * debe conservarse la contraseña almacenada.
         *
         * Se coloca temporalmente el hash antes de ejecutar
         * las validaciones de la entidad.
         */
        if (modoEdicion
                && esTextoVacio(
                usuario.getContrasena()
        )) {

            usuario.setContrasena(
                    usuarioActual.getContrasena()
            );
        }

        /*
         * Al crear un usuario, la contraseña es obligatoria.
         */
        if (!modoEdicion
                && esTextoVacio(
                usuario.getContrasena()
        )) {

            resultado.rejectValue(
                    "contrasena",
                    "contrasena.obligatoria",
                    "La contraseña es obligatoria."
            );
        }

        /*
         * Ejecuta manualmente las validaciones declaradas
         * en la entidad Usuario.
         */
        validarEntidad(
                usuario,
                resultado
        );

        /*
         * Valida nombre de usuario duplicado.
         */
        validarNombreUsuarioDuplicado(
                usuario,
                usuarioActual,
                modoEdicion,
                resultado
        );

        /*
         * Valida correo electrónico duplicado.
         */
        validarCorreoDuplicado(
                usuario,
                usuarioActual,
                modoEdicion,
                resultado
        );

        /*
         * Valida DPI duplicado.
         */
        validarDpiDuplicado(
                usuario,
                usuarioActual,
                modoEdicion,
                resultado
        );

        /*
         * Valida rol, sucursal y especialidad.
         */
        validarCatalogosSeleccionados(
                usuario,
                resultado
        );

        /*
         * Si hay errores, vuelve al formulario sin perder
         * los datos ingresados.
         */
        if (resultado.hasErrors()) {

            prepararFormularioConErrores(
                    usuario,
                    modoEdicion,
                    session,
                    modelo
            );

            return "usuarios/formulario";
        }

        try {

            /*
             * El estado no se modifica desde el formulario.
             * Solo cambia mediante Desactivar o Reactivar.
             */
            if (modoEdicion) {

                usuario.setEstado(
                        usuarioActual.getEstado()
                );

            } else {

                usuario.setEstado(true);
            }


            Usuario usuarioGuardado =
                    usuarioService.guardar(
                            usuario
                    );


            // =============================================
            // AUDITORÍA
            // =============================================

            if (modoEdicion) {

                registrarAuditoriaUsuario(
                        session,
                        "EDITAR_USUARIO",
                        usuarioGuardado,
                        "Se actualizó el usuario "
                                + usuarioGuardado.getNombreUsuario()
                                + "."
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "El usuario fue actualizado "
                                + "correctamente."
                );

            } else {

                registrarAuditoriaUsuario(
                        session,
                        "CREAR_USUARIO",
                        usuarioGuardado,
                        "Se registró el usuario interno "
                                + usuarioGuardado.getNombreUsuario()
                                + "."
                );

                redirectAttributes.addFlashAttribute(
                        "mensajeExito",
                        "El usuario fue registrado "
                                + "correctamente."
                );
            }

            return "redirect:/usuarios";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            resultado.reject(
                    "usuario.guardar",
                    ex.getMessage()
            );

            modelo.addAttribute(
                    "mensajeErrorFormulario",
                    ex.getMessage()
            );

            prepararFormularioConErrores(
                    usuario,
                    modoEdicion,
                    session,
                    modelo
            );

            return "usuarios/formulario";
        }
    }


    /**
     * =====================================================
     * DESACTIVAR USUARIO
     * =====================================================
     * Realiza un borrado lógico cambiando estado a false.
     */
    @PostMapping("/desactivar/{idUsuario}")
    public String desactivarUsuario(
            @PathVariable Long idUsuario,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        if (!sesionAdministradorValida(session)) {

            agregarErrorAcceso(
                    redirectAttributes
            );

            return "redirect:/login";
        }

        /*
         * Evita que el administrador cierre accidentalmente
         * su propia cuenta.
         */
        if (Objects.equals(
                session.getAttribute(
                        SESION_ID_ADMINISTRADOR
                ),
                idUsuario
        )) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No puede desactivar su propia cuenta "
                            + "mientras tiene la sesión iniciada."
            );

            return "redirect:/usuarios";
        }

        Usuario usuario =
                usuarioService
                        .buscarPorId(idUsuario)
                        .orElse(null);

        if (usuario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario solicitado no existe."
            );

            return "redirect:/usuarios";
        }

        if (Boolean.FALSE.equals(
                usuario.getEstado()
        )) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario ya se encuentra inactivo."
            );

            return "redirect:/usuarios";
        }

        try {

            usuarioService.eliminar(
                    idUsuario
            );


            // =============================================
            // AUDITORÍA
            // =============================================

            registrarAuditoriaUsuario(
                    session,
                    "DESACTIVAR_USUARIO",
                    usuario,
                    "Se desactivó el usuario "
                            + usuario.getNombreUsuario()
                            + "."
            );


            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El usuario fue desactivado "
                            + "correctamente."
            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return "redirect:/usuarios";
    }


    /**
     * =====================================================
     * REACTIVAR USUARIO
     * =====================================================
     */
    @PostMapping("/reactivar/{idUsuario}")
    public String reactivarUsuario(
            @PathVariable Long idUsuario,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        if (!sesionAdministradorValida(session)) {

            agregarErrorAcceso(
                    redirectAttributes
            );

            return "redirect:/login";
        }

        Usuario usuario =
                usuarioService
                        .buscarPorId(idUsuario)
                        .orElse(null);

        if (usuario == null) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario solicitado no existe."
            );

            return "redirect:/usuarios";
        }

        if (Boolean.TRUE.equals(
                usuario.getEstado()
        )) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario ya se encuentra activo."
            );

            return "redirect:/usuarios";
        }

        try {

            usuarioService.reactivar(
                    idUsuario
            );


            // =============================================
            // AUDITORÍA
            // =============================================

            registrarAuditoriaUsuario(
                    session,
                    "REACTIVAR_USUARIO",
                    usuario,
                    "Se reactivó el usuario "
                            + usuario.getNombreUsuario()
                            + "."
            );


            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "El usuario fue reactivado "
                            + "correctamente."
            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return "redirect:/usuarios";
    }


    /**
     * Ejecuta las validaciones declaradas en Usuario.
     */
    private void validarEntidad(
            Usuario usuario,
            BindingResult resultado
    ) {

        Set<ConstraintViolation<Usuario>> violaciones =
                validator.validate(usuario);

        for (
                ConstraintViolation<Usuario> violacion
                : violaciones
        ) {

            String campo =
                    violacion.getPropertyPath()
                            .toString();

            String mensaje =
                    violacion.getMessage();

            if (campo == null
                    || campo.isBlank()) {

                resultado.reject(
                        "usuario.invalido",
                        mensaje
                );

            } else {

                resultado.rejectValue(
                        campo,
                        "usuario.invalido",
                        mensaje
                );
            }
        }
    }


    /**
     * Valida el nombre de usuario duplicado.
     */
    private void validarNombreUsuarioDuplicado(
            Usuario usuario,
            Usuario usuarioActual,
            boolean modoEdicion,
            BindingResult resultado
    ) {

        if (esTextoVacio(
                usuario.getNombreUsuario()
        )) {
            return;
        }

        boolean nombreCambio =
                !modoEdicion
                        || usuarioActual
                        .getNombreUsuario() == null
                        || !usuarioActual
                        .getNombreUsuario()
                        .equalsIgnoreCase(
                                usuario.getNombreUsuario()
                        );

        if (nombreCambio
                && usuarioService
                .existeNombreUsuario(
                        usuario.getNombreUsuario()
                )) {

            resultado.rejectValue(
                    "nombreUsuario",
                    "usuario.duplicado",
                    "El nombre de usuario ya está registrado."
            );
        }
    }


    /**
     * Valida el correo electrónico duplicado.
     */
    private void validarCorreoDuplicado(
            Usuario usuario,
            Usuario usuarioActual,
            boolean modoEdicion,
            BindingResult resultado
    ) {

        if (esTextoVacio(
                usuario.getCorreoElectronico()
        )) {
            return;
        }

        boolean correoCambio =
                !modoEdicion
                        || usuarioActual
                        .getCorreoElectronico() == null
                        || !usuarioActual
                        .getCorreoElectronico()
                        .equalsIgnoreCase(
                                usuario.getCorreoElectronico()
                        );

        if (correoCambio
                && usuarioService
                .existeCorreoElectronico(
                        usuario.getCorreoElectronico()
                )) {

            resultado.rejectValue(
                    "correoElectronico",
                    "correo.duplicado",
                    "El correo electrónico ya está registrado."
            );
        }
    }


    /**
     * Valida el DPI duplicado.
     */
    private void validarDpiDuplicado(
            Usuario usuario,
            Usuario usuarioActual,
            boolean modoEdicion,
            BindingResult resultado
    ) {

        if (esTextoVacio(
                usuario.getDpi()
        )) {
            return;
        }

        boolean dpiCambio =
                !modoEdicion
                        || usuarioActual.getDpi() == null
                        || !usuarioActual
                        .getDpi()
                        .equals(
                                usuario.getDpi()
                        );

        if (dpiCambio
                && usuarioService
                .existeDpi(
                        usuario.getDpi()
                )) {

            resultado.rejectValue(
                    "dpi",
                    "dpi.duplicado",
                    "El DPI ya está registrado."
            );
        }
    }


    /**
     * Valida rol, sucursal y especialidad.
     */
    private void validarCatalogosSeleccionados(
            Usuario usuario,
            BindingResult resultado
    ) {

        if (usuario.getRol() == null
                || usuario.getRol()
                .getIdRol() == null) {

            resultado.rejectValue(
                    "rol",
                    "rol.obligatorio",
                    "Debe seleccionar un rol."
            );

        } else {

            Rol rolSeleccionado =
                    buscarRolPorId(
                            usuario.getRol()
                                    .getIdRol()
                    );

            if (rolSeleccionado == null) {

                resultado.rejectValue(
                        "rol",
                        "rol.invalido",
                        "El rol seleccionado no existe."
                );


            } else if (!Boolean.TRUE.equals(
                    rolSeleccionado.getActivo()
            )) {

                // =================================================
                // CU-14 - RECHAZAR ROLES INACTIVOS
                // =================================================

                resultado.rejectValue(
                        "rol",
                        "rol.inactivo",
                        "No se puede asignar un rol inactivo."
                );

            } else if (esRolMedico(
                    rolSeleccionado
            )) {


                if (usuario.getEspecialidad() == null
                        || usuario.getEspecialidad()
                        .getIdEspecialidad() == null) {

                    resultado.rejectValue(
                            "especialidad",
                            "especialidad.obligatoria",
                            "Debe seleccionar una especialidad "
                                    + "para el usuario Médico."
                    );
                }

            } else {

                /*
                 * Los roles que no son médicos no conservan
                 * ninguna especialidad.
                 */
                usuario.setEspecialidad(null);
            }
        }

        if (usuario.getSucursal() == null
                || usuario.getSucursal()
                .getIdSucursal() == null) {

            resultado.rejectValue(
                    "sucursal",
                    "sucursal.obligatoria",
                    "Debe seleccionar una sucursal."
            );
        }
    }


    /**
     * Busca el rol seleccionado dentro del catálogo.
     */
    private Rol buscarRolPorId(
            Long idRol
    ) {

        if (idRol == null) {
            return null;
        }

        return rolService
                .listarTodos()
                .stream()
                .filter(rol ->
                        Objects.equals(
                                rol.getIdRol(),
                                idRol
                        )
                )
                .findFirst()
                .orElse(null);
    }


    /**
     * Comprueba si el rol corresponde a Médico.
     */
    private boolean esRolMedico(
            Rol rol
    ) {

        return rol != null
                && rol.getNombreRol() != null
                && rol.getNombreRol()
                .trim()
                .equalsIgnoreCase(
                        ROL_MEDICO
                );
    }


    /**
     * Limpia y normaliza los campos del formulario.
     */
    private void limpiarDatosFormulario(
            Usuario usuario
    ) {

        usuario.setNombreCompleto(
                limpiarCampoOpcional(
                        usuario.getNombreCompleto()
                )
        );

        usuario.setNombreUsuario(
                limpiarCampoOpcional(
                        usuario.getNombreUsuario()
                )
        );

        String correo =
                limpiarCampoOpcional(
                        usuario.getCorreoElectronico()
                );

        if (correo != null) {
            correo = correo.toLowerCase();
        }

        usuario.setCorreoElectronico(
                correo
        );

        usuario.setDpi(
                limpiarCampoOpcional(
                        usuario.getDpi()
                )
        );

        usuario.setTelefono(
                limpiarCampoOpcional(
                        usuario.getTelefono()
                )
        );

        usuario.setNit(
                limpiarCampoOpcional(
                        usuario.getNit()
                )
        );

        usuario.setNumeroSeguro(
                limpiarCampoOpcional(
                        usuario.getNumeroSeguro()
                )
        );
    }


    /**
     * Prepara nuevamente el formulario cuando existen
     * errores de validación.
     */
    private void prepararFormularioConErrores(
            Usuario usuario,
            boolean modoEdicion,
            HttpSession session,
            Model modelo
    ) {

        /*
         * No muestra el hash BCrypt cuando se vuelve
         * al formulario de edición.
         */
        if (modoEdicion
                && pareceHashBCrypt(
                usuario.getContrasena()
        )) {

            usuario.setContrasena("");
        }

        modelo.addAttribute(
                "usuario",
                usuario
        );

        modelo.addAttribute(
                "modoEdicion",
                modoEdicion
        );

        cargarCatalogos(modelo);

        agregarDatosAdministrador(
                modelo,
                session
        );
    }


    /**
     * Carga los catálogos necesarios para el formulario.
     */
    private void cargarCatalogos(
            Model modelo
    ) {


// =====================================================
// CU-14 - MOSTRAR ÚNICAMENTE ROLES ACTIVOS
// =====================================================
//
// Evita que los roles desactivados aparezcan
// al registrar o editar usuarios.
//
// La validación definitiva también está
// implementada en UsuarioServiceImpl.
// =====================================================

        modelo.addAttribute(
                "roles",
                rolService.listarActivos()
        );


        modelo.addAttribute(
                "sucursales",
                sucursalService.listarTodas()
        );

        modelo.addAttribute(
                "especialidades",
                especialidadService.listarTodas()
        );
    }


    /**
     * Comprueba que exista una sesión administrativa válida.
     */
    private boolean sesionAdministradorValida(
            HttpSession session
    ) {

        if (session == null
                || session.getAttribute(
                SESION_ID_ADMINISTRADOR
        ) == null) {

            return false;
        }

        Object rolSesion =
                session.getAttribute(
                        SESION_ROL_ADMINISTRADOR
                );

        if (rolSesion == null) {
            return false;
        }

        String nombreRol =
                rolSesion.toString().trim();

        return nombreRol.equalsIgnoreCase(
                ROL_ADMINISTRADOR
        ) || nombreRol.equalsIgnoreCase(
                ROL_ADMIN
        );
    }


    /**
     * Agrega información del administrador al modelo.
     */
    private void agregarDatosAdministrador(
            Model modelo,
            HttpSession session
    ) {

        modelo.addAttribute(
                "nombreAdministrador",
                session.getAttribute(
                        SESION_NOMBRE_ADMINISTRADOR
                )
        );
    }


    /**
     * =====================================================
     * REGISTRAR AUDITORÍA DE USUARIOS
     * =====================================================
     *
     * Registra quién realizó la acción y sobre qué usuario
     * se realizó.
     */
    private void registrarAuditoriaUsuario(
            HttpSession session,
            String accion,
            Usuario usuarioAfectado,
            String descripcion
    ) {

        Long idAdministrador =
                obtenerLongSesion(
                        session.getAttribute(
                                SESION_ID_ADMINISTRADOR
                        )
                );

        String nombreUsuarioAdministrador =
                obtenerTextoSesion(
                        session.getAttribute(
                                SESION_USUARIO_ADMINISTRADOR
                        )
                );

        /*
         * Respaldo para sesiones antiguas donde todavía
         * no estuviera disponible nombreUsuarioAdministrador.
         */
        if (nombreUsuarioAdministrador == null) {

            nombreUsuarioAdministrador =
                    obtenerTextoSesion(
                            session.getAttribute(
                                    SESION_NOMBRE_ADMINISTRADOR
                            )
                    );
        }

        String rolAdministrador =
                obtenerTextoSesion(
                        session.getAttribute(
                                SESION_ROL_ADMINISTRADOR
                        )
                );

        Long idSucursal =
                obtenerLongSesion(
                        session.getAttribute(
                                SESION_ID_SUCURSAL
                        )
                );

        String nombreSucursal =
                obtenerTextoSesion(
                        session.getAttribute(
                                SESION_NOMBRE_SUCURSAL
                        )
                );

        auditoriaService.registrar(
                idAdministrador,
                nombreUsuarioAdministrador,
                rolAdministrador,
                idSucursal,
                nombreSucursal != null
                        ? nombreSucursal
                        : "Sin sucursal",
                "USUARIOS",
                accion,
                "USUARIO",
                usuarioAfectado != null
                        ? usuarioAfectado.getIdUsuario()
                        : null,
                descripcion
        );
    }


    /**
     * Convierte un valor numérico almacenado en sesión
     * en Long.
     */
    private Long obtenerLongSesion(
            Object valor
    ) {

        if (valor instanceof Number numero) {

            return numero.longValue();
        }

        return null;
    }


    /**
     * Convierte un valor de sesión en texto.
     */
    private String obtenerTextoSesion(
            Object valor
    ) {

        if (valor == null) {

            return null;
        }

        String texto =
                valor.toString().trim();

        return texto.isEmpty()
                ? null
                : texto;
    }


    /**
     * Agrega el mensaje mostrado cuando se intenta entrar
     * sin sesión administrativa.
     */
    private void agregarErrorAcceso(
            RedirectAttributes redirectAttributes
    ) {

        redirectAttributes.addFlashAttribute(
                "error",
                "Debe iniciar sesión como administrador "
                        + "para ingresar al mantenimiento "
                        + "de usuarios."
        );
    }


    /**
     * Convierte un campo vacío en null.
     */
    private String limpiarCampoOpcional(
            String valor
    ) {

        if (valor == null
                || valor.trim().isEmpty()) {

            return null;
        }

        return valor.trim()
                .replaceAll("\\s+", " ");
    }


    /**
     * Comprueba si un texto es null o está vacío.
     */
    private boolean esTextoVacio(
            String valor
    ) {

        return valor == null
                || valor.trim().isEmpty();
    }


    /**
     * Comprueba si el valor parece un hash BCrypt.
     */
    private boolean pareceHashBCrypt(
            String valor
    ) {

        return valor != null
                && valor.matches(
                "^\\$2[aby]\\$\\d{2}\\$.*"
        );
    }
}
