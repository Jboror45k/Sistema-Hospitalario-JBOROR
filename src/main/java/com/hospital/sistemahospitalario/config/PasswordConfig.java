package com.hospital.sistemahospitalario.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * =========================================================
 * CONFIGURACIÓN: Contraseñas
 * =========================================================
 * Declara el codificador BCrypt que utilizará el sistema
 * para almacenar las contraseñas de forma segura.
 *
 * Las contraseñas no podrán guardarse como texto visible
 * dentro de PostgreSQL.
 * =========================================================
 */
@Configuration
public class PasswordConfig {

    /**
     * Registra PasswordEncoder como componente administrado
     * por Spring.
     *+
     * BCrypt genera un hash diferente incluso cuando dos
     * usuarios utilizan la misma contraseña.
     *
     * @return codificador BCrypt
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}