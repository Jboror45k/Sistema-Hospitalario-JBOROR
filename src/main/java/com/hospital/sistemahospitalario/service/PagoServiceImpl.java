package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.PagoDTO;
import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.Pago;
import com.hospital.sistemahospitalario.model.Pago.EstadoPago;
import com.hospital.sistemahospitalario.model.TarjetaSimulada.ResultadoSimulado;
import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.PagoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Pago
 * =========================================================
 * Contiene la lógica principal del:
 *
 * CU-04 - Pago en Línea con Tarjeta.
 *
 * Responsabilidades:
 *
 * - Validar que la cita pertenezca al paciente.
 * - Validar que la cita siga pendiente de pago.
 * - Validar que la reserva no haya expirado.
 * - Validar el monto.
 * - Aplicar idempotencia mediante UUID.
 * - Invocar la pasarela simulada.
 * - Registrar el intento de pago.
 * - Cambiar la cita a PAGADA cuando el pago sea aprobado.
 * - Liberar el horario cuando la reserva expire.
 * =========================================================
 */
@Service
public class PagoServiceImpl
        implements PagoService {

    private final PagoRepository pagoRepository;

    private final CitaRepository citaRepository;

    private final PasarelaPagoSimuladaService
            pasarelaPagoSimuladaService;

    private final DisponibilidadMedicoService
            disponibilidadMedicoService;

    /**
     * Constructor con inyección de dependencias.
     */
    public PagoServiceImpl(
            PagoRepository pagoRepository,
            CitaRepository citaRepository,
            PasarelaPagoSimuladaService pasarelaPagoSimuladaService,
            DisponibilidadMedicoService disponibilidadMedicoService
    ) {

        this.pagoRepository =
                pagoRepository;

        this.citaRepository =
                citaRepository;

        this.pasarelaPagoSimuladaService =
                pasarelaPagoSimuladaService;

        this.disponibilidadMedicoService =
                disponibilidadMedicoService;
    }

    /**
     * =====================================================
     * PROCESAR PAGO
     * =====================================================
     *
     * La excepción PagoExpiradoException NO provoca
     * rollback porque necesitamos conservar:
     *
     * - cita EXPIRADA
     * - horario liberado
     *
     * aunque después informemos al controlador que
     * el tiempo terminó.
     */
    @Override
    @Transactional(
            noRollbackFor =
                    PagoExpiradoException.class
    )
    public Pago procesarPago(
            Long idCita,
            Long idPaciente,
            PagoDTO pagoDTO
    ) {

        /*
         * =================================================
         * 1. VALIDAR PARÁMETROS
         * =================================================
         */
        String uuidIdempotencia =
                validarParametrosPrincipales(
                        idCita,
                        idPaciente,
                        pagoDTO
                );

        /*
         * =================================================
         * 2. BUSCAR CITA Y VALIDAR PROPIETARIO
         * =================================================
         */
        Cita cita =
                citaRepository
                        .findByIdCitaAndPacienteIdUsuario(
                                idCita,
                                idPaciente
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La cita indicada no existe "
                                                + "o no pertenece al paciente."
                                )
                        );

        /*
         * =================================================
         * 3. IDEMPOTENCIA
         * =================================================
         *
         * Si exactamente el mismo UUID ya fue utilizado,
         * no se vuelve a ejecutar la pasarela.
         */
        Optional<Pago> pagoExistente =
                pagoRepository
                        .findByUuidIdempotencia(
                                uuidIdempotencia
                        );

        if (pagoExistente.isPresent()) {

            Pago pago =
                    pagoExistente.get();

            /*
             * Un UUID no puede reutilizarse
             * para otra cita.
             */
            if (pago.getCita() == null
                    || pago.getCita()
                    .getIdCita() == null
                    || !idCita.equals(
                    pago.getCita()
                            .getIdCita()
            )) {

                throw new IllegalStateException(
                        "El identificador de pago "
                                + "ya fue utilizado."
                );
            }

            return pago;
        }

        /*
         * =================================================
         * 4. VALIDAR ESTADO DE LA CITA
         * =================================================
         */

        if (EstadoCita.PAGADA.equals(
                cita.getEstado()
        )) {

            throw new IllegalStateException(
                    "La cita ya se encuentra pagada."
            );
        }

        if (!EstadoCita.PENDIENTE_PAGO.equals(
                cita.getEstado()
        )) {

            throw new IllegalStateException(
                    "La cita no se encuentra "
                            + "disponible para pago."
            );
        }

        /*
         * =================================================
         * 5. VALIDAR TIEMPO DE RESERVA
         * =================================================
         */

        LocalDateTime ahora =
                LocalDateTime.now();

        if (cita.pagoExpirado(
                ahora
        )) {

            /*
             * IMPORTANTE:
             *
             * Esta operación debe conservarse
             * incluso cuando se lance la excepción.
             */
            expirarCitaYLiberarHorario(
                    cita
            );

            throw new PagoExpiradoException(
                    "El tiempo para confirmar su cita "
                            + "ha expirado. "
                            + "El horario seleccionado "
                            + "ha sido liberado."
            );
        }

        /*
         * =================================================
         * 6. VALIDAR MONTO
         * =================================================
         */

        if (!cita.tieneMontoConsultaValido()) {

            throw new IllegalStateException(
                    "La cita no tiene un monto "
                            + "de consulta válido."
            );
        }

        /*
         * =================================================
         * 7. EVITAR SEGUNDO PAGO APROBADO
         * =================================================
         */

        boolean yaExistePagoAprobado =
                pagoRepository
                        .existsByCitaIdCitaAndEstado(
                                idCita,
                                EstadoPago.APROBADO
                        );

        if (yaExistePagoAprobado) {

            throw new IllegalStateException(
                    "La cita ya posee un pago aprobado."
            );
        }

        /*
         * =================================================
         * 8. PASARELA SIMULADA
         * =================================================
         */

        ResultadoSimulado resultado =
                pasarelaPagoSimuladaService
                        .procesarPago(
                                pagoDTO
                        );

        /*
         * Protección defensiva.
         *
         * La pasarela debería devolver siempre un resultado,
         * pero nunca permitimos hacer switch sobre null.
         */
        if (resultado == null) {

            resultado =
                    ResultadoSimulado
                            .ERROR_PROCESAMIENTO;
        }

        /*
         * =================================================
         * 9. OBTENER ÚLTIMOS CUATRO
         * =================================================
         *
         * El número completo solamente existe en memoria
         * durante esta petición.
         */

        String numeroTarjetaLimpio =
                limpiarNumeroTarjeta(
                        pagoDTO.getNumeroTarjeta()
                );

        String ultimos4 =
                obtenerUltimos4(
                        numeroTarjetaLimpio
                );

        /*
         * =================================================
         * 10. CREAR INTENTO DE PAGO
         * =================================================
         */

        Pago pago =
                new Pago(
                        cita,
                        cita.getMontoConsulta(),
                        ultimos4,
                        uuidIdempotencia
                );

        /*
         * =================================================
         * 11. PROCESAR RESULTADO
         * =================================================
         */

        switch (resultado) {

            /*
             * =============================================
             * APROBADO
             * =============================================
             */
            case APROBADO -> {

                String numeroTransaccion =
                        generarNumeroTransaccion();

                pago.marcarAprobado(
                        numeroTransaccion
                );

                /*
                 * PENDIENTE_PAGO
                 *       ↓
                 *     PAGADA
                 */
                cita.confirmarPago();

                /*
                 * Dentro de la misma transacción:
                 *
                 * - actualizamos cita
                 * - registramos pago
                 */
                citaRepository.save(
                        cita
                );

                return pagoRepository.save(
                        pago
                );
            }

            /*
             * =============================================
             * RECHAZO DEL BANCO
             * =============================================
             */
            case RECHAZO_BANCARIO -> {

                pago.marcarRechazado();

                return pagoRepository.save(
                        pago
                );
            }

            /*
             * =============================================
             * ERROR DE PROCESAMIENTO
             * =============================================
             */
            case ERROR_PROCESAMIENTO -> {

                pago.marcarErrorProcesamiento();

                return pagoRepository.save(
                        pago
                );
            }

            /*
             * =============================================
             * ERROR DE COMUNICACIÓN
             * =============================================
             */
            case ERROR_COMUNICACION -> {

                pago.marcarErrorComunicacion();

                return pagoRepository.save(
                        pago
                );
            }
        }

        /*
         * Java exige retorno aunque todos los valores
         * actuales del enum ya estén cubiertos.
         */
        throw new IllegalStateException(
                "La pasarela devolvió un resultado "
                        + "de pago no reconocido."
        );
    }

    /**
     * =====================================================
     * BUSCAR PAGO APROBADO
     * =====================================================
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPagoAprobado(
            Long idCita,
            Long idPaciente
    ) {

        if (idCita == null
                || idPaciente == null) {

            return Optional.empty();
        }

        /*
         * Primero comprobamos propiedad de la cita.
         */
        boolean citaDelPaciente =
                citaRepository
                        .findByIdCitaAndPacienteIdUsuario(
                                idCita,
                                idPaciente
                        )
                        .isPresent();

        if (!citaDelPaciente) {

            return Optional.empty();
        }

        return pagoRepository
                .findFirstByCitaIdCitaAndEstadoOrderByFechaCreacionDesc(
                        idCita,
                        EstadoPago.APROBADO
                );
    }

    /**
     * =====================================================
     * COMPROBAR SI CITA YA ESTÁ PAGADA
     * =====================================================
     */
    @Override
    @Transactional(readOnly = true)
    public boolean citaYaPagada(
            Long idCita
    ) {

        if (idCita == null) {

            return false;
        }

        boolean pagoAprobado =
                pagoRepository
                        .existsByCitaIdCitaAndEstado(
                                idCita,
                                EstadoPago.APROBADO
                        );

        if (pagoAprobado) {

            return true;
        }

        /*
         * Segunda protección:
         * consulta directamente estado de cita.
         */
        return citaRepository
                .findById(
                        idCita
                )
                .map(
                        Cita::estaPagada
                )
                .orElse(
                        false
                );
    }

    /**
     * =====================================================
     * VALIDAR PARÁMETROS PRINCIPALES
     * =====================================================
     *
     * Devuelve el UUID ya normalizado.
     */
    private String validarParametrosPrincipales(
            Long idCita,
            Long idPaciente,
            PagoDTO pagoDTO
    ) {

        if (idCita == null) {

            throw new IllegalArgumentException(
                    "La cita es obligatoria."
            );
        }

        if (idPaciente == null) {

            throw new IllegalArgumentException(
                    "El paciente es obligatorio."
            );
        }

        if (pagoDTO == null) {

            throw new IllegalArgumentException(
                    "Los datos del pago son obligatorios."
            );
        }

        return validarYNormalizarUuid(
                pagoDTO.getUuidIdempotencia()
        );
    }

    /**
     * =====================================================
     * VALIDAR UUID DE IDEMPOTENCIA
     * =====================================================
     */
    private String validarYNormalizarUuid(
            String uuid
    ) {

        if (uuid == null
                || uuid.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "El identificador del pago "
                            + "es obligatorio."
            );
        }

        try {

            /*
             * Lo convierte al formato UUID canónico:
             *
             * xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
             */
            return UUID
                    .fromString(
                            uuid.trim()
                    )
                    .toString();

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "El identificador del pago "
                            + "no es válido."
            );
        }
    }

    /**
     * =====================================================
     * EXPIRAR CITA Y LIBERAR HORARIO
     * =====================================================
     */
    private void expirarCitaYLiberarHorario(
            Cita cita
    ) {

        if (cita == null) {

            return;
        }

        /*
         * Marca cita EXPIRADA.
         */
        cita.marcarExpirada();

        citaRepository.save(
                cita
        );

        /*
         * Libera la disponibilidad.
         */
        if (cita.getDisponibilidad() != null
                && cita.getDisponibilidad()
                .getIdDisponibilidad() != null) {

            disponibilidadMedicoService
                    .liberarReserva(
                            cita.getDisponibilidad()
                                    .getIdDisponibilidad()
                    );
        }
    }

    /**
     * =====================================================
     * LIMPIAR NÚMERO DE TARJETA
     * =====================================================
     */
    private String limpiarNumeroTarjeta(
            String numeroTarjeta
    ) {

        if (numeroTarjeta == null) {

            return "";
        }

        return numeroTarjeta
                .replaceAll(
                        "\\s+",
                        ""
                )
                .trim();
    }

    /**
     * =====================================================
     * OBTENER ÚLTIMOS CUATRO
     * =====================================================
     */
    private String obtenerUltimos4(
            String numeroTarjeta
    ) {

        /*
         * En este punto la pasarela ya validó
         * el número mediante formato y Luhn.
         *
         * Aun así mantenemos una segunda barrera.
         */
        if (numeroTarjeta == null
                || !numeroTarjeta.matches(
                "\\d{13,19}"
        )) {

            throw new IllegalArgumentException(
                    "El número de tarjeta no es válido."
            );
        }

        return numeroTarjeta.substring(
                numeroTarjeta.length() - 4
        );
    }

    /**
     * =====================================================
     * GENERAR NÚMERO DE TRANSACCIÓN
     * =====================================================
     */
    private String generarNumeroTransaccion() {

        String numeroTransaccion;

        do {

            numeroTransaccion =
                    "TXN-"
                            + UUID.randomUUID()
                            .toString()
                            .replace(
                                    "-",
                                    ""
                            )
                            .toUpperCase();

        } while (
                pagoRepository
                        .existsByNumeroTransaccion(
                                numeroTransaccion
                        )
        );

        return numeroTransaccion;
    }

    /**
     * =====================================================
     * EXCEPCIÓN INTERNA: PAGO EXPIRADO
     * =====================================================
     *
     * Es una IllegalStateException para que siga siendo
     * compatible con el controlador.
     *
     * Sin embargo, la transacción está configurada para
     * NO hacer rollback cuando ocurre específicamente
     * esta excepción.
     */
    private static class PagoExpiradoException
            extends IllegalStateException {

        public PagoExpiradoException(
                String mensaje
        ) {

            super(
                    mensaje
            );
        }
    }
}