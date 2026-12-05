package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: SignoVital
 * =========================================================
 *
 * CU-07: Toma de Signos Vitales.
 *
 * Registra los signos vitales de un paciente
 * asociados a una cita médica y al empleado
 * de enfermería que realizó la toma.
 *
 * Reglas:
 *
 * RN-CU07-01 Presión arterial.
 * RN-CU07-02 Temperatura.
 * RN-CU07-03 Peso.
 * RN-CU07-04 Talla.
 * RN-CU07-05 Frecuencia cardíaca.
 * RN-CU07-06 Alertas clínicas.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "signos_vitales",
        indexes = {

                @Index(
                        name = "idx_signo_vital_cita",
                        columnList = "id_cita"
                ),

                @Index(
                        name = "idx_signo_vital_enfermero",
                        columnList = "id_enfermero"
                ),

                @Index(
                        name = "idx_signo_vital_fecha",
                        columnList = "fecha_hora_registro"
                )
        },
        uniqueConstraints = {

                @UniqueConstraint(
                        name = "uk_signo_vital_cita",
                        columnNames = "id_cita"
                )
        }
)
public class SignoVital {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_signo_vital")
    private Long idSignoVital;

    // =====================================================
    // CITA
    // =====================================================
    //
    // No se usa @NotNull de Bean Validation aquí porque
    // la cita no viene desde el formulario.
    //
    // La relación se asigna posteriormente en el Service.
    //
    // nullable = false mantiene la obligatoriedad
    // en la base de datos.
    // =====================================================

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_cita",
            nullable = false,
            unique = true,
            foreignKey = @ForeignKey(
                    name = "fk_signo_vital_cita"
            )
    )
    private Cita cita;

    // =====================================================
    // ENFERMERO
    // =====================================================
    //
    // No se usa @NotNull de Bean Validation aquí porque
    // el enfermero se obtiene desde la sesión.
    //
    // El Service lo asigna antes de guardar.
    //
    // nullable = false mantiene la obligatoriedad
    // en PostgreSQL.
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_enfermero",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_signo_vital_enfermero"
            )
    )
    private Usuario enfermero;

    // =====================================================
    // PRESIÓN SISTÓLICA
    // RN-CU07-01
    // =====================================================

    @NotNull(
            message = "La presión sistólica es obligatoria."
    )
    @Min(
            value = 60,
            message = "La presión sistólica debe estar entre 60 y 250 mmHg."
    )
    @Max(
            value = 250,
            message = "La presión sistólica debe estar entre 60 y 250 mmHg."
    )
    @Column(
            name = "presion_sistolica",
            nullable = false
    )
    private Integer presionSistolica;

    // =====================================================
    // PRESIÓN DIASTÓLICA
    // RN-CU07-01
    // =====================================================

    @NotNull(
            message = "La presión diastólica es obligatoria."
    )
    @Min(
            value = 40,
            message = "La presión diastólica debe estar entre 40 y 150 mmHg."
    )
    @Max(
            value = 150,
            message = "La presión diastólica debe estar entre 40 y 150 mmHg."
    )
    @Column(
            name = "presion_diastolica",
            nullable = false
    )
    private Integer presionDiastolica;

    // =====================================================
    // TEMPERATURA
    // RN-CU07-02
    // =====================================================

    @NotNull(
            message = "La temperatura es obligatoria."
    )
    @DecimalMin(
            value = "34.0",
            message = "La temperatura debe estar entre 34.0 y 42.0°C con un decimal."
    )
    @DecimalMax(
            value = "42.0",
            message = "La temperatura debe estar entre 34.0 y 42.0°C con un decimal."
    )
    @Digits(
            integer = 2,
            fraction = 1,
            message = "La temperatura debe ingresarse con un decimal."
    )
    @Column(
            name = "temperatura",
            nullable = false,
            precision = 3,
            scale = 1
    )
    private BigDecimal temperatura;

    // =====================================================
    // PESO
    // RN-CU07-03
    // =====================================================

    @NotNull(
            message = "El peso es obligatorio."
    )
    @DecimalMin(
            value = "0.50",
            message = "El peso debe estar entre 0.5 y 300 kg con dos decimales."
    )
    @DecimalMax(
            value = "300.00",
            message = "El peso debe estar entre 0.5 y 300 kg con dos decimales."
    )
    @Digits(
            integer = 3,
            fraction = 2,
            message = "El peso debe ingresarse con máximo dos decimales."
    )
    @Column(
            name = "peso",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal peso;

    // =====================================================
    // TALLA
    // RN-CU07-04
    // =====================================================

    @NotNull(
            message = "La talla es obligatoria."
    )
    @DecimalMin(
            value = "30.00",
            message = "La talla debe estar entre 30 y 250 cm con dos decimales."
    )
    @DecimalMax(
            value = "250.00",
            message = "La talla debe estar entre 30 y 250 cm con dos decimales."
    )
    @Digits(
            integer = 3,
            fraction = 2,
            message = "La talla debe ingresarse con máximo dos decimales."
    )
    @Column(
            name = "talla",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal talla;

    // =====================================================
    // FRECUENCIA CARDÍACA
    // RN-CU07-05
    // =====================================================

    @NotNull(
            message = "La frecuencia cardíaca es obligatoria."
    )
    @Min(
            value = 30,
            message = "La frecuencia cardíaca debe estar entre 30 y 220 latidos por minuto."
    )
    @Max(
            value = 220,
            message = "La frecuencia cardíaca debe estar entre 30 y 220 latidos por minuto."
    )
    @Column(
            name = "frecuencia_cardiaca",
            nullable = false
    )
    private Integer frecuenciaCardiaca;

    // =====================================================
    // EMERGENCIA
    // CU-07 FA01
    // =====================================================

    @Column(
            name = "es_emergencia",
            nullable = false
    )
    private Boolean esEmergencia = false;

    // =====================================================
    // ALERTAS CLÍNICAS
    // RN-CU07-06
    // =====================================================

    @Column(
            name = "presion_fuera_rango",
            nullable = false
    )
    private Boolean presionFueraRango = false;

    @Column(
            name = "temperatura_fuera_rango",
            nullable = false
    )
    private Boolean temperaturaFueraRango = false;

    @Column(
            name = "frecuencia_fuera_rango",
            nullable = false
    )
    private Boolean frecuenciaFueraRango = false;

    // =====================================================
    // FECHA Y HORA
    // =====================================================

    @Column(
            name = "fecha_hora_registro",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaHoraRegistro;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public SignoVital() {
    }

    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void prepararRegistro() {

        if (fechaHoraRegistro == null) {

            fechaHoraRegistro =
                    LocalDateTime.now();
        }

        if (esEmergencia == null) {

            esEmergencia =
                    false;
        }

        calcularAlertasClinicas();
    }

    // =====================================================
    // PRE UPDATE
    // =====================================================

    @PreUpdate
    private void prepararActualizacion() {

        if (esEmergencia == null) {

            esEmergencia =
                    false;
        }

        calcularAlertasClinicas();
    }

    // =====================================================
    // RN-CU07-06
    // CALCULAR ALERTAS CLÍNICAS
    // =====================================================

    public void calcularAlertasClinicas() {

        // =================================================
        // PRESIÓN ARTERIAL
        //
        // Normal:
        // 90/60 a 140/90
        // =================================================

        presionFueraRango =
                presionSistolica != null
                        &&
                        presionDiastolica != null
                        &&
                        (
                                presionSistolica < 90
                                        ||
                                        presionSistolica > 140
                                        ||
                                        presionDiastolica < 60
                                        ||
                                        presionDiastolica > 90
                        );

        // =================================================
        // TEMPERATURA
        //
        // Normal:
        // 36.0 a 37.5 °C
        // =================================================

        temperaturaFueraRango =
                temperatura != null
                        &&
                        (
                                temperatura.compareTo(
                                        new BigDecimal(
                                                "36.0"
                                        )
                                ) < 0
                                        ||
                                        temperatura.compareTo(
                                                new BigDecimal(
                                                        "37.5"
                                                )
                                        ) > 0
                        );

        // =================================================
        // FRECUENCIA CARDÍACA
        //
        // Normal:
        // 60 a 100 lpm
        // =================================================

        frecuenciaFueraRango =
                frecuenciaCardiaca != null
                        &&
                        (
                                frecuenciaCardiaca < 60
                                        ||
                                        frecuenciaCardiaca > 100
                        );
    }

    // =====================================================
    // CONSULTAS DE ALERTAS
    // =====================================================

    public boolean tieneAlertaClinica() {

        return Boolean.TRUE.equals(
                presionFueraRango
        )
                ||
                Boolean.TRUE.equals(
                        temperaturaFueraRango
                )
                ||
                Boolean.TRUE.equals(
                        frecuenciaFueraRango
                );
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdSignoVital() {

        return idSignoVital;
    }

    public void setIdSignoVital(
            Long idSignoVital
    ) {

        this.idSignoVital =
                idSignoVital;
    }

    public Cita getCita() {

        return cita;
    }

    public void setCita(
            Cita cita
    ) {

        this.cita =
                cita;
    }

    public Usuario getEnfermero() {

        return enfermero;
    }

    public void setEnfermero(
            Usuario enfermero
    ) {

        this.enfermero =
                enfermero;
    }

    public Integer getPresionSistolica() {

        return presionSistolica;
    }

    public void setPresionSistolica(
            Integer presionSistolica
    ) {

        this.presionSistolica =
                presionSistolica;
    }

    public Integer getPresionDiastolica() {

        return presionDiastolica;
    }

    public void setPresionDiastolica(
            Integer presionDiastolica
    ) {

        this.presionDiastolica =
                presionDiastolica;
    }

    public BigDecimal getTemperatura() {

        return temperatura;
    }

    public void setTemperatura(
            BigDecimal temperatura
    ) {

        this.temperatura =
                temperatura;
    }

    public BigDecimal getPeso() {

        return peso;
    }

    public void setPeso(
            BigDecimal peso
    ) {

        this.peso =
                peso;
    }

    public BigDecimal getTalla() {

        return talla;
    }

    public void setTalla(
            BigDecimal talla
    ) {

        this.talla =
                talla;
    }

    public Integer getFrecuenciaCardiaca() {

        return frecuenciaCardiaca;
    }

    public void setFrecuenciaCardiaca(
            Integer frecuenciaCardiaca
    ) {

        this.frecuenciaCardiaca =
                frecuenciaCardiaca;
    }

    public Boolean getEsEmergencia() {

        return esEmergencia;
    }

    public void setEsEmergencia(
            Boolean esEmergencia
    ) {

        this.esEmergencia =
                esEmergencia;
    }

    public Boolean getPresionFueraRango() {

        return presionFueraRango;
    }

    public Boolean getTemperaturaFueraRango() {

        return temperaturaFueraRango;
    }

    public Boolean getFrecuenciaFueraRango() {

        return frecuenciaFueraRango;
    }

    public LocalDateTime getFechaHoraRegistro() {

        return fechaHoraRegistro;
    }

    // =====================================================
    // TO STRING
    // =====================================================

    @Override
    public String toString() {

        return "Signos vitales - Cita "
                +
                (
                        cita != null
                                ? cita.getIdCita()
                                : "sin cita"
                );
    }
}