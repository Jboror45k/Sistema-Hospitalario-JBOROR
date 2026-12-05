package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.PagoDTO;
import com.hospital.sistemahospitalario.model.TarjetaSimulada;
import com.hospital.sistemahospitalario.model.TarjetaSimulada.ResultadoSimulado;
import com.hospital.sistemahospitalario.repository.TarjetaSimuladaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.Locale;

/**
 * =========================================================
 * IMPLEMENTACIÓN: Pasarela de Pago Simulada
 * =========================================================
 * Simula el comportamiento de una pasarela bancaria para
 * el CU-04.
 *
 * IMPORTANTE:
 *
 * - No se conecta con ningún banco real.
 * - Únicamente utiliza tarjetas ficticias de prueba.
 * - Nunca almacena CVV.
 * - Nunca almacena el número completo de tarjeta.
 * - El número se convierte a SHA-256 antes de consultar
 *   PostgreSQL.
 *
 * Flujo:
 *
 * 1. Valida número de tarjeta.
 * 2. Valida algoritmo de Luhn.
 * 3. Valida titular.
 * 4. Valida vencimiento.
 * 5. Valida formato del CVV.
 * 6. Genera SHA-256 del número.
 * 7. Busca la tarjeta simulada.
 * 8. Comprueba titular y vencimiento.
 * 9. Devuelve el resultado simulado.
 * =========================================================
 */
@Service
public class PasarelaPagoSimuladaServiceImpl
        implements PasarelaPagoSimuladaService {

    private final TarjetaSimuladaRepository
            tarjetaSimuladaRepository;

    /**
     * Inyección del repositorio.
     */
    public PasarelaPagoSimuladaServiceImpl(
            TarjetaSimuladaRepository tarjetaSimuladaRepository
    ) {

        this.tarjetaSimuladaRepository =
                tarjetaSimuladaRepository;
    }

    /**
     * =====================================================
     * PROCESAR PAGO SIMULADO
     * =====================================================
     */
    @Override
    @Transactional(readOnly = true)
    public ResultadoSimulado procesarPago(
            PagoDTO pagoDTO
    ) {

        if (pagoDTO == null) {

            throw new IllegalArgumentException(
                    "Los datos del pago son obligatorios."
            );
        }

        /*
         * =================================================
         * NORMALIZAR DATOS
         * =================================================
         */

        String numeroTarjeta =
                limpiarNumeroTarjeta(
                        pagoDTO.getNumeroTarjeta()
                );

        String nombreTitular =
                normalizarTitular(
                        pagoDTO.getNombreTitular()
                );

        String vencimiento =
                pagoDTO.getVencimiento() == null
                        ? null
                        : pagoDTO
                        .getVencimiento()
                        .trim();

        String cvv =
                pagoDTO.getCvv() == null
                        ? null
                        : pagoDTO
                        .getCvv()
                        .trim();

        /*
         * =================================================
         * VALIDACIONES DEL FORMULARIO
         * =================================================
         */

        validarNumeroTarjeta(
                numeroTarjeta
        );

        /*
         * Validación Luhn.
         */
        if (!validarLuhn(
                numeroTarjeta
        )) {

            throw new IllegalArgumentException(
                    "El número de tarjeta no es válido."
            );
        }

        /*
         * Validación del vencimiento.
         */
        DatosVencimiento datosVencimiento =
                validarYConvertirVencimiento(
                        vencimiento
                );

        /*
         * El CVV se valida solamente por formato.
         *
         * NUNCA se almacena.
         * NUNCA se compara contra PostgreSQL.
         */
        validarCvv(
                cvv
        );

        /*
         * =================================================
         * IDENTIFICAR TARJETA SIMULADA
         * =================================================
         */

        String numeroHash =
                generarHashTarjeta(
                        numeroTarjeta
                );

        TarjetaSimulada tarjeta =
                tarjetaSimuladaRepository
                        .findByNumeroHashAndActivaTrue(
                                numeroHash
                        )
                        .orElse(null);

        /*
         * Una tarjeta que no existe dentro del simulador
         * se interpreta como rechazo bancario.
         */
        if (tarjeta == null) {

            return ResultadoSimulado
                    .RECHAZO_BANCARIO;
        }

        /*
         * =================================================
         * VALIDAR TITULAR CONTRA TARJETA SIMULADA
         * =================================================
         */

        if (tarjeta.getNombreTitular() == null) {

            return ResultadoSimulado
                    .RECHAZO_BANCARIO;
        }

        String titularGuardado =
                normalizarTitularGuardado(
                        tarjeta.getNombreTitular()
                );

        if (!titularGuardado.equals(
                nombreTitular
        )) {

            return ResultadoSimulado
                    .RECHAZO_BANCARIO;
        }

        /*
         * =================================================
         * VALIDAR VENCIMIENTO CONTRA TARJETA SIMULADA
         * =================================================
         */

        if (tarjeta.getMesVencimiento() == null
                || tarjeta.getAnioVencimiento() == null) {

            return ResultadoSimulado
                    .ERROR_PROCESAMIENTO;
        }

        if (!datosVencimiento.mes()
                .equals(
                        tarjeta.getMesVencimiento()
                )
                || !datosVencimiento.anio()
                .equals(
                        tarjeta.getAnioVencimiento()
                )) {

            return ResultadoSimulado
                    .RECHAZO_BANCARIO;
        }

        /*
         * =================================================
         * RESULTADO SIMULADO
         * =================================================
         *
         * Puede ser:
         *
         * APROBADO
         * RECHAZO_BANCARIO
         * ERROR_PROCESAMIENTO
         * ERROR_COMUNICACION
         */

        ResultadoSimulado resultado =
                tarjeta.getResultadoSimulado();

        if (resultado == null) {

            return ResultadoSimulado
                    .ERROR_PROCESAMIENTO;
        }

        return resultado;
    }

    /**
     * =====================================================
     * VALIDACIÓN LUHN
     * =====================================================
     */
    @Override
    public boolean validarLuhn(
            String numeroTarjeta
    ) {

        String numeroLimpio =
                limpiarNumeroTarjeta(
                        numeroTarjeta
                );

        if (numeroLimpio == null
                || !numeroLimpio.matches(
                "\\d{13,19}"
        )) {

            return false;
        }

        int suma = 0;

        boolean duplicar =
                false;

        /*
         * Se recorre desde el último dígito hacia
         * la izquierda.
         */
        for (
                int i =
                numeroLimpio.length() - 1;
                i >= 0;
                i--
        ) {

            int digito =
                    numeroLimpio.charAt(i)
                            - '0';

            if (duplicar) {

                digito *= 2;

                if (digito > 9) {

                    digito -= 9;
                }
            }

            suma += digito;

            duplicar =
                    !duplicar;
        }

        return suma % 10 == 0;
    }

    /**
     * =====================================================
     * GENERAR SHA-256
     * =====================================================
     *
     * Convierte el número ficticio en un identificador
     * hexadecimal de 64 caracteres.
     */
    @Override
    public String generarHashTarjeta(
            String numeroTarjeta
    ) {

        String numeroLimpio =
                limpiarNumeroTarjeta(
                        numeroTarjeta
                );

        validarNumeroTarjeta(
                numeroLimpio
        );

        try {

            MessageDigest digest =
                    MessageDigest.getInstance(
                            "SHA-256"
                    );

            byte[] hash =
                    digest.digest(
                            numeroLimpio.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            StringBuilder hexadecimal =
                    new StringBuilder();

            for (byte valor : hash) {

                String textoHexadecimal =
                        Integer.toHexString(
                                0xff & valor
                        );

                if (textoHexadecimal.length() == 1) {

                    hexadecimal.append(
                            '0'
                    );
                }

                hexadecimal.append(
                        textoHexadecimal
                );
            }

            return hexadecimal.toString();

        } catch (NoSuchAlgorithmException ex) {

            throw new IllegalStateException(
                    "No fue posible generar el identificador "
                            + "seguro de la tarjeta.",
                    ex
            );
        }
    }

    /**
     * =====================================================
     * VALIDAR NÚMERO DE TARJETA
     * =====================================================
     */
    private void validarNumeroTarjeta(
            String numeroTarjeta
    ) {

        if (numeroTarjeta == null
                || numeroTarjeta.isBlank()) {

            throw new IllegalArgumentException(
                    "El número de tarjeta es obligatorio."
            );
        }

        if (!numeroTarjeta.matches(
                "\\d{13,19}"
        )) {

            throw new IllegalArgumentException(
                    "El número de tarjeta debe contener "
                            + "entre 13 y 19 dígitos."
            );
        }
    }

    /**
     * =====================================================
     * VALIDAR VENCIMIENTO
     * =====================================================
     *
     * Recibe:
     *
     * MM/AA
     *
     * Ejemplo:
     *
     * 12/30
     *
     * se transforma en:
     *
     * mes = 12
     * año = 2030
     */
    private DatosVencimiento
    validarYConvertirVencimiento(
            String vencimiento
    ) {

        if (vencimiento == null
                || vencimiento.isBlank()) {

            throw new IllegalArgumentException(
                    "La fecha de vencimiento es obligatoria."
            );
        }

        if (!vencimiento.matches(
                "^(0[1-9]|1[0-2])/\\d{2}$"
        )) {

            throw new IllegalArgumentException(
                    "Formato inválido. Use MM/AA."
            );
        }

        String[] partes =
                vencimiento.split("/");

        int mes =
                Integer.parseInt(
                        partes[0]
                );

        int anioCorto =
                Integer.parseInt(
                        partes[1]
                );

        int anioCompleto =
                2000
                        + anioCorto;

        LocalDate fechaActual =
                LocalDate.now();

        /*
         * La tarjeta es válida durante todo el mes
         * indicado.
         */
        boolean vencida =
                anioCompleto
                        < fechaActual.getYear()
                        || (
                        anioCompleto
                                == fechaActual.getYear()
                                && mes
                                < fechaActual.getMonthValue()
                );

        if (vencida) {

            throw new IllegalArgumentException(
                    "La tarjeta está vencida."
            );
        }

        return new DatosVencimiento(
                mes,
                anioCompleto
        );
    }

    /**
     * =====================================================
     * NORMALIZAR TITULAR
     * =====================================================
     */
    private String normalizarTitular(
            String nombreTitular
    ) {

        if (nombreTitular == null
                || nombreTitular.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "El nombre del titular es obligatorio."
            );
        }

        String titularLimpio =
                nombreTitular
                        .trim()
                        .replaceAll(
                                "\\s+",
                                " "
                        )
                        .toUpperCase(
                                Locale.ROOT
                        );

        if (titularLimpio.length() < 5
                || titularLimpio.length() > 100) {

            throw new IllegalArgumentException(
                    "El nombre del titular debe contener "
                            + "entre 5 y 100 caracteres."
            );
        }

        /*
         * Permite letras normales y letras con tildes.
         *
         * No permite números ni caracteres especiales.
         */
        if (!titularLimpio.matches(
                "^[\\p{L}]+(?: [\\p{L}]+)*$"
        )) {

            throw new IllegalArgumentException(
                    "El nombre del titular debe contener "
                            + "únicamente caracteres alfabéticos."
            );
        }

        return titularLimpio;
    }

    /**
     * Normaliza el titular almacenado en PostgreSQL
     * únicamente para realizar la comparación.
     */
    private String normalizarTitularGuardado(
            String nombreTitular
    ) {

        if (nombreTitular == null) {

            return "";
        }

        return nombreTitular
                .trim()
                .replaceAll(
                        "\\s+",
                        " "
                )
                .toUpperCase(
                        Locale.ROOT
                );
    }

    /**
     * =====================================================
     * VALIDAR CVV
     * =====================================================
     *
     * IMPORTANTE:
     *
     * El CVV solamente existe temporalmente mientras
     * se procesa la solicitud.
     *
     * Nunca se almacena.
     */
    private void validarCvv(
            String cvv
    ) {

        if (cvv == null
                || cvv.isBlank()) {

            throw new IllegalArgumentException(
                    "El CVV es obligatorio."
            );
        }

        if (!cvv.matches(
                "\\d{3,4}"
        )) {

            throw new IllegalArgumentException(
                    "El CVV debe contener 3 o 4 dígitos."
            );
        }
    }

    /**
     * =====================================================
     * LIMPIAR NÚMERO DE TARJETA
     * =====================================================
     *
     * El formulario puede mostrar el número separado
     * por espacios:
     *
     * 9999 0000 0000 0012
     *
     * aquí se transforma a:
     *
     * 9999000000000012
     */
    private String limpiarNumeroTarjeta(
            String numeroTarjeta
    ) {

        if (numeroTarjeta == null) {

            return null;
        }

        return numeroTarjeta
                .replaceAll(
                        "\\s+",
                        ""
                )
                .trim();
    }

    /**
     * Estructura interna para transportar
     * vencimiento ya convertido.
     */
    private record DatosVencimiento(
            Integer mes,
            Integer anio
    ) {
    }
}