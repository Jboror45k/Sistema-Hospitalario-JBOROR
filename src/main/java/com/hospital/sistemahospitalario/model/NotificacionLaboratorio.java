package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(
        name = "notificaciones_laboratorio",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_notif_lab_resultado_publicacion",
                        columnNames = {
                                "id_resultado_laboratorio",
                                "fecha_hora_publicacion_resultado"
                        }
                )
        }
)
public class NotificacionLaboratorio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notificacion_laboratorio")
    private Long idNotificacionLaboratorio;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_medico",
            nullable = false
    )
    private Usuario medico;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_orden_laboratorio",
            nullable = false
    )
    private OrdenLaboratorio ordenLaboratorio;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_resultado_laboratorio",
            nullable = false
    )
    private ResultadoLaboratorio resultadoLaboratorio;


    @Column(
            name = "titulo",
            nullable = false,
            length = 150
    )
    private String titulo;


    @Column(
            name = "mensaje",
            nullable = false,
            length = 700
    )
    private String mensaje;


    /*
     * Snapshot de la publicación que originó la notificación.
     *
     * Si posteriormente el resultado es corregido y publicado
     * de nuevo, tendrá otra fecha y por lo tanto podrá producir
     * una nueva notificación.
     */
    @Column(
            name = "fecha_hora_publicacion_resultado",
            nullable = false
    )
    private OffsetDateTime fechaHoraPublicacionResultado;


    @Column(
            name = "leida",
            nullable = false
    )
    private boolean leida = false;


    @Column(
            name = "fecha_hora_lectura"
    )
    private OffsetDateTime fechaHoraLectura;


    @Column(
            name = "fecha_hora_creacion",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime fechaHoraCreacion;


    protected NotificacionLaboratorio() {
    }


    public NotificacionLaboratorio(
            Usuario medico,
            OrdenLaboratorio ordenLaboratorio,
            ResultadoLaboratorio resultadoLaboratorio,
            String titulo,
            String mensaje
    ) {

        this.medico =
                medico;

        this.ordenLaboratorio =
                ordenLaboratorio;

        this.resultadoLaboratorio =
                resultadoLaboratorio;

        this.titulo =
                limpiarObligatorio(
                        titulo,
                        "El título de la notificación es obligatorio."
                );

        this.mensaje =
                limpiarObligatorio(
                        mensaje,
                        "El mensaje de la notificación es obligatorio."
                );

        if (resultadoLaboratorio != null) {

            this.fechaHoraPublicacionResultado =
                    resultadoLaboratorio
                            .getFechaHoraPublicacion();
        }
    }


    @PrePersist
    private void prepararCreacion() {

        if (fechaHoraCreacion == null) {

            fechaHoraCreacion =
                    OffsetDateTime.now();
        }

        validar();
    }


    public void validar() {

        if (medico == null
                ||
                medico.getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La notificación debe pertenecer a un médico válido."
            );
        }

        if (ordenLaboratorio == null
                ||
                ordenLaboratorio.getIdOrdenLaboratorio() == null) {

            throw new IllegalStateException(
                    "La notificación debe pertenecer a una orden válida."
            );
        }

        if (resultadoLaboratorio == null
                ||
                resultadoLaboratorio
                        .getIdResultadoLaboratorio() == null) {

            throw new IllegalStateException(
                    "La notificación debe pertenecer a un resultado válido."
            );
        }

        if (fechaHoraPublicacionResultado == null) {

            throw new IllegalStateException(
                    "La publicación del resultado no contiene una fecha válida."
            );
        }

        titulo =
                limpiarObligatorio(
                        titulo,
                        "El título de la notificación es obligatorio."
                );

        mensaje =
                limpiarObligatorio(
                        mensaje,
                        "El mensaje de la notificación es obligatorio."
                );

        if (titulo.length() > 150) {

            throw new IllegalStateException(
                    "El título de la notificación es demasiado largo."
            );
        }

        if (mensaje.length() > 700) {

            throw new IllegalStateException(
                    "El mensaje de la notificación es demasiado largo."
            );
        }

        if (!leida) {

            fechaHoraLectura =
                    null;
        }
    }


    public void marcarComoLeida() {

        if (leida) {

            return;
        }

        leida =
                true;

        fechaHoraLectura =
                OffsetDateTime.now();
    }


    private static String limpiarObligatorio(
            String valor,
            String mensajeError
    ) {

        if (valor == null
                ||
                valor.isBlank()) {

            throw new IllegalArgumentException(
                    mensajeError
            );
        }

        return valor.trim();
    }


    public Long getIdNotificacionLaboratorio() {

        return idNotificacionLaboratorio;
    }


    public Usuario getMedico() {

        return medico;
    }


    public OrdenLaboratorio getOrdenLaboratorio() {

        return ordenLaboratorio;
    }


    public ResultadoLaboratorio getResultadoLaboratorio() {

        return resultadoLaboratorio;
    }


    public String getTitulo() {

        return titulo;
    }


    public String getMensaje() {

        return mensaje;
    }


    public OffsetDateTime
    getFechaHoraPublicacionResultado() {

        return fechaHoraPublicacionResultado;
    }


    public boolean isLeida() {

        return leida;
    }


    public OffsetDateTime getFechaHoraLectura() {

        return fechaHoraLectura;
    }


    public OffsetDateTime getFechaHoraCreacion() {

        return fechaHoraCreacion;
    }
}