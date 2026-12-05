
package com.hospital.sistemahospitalario.config;

import com.hospital.sistemahospitalario.service.EstadoCitaCatalogoService;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * =========================================================
 * CU-14 - INICIALIZACIÓN DEL CATÁLOGO DE ESTADOS DE CITA
 * =========================================================
 *
 * Registra en PostgreSQL los estados definidos
 * en Cita.EstadoCita cuando todavía no existen.
 *
 * SEGURIDAD:
 *
 * - No modifica la entidad Cita.
 * - No cambia los estados de las citas existentes.
 * - No sobrescribe nombres o descripciones editadas.
 * - No elimina registros del catálogo.
 *
 * Se ejecuta al iniciar Spring Boot.
 *
 * =========================================================
 */
@Configuration
public class EstadoCitaCatalogoInitializer {

    // =====================================================
    // INICIALIZAR CATÁLOGO
    // =====================================================

    @Bean
    public ApplicationRunner inicializarCatalogoEstadosCita(
            EstadoCitaCatalogoService estadoCitaCatalogoService
    ) {

        return argumentos -> {

            estadoCitaCatalogoService.inicializarEstados();

        };
    }
}
