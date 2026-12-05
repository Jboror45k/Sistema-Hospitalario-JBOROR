package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * =========================================================
 * ENTIDAD: DetalleDespacho
 * =========================================================
 *
 * CU-11 - Despacho de Medicamentos
 *
 * Representa cada medicamento incluido dentro
 * de un despacho de farmacia.
 *
 * Permite registrar:
 *
 * - Medicamento prescrito.
 * - Medicamento realmente entregado.
 * - Cantidad prescrita.
 * - Cantidad entregada.
 * - Precio unitario.
 * - Subtotal.
 * - Sustitución.
 * - Motivo de sustitución.
 * - Medicamento adquirido o no adquirido.
 *
 * IMPORTANTE:
 *
 * La receta médica original NO se modifica.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "detalle_despacho"
)
public class DetalleDespacho {


    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_detalle_despacho"
    )
    private Long idDetalleDespacho;


    // =====================================================
    // DESPACHO
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_despacho",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_detalle_despacho_despacho"
            )
    )
    private Despacho despacho;


    // =====================================================
    // DETALLE ORIGINAL DE LA RECETA
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_detalle_receta_medica",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_detalle_despacho_detalle_receta"
            )
    )
    private DetalleRecetaMedica detalleRecetaMedica;


    // =====================================================
    // MEDICAMENTO ENTREGADO
    // =====================================================
    //
    // Normalmente será el mismo medicamento prescrito.
    //
    // Si hubo sustitución, aquí se guarda el medicamento
    // realmente entregado.
    //
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_medicamento",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_detalle_despacho_medicamento"
            )
    )
    private Medicamento medicamento;


    // =====================================================
    // CANTIDAD PRESCRITA
    // =====================================================

    @Column(
            name = "cantidad_prescrita",
            nullable = false
    )
    private Integer cantidadPrescrita;


    // =====================================================
    // CANTIDAD ENTREGADA
    // =====================================================
    //
    // Puede ser:
    //
    // > 0  cuando el medicamento fue adquirido.
    // = 0  cuando el paciente decidió no adquirirlo.
    //
    // Nunca puede ser negativa.
    //
    // =====================================================

    @Column(
            name = "cantidad_entregada",
            nullable = false
    )
    private Integer cantidadEntregada;


    // =====================================================
    // PRECIO UNITARIO
    // =====================================================
    //
    // Se copia desde el medicamento al momento
    // del despacho.
    //
    // Así se conserva el precio histórico.
    //
    // =====================================================

    @Column(
            name = "precio_unitario",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal precioUnitario;


    // =====================================================
    // SUBTOTAL
    // =====================================================

    @Column(
            name = "subtotal",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal subtotal;


    // =====================================================
    // ADQUIRIDO
    // =====================================================
    //
    // true:
    // el paciente adquirió el medicamento.
    //
    // false:
    // el paciente decidió no adquirirlo.
    //
    // =====================================================

    @Column(
            name = "adquirido",
            nullable = false
    )
    private Boolean adquirido;


    // =====================================================
    // SUSTITUIDO
    // =====================================================

    @Column(
            name = "sustituido",
            nullable = false
    )
    private Boolean sustituido;


    // =====================================================
    // MOTIVO DE SUSTITUCIÓN
    // =====================================================

    @Column(
            name = "motivo_sustitucion",
            length = 1000
    )
    private String motivoSustitucion;


    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    public void prePersist() {

        if (adquirido == null) {
            adquirido = true;
        }

        if (sustituido == null) {
            sustituido = false;
        }

        normalizarTexto();

        calcularSubtotal();
    }


    // =====================================================
    // PRE UPDATE
    // =====================================================

    @PreUpdate
    public void preUpdate() {

        if (adquirido == null) {
            adquirido = true;
        }

        if (sustituido == null) {
            sustituido = false;
        }

        normalizarTexto();

        calcularSubtotal();
    }


    // =====================================================
    // VALIDAR
    // =====================================================

    public void validar() {

        // =================================================
        // DESPACHO
        // =================================================

        if (
                despacho == null
                        ||
                        despacho.getIdDespacho() == null
        ) {

            throw new IllegalStateException(
                    "El detalle debe pertenecer a un despacho válido."
            );
        }


        // =================================================
        // DETALLE ORIGINAL DE RECETA
        // =================================================

        if (
                detalleRecetaMedica == null
                        ||
                        detalleRecetaMedica
                                .getIdDetalleRecetaMedica() == null
        ) {

            throw new IllegalStateException(
                    "El detalle del despacho debe estar "
                            + "relacionado con una prescripción válida."
            );
        }


        // =================================================
        // MEDICAMENTO
        // =================================================

        if (
                medicamento == null
                        ||
                        medicamento.getIdMedicamento() == null
        ) {

            throw new IllegalStateException(
                    "Debe indicar el medicamento asociado al despacho."
            );
        }


        // =================================================
        // CANTIDAD PRESCRITA
        // =================================================

        if (
                cantidadPrescrita == null
                        ||
                        cantidadPrescrita <= 0
        ) {

            throw new IllegalStateException(
                    "La cantidad prescrita debe ser mayor a cero."
            );
        }


        // =================================================
        // ADQUIRIDO
        // =================================================

        if (adquirido == null) {

            throw new IllegalStateException(
                    "Debe indicar si el medicamento fue adquirido."
            );
        }


        // =================================================
        // CANTIDAD ENTREGADA
        // =================================================

        if (cantidadEntregada == null) {

            throw new IllegalStateException(
                    "La cantidad entregada es obligatoria."
            );
        }


        if (cantidadEntregada < 0) {

            throw new IllegalStateException(
                    "La cantidad entregada no puede ser negativa."
            );
        }


        // =================================================
        // SI FUE ADQUIRIDO
        // =================================================

        if (
                Boolean.TRUE.equals(adquirido)
                        &&
                        cantidadEntregada <= 0
        ) {

            throw new IllegalStateException(
                    "Si el medicamento fue adquirido, "
                            + "la cantidad entregada debe ser mayor a cero."
            );
        }


        // =================================================
        // SI NO FUE ADQUIRIDO
        // =================================================

        if (
                Boolean.FALSE.equals(adquirido)
                        &&
                        cantidadEntregada != 0
        ) {

            throw new IllegalStateException(
                    "Si el medicamento no fue adquirido, "
                            + "la cantidad entregada debe ser cero."
            );
        }


        // =================================================
        // NO ENTREGAR MÁS DE LO PRESCRITO
        // =================================================

        if (
                cantidadEntregada
                        >
                        cantidadPrescrita
        ) {

            throw new IllegalStateException(
                    "La cantidad entregada no puede superar "
                            + "la cantidad prescrita."
            );
        }


        // =================================================
        // PRECIO UNITARIO
        // =================================================

        if (precioUnitario == null) {

            throw new IllegalStateException(
                    "El precio unitario es obligatorio."
            );
        }


        if (
                precioUnitario.compareTo(
                        BigDecimal.ZERO
                ) < 0
        ) {

            throw new IllegalStateException(
                    "El precio unitario no puede ser negativo."
            );
        }


        // =================================================
        // SUSTITUCIÓN
        // =================================================

        if (sustituido == null) {

            throw new IllegalStateException(
                    "Debe indicar si el medicamento fue sustituido."
            );
        }


        // =================================================
        // NO SE PUEDE SUSTITUIR ALGO NO ADQUIRIDO
        // =================================================

        if (
                Boolean.TRUE.equals(sustituido)
                        &&
                        Boolean.FALSE.equals(adquirido)
        ) {

            throw new IllegalStateException(
                    "Un medicamento no adquirido no puede "
                            + "registrarse como sustituido."
            );
        }


        // =================================================
        // MOTIVO OBLIGATORIO SI HUBO SUSTITUCIÓN
        // =================================================

        if (Boolean.TRUE.equals(sustituido)) {

            if (
                    motivoSustitucion == null
                            ||
                            motivoSustitucion.isBlank()
            ) {

                throw new IllegalStateException(
                        "El motivo de sustitución es obligatorio."
                );
            }
        }


        // =================================================
        // SI NO HUBO SUSTITUCIÓN
        // =================================================

        if (
                Boolean.FALSE.equals(sustituido)
                        &&
                        motivoSustitucion != null
                        &&
                        !motivoSustitucion.isBlank()
        ) {

            throw new IllegalStateException(
                    "No debe registrar motivo de sustitución "
                            + "si el medicamento no fue sustituido."
            );
        }


        // =================================================
        // LONGITUD DEL MOTIVO
        // =================================================

        if (
                motivoSustitucion != null
                        &&
                        motivoSustitucion.trim().length() > 1000
        ) {

            throw new IllegalStateException(
                    "El motivo de sustitución no puede "
                            + "superar los 1000 caracteres."
            );
        }


        // =================================================
        // CALCULAR SUBTOTAL FINAL
        // =================================================

        calcularSubtotal();
    }


    // =====================================================
    // CALCULAR SUBTOTAL
    // =====================================================

    public void calcularSubtotal() {

        if (
                Boolean.FALSE.equals(adquirido)
                        ||
                        precioUnitario == null
                        ||
                        cantidadEntregada == null
                        ||
                        cantidadEntregada <= 0
        ) {

            subtotal = BigDecimal.ZERO;

            return;
        }


        subtotal =
                precioUnitario.multiply(
                        BigDecimal.valueOf(
                                cantidadEntregada
                        )
                );
    }


    // =====================================================
    // NORMALIZAR TEXTO
    // =====================================================

    private void normalizarTexto() {

        if (motivoSustitucion != null) {

            motivoSustitucion =
                    motivoSustitucion.trim();

            if (motivoSustitucion.isBlank()) {

                motivoSustitucion = null;
            }
        }
    }


    // =====================================================
    // MÉTODOS DE AYUDA
    // =====================================================

    public boolean fueAdquirido() {

        return Boolean.TRUE.equals(
                adquirido
        );
    }


    public boolean fueSustituido() {

        return Boolean.TRUE.equals(
                sustituido
        );
    }


    public boolean esDespachoParcial() {

        if (
                Boolean.FALSE.equals(adquirido)
                        ||
                        cantidadPrescrita == null
                        ||
                        cantidadEntregada == null
        ) {

            return false;
        }

        return cantidadEntregada
                <
                cantidadPrescrita;
    }


    public boolean noFueAdquirido() {

        return Boolean.FALSE.equals(
                adquirido
        );
    }


    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdDetalleDespacho() {

        return idDetalleDespacho;
    }


    public void setIdDetalleDespacho(
            Long idDetalleDespacho
    ) {

        this.idDetalleDespacho =
                idDetalleDespacho;
    }


    public Despacho getDespacho() {

        return despacho;
    }


    public void setDespacho(
            Despacho despacho
    ) {

        this.despacho =
                despacho;
    }


    public DetalleRecetaMedica getDetalleRecetaMedica() {

        return detalleRecetaMedica;
    }


    public void setDetalleRecetaMedica(
            DetalleRecetaMedica detalleRecetaMedica
    ) {

        this.detalleRecetaMedica =
                detalleRecetaMedica;
    }


    public Medicamento getMedicamento() {

        return medicamento;
    }


    public void setMedicamento(
            Medicamento medicamento
    ) {

        this.medicamento =
                medicamento;
    }


    public Integer getCantidadPrescrita() {

        return cantidadPrescrita;
    }


    public void setCantidadPrescrita(
            Integer cantidadPrescrita
    ) {

        this.cantidadPrescrita =
                cantidadPrescrita;
    }


    public Integer getCantidadEntregada() {

        return cantidadEntregada;
    }


    public void setCantidadEntregada(
            Integer cantidadEntregada
    ) {

        this.cantidadEntregada =
                cantidadEntregada;
    }


    public BigDecimal getPrecioUnitario() {

        return precioUnitario;
    }


    public void setPrecioUnitario(
            BigDecimal precioUnitario
    ) {

        this.precioUnitario =
                precioUnitario;
    }


    public BigDecimal getSubtotal() {

        return subtotal;
    }


    public void setSubtotal(
            BigDecimal subtotal
    ) {

        this.subtotal =
                subtotal;
    }


    public Boolean getAdquirido() {

        return adquirido;
    }


    public void setAdquirido(
            Boolean adquirido
    ) {

        this.adquirido =
                adquirido;
    }


    public Boolean getSustituido() {

        return sustituido;
    }


    public void setSustituido(
            Boolean sustituido
    ) {

        this.sustituido =
                sustituido;
    }


    public String getMotivoSustitucion() {

        return motivoSustitucion;
    }


    public void setMotivoSustitucion(
            String motivoSustitucion
    ) {

        this.motivoSustitucion =
                motivoSustitucion;
    }
}