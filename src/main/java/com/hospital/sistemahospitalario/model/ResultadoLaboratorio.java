package com.hospital.sistemahospitalario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "resultados_laboratorio",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_resultado_detalle_laboratorio",
                        columnNames = {
                                "id_detalle_orden_laboratorio"
                        }
                )
        }
)
public class ResultadoLaboratorio {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    @Column(
            name = "id_resultado_laboratorio"
    )
    private Long idResultadoLaboratorio;


    // =====================================================
    // DETALLE DE LA ORDEN
    // =====================================================

    @OneToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_detalle_orden_laboratorio",
            nullable = false,
            unique = true
    )
    private DetalleOrdenLaboratorio detalleOrdenLaboratorio;


    // =====================================================
    // RESULTADO
    // =====================================================

    @Column(
            name = "valor_resultado",
            nullable = false,
            length = 500
    )
    private String valorResultado;


    @Column(
            name = "unidad_resultado",
            length = 50
    )
    private String unidadResultado;


    @Column(
            name = "fecha_resultado",
            nullable = false
    )
    private LocalDate fechaResultado;


    @Column(
            name = "fuera_rango",
            nullable = false
    )
    private boolean fueraRango = false;


    @Column(
            name = "observaciones_resultado",
            length = 5000
    )
    private String observacionesResultado;


    // =====================================================
    // USUARIO QUE REGISTRÓ
    // =====================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_usuario_registro",
            nullable = false
    )
    private Usuario usuarioRegistro;


    // =====================================================
    // VALIDACIÓN
    // =====================================================

    @Column(
            name = "validado",
            nullable = false
    )
    private boolean validado = false;


    @ManyToOne(
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "id_usuario_validador"
    )
    private Usuario usuarioValidador;


    @Column(
            name = "fecha_hora_validacion"
    )
    private OffsetDateTime fechaHoraValidacion;


    // =====================================================
    // PUBLICACIÓN
    // =====================================================

    @Column(
            name = "publicado",
            nullable = false
    )
    private boolean publicado = false;


    @Column(
            name = "fecha_hora_publicacion"
    )
    private OffsetDateTime fechaHoraPublicacion;


    // =====================================================
    // CORRECCIÓN AUTORIZADA
    // =====================================================

    @Column(
            name = "correccion_autorizada",
            nullable = false,
            columnDefinition = "boolean default false"
    )
    private boolean correccionAutorizada = false;


    @ManyToOne(
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "id_usuario_autoriza_correccion"
    )
    private Usuario usuarioAutorizaCorreccion;


    @Column(
            name = "fecha_hora_autorizacion_correccion"
    )
    private OffsetDateTime fechaHoraAutorizacionCorreccion;


    @Column(
            name = "motivo_autorizacion_correccion",
            length = 1000
    )
    private String motivoAutorizacionCorreccion;


    // =====================================================
    // FECHAS DE CONTROL
    // =====================================================

    @Column(
            name = "fecha_hora_creacion",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime fechaHoraCreacion;


    @Column(
            name = "fecha_hora_actualizacion",
            nullable = false
    )
    private OffsetDateTime fechaHoraActualizacion;


    // =====================================================
    // CONCURRENCIA
    // =====================================================

    @Version
    @Column(
            name = "version"
    )
    private Long version;


    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public ResultadoLaboratorio() {
    }


    // =====================================================
    // CONSTRUCTOR PRINCIPAL
    // =====================================================

    public ResultadoLaboratorio(
            DetalleOrdenLaboratorio detalleOrdenLaboratorio,
            Usuario usuarioRegistro
    ) {

        this.detalleOrdenLaboratorio =
                detalleOrdenLaboratorio;

        this.usuarioRegistro =
                usuarioRegistro;

        if (detalleOrdenLaboratorio != null) {

            this.unidadResultado =
                    limpiarTextoOpcional(
                            detalleOrdenLaboratorio
                                    .getUnidadMedida()
                    );
        }
    }


    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void prepararCreacion() {

        OffsetDateTime ahora =
                OffsetDateTime.now();

        if (fechaHoraCreacion == null) {

            fechaHoraCreacion =
                    ahora;
        }

        fechaHoraActualizacion =
                ahora;

        if (fechaResultado == null) {

            fechaResultado =
                    LocalDate.now();
        }

        limpiarDatos();

        validar();
    }


    // =====================================================
    // PRE UPDATE
    // =====================================================

    @PreUpdate
    private void prepararActualizacion() {

        fechaHoraActualizacion =
                OffsetDateTime.now();

        limpiarDatos();

        validar();
    }


    // =====================================================
    // VALIDAR ENTIDAD
    // =====================================================

    public void validar() {

        // =============================================
        // DETALLE
        // =============================================

        if (detalleOrdenLaboratorio == null
                ||
                detalleOrdenLaboratorio
                        .getIdDetalleOrdenLaboratorio() == null) {

            throw new IllegalStateException(
                    "El resultado debe pertenecer a un examen "
                            + "válido de una orden de laboratorio."
            );
        }


        // =============================================
        // ORDEN
        // =============================================

        if (detalleOrdenLaboratorio
                .getOrdenLaboratorio() == null
                ||
                detalleOrdenLaboratorio
                        .getOrdenLaboratorio()
                        .getIdOrdenLaboratorio() == null) {

            throw new IllegalStateException(
                    "El resultado no tiene una orden "
                            + "de laboratorio válida."
            );
        }


        // =============================================
        // ORDEN EXTERNA
        // =============================================

        if (detalleOrdenLaboratorio
                .getOrdenLaboratorio()
                .isOrdenExterna()) {

            throw new IllegalStateException(
                    "No se pueden registrar resultados internos "
                            + "para una orden de laboratorio externa."
            );
        }


        // =============================================
        // VALOR
        // =============================================

        if (valorResultado == null
                ||
                valorResultado.isBlank()) {

            throw new IllegalStateException(
                    "El valor del resultado es obligatorio."
            );
        }

        if (valorResultado
                .trim()
                .length() > 500) {

            throw new IllegalStateException(
                    "El valor del resultado no puede superar "
                            + "los 500 caracteres."
            );
        }


        // =============================================
        // UNIDAD
        // =============================================

        if (unidadResultado != null
                &&
                unidadResultado
                        .trim()
                        .length() > 50) {

            throw new IllegalStateException(
                    "La unidad del resultado no puede superar "
                            + "los 50 caracteres."
            );
        }


        // =============================================
        // FECHA
        // =============================================

        if (fechaResultado == null) {

            throw new IllegalStateException(
                    "La fecha del resultado es obligatoria."
            );
        }


        // =============================================
        // OBSERVACIONES
        // =============================================

        if (observacionesResultado != null
                &&
                observacionesResultado
                        .trim()
                        .length() > 5000) {

            throw new IllegalStateException(
                    "Las observaciones del resultado no pueden "
                            + "superar los 5000 caracteres."
            );
        }


        // =============================================
        // USUARIO REGISTRO
        // =============================================

        if (usuarioRegistro == null
                ||
                usuarioRegistro
                        .getIdUsuario() == null) {

            throw new IllegalStateException(
                    "El resultado debe registrar al usuario "
                            + "responsable de su captura."
            );
        }


        // =============================================
        // VALIDACIÓN
        // =============================================

        if (validado) {

            if (usuarioValidador == null
                    ||
                    usuarioValidador
                            .getIdUsuario() == null) {

                throw new IllegalStateException(
                        "Un resultado validado debe indicar "
                                + "el usuario que realizó la validación."
                );
            }

            if (fechaHoraValidacion == null) {

                throw new IllegalStateException(
                        "Un resultado validado debe registrar "
                                + "la fecha y hora de validación."
                );
            }
        }


        // =============================================
        // PUBLICACIÓN
        // =============================================

        if (publicado) {

            if (!validado) {

                throw new IllegalStateException(
                        "No es posible publicar un resultado "
                                + "que todavía no ha sido validado."
                );
            }

            if (fechaHoraPublicacion == null) {

                throw new IllegalStateException(
                        "Un resultado publicado debe registrar "
                                + "su fecha y hora de publicación."
                );
            }

            if (correccionAutorizada) {

                throw new IllegalStateException(
                        "Un resultado publicado no puede permanecer "
                                + "con una corrección activa."
                );
            }
        }


        // =============================================
        // MOTIVO DE CORRECCIÓN
        // =============================================

        if (motivoAutorizacionCorreccion != null
                &&
                motivoAutorizacionCorreccion
                        .trim()
                        .length() > 1000) {

            throw new IllegalStateException(
                    "El motivo de autorización de corrección "
                            + "no puede superar los 1000 caracteres."
            );
        }


        // =============================================
        // CORRECCIÓN AUTORIZADA
        // =============================================

        if (correccionAutorizada) {

            if (usuarioAutorizaCorreccion == null
                    ||
                    usuarioAutorizaCorreccion
                            .getIdUsuario() == null) {

                throw new IllegalStateException(
                        "La corrección autorizada debe indicar "
                                + "el usuario que concedió la autorización."
                );
            }

            if (fechaHoraAutorizacionCorreccion == null) {

                throw new IllegalStateException(
                        "La corrección autorizada debe registrar "
                                + "la fecha y hora de autorización."
                );
            }

            if (motivoAutorizacionCorreccion == null
                    ||
                    motivoAutorizacionCorreccion.isBlank()) {

                throw new IllegalStateException(
                        "Debe registrarse el motivo de la corrección."
                );
            }

            /*
             * Mientras exista una corrección pendiente
             * el resultado no puede considerarse validado.
             */
            if (validado) {

                throw new IllegalStateException(
                        "Un resultado con una corrección pendiente "
                                + "no puede estar validado."
                );
            }

            if (publicado) {

                throw new IllegalStateException(
                        "Un resultado con una corrección pendiente "
                                + "no puede estar publicado."
                );
            }
        }
    }


    // =====================================================
    // VALIDAR RESULTADO
    // =====================================================

    public void validarResultado(
            Usuario usuarioValidador
    ) {

        asegurarEditable();

        /*
         * Una autorización de corrección no significa que
         * la corrección ya haya sido realizada.
         */
        if (correccionAutorizada) {

            throw new IllegalStateException(
                    "La corrección fue autorizada, pero el personal "
                            + "de Laboratorio todavía debe aplicar "
                            + "la modificación antes de validar."
            );
        }

        validarContenidoParaValidacion();

        if (usuarioValidador == null
                ||
                usuarioValidador
                        .getIdUsuario() == null) {

            throw new IllegalArgumentException(
                    "El usuario encargado de validar "
                            + "el resultado no es válido."
            );
        }

        this.validado =
                true;

        this.usuarioValidador =
                usuarioValidador;

        this.fechaHoraValidacion =
                OffsetDateTime.now();
    }


    // =====================================================
    // QUITAR VALIDACIÓN
    // =====================================================

    public void quitarValidacion() {

        asegurarEditable();

        this.validado =
                false;

        this.usuarioValidador =
                null;

        this.fechaHoraValidacion =
                null;
    }


    // =====================================================
    // PUBLICAR
    // =====================================================

    public void publicar() {

        asegurarEditable();

        if (correccionAutorizada) {

            throw new IllegalStateException(
                    "La corrección autorizada todavía no ha sido "
                            + "aplicada por el personal de Laboratorio."
            );
        }

        validarContenidoParaValidacion();

        if (!validado) {

            throw new IllegalStateException(
                    "El resultado debe ser validado "
                            + "antes de publicarse."
            );
        }

        if (usuarioValidador == null
                ||
                usuarioValidador
                        .getIdUsuario() == null
                ||
                fechaHoraValidacion == null) {

            throw new IllegalStateException(
                    "La validación del resultado "
                            + "no contiene información válida."
            );
        }

        this.publicado =
                true;

        this.fechaHoraPublicacion =
                OffsetDateTime.now();

        /*
         * Protección adicional.
         * Normalmente ya estará false desde
         * marcarCorreccionAplicada().
         */
        this.correccionAutorizada =
                false;
    }


    // =====================================================
    // AUTORIZAR CORRECCIÓN DE RESULTADO PUBLICADO
    // =====================================================

    public void autorizarCorreccionPublicada(
            Usuario usuarioAutorizador,
            String motivo
    ) {

        if (!publicado) {

            throw new IllegalStateException(
                    "Solamente puede autorizarse la corrección "
                            + "de un resultado que ya esté publicado."
            );
        }

        if (usuarioAutorizador == null
                ||
                usuarioAutorizador
                        .getIdUsuario() == null) {

            throw new IllegalArgumentException(
                    "El usuario que autoriza la corrección "
                            + "no es válido."
            );
        }

        String motivoLimpio =
                limpiarTextoOpcional(
                        motivo
                );

        if (motivoLimpio == null) {

            throw new IllegalArgumentException(
                    "Debe indicar el motivo de la corrección."
            );
        }

        if (motivoLimpio.length() > 1000) {

            throw new IllegalArgumentException(
                    "El motivo de la corrección no puede superar "
                            + "los 1000 caracteres."
            );
        }


        // =============================================
        // REGISTRAR AUTORIZACIÓN
        // =============================================

        this.correccionAutorizada =
                true;

        this.usuarioAutorizaCorreccion =
                usuarioAutorizador;

        this.fechaHoraAutorizacionCorreccion =
                OffsetDateTime.now();

        this.motivoAutorizacionCorreccion =
                motivoLimpio;


        // =============================================
        // QUITAR PUBLICACIÓN ANTERIOR
        // =============================================

        this.publicado =
                false;

        this.fechaHoraPublicacion =
                null;


        // =============================================
        // INVALIDAR VALIDACIÓN ANTERIOR
        // =============================================

        this.validado =
                false;

        this.usuarioValidador =
                null;

        this.fechaHoraValidacion =
                null;
    }


    // =====================================================
    // MARCAR CORRECCIÓN COMO APLICADA
    //
    // Se llama solamente después de comprobar en el Service
    // que el Laboratorista realmente modificó al menos
    // un dato del resultado.
    //
    // Se conserva:
    //
    // - quién autorizó;
    // - fecha de autorización;
    // - motivo.
    //
    // Solo se consume la autorización pendiente.
    // =====================================================

    public void marcarCorreccionAplicada() {

        if (!correccionAutorizada) {

            throw new IllegalStateException(
                    "El resultado no tiene una corrección "
                            + "autorizada pendiente."
            );
        }

        if (publicado) {

            throw new IllegalStateException(
                    "No puede aplicarse una corrección "
                            + "sobre un resultado publicado."
            );
        }

        if (validado) {

            throw new IllegalStateException(
                    "La corrección debe aplicarse antes "
                            + "de una nueva validación."
            );
        }

        this.correccionAutorizada =
                false;
    }


    // =====================================================
    // VALIDAR CONTENIDO PARA VALIDACIÓN / PUBLICACIÓN
    // =====================================================

    private void validarContenidoParaValidacion() {

        if (valorResultado == null
                ||
                valorResultado.isBlank()) {

            throw new IllegalStateException(
                    "Debe registrar el valor del resultado "
                            + "antes de validarlo o publicarlo."
            );
        }

        if (fechaResultado == null) {

            throw new IllegalStateException(
                    "Debe registrar la fecha del resultado "
                            + "antes de validarlo o publicarlo."
            );
        }

        if (usuarioRegistro == null
                ||
                usuarioRegistro
                        .getIdUsuario() == null) {

            throw new IllegalStateException(
                    "No fue posible identificar al usuario "
                            + "que registró el resultado."
            );
        }
    }


    // =====================================================
    // BLOQUEO DE EDICIÓN
    // =====================================================

    private void asegurarEditable() {

        if (publicado) {

            throw new IllegalStateException(
                    "El resultado ya fue publicado y no puede "
                            + "ser modificado sin autorización."
            );
        }
    }


    // =====================================================
    // LIMPIEZA
    // =====================================================

    private void limpiarDatos() {

        if (valorResultado != null) {

            valorResultado =
                    valorResultado.trim();
        }

        unidadResultado =
                limpiarTextoOpcional(
                        unidadResultado
                );

        observacionesResultado =
                limpiarTextoOpcional(
                        observacionesResultado
                );

        motivoAutorizacionCorreccion =
                limpiarTextoOpcional(
                        motivoAutorizacionCorreccion
                );
    }


    private static String limpiarTextoOpcional(
            String valor
    ) {

        if (valor == null
                ||
                valor.isBlank()) {

            return null;
        }

        return valor.trim();
    }


    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaFueraRango() {

        return fueraRango;
    }


    public boolean estaValidado() {

        return validado;
    }


    public boolean estaPublicado() {

        return publicado;
    }


    public boolean estaEditable() {

        return !publicado;
    }


    public boolean estaCorreccionAutorizada() {

        return correccionAutorizada;
    }


    // =====================================================
    // GETTERS
    // =====================================================

    public Long getIdResultadoLaboratorio() {

        return idResultadoLaboratorio;
    }


    public DetalleOrdenLaboratorio
    getDetalleOrdenLaboratorio() {

        return detalleOrdenLaboratorio;
    }


    public String getValorResultado() {

        return valorResultado;
    }


    public String getUnidadResultado() {

        return unidadResultado;
    }


    public LocalDate getFechaResultado() {

        return fechaResultado;
    }


    public boolean isFueraRango() {

        return fueraRango;
    }


    public String getObservacionesResultado() {

        return observacionesResultado;
    }


    public Usuario getUsuarioRegistro() {

        return usuarioRegistro;
    }


    public boolean isValidado() {

        return validado;
    }


    public Usuario getUsuarioValidador() {

        return usuarioValidador;
    }


    public OffsetDateTime getFechaHoraValidacion() {

        return fechaHoraValidacion;
    }


    public boolean isPublicado() {

        return publicado;
    }


    public OffsetDateTime getFechaHoraPublicacion() {

        return fechaHoraPublicacion;
    }


    public boolean isCorreccionAutorizada() {

        return correccionAutorizada;
    }


    public Usuario getUsuarioAutorizaCorreccion() {

        return usuarioAutorizaCorreccion;
    }


    public OffsetDateTime
    getFechaHoraAutorizacionCorreccion() {

        return fechaHoraAutorizacionCorreccion;
    }


    public String getMotivoAutorizacionCorreccion() {

        return motivoAutorizacionCorreccion;
    }


    public OffsetDateTime getFechaHoraCreacion() {

        return fechaHoraCreacion;
    }


    public OffsetDateTime getFechaHoraActualizacion() {

        return fechaHoraActualizacion;
    }


    public Long getVersion() {

        return version;
    }


    // =====================================================
    // SETTERS EDITABLES
    // =====================================================

    public void setValorResultado(
            String valorResultado
    ) {

        asegurarEditable();

        this.valorResultado =
                valorResultado;
    }


    public void setUnidadResultado(
            String unidadResultado
    ) {

        asegurarEditable();

        this.unidadResultado =
                unidadResultado;
    }


    public void setFechaResultado(
            LocalDate fechaResultado
    ) {

        asegurarEditable();

        this.fechaResultado =
                fechaResultado;
    }


    public void setFueraRango(
            boolean fueraRango
    ) {

        asegurarEditable();

        this.fueraRango =
                fueraRango;
    }


    public void setObservacionesResultado(
            String observacionesResultado
    ) {

        asegurarEditable();

        this.observacionesResultado =
                observacionesResultado;
    }
}