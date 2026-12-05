
package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * CU-14 - ENTIDAD: LABORATORIO
 * =========================================================
 *
 * Catálogo administrativo de laboratorios
 * del Sistema Hospitalario Jboror.
 *
 * Permite registrar y mantener:
 *
 * - Nombre del laboratorio.
 * - Descripción.
 * - Estado activo o inactivo.
 *
 * REGLAS DE NEGOCIO:
 *
 * - Nombre obligatorio, máximo 200 caracteres.
 * - Descripción opcional, máximo 500 caracteres.
 * - Estado inicial: Activo.
 * - No permitir laboratorios activos duplicados.
 * - La eliminación será lógica.
 *
 * COMPATIBILIDAD:
 *
 * - No modifica OrdenLaboratorio.
 * - No modifica ExamenLaboratorio.
 * - No altera los resultados del CU-09.
 *
 * =========================================================
 */
@Entity
@Table(name = "laboratorios")
public class Laboratorio {

    // =====================================================
    // IDENTIFICADOR
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_laboratorio")
    private Long idLaboratorio;

    // =====================================================
    // NOMBRE
    // =====================================================

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(
            max = 200,
            message = "El nombre no puede superar 200 caracteres."
    )
    @Column(
            name = "nombre",
            nullable = false,
            length = 200
    )
    private String nombre;

    // =====================================================
    // DESCRIPCIÓN
    // =====================================================

    @Size(
            max = 500,
            message = "La descripción no puede superar 500 caracteres."
    )
    @Column(
            name = "descripcion",
            length = 500
    )
    private String descripcion;

    // =====================================================
    // ESTADO
    // =====================================================

    @Column(
            name = "estado",
            nullable = false
    )
    private Boolean estado = true;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public Laboratorio() {
    }

    // =====================================================
    // VALIDACIONES DEL CATÁLOGO
    // =====================================================

    public void validarParaMantenimiento() {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalStateException(
                    "El nombre es obligatorio."
            );
        }

        nombre = nombre.trim();

        if (nombre.length() > 200) {
            throw new IllegalStateException(
                    "El nombre no puede superar 200 caracteres."
            );
        }

        if (descripcion != null) {

            descripcion = descripcion.trim();

            if (descripcion.isBlank()) {
                descripcion = null;
            }

            if (descripcion != null
                    && descripcion.length() > 500) {

                throw new IllegalStateException(
                        "La descripción no puede superar 500 caracteres."
                );
            }
        }

        if (estado == null) {
            throw new IllegalStateException(
                    "El estado del laboratorio es obligatorio."
            );
        }
    }

    // =====================================================
    // ACTIVAR
    // =====================================================

    public void activar() {
        this.estado = true;
    }

    // =====================================================
    // DESACTIVAR
    // =====================================================

    public void desactivar() {
        this.estado = false;
    }

    // =====================================================
    // CONSULTAR ESTADO
    // =====================================================

    public boolean estaActivo() {
        return Boolean.TRUE.equals(estado);
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdLaboratorio() {
        return idLaboratorio;
    }

    public void setIdLaboratorio(Long idLaboratorio) {
        this.idLaboratorio = idLaboratorio;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }
}
