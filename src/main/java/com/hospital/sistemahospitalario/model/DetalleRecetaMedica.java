package com.hospital.sistemahospitalario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * =========================================================
 * ENTIDAD: DetalleRecetaMedica
 * =========================================================
 *
 * CU-08 - FA04
 *
 * Representa cada medicamento incluido en una
 * receta médica.
 *
 * Reglas clínicas obligatorias:
 *
 * - Medicamento.
 * - Dosis.
 * - Frecuencia.
 * - Duración.
 *
 * Indicaciones es opcional.
 *
 * =========================================================
 *
 * INTEGRACIÓN CU-11 - FARMACIA
 *
 * Para permitir el despacho seguro de medicamentos se
 * agregan:
 *
 * - Referencia al medicamento del catálogo.
 * - Cantidad recetada.
 *
 * IMPORTANTE:
 *
 * El campo "medicamento" String se conserva porque
 * representa el texto clínico original utilizado en
 * la receta médica y en su firma digital.
 *
 * El campo "medicamentoCatalogo" sirve únicamente como
 * referencia operativa para:
 *
 * - Inventario.
 * - Precio.
 * - Despacho.
 * - Stock por sucursal.
 *
 * Los nuevos campos son temporalmente opcionales para
 * conservar compatibilidad con recetas existentes.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "detalle_receta_medica"
)
public class DetalleRecetaMedica {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_detalle_receta_medica"
    )
    private Long idDetalleRecetaMedica;

    // =====================================================
    // RECETA
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_receta_medica",
            nullable = false
    )
    private RecetaMedica recetaMedica;

    // =====================================================
    // MEDICAMENTO - TEXTO CLÍNICO ORIGINAL
    // =====================================================
    //
    // Este campo NO debe eliminarse.
    //
    // Forma parte del contenido clínico original
    // de la receta médica.
    //
    // Ejemplo:
    //
    // "Amoxicilina 500 mg"
    //
    // =====================================================

    @Column(
            name = "medicamento",
            nullable = false,
            length = 200
    )
    private String medicamento;

    // =====================================================
    // MEDICAMENTO DEL CATÁLOGO
    // CU-11 - FARMACIA
    // =====================================================
    //
    // Referencia operativa utilizada para relacionar
    // la receta con:
    //
    // - Inventario.
    // - Precio.
    // - Stock.
    // - Despacho.
    //
    // Temporalmente puede ser NULL para permitir que
    // recetas antiguas continúen siendo válidas.
    //
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "id_medicamento",
            foreignKey = @ForeignKey(
                    name = "fk_detalle_receta_medicamento"
            )
    )
    private Medicamento medicamentoCatalogo;

    // =====================================================
    // CANTIDAD RECETADA
    // CU-11 - FARMACIA
    // =====================================================
    //
    // Cantidad total indicada por el médico para este
    // medicamento.
    //
    // Temporalmente se permite NULL para conservar
    // compatibilidad con recetas ya registradas antes
    // de implementar el módulo de Farmacia.
    //
    // Las nuevas recetas serán validadas posteriormente
    // desde RecetaMedicaService.
    //
    // =====================================================

    @Column(
            name = "cantidad"
    )
    private Integer cantidad;

    // =====================================================
    // DOSIS
    // =====================================================

    @Column(
            name = "dosis",
            nullable = false,
            length = 150
    )
    private String dosis;

    // =====================================================
    // FRECUENCIA
    // =====================================================

    @Column(
            name = "frecuencia",
            nullable = false,
            length = 150
    )
    private String frecuencia;

    // =====================================================
    // DURACIÓN
    // =====================================================

    @Column(
            name = "duracion",
            nullable = false,
            length = 150
    )
    private String duracion;

    // =====================================================
    // INDICACIONES
    // =====================================================

    @Column(
            name = "indicaciones",
            length = 1000
    )
    private String indicaciones;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public DetalleRecetaMedica() {
    }

    // =====================================================
    // CICLO DE VIDA
    // =====================================================

    @PrePersist
    @PreUpdate
    private void prepararDatos() {

        limpiarDatos();

        validar();
    }

    // =====================================================
    // VALIDACIÓN
    // =====================================================

    public void validar() {

        // =================================================
        // RECETA
        // =================================================

        if (recetaMedica == null
                || recetaMedica.getIdRecetaMedica() == null) {

            throw new IllegalStateException(
                    "El detalle debe pertenecer a una receta médica válida."
            );
        }

        // =================================================
        // MEDICAMENTO CLÍNICO
        // =================================================

        validarCampoObligatorio(
                medicamento,
                "El medicamento es obligatorio.",
                200,
                "El medicamento no puede superar los 200 caracteres."
        );

        // =================================================
        // DOSIS
        // =================================================

        validarCampoObligatorio(
                dosis,
                "La dosis es obligatoria.",
                150,
                "La dosis no puede superar los 150 caracteres."
        );

        // =================================================
        // FRECUENCIA
        // =================================================

        validarCampoObligatorio(
                frecuencia,
                "La frecuencia es obligatoria.",
                150,
                "La frecuencia no puede superar los 150 caracteres."
        );

        // =================================================
        // DURACIÓN
        // =================================================

        validarCampoObligatorio(
                duracion,
                "La duración es obligatoria.",
                150,
                "La duración no puede superar los 150 caracteres."
        );

        // =================================================
        // INDICACIONES
        // =================================================

        if (indicaciones != null
                && indicaciones.length() > 1000) {

            throw new IllegalStateException(
                    "Las indicaciones no pueden superar los 1000 caracteres."
            );
        }

        // =================================================
        // CAMPOS CU-11
        // =================================================
        //
        // NO hacemos obligatorio medicamentoCatalogo ni
        // cantidad todavía.
        //
        // Esto evita romper recetas antiguas existentes
        // en la base de datos.
        //
        // Para las nuevas recetas, estas reglas serán
        // controladas desde RecetaMedicaService.
        //
        // Si cantidad viene informada, sí impedimos
        // valores inválidos.
        //
        // =================================================

        if (cantidad != null
                && cantidad <= 0) {

            throw new IllegalStateException(
                    "La cantidad del medicamento debe ser mayor a cero."
            );
        }
    }

    // =====================================================
    // VALIDACIÓN AUXILIAR
    // =====================================================

    private void validarCampoObligatorio(
            String valor,
            String mensajeObligatorio,
            int maximo,
            String mensajeLongitud
    ) {

        if (valor == null
                || valor.isBlank()) {

            throw new IllegalStateException(
                    mensajeObligatorio
            );
        }

        if (valor.length() > maximo) {

            throw new IllegalStateException(
                    mensajeLongitud
            );
        }
    }

    // =====================================================
    // LIMPIEZA
    // =====================================================

    private void limpiarDatos() {

        medicamento =
                limpiarObligatorio(
                        medicamento
                );

        dosis =
                limpiarObligatorio(
                        dosis
                );

        frecuencia =
                limpiarObligatorio(
                        frecuencia
                );

        duracion =
                limpiarObligatorio(
                        duracion
                );

        if (indicaciones != null) {

            indicaciones =
                    indicaciones.isBlank()
                            ? null
                            : indicaciones.trim();
        }
    }

    private String limpiarObligatorio(
            String valor
    ) {

        if (valor == null) {

            return null;
        }

        return valor.trim();
    }

    // =====================================================
    // CONSULTAS CU-11
    // =====================================================

    /**
     * Indica si el detalle ya se encuentra relacionado
     * con un medicamento del catálogo.
     */
    public boolean tieneMedicamentoCatalogo() {

        return medicamentoCatalogo != null
                && medicamentoCatalogo.getIdMedicamento() != null;
    }

    /**
     * Indica si el detalle posee una cantidad válida
     * para ser utilizada por Farmacia.
     */
    public boolean tieneCantidadValida() {

        return cantidad != null
                && cantidad > 0;
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdDetalleRecetaMedica() {

        return idDetalleRecetaMedica;
    }

    public void setIdDetalleRecetaMedica(
            Long idDetalleRecetaMedica
    ) {

        this.idDetalleRecetaMedica =
                idDetalleRecetaMedica;
    }

    public RecetaMedica getRecetaMedica() {

        return recetaMedica;
    }

    public void setRecetaMedica(
            RecetaMedica recetaMedica
    ) {

        this.recetaMedica =
                recetaMedica;
    }

    public String getMedicamento() {

        return medicamento;
    }

    public void setMedicamento(
            String medicamento
    ) {

        this.medicamento =
                medicamento;
    }

    public Medicamento getMedicamentoCatalogo() {

        return medicamentoCatalogo;
    }

    public void setMedicamentoCatalogo(
            Medicamento medicamentoCatalogo
    ) {

        this.medicamentoCatalogo =
                medicamentoCatalogo;
    }

    public Integer getCantidad() {

        return cantidad;
    }

    public void setCantidad(
            Integer cantidad
    ) {

        this.cantidad =
                cantidad;
    }

    public String getDosis() {

        return dosis;
    }

    public void setDosis(
            String dosis
    ) {

        this.dosis =
                dosis;
    }

    public String getFrecuencia() {

        return frecuencia;
    }

    public void setFrecuencia(
            String frecuencia
    ) {

        this.frecuencia =
                frecuencia;
    }

    public String getDuracion() {

        return duracion;
    }

    public void setDuracion(
            String duracion
    ) {

        this.duracion =
                duracion;
    }

    public String getIndicaciones() {

        return indicaciones;
    }

    public void setIndicaciones(
            String indicaciones
    ) {

        this.indicaciones =
                indicaciones;
    }
}