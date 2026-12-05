package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * =========================================================
 * ENTIDAD: Pago
 * =========================================================
 *
 * Representa un pago o intento de pago realizado
 * dentro del Sistema Hospitalario.
 *
 * Utilizada en:
 *
 * - CU-04: Pago en Línea con Tarjeta.
 * - CU-06: Cobro de Consulta en Caja.
 * - CU-10: Cobro de Laboratorio en Caja.
 *
 * ORIGEN DEL PAGO:
 *
 * - Si ordenLaboratorio == null:
 *      corresponde al pago de una consulta.
 *
 * - Si ordenLaboratorio != null:
 *      corresponde al pago de una orden de laboratorio.
 *
 * IMPORTANTE:
 *
 * Todo pago de laboratorio conserva también la Cita
 * asociada a la orden.
 *
 * Esto permite mantener compatibilidad con CU-04 y CU-06
 * y conservar la relación con paciente y sucursal.
 *
 * SEGURIDAD:
 *
 * - Nunca almacena el número completo de tarjeta.
 * - Nunca almacena CVV.
 * - Solamente conserva los últimos 4 dígitos.
 * - Cada intento utiliza un UUID de idempotencia.
 *
 * Una consulta u orden puede tener varios intentos
 * rechazados, pero solamente un pago deberá quedar
 * aprobado.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "pagos",
        uniqueConstraints = {

                @UniqueConstraint(
                        name = "uk_pago_uuid_idempotencia",
                        columnNames = "uuid_idempotencia"
                ),

                @UniqueConstraint(
                        name = "uk_pago_numero_transaccion",
                        columnNames = "numero_transaccion"
                )
        },
        indexes = {

                @Index(
                        name = "idx_pago_cita",
                        columnList = "id_cita"
                ),

                @Index(
                        name = "idx_pago_orden_laboratorio",
                        columnList = "id_orden_laboratorio"
                ),

                @Index(
                        name = "idx_pago_estado",
                        columnList = "estado"
                ),

                @Index(
                        name = "idx_pago_fecha",
                        columnList = "fecha_creacion"
                )
        }
)
public class Pago {

    // =====================================================
    // ESTADOS DEL PAGO
    // =====================================================

    public enum EstadoPago {

        PROCESANDO,

        APROBADO,

        RECHAZADO,

        ERROR_PROCESAMIENTO,

        ERROR_COMUNICACION
    }

    // =====================================================
    // MÉTODOS DE PAGO
    // CU-06 / CU-10
    // =====================================================

    public enum MetodoPago {

        EFECTIVO,

        VISA,

        MASTERCARD,

        DEBITO
    }

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_pago"
    )
    private Long idPago;

    // =====================================================
    // CITA
    // =====================================================

    /**
     * Cita relacionada con el pago.
     *
     * Para CU-04 y CU-06 corresponde directamente
     * a la cita que se está pagando.
     *
     * Para CU-10 corresponde a la cita de la cual
     * se originó la orden de laboratorio.
     */
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_cita",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_pago_cita"
            )
    )
    private Cita cita;

    // =====================================================
    // ORDEN DE LABORATORIO
    // CU-10
    // =====================================================

    /**
     * Orden de laboratorio asociada al pago.
     *
     * NULL:
     * pago correspondiente a CU-04 / CU-06.
     *
     * NO NULL:
     * pago correspondiente a CU-10.
     *
     * No se establece restricción UNIQUE porque una orden
     * puede tener varios intentos RECHAZADOS.
     *
     * El Service de CU-10 impedirá que exista más de
     * un pago APROBADO para la misma orden.
     */
    @ManyToOne(
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "id_orden_laboratorio",
            foreignKey = @ForeignKey(
                    name = "fk_pago_orden_laboratorio"
            )
    )
    private OrdenLaboratorio ordenLaboratorio;

    // =====================================================
    // NÚMERO DE TRANSACCIÓN
    // =====================================================

    /**
     * Número único generado cuando el pago
     * termina correctamente.
     */
    @Column(
            name = "numero_transaccion",
            length = 50
    )
    private String numeroTransaccion;

    // =====================================================
    // MONTO
    // =====================================================

    /**
     * Monto real del servicio cobrado.
     *
     * CU-04 / CU-06:
     * monto de la consulta.
     *
     * CU-10:
     * suma de los precios históricos de los exámenes
     * incluidos en la orden de laboratorio.
     */
    @Column(
            name = "monto",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal monto;

    // =====================================================
    // MÉTODO DE PAGO
    // CU-04 / CU-06 / CU-10
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "metodo_pago",
            nullable = false,
            length = 20
    )
    private MetodoPago metodoPago;

    // =====================================================
    // ÚLTIMOS CUATRO DÍGITOS
    // =====================================================

    /**
     * Últimos 4 dígitos de la tarjeta.
     *
     * Para pagos con tarjeta son obligatorios.
     *
     * Para pagos en efectivo permanece NULL.
     */
    @Column(
            name = "ultimos_4_tarjeta",
            length = 4
    )
    private String ultimos4Tarjeta;

    // =====================================================
    // MONTO RECIBIDO
    // CU-06 / CU-10
    // =====================================================

    /**
     * Cantidad entregada por el paciente cuando
     * paga en efectivo.
     *
     * Para tarjeta permanece NULL.
     */
    @Column(
            name = "monto_recibido",
            precision = 10,
            scale = 2
    )
    private BigDecimal montoRecibido;

    // =====================================================
    // CAMBIO
    // CU-06 / CU-10
    // =====================================================

    /**
     * Cambio que debe devolverse al paciente.
     *
     * Se utiliza únicamente en pagos en efectivo.
     */
    @Column(
            name = "cambio",
            precision = 10,
            scale = 2
    )
    private BigDecimal cambio;

    // =====================================================
    // UUID IDEMPOTENCIA
    // =====================================================

    /**
     * Evita procesar dos veces el mismo intento
     * debido a doble clic o reenvío.
     */
    @Column(
            name = "uuid_idempotencia",
            nullable = false,
            length = 36
    )
    private String uuidIdempotencia;

    // =====================================================
    // ESTADO
    // =====================================================

    @Enumerated(
            EnumType.STRING
    )
    @Column(
            name = "estado",
            nullable = false,
            length = 30
    )
    private EstadoPago estado =
            EstadoPago.PROCESANDO;

    // =====================================================
    // FECHA DE CREACIÓN
    // =====================================================

    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaCreacion;

    // =====================================================
    // FECHA DE PROCESAMIENTO
    // =====================================================

    @Column(
            name = "fecha_procesamiento"
    )
    private LocalDateTime fechaProcesamiento;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    /**
     * Constructor requerido por JPA.
     */
    public Pago() {
    }

    // =====================================================
    // CONSTRUCTOR CU-04
    // =====================================================

    /**
     * Constructor conservado para mantener compatibilidad
     * con PagoServiceImpl del CU-04.
     *
     * CU-04 actualmente no almacena el tipo específico
     * de tarjeta, por lo que los registros creados mediante
     * este constructor quedan asociados a VISA.
     */
    public Pago(
            Cita cita,
            BigDecimal monto,
            String ultimos4Tarjeta,
            String uuidIdempotencia
    ) {

        validarCita(
                cita
        );

        this.cita =
                cita;

        /*
         * CU-04 corresponde a pago de consulta,
         * por lo tanto no posee orden de laboratorio.
         */
        this.ordenLaboratorio =
                null;

        this.monto =
                normalizarMonto(
                        monto
                );

        this.metodoPago =
                MetodoPago.VISA;

        this.ultimos4Tarjeta =
                validarUltimos4(
                        ultimos4Tarjeta
                );

        this.uuidIdempotencia =
                validarUuid(
                        uuidIdempotencia
                );

        this.montoRecibido =
                null;

        this.cambio =
                null;

        this.estado =
                EstadoPago.PROCESANDO;
    }

    // =====================================================
    // CONSTRUCTOR CU-06
    // =====================================================

    /**
     * Constructor utilizado por el cobro presencial
     * de una consulta realizado desde Caja.
     */
    public Pago(
            Cita cita,
            BigDecimal monto,
            MetodoPago metodoPago,
            String ultimos4Tarjeta,
            BigDecimal montoRecibido,
            String uuidIdempotencia
    ) {

        validarCita(
                cita
        );

        this.cita =
                cita;

        /*
         * CU-06 corresponde a pago de consulta.
         */
        this.ordenLaboratorio =
                null;

        this.monto =
                normalizarMonto(
                        monto
                );

        this.metodoPago =
                validarMetodoPago(
                        metodoPago
                );

        this.uuidIdempotencia =
                validarUuid(
                        uuidIdempotencia
                );

        configurarDatosMetodoPago(
                ultimos4Tarjeta,
                montoRecibido
        );

        this.estado =
                EstadoPago.PROCESANDO;
    }

    // =====================================================
    // CONSTRUCTOR CU-10
    // COBRO DE LABORATORIO
    // =====================================================

    /**
     * Constructor utilizado para el cobro de una
     * orden de laboratorio desde Caja.
     *
     * La Cita NO se recibe desde el navegador ni desde
     * el DTO.
     *
     * Se obtiene directamente desde la orden para impedir
     * asociaciones inconsistentes.
     */
    public Pago(
            OrdenLaboratorio ordenLaboratorio,
            BigDecimal monto,
            MetodoPago metodoPago,
            String ultimos4Tarjeta,
            BigDecimal montoRecibido,
            String uuidIdempotencia
    ) {

        validarOrdenLaboratorio(
                ordenLaboratorio
        );

        this.ordenLaboratorio =
                ordenLaboratorio;

        /*
         * La cita siempre se obtiene de la propia orden.
         *
         * Así evitamos algo inválido como:
         *
         * Pago
         * orden = LAB-10
         * cita = una cita distinta
         */
        this.cita =
                ordenLaboratorio.getCita();

        validarCita(
                this.cita
        );

        this.monto =
                normalizarMonto(
                        monto
                );

        this.metodoPago =
                validarMetodoPago(
                        metodoPago
                );

        this.uuidIdempotencia =
                validarUuid(
                        uuidIdempotencia
                );

        configurarDatosMetodoPago(
                ultimos4Tarjeta,
                montoRecibido
        );

        this.estado =
                EstadoPago.PROCESANDO;
    }

    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void prepararNuevoPago() {

        validarCita(
                cita
        );

        validarConsistenciaOrdenLaboratorio();

        monto =
                normalizarMonto(
                        monto
                );

        metodoPago =
                validarMetodoPago(
                        metodoPago
                );

        uuidIdempotencia =
                validarUuid(
                        uuidIdempotencia
                );

        validarDatosMetodoPago();

        if (estado == null) {

            estado =
                    EstadoPago.PROCESANDO;
        }

        if (fechaCreacion == null) {

            fechaCreacion =
                    LocalDateTime.now();
        }

        if (EstadoPago.APROBADO.equals(
                estado
        )) {

            numeroTransaccion =
                    validarNumeroTransaccion(
                            numeroTransaccion
                    );
        }
    }

    // =====================================================
    // PRE UPDATE
    // =====================================================

    @PreUpdate
    private void validarActualizacion() {

        validarCita(
                cita
        );

        validarConsistenciaOrdenLaboratorio();

        monto =
                normalizarMonto(
                        monto
                );

        metodoPago =
                validarMetodoPago(
                        metodoPago
                );

        uuidIdempotencia =
                validarUuid(
                        uuidIdempotencia
                );

        validarDatosMetodoPago();

        if (estado == null) {

            throw new IllegalStateException(
                    "El estado del pago es obligatorio."
            );
        }

        if (EstadoPago.APROBADO.equals(
                estado
        )) {

            numeroTransaccion =
                    validarNumeroTransaccion(
                            numeroTransaccion
                    );
        }
    }

    // =====================================================
    // CONFIGURAR DATOS SEGÚN MÉTODO
    // =====================================================

    private void configurarDatosMetodoPago(
            String ultimos4Tarjeta,
            BigDecimal montoRecibido
    ) {

        // =================================================
        // EFECTIVO
        // =================================================

        if (MetodoPago.EFECTIVO.equals(
                metodoPago
        )) {

            this.ultimos4Tarjeta =
                    null;

            this.montoRecibido =
                    normalizarMontoRecibido(
                            montoRecibido
                    );

            validarMontoRecibidoSuficiente(
                    this.montoRecibido
            );

            this.cambio =
                    calcularCambio(
                            this.montoRecibido
                    );

            return;
        }

        // =================================================
        // TARJETA
        // =================================================

        this.ultimos4Tarjeta =
                validarUltimos4(
                        ultimos4Tarjeta
                );

        this.montoRecibido =
                null;

        this.cambio =
                null;
    }

    // =====================================================
    // VALIDAR DATOS SEGÚN MÉTODO
    // =====================================================

    private void validarDatosMetodoPago() {

        // =================================================
        // EFECTIVO
        // =================================================

        if (MetodoPago.EFECTIVO.equals(
                metodoPago
        )) {

            this.ultimos4Tarjeta =
                    null;

            this.montoRecibido =
                    normalizarMontoRecibido(
                            montoRecibido
                    );

            validarMontoRecibidoSuficiente(
                    this.montoRecibido
            );

            this.cambio =
                    calcularCambio(
                            this.montoRecibido
                    );

            return;
        }

        // =================================================
        // TARJETA
        // =================================================

        this.ultimos4Tarjeta =
                validarUltimos4(
                        ultimos4Tarjeta
                );

        this.montoRecibido =
                null;

        this.cambio =
                null;
    }

    // =====================================================
    // APROBAR PAGO
    // =====================================================

    public void marcarAprobado(
            String numeroTransaccion
    ) {

        this.numeroTransaccion =
                validarNumeroTransaccion(
                        numeroTransaccion
                );

        this.estado =
                EstadoPago.APROBADO;

        this.fechaProcesamiento =
                LocalDateTime.now();
    }

    // =====================================================
    // RECHAZAR PAGO
    // =====================================================

    public void marcarRechazado() {

        this.numeroTransaccion =
                null;

        this.estado =
                EstadoPago.RECHAZADO;

        this.fechaProcesamiento =
                LocalDateTime.now();
    }

    // =====================================================
    // ERROR DE PROCESAMIENTO
    // =====================================================

    public void marcarErrorProcesamiento() {

        this.numeroTransaccion =
                null;

        this.estado =
                EstadoPago.ERROR_PROCESAMIENTO;

        this.fechaProcesamiento =
                LocalDateTime.now();
    }

    // =====================================================
    // ERROR DE COMUNICACIÓN
    // =====================================================

    public void marcarErrorComunicacion() {

        this.numeroTransaccion =
                null;

        this.estado =
                EstadoPago.ERROR_COMUNICACION;

        this.fechaProcesamiento =
                LocalDateTime.now();
    }

    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaAprobado() {

        return EstadoPago.APROBADO.equals(
                estado
        );
    }

    public boolean estaRechazado() {

        return EstadoPago.RECHAZADO.equals(
                estado
        );
    }

    // =====================================================
    // CONSULTAS DE MÉTODO
    // =====================================================

    public boolean esEfectivo() {

        return MetodoPago.EFECTIVO.equals(
                metodoPago
        );
    }

    public boolean esTarjeta() {

        return MetodoPago.VISA.equals(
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
    }

    // =====================================================
    // CONSULTAS DEL ORIGEN DEL PAGO
    // =====================================================

    /**
     * Indica si el pago corresponde a una
     * orden de laboratorio.
     */
    public boolean esPagoLaboratorio() {

        return ordenLaboratorio != null;
    }

    /**
     * Indica si el pago corresponde a una consulta.
     *
     * Los pagos históricos de CU-04 y CU-06 no tienen
     * orden de laboratorio asociada.
     */
    public boolean esPagoConsulta() {

        return ordenLaboratorio == null;
    }

    // =====================================================
    // VALIDAR CITA
    // =====================================================

    private void validarCita(
            Cita cita
    ) {

        if (cita == null) {

            throw new IllegalArgumentException(
                    "La cita asociada al pago es obligatoria."
            );
        }

        if (cita.getIdCita() == null) {

            throw new IllegalArgumentException(
                    "La cita debe estar registrada antes "
                            + "de procesar el pago."
            );
        }
    }

    // =====================================================
    // VALIDAR ORDEN DE LABORATORIO
    // CU-10
    // =====================================================

    private void validarOrdenLaboratorio(
            OrdenLaboratorio ordenLaboratorio
    ) {

        if (ordenLaboratorio == null) {

            throw new IllegalArgumentException(
                    "La orden de laboratorio asociada "
                            + "al pago es obligatoria."
            );
        }

        if (ordenLaboratorio
                .getIdOrdenLaboratorio() == null) {

            throw new IllegalArgumentException(
                    "La orden de laboratorio debe estar "
                            + "registrada antes de procesar el pago."
            );
        }

        if (ordenLaboratorio.getCita() == null
                || ordenLaboratorio
                .getCita()
                .getIdCita() == null) {

            throw new IllegalArgumentException(
                    "La orden de laboratorio no posee "
                            + "una cita válida."
            );
        }
    }

    // =====================================================
    // VALIDAR CONSISTENCIA DEL PAGO DE LABORATORIO
    // =====================================================

    /**
     * Cuando existe una orden de laboratorio,
     * la cita del Pago debe ser exactamente la misma
     * cita asociada a la orden.
     */
    private void validarConsistenciaOrdenLaboratorio() {

        /*
         * Pago normal de consulta.
         */
        if (ordenLaboratorio == null) {

            return;
        }

        validarOrdenLaboratorio(
                ordenLaboratorio
        );

        validarCita(
                cita
        );

        Long idCitaPago =
                cita.getIdCita();

        Long idCitaOrden =
                ordenLaboratorio
                        .getCita()
                        .getIdCita();

        if (!Objects.equals(
                idCitaPago,
                idCitaOrden
        )) {

            throw new IllegalStateException(
                    "La cita asociada al pago no coincide "
                            + "con la cita de la orden de laboratorio."
            );
        }
    }

    // =====================================================
    // NORMALIZAR MONTO
    // =====================================================

    private BigDecimal normalizarMonto(
            BigDecimal monto
    ) {

        if (monto == null) {

            throw new IllegalArgumentException(
                    "El monto del pago es obligatorio."
            );
        }

        if (monto.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalArgumentException(
                    "El monto del pago debe ser mayor a cero."
            );
        }

        return monto.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    // =====================================================
    // NORMALIZAR MONTO RECIBIDO
    // =====================================================

    private BigDecimal normalizarMontoRecibido(
            BigDecimal montoRecibido
    ) {

        if (montoRecibido == null) {

            throw new IllegalArgumentException(
                    "El monto recibido es obligatorio "
                            + "para pagos en efectivo."
            );
        }

        if (montoRecibido.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalArgumentException(
                    "El monto recibido debe ser mayor a cero."
            );
        }

        return montoRecibido.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    // =====================================================
    // VALIDAR MONTO RECIBIDO
    // =====================================================

    private void validarMontoRecibidoSuficiente(
            BigDecimal montoRecibido
    ) {

        if (montoRecibido.compareTo(
                monto
        ) < 0) {

            throw new IllegalArgumentException(
                    "El monto recibido (Q"
                            + montoRecibido
                            + ") es menor al monto a cobrar (Q"
                            + monto
                            + ")."
            );
        }
    }

    // =====================================================
    // CALCULAR CAMBIO
    // =====================================================

    private BigDecimal calcularCambio(
            BigDecimal montoRecibido
    ) {

        return montoRecibido
                .subtract(
                        monto
                )
                .setScale(
                        2,
                        RoundingMode.HALF_UP
                );
    }

    // =====================================================
    // VALIDAR MÉTODO DE PAGO
    // =====================================================

    private MetodoPago validarMetodoPago(
            MetodoPago metodoPago
    ) {

        if (metodoPago == null) {

            throw new IllegalArgumentException(
                    "El método de pago es obligatorio."
            );
        }

        return metodoPago;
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
                    "Los últimos cuatro dígitos "
                            + "de la tarjeta son obligatorios."
            );
        }

        String valor =
                ultimos4.trim();

        if (!valor.matches(
                "\\d{4}"
        )) {

            throw new IllegalArgumentException(
                    "Los últimos cuatro dígitos "
                            + "de la tarjeta no son válidos."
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
                || uuid.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "El identificador de idempotencia "
                            + "del pago es obligatorio."
            );
        }

        String valor =
                uuid.trim();

        try {

            UUID.fromString(
                    valor
            );

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "El identificador de idempotencia "
                            + "del pago no es válido."
            );
        }

        if (valor.length() > 36) {

            throw new IllegalArgumentException(
                    "El identificador de idempotencia "
                            + "excede la longitud permitida."
            );
        }

        return valor;
    }

    // =====================================================
    // VALIDAR NÚMERO DE TRANSACCIÓN
    // =====================================================

    private String validarNumeroTransaccion(
            String numeroTransaccion
    ) {

        if (numeroTransaccion == null
                || numeroTransaccion.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "El número de transacción es obligatorio "
                            + "para un pago aprobado."
            );
        }

        String valor =
                numeroTransaccion.trim();

        if (valor.length() > 50) {

            throw new IllegalArgumentException(
                    "El número de transacción supera "
                            + "la longitud permitida."
            );
        }

        return valor;
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdPago() {
        return idPago;
    }

    public void setIdPago(
            Long idPago
    ) {

        this.idPago =
                idPago;
    }

    public Cita getCita() {
        return cita;
    }

    public void setCita(
            Cita cita
    ) {

        /*
         * Si el pago pertenece a laboratorio,
         * no permitimos asociarlo a otra cita.
         */
        if (cita != null
                && cita.getIdCita() != null
                && ordenLaboratorio != null
                && ordenLaboratorio.getCita() != null
                && ordenLaboratorio
                .getCita()
                .getIdCita() != null
                && !Objects.equals(
                cita.getIdCita(),
                ordenLaboratorio
                        .getCita()
                        .getIdCita()
        )) {

            throw new IllegalArgumentException(
                    "La cita no corresponde a la orden "
                            + "de laboratorio asociada al pago."
            );
        }

        this.cita =
                cita;
    }

    public OrdenLaboratorio getOrdenLaboratorio() {
        return ordenLaboratorio;
    }

    public void setOrdenLaboratorio(
            OrdenLaboratorio ordenLaboratorio
    ) {

        if (ordenLaboratorio == null) {

            this.ordenLaboratorio =
                    null;

            return;
        }

        validarOrdenLaboratorio(
                ordenLaboratorio
        );

        if (this.cita != null
                && this.cita.getIdCita() != null
                && !Objects.equals(
                this.cita.getIdCita(),
                ordenLaboratorio
                        .getCita()
                        .getIdCita()
        )) {

            throw new IllegalArgumentException(
                    "La orden de laboratorio no corresponde "
                            + "a la cita asociada al pago."
            );
        }

        this.ordenLaboratorio =
                ordenLaboratorio;

        /*
         * Si todavía no existe una cita asociada,
         * se obtiene automáticamente desde la orden.
         */
        if (this.cita == null) {

            this.cita =
                    ordenLaboratorio.getCita();
        }
    }

    public String getNumeroTransaccion() {
        return numeroTransaccion;
    }

    public void setNumeroTransaccion(
            String numeroTransaccion
    ) {

        this.numeroTransaccion =
                numeroTransaccion;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(
            BigDecimal monto
    ) {

        this.monto =
                monto;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(
            MetodoPago metodoPago
    ) {

        this.metodoPago =
                metodoPago;
    }

    public String getUltimos4Tarjeta() {
        return ultimos4Tarjeta;
    }

    public void setUltimos4Tarjeta(
            String ultimos4Tarjeta
    ) {

        this.ultimos4Tarjeta =
                ultimos4Tarjeta;
    }

    public BigDecimal getMontoRecibido() {
        return montoRecibido;
    }

    public void setMontoRecibido(
            BigDecimal montoRecibido
    ) {

        this.montoRecibido =
                montoRecibido;
    }

    public BigDecimal getCambio() {
        return cambio;
    }

    public void setCambio(
            BigDecimal cambio
    ) {

        this.cambio =
                cambio;
    }

    public String getUuidIdempotencia() {
        return uuidIdempotencia;
    }

    public void setUuidIdempotencia(
            String uuidIdempotencia
    ) {

        this.uuidIdempotencia =
                uuidIdempotencia;
    }

    public EstadoPago getEstado() {
        return estado;
    }

    public void setEstado(
            EstadoPago estado
    ) {

        this.estado =
                estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(
            LocalDateTime fechaCreacion
    ) {

        this.fechaCreacion =
                fechaCreacion;
    }

    public LocalDateTime getFechaProcesamiento() {
        return fechaProcesamiento;
    }

    public void setFechaProcesamiento(
            LocalDateTime fechaProcesamiento
    ) {

        this.fechaProcesamiento =
                fechaProcesamiento;
    }

    // =====================================================
    // TO STRING
    // =====================================================

    /**
     * Nunca imprime información sensible completa.
     */
    @Override
    public String toString() {

        return "Pago{"
                + "idPago="
                + idPago
                + ", estado="
                + estado
                + ", metodoPago="
                + metodoPago
                + ", numeroTransaccion='"
                + numeroTransaccion
                + '\''
                + ", monto="
                + monto
                + ", idOrdenLaboratorio="
                + (
                ordenLaboratorio != null
                        ? ordenLaboratorio
                        .getIdOrdenLaboratorio()
                        : null
        )
                + ", ultimos4Tarjeta='"
                + ultimos4Tarjeta
                + '\''
                + '}';
    }
}