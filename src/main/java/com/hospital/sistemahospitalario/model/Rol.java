
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * ENTIDAD: Rol
 * =========================================================
 * Representa los roles de los usuarios internos
 * del Sistema Hospitalario.
 *
 * Esta entidad corresponde al catálogo de roles
 * utilizado para asignar permisos a los usuarios.
 *
 * Ejemplos de roles:
 * - Administrador
 * - Médico
 * - Enfermero
 * - Recepcionista
 * - Cajero
 * - Laboratorista
 * - Farmacéutico
 *
 * =========================================================
 */
@Entity
@Table(name = "roles")
public class Rol {

    /**
     * Identificador único del rol.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol")
    private Long idRol;

    /**
     * Nombre del rol.
     *
     * CU-14:
     * Obligatorio, máximo 200 caracteres.
     *
     * Se conserva el nombre del atributo y su
     * restricción de unicidad para mantener
     * compatibilidad con los módulos existentes.
     */
    @NotBlank(message = "El nombre del rol es obligatorio.")
    @Size(max = 200, message = "El nombre del rol no puede exceder los 200 caracteres.")
    @Column(
            name = "nombre_rol",
            nullable = false,
            unique = true,
            length = 200
    )
    private String nombreRol;

    /**
     * CU-14:
     * Descripción del rol.
     *
     * Es opcional y permite hasta 500 caracteres.
     */
    @Size(max = 500, message = "La descripción del rol no puede exceder los 500 caracteres.")
    @Column(
            name = "descripcion",
            length = 500
    )
    private String descripcion;

    /**
     * CU-14:
     * Estado del rol.
     *
     * true  = Activo
     * false = Inactivo
     *
     * Los roles existentes deberán permanecer activos.
     */
    @Column(
            name = "activo",
            nullable = false
    )
    private Boolean activo = true;

    /**
     * Constructor vacío requerido por JPA.
     */
    public Rol() {
    }

    /**
     * Constructor con parámetros.
     *
     * @param nombreRol Nombre del rol.
     */
    public Rol(String nombreRol) {
        this.nombreRol = nombreRol;
    }

    public Long getIdRol() {
        return idRol;
    }

    public void setIdRol(Long idRol) {
        this.idRol = idRol;
    }

    public String getNombreRol() {
        return nombreRol;
    }

    public void setNombreRol(String nombreRol) {
        this.nombreRol = nombreRol;
    }

    /**
     * Obtiene la descripción del rol.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Actualiza la descripción del rol.
     */
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Obtiene el estado del rol.
     */
    public Boolean getActivo() {
        return activo;
    }

    /**
     * Actualiza el estado del rol.
     */
    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    /**
     * Devuelve el nombre del rol.
     */
    @Override
    public String toString() {
        return nombreRol;
    }
}
