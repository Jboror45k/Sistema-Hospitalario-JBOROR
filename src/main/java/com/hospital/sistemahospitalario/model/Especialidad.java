
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * ENTIDAD: Especialidad
 * =========================================================
 * Representa las especialidades médicas del
 * Sistema Hospitalario.
 *
 * Esta entidad funciona como un catálogo de
 * especialidades que podrán asignarse a los
 * médicos registrados en el sistema.
 *
 * Ejemplos:
 * - Medicina General
 * - Pediatría
 * - Cardiología
 * - Dermatología
 * - Ginecología
 *
 * =========================================================
 * CU-14 - MANTENIMIENTO DE CATÁLOGOS
 * =========================================================
 *
 * Permite administrar:
 *
 * - Nombre de la especialidad.
 * - Descripción.
 * - Estado activo/inactivo.
 *
 * IMPORTANTE:
 * Se conservan los constructores y métodos originales
 * para mantener compatibilidad con los CU anteriores.
 *
 * =========================================================
 */
@Entity
@Table(name = "especialidades")
public class Especialidad {

    /**
     * Identificador único de la especialidad.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_especialidad")
    private Long idEspecialidad;

    /**
     * Nombre de la especialidad.
     *
     * CU-14: máximo 200 caracteres.
     */
    @NotBlank(message = "El nombre de la especialidad es obligatorio.")
    @Size(
            max = 200,
            message = "El nombre de la especialidad no puede exceder los 200 caracteres."
    )
    @Column(
            name = "nombre_especialidad",
            nullable = false,
            unique = true,
            length = 200
    )
    private String nombreEspecialidad;

    /**
     * CU-14 - Descripción de la especialidad.
     *
     * Obligatoria para registros nuevos y actualizados.
     *
     * La columna permite NULL temporalmente para
     * conservar especialidades existentes.
     */
    @Size(
            max = 500,
            message = "La descripción no puede exceder los 500 caracteres."
    )
    @Column(
            name = "descripcion",
            length = 500
    )
    private String descripcion;

    /**
     * Estado de la especialidad.
     *
     * true = Activa
     * false = Inactiva
     */
    @Column(name = "estado", nullable = false)
    private Boolean estado = true;

    /**
     * Constructor vacío requerido por JPA.
     */
    public Especialidad() {
    }

    /**
     * Constructor con nombre.
     *
     * @param nombreEspecialidad nombre de la especialidad
     */
    public Especialidad(String nombreEspecialidad) {
        this.nombreEspecialidad = nombreEspecialidad;
        this.estado = true;
    }

    /**
     * Constructor completo original.
     *
     * @param nombreEspecialidad nombre de la especialidad
     * @param estado estado de la especialidad
     */
    public Especialidad(String nombreEspecialidad, Boolean estado) {
        this.nombreEspecialidad = nombreEspecialidad;
        this.estado = estado;
    }

    /**
     * CU-14 - Constructor con descripción.
     */
    public Especialidad(
            String nombreEspecialidad,
            String descripcion,
            Boolean estado
    ) {
        this.nombreEspecialidad = nombreEspecialidad;
        this.descripcion = descripcion;
        this.estado = estado;
    }

    // =====================================================
    // CU-14 - VALIDACIONES DE PERSISTENCIA
    // =====================================================

    @PrePersist
    private void prepararCreacion() {
        if (estado == null) {
            estado = true;
        }

        limpiarDatos();
        validarDatos(false);
    }

    @PreUpdate
    private void prepararActualizacion() {
        limpiarDatos();
        validarDatos(false);
    }

    /**
     * Valida los datos obligatorios para CU-14.
     *
     * Se utilizará desde el servicio administrativo
     * al crear o actualizar una especialidad.
     */
    public void validarParaMantenimiento() {
        limpiarDatos();
        validarDatos(true);
    }

    private void validarDatos(boolean exigirDescripcion) {

        if (nombreEspecialidad == null
                || nombreEspecialidad.isBlank()) {
            throw new IllegalStateException(
                    "El nombre de la especialidad es obligatorio."
            );
        }

        if (nombreEspecialidad.length() > 200) {
            throw new IllegalStateException(
                    "El nombre de la especialidad no puede exceder los 200 caracteres."
            );
        }

        if (descripcion != null && descripcion.length() > 500) {
            throw new IllegalStateException(
                    "La descripción no puede exceder los 500 caracteres."
            );
        }

        if (exigirDescripcion
                && (descripcion == null || descripcion.isBlank())) {
            throw new IllegalStateException(
                    "La descripción de la especialidad es obligatoria."
            );
        }

        if (estado == null) {
            throw new IllegalStateException(
                    "El estado de la especialidad es obligatorio."
            );
        }
    }

    private void limpiarDatos() {

        if (nombreEspecialidad != null) {
            nombreEspecialidad = nombreEspecialidad.trim();
        }

        if (descripcion != null) {
            descripcion = descripcion.isBlank()
                    ? null
                    : descripcion.trim();
        }
    }

    // =====================================================
    // GETTERS Y SETTERS ORIGINALES
    // =====================================================

    public Long getIdEspecialidad() {
        return idEspecialidad;
    }

    public void setIdEspecialidad(Long idEspecialidad) {
        this.idEspecialidad = idEspecialidad;
    }

    public String getNombreEspecialidad() {
        return nombreEspecialidad;
    }

    public void setNombreEspecialidad(String nombreEspecialidad) {
        this.nombreEspecialidad = nombreEspecialidad;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }

    // =====================================================
    // CU-14 - NUEVOS MÉTODOS
    // =====================================================

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean estaActiva() {
        return Boolean.TRUE.equals(estado);
    }

    public void activar() {
        this.estado = true;
    }

    public void desactivar() {
        this.estado = false;
    }

    /**
     * Devuelve el nombre de la especialidad.
     */
    @Override
    public String toString() {
        return nombreEspecialidad;
    }
}
