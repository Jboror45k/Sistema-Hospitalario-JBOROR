package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: Despacho
 * =========================================================
 *
 * CU-11 - Despacho de Medicamentos
 *
 * Representa la cabecera de un despacho realizado
 * por Farmacia.
 *
 * Guarda:
 *
 * - Receta atendida.
 * - Farmacéutico responsable.
 * - Sucursal donde se realizó el despacho.
 * - Fecha y hora.
 * - Total calculado.
 * - Estado del despacho.
 * - Observaciones.
 *
 * IMPORTANTE:
 *
 * Los medicamentos entregados se almacenarán en
 * DetalleDespacho.
 *
 * El total debe ser calculado por el servidor.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "despachos",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_despacho_receta",
                        columnNames = "id_receta_medica"
                )
        }
)
public class Despacho {

    // =====================================================
    // ESTADOS
    // =====================================================

    public enum EstadoDespacho {

        PENDIENTE,

        CONFIRMADO,

        CANCELADO
    }


    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_despacho"
    )
    private Long idDespacho;


    // =====================================================
    // RECETA
    // =====================================================
    //
    // Una receta solamente podrá tener un despacho final.
    //
    // La lógica de despachos parciales se controlará en
    // Service antes de ampliar esta restricción, ya que el
    // CU no define claramente múltiples despachos parciales.
    //
    // =====================================================

    @OneToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_receta_medica",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_despacho_receta"
            )
    )
    private RecetaMedica recetaMedica;


    // =====================================================
    // FARMACÉUTICO RESPONSABLE
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_farmaceutico",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_despacho_farmaceutico"
            )
    )
    private Usuario farmaceutico;


    // =====================================================
    // SUCURSAL
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_sucursal",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_despacho_sucursal"
            )
    )
    private Sucursal sucursal;


    // =====================================================
    // FECHA Y HORA
    // =====================================================

    @Column(
            name = "fecha_hora_despacho",
            nullable = false
    )
    private LocalDateTime fechaHoraDespacho;


    // =====================================================
    // TOTAL
    // =====================================================
    //
    // El total se calcula en el servidor a partir de los
    // detalles realmente entregados.
    //
    // =====================================================

    @Column(
            name = "total",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal total;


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
    private EstadoDespacho estado;


    // =====================================================
    // OBSERVACIONES
    // =====================================================

    @Column(
            name = "observaciones",
            length = 1000
    )
    private String observaciones;


    // =====================================================
    // VERSION
    // =====================================================
    //
    // Apoya el control de concurrencia optimista.
    //
    // =====================================================

    @Version
    @Column(
            name = "version"
    )
    private Long version;


    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    public void prePersist() {

        if (fechaHoraDespacho == null) {

            fechaHoraDespacho =
                    LocalDateTime.now();
        }

        if (total == null) {

            total =
                    BigDecimal.ZERO;
        }

        if (estado == null) {

            estado =
                    EstadoDespacho.PENDIENTE;
        }

        normalizarTexto();
    }


    // =====================================================
    // PRE UPDATE
    // =====================================================

    @PreUpdate
    public void preUpdate() {

        normalizarTexto();
    }


    // =====================================================
    // VALIDAR
    // =====================================================

    public void validar() {

        // =================================================
        // RECETA
        // =================================================

        if (
                recetaMedica == null
                        ||
                        recetaMedica.getIdRecetaMedica() == null
        ) {

            throw new IllegalStateException(
                    "El despacho debe estar asociado "
                            + "a una receta médica válida."
            );
        }


        // =================================================
        // FARMACÉUTICO
        // =================================================

        if (
                farmaceutico == null
                        ||
                        farmaceutico.getIdUsuario() == null
        ) {

            throw new IllegalStateException(
                    "El despacho debe tener un "
                            + "farmacéutico responsable."
            );
        }


        // =================================================
        // SUCURSAL
        // =================================================

        if (
                sucursal == null
                        ||
                        sucursal.getIdSucursal() == null
        ) {

            throw new IllegalStateException(
                    "El despacho debe pertenecer "
                            + "a una sucursal válida."
            );
        }


        // =================================================
        // TOTAL
        // =================================================

        if (total == null) {

            throw new IllegalStateException(
                    "El total del despacho es obligatorio."
            );
        }

        if (
                total.compareTo(
                        BigDecimal.ZERO
                ) < 0
        ) {

            throw new IllegalStateException(
                    "El total del despacho no puede ser negativo."
            );
        }


        // =================================================
        // ESTADO
        // =================================================

        if (estado == null) {

            throw new IllegalStateException(
                    "El estado del despacho es obligatorio."
            );
        }


        // =================================================
        // OBSERVACIONES
        // =================================================

        if (
                observaciones != null
                        &&
                        observaciones.trim()
                                .length() > 1000
        ) {

            throw new IllegalStateException(
                    "Las observaciones no pueden superar "
                            + "los 1000 caracteres."
            );
        }
    }


    // =====================================================
    // NORMALIZAR TEXTO
    // =====================================================

    private void normalizarTexto() {

        if (observaciones != null) {

            observaciones =
                    observaciones.trim();

            if (observaciones.isBlank()) {

                observaciones = null;
            }
        }
    }


    // =====================================================
    // MÉTODOS DE ESTADO
    // =====================================================

    public boolean estaPendiente() {

        return estado
                == EstadoDespacho.PENDIENTE;
    }


    public boolean estaConfirmado() {

        return estado
                == EstadoDespacho.CONFIRMADO;
    }


    public boolean estaCancelado() {

        return estado
                == EstadoDespacho.CANCELADO;
    }


    public void confirmar() {

        if (!estaPendiente()) {

            throw new IllegalStateException(
                    "Solo un despacho pendiente "
                            + "puede ser confirmado."
            );
        }

        estado =
                EstadoDespacho.CONFIRMADO;

        fechaHoraDespacho =
                LocalDateTime.now();
    }


    public void cancelar() {

        if (!estaPendiente()) {

            throw new IllegalStateException(
                    "Solo un despacho pendiente "
                            + "puede ser cancelado."
            );
        }

        estado =
                EstadoDespacho.CANCELADO;
    }


    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdDespacho() {

        return idDespacho;
    }


    public void setIdDespacho(
            Long idDespacho
    ) {

        this.idDespacho =
                idDespacho;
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


    public Usuario getFarmaceutico() {

        return farmaceutico;
    }


    public void setFarmaceutico(
            Usuario farmaceutico
    ) {

        this.farmaceutico =
                farmaceutico;
    }


    public Sucursal getSucursal() {

        return sucursal;
    }


    public void setSucursal(
            Sucursal sucursal
    ) {

        this.sucursal =
                sucursal;
    }


    public LocalDateTime getFechaHoraDespacho() {

        return fechaHoraDespacho;
    }


    public void setFechaHoraDespacho(
            LocalDateTime fechaHoraDespacho
    ) {

        this.fechaHoraDespacho =
                fechaHoraDespacho;
    }


    public BigDecimal getTotal() {

        return total;
    }


    public void setTotal(
            BigDecimal total
    ) {

        this.total =
                total;
    }


    public EstadoDespacho getEstado() {

        return estado;
    }


    public void setEstado(
            EstadoDespacho estado
    ) {

        this.estado =
                estado;
    }


    public String getObservaciones() {

        return observaciones;
    }


    public void setObservaciones(
            String observaciones
    ) {

        this.observaciones =
                observaciones;
    }


    public Long getVersion() {

        return version;
    }


    public void setVersion(
            Long version
    ) {

        this.version =
                version;
    }
}