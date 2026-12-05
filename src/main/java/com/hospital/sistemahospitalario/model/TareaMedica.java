
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * =========================================================
 * CU-16 - ENTIDAD: TareaMedica
 * =========================================================
 *
 * Representa las tareas personales de un médico.
 *
 * Las tareas se administran desde el panel lateral
 * TaskPanel de la Agenda Médica.
 *
 * Permite:
 *
 * - Registrar tareas.
 * - Consultar tareas.
 * - Marcar tareas como completadas.
 * - Regresar tareas a pendientes.
 * - Eliminar tareas.
 *
 * Cada tarea pertenece a un médico y una sucursal.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "tareas_medicas",
        indexes = {
                @Index(
                        name = "idx_tarea_medica_medico",
                        columnList = "id_medico"
                ),
                @Index(
                        name = "idx_tarea_medica_sucursal",
                        columnList = "id_sucursal"
                ),
                @Index(
                        name = "idx_tarea_medica_fecha_limite",
                        columnList = "fecha_limite"
                )
        }
)
public class TareaMedica {

    // =====================================================
    // PRIORIDADES
    // =====================================================

    public enum PrioridadTarea {
        BAJA,
        NORMAL,
        ALTA
    }

    // =====================================================
    // IDENTIFICADOR
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tarea")
    private Long idTarea;

    // =====================================================
    // MÉDICO PROPIETARIO
    // =====================================================

    @NotNull(message = "El médico es obligatorio.")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_medico",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_tarea_medica_medico"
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
                    name = "fk_tarea_medica_sucursal"
            )
    )
    private Sucursal sucursal;

    // =====================================================
    // TÍTULO
    // =====================================================

    @NotBlank(message = "El título de la tarea es obligatorio.")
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
            max = 1000,
            message = "La descripción no puede superar los 1000 caracteres."
    )
    @Column(
            name = "descripcion",
            length = 1000
    )
    private String descripcion;

    // =====================================================
    // PRIORIDAD
    // =====================================================

    @NotNull(message = "Debe seleccionar una prioridad.")
    @Enumerated(EnumType.STRING)
    @Column(
            name = "prioridad",
            nullable = false,
            length = 20
    )
    private PrioridadTarea prioridad = PrioridadTarea.NORMAL;

    // =====================================================
    // FECHA LÍMITE
    // =====================================================

    @NotNull(message = "La fecha límite es obligatoria.")
    @Column(
            name = "fecha_limite",
            nullable = false
    )
    private LocalDateTime fechaLimite;

    // =====================================================
    // ESTADO DE LA TAREA
    // =====================================================

    @NotNull
    @Column(
            name = "completada",
            nullable = false
    )
    private Boolean completada = false;

    // =====================================================
    // CONTROL DE CONCURRENCIA
    // =====================================================

    @Version
    @Column(name = "version")
    private Long version;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public TareaMedica() {
    }

    // =====================================================
    // OPERACIONES DE ESTADO
    // =====================================================

    public void completar() {
        this.completada = true;
    }

    public void marcarPendiente() {
        this.completada = false;
    }

    public boolean estaCompletada() {
        return Boolean.TRUE.equals(completada);
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdTarea() {
        return idTarea;
    }

    public void setIdTarea(Long idTarea) {
        this.idTarea = idTarea;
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

    public PrioridadTarea getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(PrioridadTarea prioridad) {
        this.prioridad = prioridad;
    }

    public LocalDateTime getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDateTime fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public Boolean getCompletada() {
        return completada;
    }

    public void setCompletada(Boolean completada) {
        this.completada = completada;
    }

    public Long getVersion() {
        return version;
    }
}
