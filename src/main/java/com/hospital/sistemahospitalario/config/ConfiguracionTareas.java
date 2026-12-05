package com.hospital.sistemahospitalario.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * =========================================================
 * CONFIGURACIÓN: Tareas programadas
 * =========================================================
 * Habilita la ejecución automática de procesos periódicos
 * dentro del Sistema Hospitalario.
 *
 * Se utilizará para revisar y liberar las citas pendientes
 * cuyo tiempo de pago haya expirado.
 * =========================================================
 */
@Configuration
@EnableScheduling
public class ConfiguracionTareas {
}