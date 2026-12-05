package com.hospital.sistemahospitalario.config;

import com.hospital.sistemahospitalario.model.TarjetaSimulada;
import com.hospital.sistemahospitalario.model.TarjetaSimulada.ResultadoSimulado;
import com.hospital.sistemahospitalario.repository.TarjetaSimuladaRepository;
import com.hospital.sistemahospitalario.service.PasarelaPagoSimuladaService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * =========================================================
 * CARGADOR DE DATOS: Tarjetas Simuladas
 * =========================================================
 * Registra automáticamente tarjetas completamente ficticias
 * para probar el CU-04.
 *
 * Estas tarjetas:
 *
 * - NO pertenecen a personas reales.
 * - NO corresponden a cuentas bancarias reales.
 * - Se utilizan exclusivamente dentro del proyecto.
 * - Cumplen el algoritmo de Luhn para poder probar
 *   correctamente la validación.
 * - El número completo NO se almacena en PostgreSQL.
 * - PostgreSQL únicamente recibe el SHA-256 y los
 *   últimos cuatro dígitos.
 *
 * Se crean cuatro escenarios:
 *
 * 1. APROBADO.
 * 2. RECHAZO_BANCARIO.
 * 3. ERROR_PROCESAMIENTO.
 * 4. ERROR_COMUNICACION.
 *
 * =========================================================
 */
@Component
public class TarjetasSimuladasDataLoader
        implements CommandLineRunner {

    private final TarjetaSimuladaRepository
            tarjetaSimuladaRepository;

    private final PasarelaPagoSimuladaService
            pasarelaPagoSimuladaService;

    public TarjetasSimuladasDataLoader(
            TarjetaSimuladaRepository tarjetaSimuladaRepository,
            PasarelaPagoSimuladaService pasarelaPagoSimuladaService
    ) {

        this.tarjetaSimuladaRepository =
                tarjetaSimuladaRepository;

        this.pasarelaPagoSimuladaService =
                pasarelaPagoSimuladaService;
    }

    /**
     * Se ejecuta automáticamente cuando Spring Boot
     * termina de iniciar.
     */
    @Override
    @Transactional
    public void run(
            String... args
    ) {

        /*
         * =================================================
         * TARJETA 1
         * Pago aprobado.
         * =================================================
         */
        registrarTarjetaSiNoExiste(
                "9999000000000012",
                "PACIENTE PRUEBA",
                12,
                2030,
                ResultadoSimulado.APROBADO
        );

        /*
         * =================================================
         * TARJETA 2
         * Simula rechazo bancario.
         * =================================================
         */
        registrarTarjetaSiNoExiste(
                "9999000000000020",
                "PACIENTE PRUEBA",
                12,
                2030,
                ResultadoSimulado.RECHAZO_BANCARIO
        );

        /*
         * =================================================
         * TARJETA 3
         * Simula error durante el procesamiento.
         * =================================================
         */
        registrarTarjetaSiNoExiste(
                "9999000000000038",
                "PACIENTE PRUEBA",
                12,
                2030,
                ResultadoSimulado.ERROR_PROCESAMIENTO
        );

        /*
         * =================================================
         * TARJETA 4
         * Simula error de comunicación.
         * =================================================
         */
        registrarTarjetaSiNoExiste(
                "9999000000000046",
                "PACIENTE PRUEBA",
                12,
                2030,
                ResultadoSimulado.ERROR_COMUNICACION
        );
    }

    /**
     * Registra una tarjeta únicamente cuando todavía
     * no existe su hash en PostgreSQL.
     *
     * De esta manera podemos reiniciar la aplicación
     * todas las veces necesarias sin duplicar registros.
     */
    private void registrarTarjetaSiNoExiste(
            String numeroTarjeta,
            String nombreTitular,
            Integer mesVencimiento,
            Integer anioVencimiento,
            ResultadoSimulado resultado
    ) {

        /*
         * Convierte el número ficticio a SHA-256.
         */
        String numeroHash =
                pasarelaPagoSimuladaService
                        .generarHashTarjeta(
                                numeroTarjeta
                        );

        /*
         * Evita duplicados.
         */
        if (tarjetaSimuladaRepository
                .existsByNumeroHash(
                        numeroHash
                )) {

            return;
        }

        /*
         * Obtiene solamente los últimos cuatro dígitos.
         */
        String ultimos4 =
                numeroTarjeta.substring(
                        numeroTarjeta.length() - 4
                );

        TarjetaSimulada tarjeta =
                new TarjetaSimulada(
                        numeroHash,
                        ultimos4,
                        nombreTitular,
                        mesVencimiento,
                        anioVencimiento,
                        resultado
                );

        tarjetaSimuladaRepository.save(
                tarjeta
        );
    }
}