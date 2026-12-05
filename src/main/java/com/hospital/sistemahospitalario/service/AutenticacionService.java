package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Usuario;

import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Autenticación
 * =========================================================
 *
 * Define las operaciones necesarias para autenticar
 * usuarios del Sistema Hospitalario.
 *
 * Permite:
 *
 * - Autenticación general por usuario y contraseña.
 * - Autenticación específica de pacientes.
 * - Autenticación específica de administradores.
 * - Verificación de pacientes mediante DPI.
 *
 * El LoginController utiliza autenticarUsuario()
 * para identificar posteriormente el rol y redirigir
 * al módulo correspondiente.
 * =========================================================
 */
public interface AutenticacionService {

    // =====================================================
    // AUTENTICACIÓN GENERAL
    // =====================================================

    /**
     * Autentica cualquier usuario válido del sistema.
     *
     * Comprueba:
     *
     * - Nombre de usuario obligatorio.
     * - Contraseña obligatoria.
     * - Usuario existente.
     * - Cuenta activa.
     * - Contraseña BCrypt correcta.
     * - Rol asignado.
     *
     * La autorización por rol se realiza posteriormente.
     */
    Usuario autenticarUsuario(
            String nombreUsuario,
            String contrasena
    );

    // =====================================================
    // PACIENTE
    // =====================================================

    Usuario autenticarPaciente(
            String nombreUsuario,
            String contrasena
    );

    // =====================================================
    // ADMINISTRADOR
    // =====================================================

    Usuario autenticarAdministrador(
            String nombreUsuario,
            String contrasena
    );

    // =====================================================
    // BÚSQUEDA POR DPI
    // =====================================================

    Optional<Usuario> buscarPacientePorDpi(
            String dpi
    );
}