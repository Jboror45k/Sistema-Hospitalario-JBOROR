package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.CobroConsultaDTO;
import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.Pago;
import com.hospital.sistemahospitalario.model.Pago.EstadoPago;
import com.hospital.sistemahospitalario.model.Pago.MetodoPago;

import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.PagoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * =========================================================
 * IMPLEMENTACIÓN: Cobro de Consulta
 * =========================================================
 *
 * CU-06 - Cobro de Consulta en Caja.
 *
 * Responsabilidades:
 *
 * - Buscar citas pendientes por número o DPI.
 * - Filtrar las operaciones por sucursal.
 * - Validar DPI.
 * - Validar estado PENDIENTE_PAGO.
 * - Validar monto de consulta.
 * - Evitar cobros duplicados.
 * - Procesar efectivo o tarjeta.
 * - Registrar el pago.
 * - Generar número de transacción.
 * - Cambiar la cita a PAGADA.
 * - Permitir recuperar comprobantes.
 *
 * SEGURIDAD POR SUCURSAL:
 *
 * - Un cajero solamente puede consultar citas
 *   pertenecientes a su sucursal.
 *
 * - Un cajero solamente puede cobrar citas
 *   pertenecientes a su sucursal.
 *
 * - Un cajero solamente puede consultar comprobantes
 *   pertenecientes a su sucursal.
 *
 * =========================================================
 */
@Service
public class CobroConsultaServiceImpl
        implements CobroConsultaService {

    // =====================================================
    // REPOSITORIES
    // =====================================================

    private final CitaRepository citaRepository;

    private final PagoRepository pagoRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public CobroConsultaServiceImpl(
            CitaRepository citaRepository,
            PagoRepository pagoRepository
    ) {

        this.citaRepository =
                citaRepository;

        this.pagoRepository =
                pagoRepository;
    }

    // =====================================================
    // BUSCAR CITA PENDIENTE POR NÚMERO Y SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Cita> buscarCitaPendientePorNumero(
            Long idCita,
            Long idSucursal
    ) {

        if (idCita == null
                || idCita <= 0) {

            return Optional.empty();
        }

        validarSucursal(
                idSucursal
        );

        return citaRepository
                .findByIdCitaAndSucursalIdSucursalAndEstado(
                        idCita,
                        idSucursal,
                        EstadoCita.PENDIENTE_PAGO
                );
    }

    // =====================================================
    // BUSCAR CITAS PENDIENTES POR DPI Y SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<Cita> buscarCitasPendientesPorDpi(
            String dpi,
            Long idSucursal
    ) {

        String dpiValidado =
                validarDpi(
                        dpi
                );

        validarSucursal(
                idSucursal
        );

        return citaRepository
                .findByPacienteDpiAndSucursalIdSucursalAndEstadoOrderByFechaCreacionDesc(
                        dpiValidado,
                        idSucursal,
                        EstadoCita.PENDIENTE_PAGO
                );
    }

    // =====================================================
    // REGISTRAR COBRO
    // =====================================================

    @Override
    @Transactional
    public Pago registrarCobro(
            CobroConsultaDTO cobroConsultaDTO,
            Long idSucursal
    ) {

        // =================================================
        // 1. VALIDAR DTO
        // =================================================

        validarDto(
                cobroConsultaDTO
        );

        validarSucursal(
                idSucursal
        );

        Long idCita =
                cobroConsultaDTO
                        .getIdCita();

        // =================================================
        // 2. BUSCAR CITA PENDIENTE DENTRO DE LA SUCURSAL
        // =================================================

        Cita cita =
                citaRepository
                        .findByIdCitaAndSucursalIdSucursalAndEstado(
                                idCita,
                                idSucursal,
                                EstadoCita.PENDIENTE_PAGO
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "No existe una cita pendiente de pago "
                                                        + "con el número indicado "
                                                        + "dentro de su sucursal."
                                        )
                        );

        // =================================================
        // 3. VALIDAR MONTO DE CONSULTA
        // =================================================

        if (!cita.tieneMontoConsultaValido()) {

            throw new IllegalStateException(
                    "La cita no tiene un monto "
                            + "de consulta válido."
            );
        }

        BigDecimal montoConsulta =
                cita.getMontoConsulta();

        // =================================================
        // 4. EVITAR DOBLE COBRO
        // DENTRO DE LA MISMA SUCURSAL
        // =================================================

        boolean pagoAprobadoExistente =
                pagoRepository
                        .existsByCitaIdCitaAndCitaSucursalIdSucursalAndEstado(
                                idCita,
                                idSucursal,
                                EstadoPago.APROBADO
                        );

        if (pagoAprobadoExistente) {

            throw new IllegalStateException(
                    "La cita ya posee un pago aprobado."
            );
        }

        // =================================================
        // 5. VALIDAR IDEMPOTENCIA
        // =================================================

        String uuidIdempotencia =
                validarUuid(
                        cobroConsultaDTO
                                .getUuidIdempotencia()
                );

        Optional<Pago> pagoExistente =
                pagoRepository
                        .findByUuidIdempotencia(
                                uuidIdempotencia
                        );

        if (pagoExistente.isPresent()) {

            Pago pago =
                    pagoExistente.get();

            // =============================================
            // VALIDAR QUE EL UUID PERTENEZCA A LA MISMA CITA
            // =============================================

            if (pago.getCita() == null
                    || pago.getCita()
                    .getIdCita() == null
                    || !idCita.equals(
                    pago.getCita()
                            .getIdCita()
            )) {

                throw new IllegalStateException(
                        "El identificador del cobro "
                                + "ya fue utilizado."
                );
            }

            // =============================================
            // VALIDAR TAMBIÉN LA SUCURSAL
            // =============================================

            if (pago.getCita()
                    .getSucursal() == null
                    || pago.getCita()
                    .getSucursal()
                    .getIdSucursal() == null
                    || !idSucursal.equals(
                    pago.getCita()
                            .getSucursal()
                            .getIdSucursal()
            )) {

                throw new IllegalStateException(
                        "El cobro indicado no pertenece "
                                + "a su sucursal."
                );
            }

            return pago;
        }

        // =================================================
        // 6. VALIDAR MÉTODO
        // =================================================

        MetodoPago metodoPago =
                cobroConsultaDTO
                        .getMetodoPago();

        validarMetodoPago(
                metodoPago
        );

        // =================================================
        // 7. DATOS DEL MÉTODO
        // =================================================

        String ultimos4 =
                null;

        BigDecimal montoRecibido =
                null;

        if (MetodoPago.EFECTIVO.equals(
                metodoPago
        )) {

            montoRecibido =
                    validarMontoRecibido(
                            cobroConsultaDTO
                                    .getMontoRecibido(),
                            montoConsulta
                    );

        } else {

            ultimos4 =
                    validarUltimos4(
                            cobroConsultaDTO
                                    .getUltimos4Tarjeta()
                    );
        }

        // =================================================
        // 8. CREAR PAGO
        // =================================================

        Pago pago =
                new Pago(
                        cita,
                        montoConsulta,
                        metodoPago,
                        ultimos4,
                        montoRecibido,
                        uuidIdempotencia
                );

        // =================================================
        // 9. SIMULAR RECHAZO DE TARJETA
        // =================================================
        /*
         * Para CU-06 no recibimos número completo,
         * CVV ni fecha de vencimiento.
         *
         * Si los últimos 4 son 0000,
         * la tarjeta se considera rechazada.
         */

        if (!MetodoPago.EFECTIVO.equals(
                metodoPago
        )
                &&
                "0000".equals(
                        ultimos4
                )) {

            pago.marcarRechazado();

            return pagoRepository
                    .save(
                            pago
                    );
        }

        // =================================================
        // 10. APROBAR PAGO
        // =================================================

        String numeroTransaccion =
                generarNumeroTransaccion();

        pago.marcarAprobado(
                numeroTransaccion
        );

        // =================================================
        // 11. ACTUALIZAR CITA
        // PENDIENTE_PAGO -> PAGADA
        // =================================================

        cita.confirmarPago();

        citaRepository.save(
                cita
        );

        // =================================================
        // 12. GUARDAR PAGO
        // =================================================

        return pagoRepository
                .save(
                        pago
                );
    }

    // =====================================================
    // BUSCAR PAGO APROBADO POR CITA Y SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPagoAprobadoPorCita(
            Long idCita,
            Long idSucursal
    ) {

        if (idCita == null
                || idCita <= 0) {

            return Optional.empty();
        }

        validarSucursal(
                idSucursal
        );

        return pagoRepository
                .findFirstByCitaIdCitaAndCitaSucursalIdSucursalAndEstadoOrderByFechaCreacionDesc(
                        idCita,
                        idSucursal,
                        EstadoPago.APROBADO
                );
    }

    // =====================================================
    // BUSCAR POR NÚMERO DE TRANSACCIÓN Y SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPorNumeroTransaccion(
            String numeroTransaccion,
            Long idSucursal
    ) {

        if (numeroTransaccion == null
                || numeroTransaccion.isBlank()) {

            return Optional.empty();
        }

        validarSucursal(
                idSucursal
        );

        return pagoRepository
                .findByNumeroTransaccionAndCitaSucursalIdSucursal(
                        numeroTransaccion.trim(),
                        idSucursal
                );
    }

    // =====================================================
    // COMPROBAR SI LA CITA YA ESTÁ PAGADA
    // DENTRO DE LA SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public boolean citaYaPagada(
            Long idCita,
            Long idSucursal
    ) {

        if (idCita == null
                || idCita <= 0) {

            return false;
        }

        validarSucursal(
                idSucursal
        );

        // =================================================
        // VERIFICAR PAGO APROBADO
        // =================================================

        boolean pagoAprobado =
                pagoRepository
                        .existsByCitaIdCitaAndCitaSucursalIdSucursalAndEstado(
                                idCita,
                                idSucursal,
                                EstadoPago.APROBADO
                        );

        if (pagoAprobado) {

            return true;
        }

        // =================================================
        // VERIFICAR ESTADO DE LA CITA
        // SOLO DENTRO DE LA SUCURSAL
        // =================================================

        return citaRepository
                .findByIdCitaAndSucursalIdSucursal(
                        idCita,
                        idSucursal
                )
                .map(
                        Cita::estaPagada
                )
                .orElse(
                        false
                );
    }

    // =====================================================
    // VALIDAR SUCURSAL
    // =====================================================

    private void validarSucursal(
            Long idSucursal
    ) {

        if (idSucursal == null
                || idSucursal <= 0) {

            throw new IllegalArgumentException(
                    "La sucursal del cajero es obligatoria."
            );
        }
    }

    // =====================================================
    // VALIDAR DTO
    // =====================================================

    private void validarDto(
            CobroConsultaDTO cobroConsultaDTO
    ) {

        if (cobroConsultaDTO == null) {

            throw new IllegalArgumentException(
                    "Los datos del cobro son obligatorios."
            );
        }

        if (cobroConsultaDTO.getIdCita() == null
                || cobroConsultaDTO.getIdCita() <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una cita válida."
            );
        }

        if (cobroConsultaDTO.getMetodoPago() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un método de pago."
            );
        }
    }

    // =====================================================
    // VALIDAR DPI
    // RN-GLOBAL-001
    // =====================================================

    private String validarDpi(
            String dpi
    ) {

        if (dpi == null
                || dpi.isBlank()) {

            throw new IllegalArgumentException(
                    "El campo DPI es obligatorio. "
                            + "Por favor, ingrese su número de DPI."
            );
        }

        String valor =
                dpi.trim();

        if (!valor.matches(
                "\\d+"
        )) {

            throw new IllegalArgumentException(
                    "El DPI debe contener únicamente números. "
                            + "No se permiten letras ni caracteres especiales."
            );
        }

        if (valor.length() != 13) {

            throw new IllegalArgumentException(
                    "El DPI debe contener exactamente 13 dígitos. "
                            + "Usted ingresó "
                            + valor.length()
                            + " dígitos."
            );
        }

        return valor;
    }

    // =====================================================
    // VALIDAR MÉTODO DE PAGO
    // =====================================================

    private void validarMetodoPago(
            MetodoPago metodoPago
    ) {

        if (metodoPago == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un método de pago."
            );
        }

        boolean permitido =
                MetodoPago.EFECTIVO.equals(
                        metodoPago
                )
                        ||
                        MetodoPago.VISA.equals(
                                metodoPago
                        )
                        ||
                        MetodoPago.MASTERCARD.equals(
                                metodoPago
                        )
                        ||
                        MetodoPago.DEBITO.equals(
                                metodoPago
                        );

        if (!permitido) {

            throw new IllegalArgumentException(
                    "El método de pago seleccionado "
                            + "no está disponible."
            );
        }
    }

    // =====================================================
    // VALIDAR MONTO RECIBIDO
    // =====================================================

    private BigDecimal validarMontoRecibido(
            BigDecimal montoRecibido,
            BigDecimal montoConsulta
    ) {

        if (montoRecibido == null) {

            throw new IllegalArgumentException(
                    "Debe ingresar el monto recibido."
            );
        }

        if (montoRecibido.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalArgumentException(
                    "El monto recibido debe ser mayor a cero."
            );
        }

        if (montoRecibido.compareTo(
                montoConsulta
        ) < 0) {

            throw new IllegalArgumentException(
                    "El monto recibido (Q"
                            + montoRecibido
                            + ") es menor al monto a cobrar (Q"
                            + montoConsulta
                            + ")."
            );
        }

        return montoRecibido;
    }

    // =====================================================
    // VALIDAR ÚLTIMOS 4
    // =====================================================

    private String validarUltimos4(
            String ultimos4
    ) {

        if (ultimos4 == null
                || ultimos4.isBlank()) {

            throw new IllegalArgumentException(
                    "Debe ingresar los últimos 4 dígitos "
                            + "de la tarjeta."
            );
        }

        String valor =
                ultimos4.trim();

        if (!valor.matches(
                "\\d{4}"
        )) {

            throw new IllegalArgumentException(
                    "Los últimos 4 dígitos de la tarjeta "
                            + "deben ser numéricos."
            );
        }

        return valor;
    }

    // =====================================================
    // VALIDAR UUID
    // =====================================================

    private String validarUuid(
            String uuid
    ) {

        if (uuid == null
                || uuid.isBlank()) {

            throw new IllegalArgumentException(
                    "El identificador del cobro "
                            + "es obligatorio."
            );
        }

        try {

            return UUID
                    .fromString(
                            uuid.trim()
                    )
                    .toString();

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "El identificador del cobro "
                            + "no es válido."
            );
        }
    }

    // =====================================================
    // GENERAR NÚMERO DE TRANSACCIÓN
    // =====================================================

    private String generarNumeroTransaccion() {

        String numeroTransaccion;

        do {

            numeroTransaccion =
                    "CAJA-"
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
}