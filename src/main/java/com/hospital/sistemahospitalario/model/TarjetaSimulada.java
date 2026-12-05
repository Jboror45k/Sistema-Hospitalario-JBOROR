package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: Tarjeta Simulada
 * =========================================================
 * Representa una tarjeta ficticia utilizada exclusivamente
 * para simular la pasarela de pago del CU-04.
 *
 * IMPORTANTE:
 *
 * - No representa tarjetas bancarias reales.
 * - No almacena el número completo de tarjeta.
 * - No almacena CVV.
 * - El número se identificará mediante un hash.
 * - Solamente se conservan los últimos 4 dígitos para
 *   mostrar información segura en comprobantes.
 *
 * Cada tarjeta puede configurarse para devolver un
 * resultado determinado durante las pruebas:
 *
 * - APROBADO
 * - RECHAZO_BANCARIO
 * - ERROR_PROCESAMIENTO
 * - ERROR_COMUNICACION
 *
 * =========================================================
 */
@Entity
@Table(
        name = "tarjetas_simuladas",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_tarjeta_simulada_hash",
                        columnNames = "numero_hash"
                )
        },
        indexes = {
                @Index(
                        name = "idx_tarjeta_simulada_hash",
                        columnList = "numero_hash"
                ),
                @Index(
                        name = "idx_tarjeta_simulada_resultado",
                        columnList = "resultado_simulado"
                )
        }
)
public class TarjetaSimulada {

    /**
     * Resultado que devolverá la pasarela simulada
     * cuando se utilice esta tarjeta.
     */
    public enum ResultadoSimulado {

        /**
         * La transacción será aprobada.
         */
        APROBADO,

        /**
         * Simula un rechazo realizado por el banco.
         */
        RECHAZO_BANCARIO,

        /**
         * Simula un problema interno durante
         * el procesamiento del pago.
         */
        ERROR_PROCESAMIENTO,

        /**
         * Simula que no fue posible comunicarse
         * con la pasarela de pago.
         */
        ERROR_COMUNICACION
    }

    /**
     * Identificador interno de la tarjeta simulada.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tarjeta_simulada")
    private Long idTarjetaSimulada;

    /**
     * Hash del número de tarjeta ficticia.
     *
     * Nunca se guarda el número completo directamente
     * en PostgreSQL.
     */
    @Column(
            name = "numero_hash",
            nullable = false,
            unique = true,
            length = 64
    )
    private String numeroHash;

    /**
     * Últimos cuatro dígitos utilizados solamente
     * para identificación visual.
     */
    @Column(
            name = "ultimos_4",
            nullable = false,
            length = 4
    )
    private String ultimos4;

    /**
     * Nombre ficticio del titular.
     *
     * Se almacenará en mayúsculas.
     */
    @Column(
            name = "nombre_titular",
            nullable = false,
            length = 100
    )
    private String nombreTitular;

    /**
     * Mes de vencimiento.
     *
     * Valores permitidos:
     * 1 a 12.
     */
    @Column(
            name = "mes_vencimiento",
            nullable = false
    )
    private Integer mesVencimiento;

    /**
     * Año de vencimiento completo.
     *
     * Ejemplo:
     * 2028
     */
    @Column(
            name = "anio_vencimiento",
            nullable = false
    )
    private Integer anioVencimiento;

    /**
     * Permite activar o desactivar una tarjeta
     * ficticia sin eliminarla físicamente.
     */
    @Column(
            name = "activa",
            nullable = false
    )
    private Boolean activa = true;

    /**
     * Resultado configurado para esta tarjeta.
     */
    @Enumerated(EnumType.STRING)
    @Column(
            name = "resultado_simulado",
            nullable = false,
            length = 30
    )
    private ResultadoSimulado resultadoSimulado =
            ResultadoSimulado.APROBADO;

    /**
     * Fecha en que la tarjeta simulada fue registrada.
     */
    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaCreacion;

    /**
     * Constructor requerido por JPA.
     */
    public TarjetaSimulada() {
    }

    /**
     * Constructor utilizado para registrar tarjetas
     * de prueba.
     */
    public TarjetaSimulada(
            String numeroHash,
            String ultimos4,
            String nombreTitular,
            Integer mesVencimiento,
            Integer anioVencimiento,
            ResultadoSimulado resultadoSimulado
    ) {

        this.numeroHash = numeroHash;
        this.ultimos4 = ultimos4;
        this.nombreTitular = nombreTitular;
        this.mesVencimiento = mesVencimiento;
        this.anioVencimiento = anioVencimiento;
        this.resultadoSimulado = resultadoSimulado;
        this.activa = true;
    }

    /**
     * Completa automáticamente algunos datos antes
     * de insertar el registro.
     */
    @PrePersist
    private void prepararNuevaTarjeta() {

        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }

        if (activa == null) {
            activa = true;
        }

        if (resultadoSimulado == null) {
            resultadoSimulado =
                    ResultadoSimulado.APROBADO;
        }

        if (nombreTitular != null) {

            nombreTitular =
                    nombreTitular
                            .trim()
                            .toUpperCase();
        }
    }

    /**
     * Desactiva lógicamente la tarjeta simulada.
     */
    public void desactivar() {
        this.activa = false;
    }

    /**
     * Reactiva una tarjeta simulada.
     */
    public void reactivar() {
        this.activa = true;
    }

    public Long getIdTarjetaSimulada() {
        return idTarjetaSimulada;
    }

    public void setIdTarjetaSimulada(
            Long idTarjetaSimulada
    ) {
        this.idTarjetaSimulada =
                idTarjetaSimulada;
    }

    public String getNumeroHash() {
        return numeroHash;
    }

    public void setNumeroHash(
            String numeroHash
    ) {
        this.numeroHash = numeroHash;
    }

    public String getUltimos4() {
        return ultimos4;
    }

    public void setUltimos4(
            String ultimos4
    ) {
        this.ultimos4 = ultimos4;
    }

    public String getNombreTitular() {
        return nombreTitular;
    }

    public void setNombreTitular(
            String nombreTitular
    ) {
        this.nombreTitular = nombreTitular;
    }

    public Integer getMesVencimiento() {
        return mesVencimiento;
    }

    public void setMesVencimiento(
            Integer mesVencimiento
    ) {
        this.mesVencimiento =
                mesVencimiento;
    }

    public Integer getAnioVencimiento() {
        return anioVencimiento;
    }

    public void setAnioVencimiento(
            Integer anioVencimiento
    ) {
        this.anioVencimiento =
                anioVencimiento;
    }

    public Boolean getActiva() {
        return activa;
    }

    public void setActiva(
            Boolean activa
    ) {
        this.activa = activa;
    }

    public ResultadoSimulado getResultadoSimulado() {
        return resultadoSimulado;
    }

    public void setResultadoSimulado(
            ResultadoSimulado resultadoSimulado
    ) {
        this.resultadoSimulado =
                resultadoSimulado;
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

    @Override
    public String toString() {

        return "TarjetaSimulada{"
                + "id="
                + idTarjetaSimulada
                + ", ultimos4='"
                + ultimos4
                + '\''
                + ", resultado="
                + resultadoSimulado
                + '}';
    }
}