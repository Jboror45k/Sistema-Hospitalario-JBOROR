package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.RegistroExternoDTO;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.service.CorreoService;
import com.hospital.sistemahospitalario.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * =========================================================
 * CONTROLADOR: Registro de usuarios externos
 * =========================================================
 * Gestiona el formulario público mediante el cual un
 * paciente puede crear una cuenta en el sistema.
 *
 * Corresponde al:
 * CU-02 Registro de Usuarios Externos.
 * =========================================================
 */
@Controller
public class RegistroController {

    private final UsuarioService usuarioService;
    private final CorreoService correoService;

    /**
     * Spring Boot inyecta automáticamente los servicios
     * mediante este constructor.
     */
    public RegistroController(
            UsuarioService usuarioService,
            CorreoService correoService
    ) {
        this.usuarioService = usuarioService;
        this.correoService = correoService;
    }

    /**
     * =====================================================
     * MOSTRAR FORMULARIO DE REGISTRO
     * =====================================================
     *
     * Puede recibir un DPI desde el portal:
     *
     * /registro?dpi=1234567890123
     */
    @GetMapping("/registro")
    public String mostrarFormularioRegistro(

            @RequestParam(
                    name = "dpi",
                    required = false
            )
            String dpi,

            Model modelo
    ) {

        /*
         * No reemplaza el formulario cuando viene de una
         * redirección con información previamente ingresada.
         */
        if (!modelo.containsAttribute("registro")) {

            RegistroExternoDTO registro =
                    new RegistroExternoDTO();

            /*
             * Si el DPI proviene del portal y contiene
             * exactamente 13 dígitos, se coloca de forma
             * automática dentro del formulario.
             */
            if (
                    dpi != null
                            && dpi.trim()
                            .matches("\\d{13}")
            ) {

                registro.setDpi(
                        dpi.trim()
                );
            }

            modelo.addAttribute(
                    "registro",
                    registro
            );
        }

        return "registro";
    }

    /**
     * =====================================================
     * PROCESAR REGISTRO
     * =====================================================
     * Procesa los datos enviados desde el formulario
     * público de registro.
     */
    @PostMapping("/registro")
    public String registrarUsuarioExterno(

            @Valid
            @ModelAttribute("registro")
            RegistroExternoDTO registro,

            BindingResult resultadoValidacion,

            RedirectAttributes redirectAttributes
    ) {

        /*
         * Limpia espacios innecesarios antes de realizar
         * las validaciones.
         */
        limpiarDatosRegistro(registro);

        /*
         * Valida que la contraseña y su confirmación
         * sean iguales.
         */
        if (
                registro.getContrasena() != null
                        && registro.getConfirmarContrasena() != null
                        && !registro.getContrasena().equals(
                        registro.getConfirmarContrasena()
                )
        ) {

            resultadoValidacion.rejectValue(
                    "confirmarContrasena",
                    "contrasena.noCoincide",
                    "La contraseña y su confirmación no coinciden."
            );
        }

        /*
         * FA02:
         * Comprueba si el DPI ya está registrado.
         */
        if (
                registro.getDpi() != null
                        && !registro.getDpi().isEmpty()
                        && usuarioService.existeDpi(
                        registro.getDpi()
                )
        ) {

            resultadoValidacion.rejectValue(
                    "dpi",
                    "dpi.duplicado",
                    "Ya existe una cuenta registrada con este número de DPI. "
                            + "Si ya tiene cuenta, inicie sesión."
            );
        }

        /*
         * FA03:
         * Comprueba si el correo electrónico ya está
         * asociado con otra cuenta.
         */
        if (
                registro.getCorreoElectronico() != null
                        && !registro.getCorreoElectronico()
                        .isEmpty()
                        && usuarioService
                        .existeCorreoElectronico(
                                registro.getCorreoElectronico()
                        )
        ) {

            resultadoValidacion.rejectValue(
                    "correoElectronico",
                    "correo.duplicado",
                    "Ya existe una cuenta registrada con este correo electrónico."
            );
        }

        /*
         * Comprueba si el nombre de usuario ya existe.
         */
        if (
                registro.getNombreUsuario() != null
                        && !registro.getNombreUsuario()
                        .isEmpty()
                        && usuarioService
                        .existeNombreUsuario(
                                registro.getNombreUsuario()
                        )
        ) {

            resultadoValidacion.rejectValue(
                    "nombreUsuario",
                    "usuario.duplicado",
                    "El nombre de usuario ya está registrado."
            );
        }

        /*
         * Si existen errores, vuelve directamente al
         * formulario conservando la información ingresada.
         *
         * Las contraseñas se limpian por seguridad.
         */
        if (resultadoValidacion.hasErrors()) {

            limpiarContrasenas(registro);

            return "registro";
        }

        try {

            /*
             * Registra al paciente en PostgreSQL con:
             *
             * - Rol Paciente.
             * - Sucursal predeterminada.
             * - Estado activo.
             * - Contraseña protegida con BCrypt.
             */
            Usuario pacienteRegistrado =
                    usuarioService
                            .registrarUsuarioExterno(
                                    registro
                            );

            /*
             * Después de registrar la cuenta, intenta enviar
             * el correo de bienvenida.
             */
            try {

                correoService.enviarCorreoBienvenida(
                        pacienteRegistrado
                                .getCorreoElectronico(),
                        pacienteRegistrado
                                .getNombreCompleto()
                );

                redirectAttributes.addFlashAttribute(
                        "mensaje",
                        "¡Registro exitoso! Su cuenta fue creada "
                                + "y el correo de bienvenida fue enviado. "
                                + "Ya puede iniciar sesión."
                );

            } catch (
                    MailException
                    | IllegalArgumentException ex
            ) {

                /*
                 * Si falla el correo, la cuenta permanece
                 * registrada correctamente.
                 */
                redirectAttributes.addFlashAttribute(
                        "mensaje",
                        "¡Registro exitoso! Su cuenta fue creada. "
                                + "Ya puede iniciar sesión con sus credenciales."
                );
            }

            /*
             * Después del registro exitoso, redirige
             * directamente al inicio de sesión.
             */
            return "redirect:/login";

        } catch (DataIntegrityViolationException ex) {

            /*
             * Protección adicional contra registros
             * duplicados simultáneos.
             */
            limpiarContrasenas(registro);

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No fue posible completar el registro porque "
                            + "el DPI, el correo electrónico o el nombre "
                            + "de usuario ya está registrado."
            );

            redirectAttributes.addFlashAttribute(
                    "registro",
                    registro
            );

            return "redirect:/registro";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            /*
             * Controla errores de reglas de negocio.
             */
            limpiarContrasenas(registro);

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            redirectAttributes.addFlashAttribute(
                    "registro",
                    registro
            );

            return "redirect:/registro";
        }
    }

    /**
     * Limpia espacios y normaliza algunos datos antes
     * de realizar las validaciones y el registro.
     */
    private void limpiarDatosRegistro(
            RegistroExternoDTO registro
    ) {

        if (registro == null) {
            return;
        }

        if (registro.getNombreCompleto() != null) {

            registro.setNombreCompleto(
                    registro.getNombreCompleto()
                            .trim()
                            .replaceAll("\\s+", " ")
            );
        }

        if (registro.getDpi() != null) {

            registro.setDpi(
                    registro.getDpi().trim()
            );
        }

        if (registro.getTelefono() != null) {

            registro.setTelefono(
                    registro.getTelefono().trim()
            );
        }

        if (registro.getCorreoElectronico() != null) {

            registro.setCorreoElectronico(
                    registro.getCorreoElectronico()
                            .trim()
                            .toLowerCase()
            );
        }

        if (registro.getNombreUsuario() != null) {

            registro.setNombreUsuario(
                    registro.getNombreUsuario()
                            .trim()
            );
        }
    }

    /**
     * Limpia las contraseñas cuando el registro no pudo
     * completarse, para evitar mostrarlas nuevamente.
     */
    private void limpiarContrasenas(
            RegistroExternoDTO registro
    ) {

        if (registro == null) {
            return;
        }

        registro.setContrasena(null);
        registro.setConfirmarContrasena(null);
    }
}