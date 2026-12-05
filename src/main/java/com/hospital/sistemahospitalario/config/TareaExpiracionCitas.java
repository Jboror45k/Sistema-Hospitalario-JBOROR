package com.hospital.sistemahospitalario.config;

import com.hospital.sistemahospitalario.service.CitaService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * =========================================================
 * TAREA PROGRAMADA: Expiración de citas
 * =========================================================
 * Revisa periódicamente las citas que continúan en estado
 * PENDIENTE_PAGO después de superar los cinco minutos.
 *
 * Cuando una cita vence:
 *
 * - Cambia su estado a EXPIRADA.
 * - Libera el horario reservado.
 * - El horario vuelve a quedar DISPONIBLE.
 *
 * La tarea funciona aunque el paciente cierre el navegador.
 * =========================================================
 */
@Component
public class TareaExpiracionCitas {

    private final CitaService citaService;

    /**
     * Spring Boot inyecta automáticamente el servicio.
     */
    public TareaExpiracionCitas(
            CitaService citaService
    ) {
        this.citaService = citaService;
    }

    /**
     * Ejecuta la revisión cada 60 segundos.
     *
     * initialDelay:
     * Espera 10 segundos después de iniciar la aplicación
     * antes de ejecutar la primera revisión.
     *
     * fixedDelay:
     * Espera 60 segundos después de terminar una revisión
     * para realizar la siguiente.
     */
    @Scheduled(
            initialDelay = 10_000,
            fixedDelay = 60_000
    )
    public void revisarCitasVencidas() {

        citaService.expirarCitasPendientes();
    }
}