package com.hospital.sistemahospitalario.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * =========================================================
 * DTO: Inicio de sesión
 * =========================================================
 * Transporta las credenciales ingresadas por el paciente
 * desde la pantalla de login hacia el controlador.
 *
 * Este DTO no crea ninguna tabla en PostgreSQL.
 * =========================================================
 */
public class LoginDTO {

    /**
     * Nombre de usuario registrado.
     */
    @NotBlank(
            message = "El nombre de usuario es obligatorio."
    )
    private String nombreUsuario;

    /**
     * Contraseña ingresada por el paciente.
     */
    @NotBlank(
            message = "La contraseña es obligatoria."
    )
    private String contrasena;

    /**
     * Constructor vacío requerido por Spring.
     */
    public LoginDTO() {
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(
            String nombreUsuario
    ) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(
            String contrasena
    ) {
        this.contrasena = contrasena;
    }
}