
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * ENTIDAD: Sucursal
 * =========================================================
 * Representa las sucursales o sedes del
 * Sistema Hospitalario.
 *
 * Esta entidad funciona como un catálogo para asignar
 * una sucursal a los usuarios internos del sistema.
 *
 * Ejemplos:
 * - Sucursal Central
 * - Sucursal Zona 1
 * - Sucursal Zona 10
 *
 * =========================================================
 * CU-14 - MANTENIMIENTO DE CATÁLOGOS
 * =========================================================
 *
 * Se incorporan los datos administrativos:
 *
 * - Dirección.
 * - Teléfono.
 * - Descripción.
 *
 * Se mantiene el estado para activar y desactivar
 * sucursales sin eliminarlas de PostgreSQL.
 *
 * =========================================================
 */
@Entity
@Table(name = "sucursales")
public class Sucursal {

    /**
     * Identificador único de la sucursal.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sucursal")
    private Long idSucursal;

    /**
     * Nombre de la sucursal.
     */
    @NotBlank(message = "El nombre de la sucursal es obligatorio.")
    @Size(max = 100, message = "El nombre de la sucursal no puede exceder los 100 caracteres.")
    @Column(
            name = "nombre_sucursal",
            nullable = false,
            unique = true,
            length = 100
    )
    private String nombreSucursal;

    // =====================================================
    // CU-14 - DIRECCIÓN DE LA SUCURSAL
    // =====================================================

    /**
     * Dirección física de la sucursal.
     *
     * Se permite NULL para conservar compatibilidad
     * con los registros existentes.
     */
    @Size(
            max = 500,
            message = "La dirección no puede exceder los 500 caracteres."
    )
    @Column(name = "direccion", length = 500)
    private String direccion;

    // =====================================================
    // CU-14 - TELÉFONO
    // =====================================================

    /**
     * Teléfono de ocho dígitos.
     * Es opcional, pero si se registra debe ser válido.
     */
    @Pattern(
            regexp = "^$|^[0-9]{8}$",
            message = "El teléfono debe contener exactamente 8 dígitos."
    )
    @Column(name = "telefono", length = 8)
    private String telefono;

    // =====================================================
    // CU-14 - DESCRIPCIÓN
    // =====================================================

    /**
     * Información adicional de la sucursal.
     */
    @Size(
            max = 250,
            message = "La descripción no puede exceder los 250 caracteres."
    )
    @Column(name = "descripcion", length = 250)
    private String descripcion;

    /**
     * Estado de la sucursal.
     *
     * true  = Activa
     * false = Inactiva
     */
    @Column(name = "estado", nullable = false)
    private Boolean estado = true;

    /**
     * Constructor vacío requerido por JPA.
     */
    public Sucursal() {
    }

    /**
     * Constructor con nombre.
     *
     * @param nombreSucursal nombre de la sucursal
     */
    public Sucursal(String nombreSucursal) {
        this.nombreSucursal = nombreSucursal;
        this.estado = true;
    }

    /**
     * Constructor completo.
     *
     * @param nombreSucursal nombre de la sucursal
     * @param estado estado de la sucursal
     */
    public Sucursal(String nombreSucursal, Boolean estado) {
        this.nombreSucursal = nombreSucursal;
        this.estado = estado;
    }

    // =====================================================
    // CU-14 - CONSTRUCTOR CON DATOS ADMINISTRATIVOS
    // =====================================================

    public Sucursal(
            String nombreSucursal,
            String direccion,
            String telefono,
            String descripcion,
            Boolean estado
    ) {
        this.nombreSucursal = nombreSucursal;
        this.direccion = direccion;
        this.telefono = telefono;
        this.descripcion = descripcion;
        this.estado = estado != null ? estado : true;
    }

    // =====================================================
    // GETTERS Y SETTERS ORIGINALES
    // =====================================================

    public Long getIdSucursal() {
        return idSucursal;
    }

    public void setIdSucursal(Long idSucursal) {
        this.idSucursal = idSucursal;
    }

    public String getNombreSucursal() {
        return nombreSucursal;
    }

    public void setNombreSucursal(String nombreSucursal) {
        this.nombreSucursal = nombreSucursal;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }

    // =====================================================
    // CU-14 - NUEVOS GETTERS Y SETTERS
    // =====================================================

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    // =====================================================
    // CU-14 - VALIDACIONES PARA MANTENIMIENTO
    // =====================================================

    /**
     * Valida los datos antes de crear o editar
     * una sucursal desde el módulo administrativo.
     */
    public void validarParaMantenimiento() {

        if (nombreSucursal == null
                || nombreSucursal.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la sucursal es obligatorio."
            );
        }

        nombreSucursal = nombreSucursal.trim();

        if (nombreSucursal.length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre no puede exceder los 100 caracteres."
            );
        }

        if (direccion != null) {
            direccion = direccion.trim();

            if (direccion.length() > 500) {
                throw new IllegalArgumentException(
                        "La dirección no puede exceder los 500 caracteres."
                );
            }
        }

        if (telefono != null) {
            telefono = telefono.trim();

            if (telefono.isEmpty()) {
                telefono = null;
            } else if (!telefono.matches("[0-9]{8}")) {
                throw new IllegalArgumentException(
                        "El teléfono debe contener exactamente 8 dígitos."
                );
            }
        }

        if (descripcion != null) {
            descripcion = descripcion.trim();

            if (descripcion.length() > 250) {
                throw new IllegalArgumentException(
                        "La descripción no puede exceder los 250 caracteres."
                );
            }
        }
    }

    // =====================================================
    // CU-14 - ESTADO
    // =====================================================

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
     * Devuelve el nombre de la sucursal.
     */
    @Override
    public String toString() {
        return nombreSucursal;
    }
}
