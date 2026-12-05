
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * =========================================================
 * CU-16 - ENTIDAD: EventoAgenda
 * =========================================================
 *
 * Representa los eventos registrados por un médico
 * dentro de su agenda personal.
 *
 * Permite registrar:
 *
 * - Reuniones.
 * - Descansos.
 * - Capacitaciones.
 * - Eventos personales.
 * - Otros eventos.
 *
 * Los eventos pertenecen a un médico y una sucursal.
 *
 * Las reglas de autorización y bloqueo de horarios
 * se aplicarán posteriormente en la capa de servicio.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "eventos_agenda",
        indexes = {
                @Index(
                        name = "idx_evento_agenda_medico",
                        columnList = "id_medico"
                ),
                @Index(
                        name = "idx_evento_agenda_sucursal",
                        columnList = "id_sucursal"
                ),
                @Index(
                        name = "idx_evento_agenda_fechas",
                        columnList = "fecha_inicio, fecha_fin"
                )
        }
)
public class EventoAgenda {

    // =====================================================
    // TIPOS DE EVENTO
    // =====================================================

    public enum TipoEvento {
        REUNION,
        DESCANSO,
        CAPACITACION,
        PERSONAL,
        OTRO
    }

    // =====================================================
    // IDENTIFICADOR
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evento")
    private Long idEvento;

    // =====================================================
    // MÉDICO PROPIETARIO
    // =====================================================

    @NotNull(message = "El médico es obligatorio.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_medico",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_evento_agenda_medico"
            )
    )
    private Usuario medico;

    // =====================================================
    // SUCURSAL
    // =====================================================

    @NotNull(message = "La sucursal es obligatoria.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_sucursal",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_evento_agenda_sucursal"
            )
    )
    private Sucursal sucursal;

    // =====================================================
    // TÍTULO DEL EVENTO
    // =====================================================

    @NotBlank(message = "El título es obligatorio.")
    @Size(
            min = 5,
            max = 200,
            message = "El título debe contener entre 5 y 200 caracteres."
    )
    @Column(
            name = "titulo",
            nullable = false,
            length = 200
    )
    private String titulo;

    // =====================================================
    // DESCRIPCIÓN
    // =====================================================

    @Size(
            max = 500,
            message = "La descripción no puede superar los 500 caracteres."
    )
    @Column(
            name = "descripcion",
            length = 500
    )
    private String descripcion;

    // =====================================================
    // FECHA Y HORA DE INICIO
    // =====================================================

    @NotNull(message = "La fecha de inicio es obligatoria.")
    @Column(
            name = "fecha_inicio",
            nullable = false
    )
    private LocalDateTime fechaInicio;

    // =====================================================
    // FECHA Y HORA DE FINALIZACIÓN
    // =====================================================

    @NotNull(message = "La fecha de fin es obligatoria.")
    @Column(
            name = "fecha_fin",
            nullable = false
    )
    private LocalDateTime fechaFin;

    // =====================================================
    // TIPO DE EVENTO
    // =====================================================

    @NotNull(message = "El tipo de evento es obligatorio.")
    @Enumerated(EnumType.STRING)
    @Column(
            name = "tipo_evento",
            nullable = false,
            length = 20
    )
    private TipoEvento tipoEvento;

    // =====================================================
    // EVENTO DE TODO EL DÍA
    // =====================================================

    @NotNull(message = "Debe indicar si el evento es de todo el día.")
    @Column(
            name = "todo_el_dia",
            nullable = false
    )
    private Boolean todoElDia = false;

    // =====================================================
    // CONTROL DE CONCURRENCIA
    // =====================================================

    @Version
    @Column(name = "version")
    private Long version;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public EventoAgenda() {
    }

    // =====================================================
    // VALIDACIÓN DE FECHAS
    // =====================================================

    @PrePersist
    @PreUpdate
    private void validarFechas() {

        if (fechaInicio != null
                && fechaFin != null
                && !fechaFin.isAfter(fechaInicio)) {

            throw new IllegalStateException(
                    "La fecha de fin debe ser posterior a la fecha de inicio."
            );
        }
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdEvento() {
        return idEvento;
    }

    public void setIdEvento(Long idEvento) {
        this.idEvento = idEvento;
    }

    public Usuario getMedico() {
        return medico;
    }

    public void setMedico(Usuario medico) {
        this.medico = medico;
    }

    public Sucursal getSucursal() {
        return sucursal;
    }

    public void setSucursal(Sucursal sucursal) {
        this.sucursal = sucursal;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDateTime fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDateTime getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDateTime fechaFin) {
        this.fechaFin = fechaFin;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(TipoEvento tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public Boolean getTodoElDia() {
        return todoElDia;
    }

    public void setTodoElDia(Boolean todoElDia) {
        this.todoElDia = todoElDia;
    }

    public Long getVersion() {
        return version;
    }
}
