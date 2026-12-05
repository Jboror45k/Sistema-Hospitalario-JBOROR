package com.hospital.sistemahospitalario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * DTO: RegistroExternoDTO
 * =========================================================
 * Recibe y valida los datos enviados desde el formulario
 * público de registro de pacientes.
 *
 * Se utiliza un DTO separado porque algunos datos que son
 * opcionales para usuarios internos son obligatorios para
 * los pacientes que se registran desde el portal.
 * =========================================================
 */
public class RegistroExternoDTO {

    /**
     * Nombre completo del paciente.
     */
    @Pattern(
            regexp = "^(?=.{10,100}$)[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$",
            message = "El nombre es obligatorio, debe contener entre 10 y 100 caracteres y únicamente letras."
    )
    private String nombreCompleto;

    /**
     * DPI obligatorio y compuesto por 13 números.
     */
    @NotBlank(
            message = "El DPI es obligatorio."
    )
    @Pattern(
            regexp = "^[0-9]{13}$",
            message = "El DPI debe contener exactamente 13 dígitos numéricos."
    )
    private String dpi;

    /**
     * NIT obligatorio.
     *
     * Se mantiene la misma regla utilizada actualmente
     * por la entidad Usuario.
     */
    @NotBlank(
            message = "El NIT es obligatorio."
    )
    @Pattern(
            regexp = "^[a-zA-Z0-9]{8,9}$",
            message = "El NIT debe contener entre 8 y 9 caracteres alfanuméricos."
    )
    private String nit;

    /**
     * Teléfono obligatorio de 8 dígitos.
     */
    @NotBlank(
            message = "El número de teléfono es obligatorio."
    )
    @Pattern(
            regexp = "^[0-9]{8}$",
            message = "El teléfono debe contener exactamente 8 dígitos numéricos."
    )
    private String telefono;

    /**
     * Número de afiliación al seguro.
     *
     * Este campo es opcional.
     */
    @Pattern(
            regexp = "^$|^[0-9]{5,50}$",
            message = "El número de seguro debe contener entre 5 y 50 dígitos numéricos."
    )
    private String numeroSeguro;

    /**
     * Correo electrónico obligatorio.
     */
    @NotBlank(
            message = "El correo electrónico es obligatorio."
    )
    @Email(
            message = "El formato del correo electrónico no es válido."
    )
    @Size(
            max = 150,
            message = "El correo electrónico no puede exceder los 150 caracteres."
    )
    private String correoElectronico;

    /**
     * Nombre de usuario para iniciar sesión.
     */
    @Pattern(
            regexp = "^[a-zA-Z0-9]{8,9}$",
            message = "El usuario es obligatorio y debe contener entre 8 y 9 caracteres alfanuméricos."
    )
    private String nombreUsuario;

    /**
     * Contraseña del paciente.
     */
    @Pattern(
            regexp = "^(?=.*\\S).{12,100}$",
            message = "La contraseña es obligatoria y debe contener entre 12 y 100 caracteres."
    )
    private String contrasena;

    /**
     * Confirmación de contraseña.
     *
     * No aparece expresamente en el documento, pero evita
     * que el paciente registre accidentalmente una
     * contraseña diferente a la que pretendía escribir.
     */
    @NotBlank(
            message = "Debe confirmar la contraseña."
    )
    private String confirmarContrasena;

    public RegistroExternoDTO() {
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(String nombreCompleto) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getDpi() {
        return dpi;
    }

    public void setDpi(String dpi) {
        this.dpi = dpi;
    }

    public String getNit() {
        return nit;
    }

    public void setNit(String nit) {
        this.nit = nit;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getNumeroSeguro() {
        return numeroSeguro;
    }

    public void setNumeroSeguro(String numeroSeguro) {
        this.numeroSeguro = numeroSeguro;
    }

    public String getCorreoElectronico() {
        return correoElectronico;
    }

    public void setCorreoElectronico(String correoElectronico) {
        this.correoElectronico = correoElectronico;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public String getConfirmarContrasena() {
        return confirmarContrasena;
    }

    public void setConfirmarContrasena(String confirmarContrasena) {
        this.confirmarContrasena = confirmarContrasena;
    }
}