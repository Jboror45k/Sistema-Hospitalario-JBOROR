package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

/**
 * =========================================================
 * ENTIDAD: SucursalEspecialidad
 * =========================================================
 *
 * CU-13 - Configuración de Sedes y Especialidades.
 *
 * Representa la relación entre una sucursal y una
 * especialidad médica habilitada para dicha sede.
 *
 * Esta relación permite controlar qué especialidades
 * estarán disponibles posteriormente en el CU-03
 * Agendamiento de Citas.
 *
 * La combinación:
 *
 * sucursal + especialidad
 *
 * debe ser única dentro del sistema.
 *
 * El campo estado permite realizar borrado lógico sin
 * perder el historial de configuraciones realizadas.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "sucursal_especialidad",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_sucursal_especialidad",
                        columnNames = {
                                "id_sucursal",
                                "id_especialidad"
                        }
                )
        }
)
public class SucursalEspecialidad {

    /**
     * =====================================================
     * IDENTIFICADOR
     * =====================================================
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sucursal_especialidad")
    private Long idSucursalEspecialidad;


    /**
     * =====================================================
     * SUCURSAL
     * =====================================================
     *
     * La sucursal donde estará disponible la especialidad.
     */
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_sucursal",
            nullable = false
    )
    private Sucursal sucursal;


    /**
     * =====================================================
     * ESPECIALIDAD
     * =====================================================
     *
     * Especialidad habilitada dentro de la sucursal.
     */
    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "id_especialidad",
            nullable = false
    )
    private Especialidad especialidad;


    /**
     * =====================================================
     * ESTADO
     * =====================================================
     *
     * true  = asignación activa.
     * false = asignación desactivada.
     *
     * Se utiliza borrado lógico para evitar eliminar
     * físicamente configuraciones utilizadas anteriormente.
     */
    @Column(
            name = "estado",
            nullable = false
    )
    private Boolean estado = true;


    /**
     * =====================================================
     * CONSTRUCTOR VACÍO
     * =====================================================
     *
     * Requerido por JPA.
     */
    public SucursalEspecialidad() {
    }


    /**
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */
    public SucursalEspecialidad(
            Sucursal sucursal,
            Especialidad especialidad
    ) {

        this.sucursal = sucursal;
        this.especialidad = especialidad;
        this.estado = true;
    }


    /**
     * =====================================================
     * GETTERS Y SETTERS
     * =====================================================
     */

    public Long getIdSucursalEspecialidad() {
        return idSucursalEspecialidad;
    }

    public void setIdSucursalEspecialidad(
            Long idSucursalEspecialidad
    ) {
        this.idSucursalEspecialidad =
                idSucursalEspecialidad;
    }


    public Sucursal getSucursal() {
        return sucursal;
    }

    public void setSucursal(
            Sucursal sucursal
    ) {
        this.sucursal = sucursal;
    }


    public Especialidad getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(
            Especialidad especialidad
    ) {
        this.especialidad = especialidad;
    }


    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(
            Boolean estado
    ) {
        this.estado = estado;
    }


    /**
     * =====================================================
     * MÉTODOS DE ESTADO
     * =====================================================
     */

    public boolean estaActiva() {

        return Boolean.TRUE.equals(
                estado
        );
    }


    public void activar() {

        this.estado = true;
    }


    public void desactivar() {

        this.estado = false;
    }


    /**
     * =====================================================
     * REPRESENTACIÓN
     * =====================================================
     */
    @Override
    public String toString() {

        String nombreSucursal =
                sucursal != null
                        ? sucursal.getNombreSucursal()
                        : "Sin sucursal";

        String nombreEspecialidad =
                especialidad != null
                        ? especialidad.getNombreEspecialidad()
                        : "Sin especialidad";

        return nombreSucursal
                + " - "
                + nombreEspecialidad;
    }
}