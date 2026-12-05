package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * =========================================================
 * CU-14 - ENTIDAD: CATÁLOGO DE ESTADOS DE CITA
 * =========================================================
 *
 * Almacena la información administrativa de los
 * estados utilizados durante la atención médica.
 *
 * IMPORTANTE:
 *
 * - No sustituye el enum Cita.EstadoCita.
 * - No modifica los estados de citas existentes.
 * - No permite alterar las transiciones clínicas.
 * - El código debe corresponder a un estado del enum.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "catalogo_estados_cita",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_catalogo_estado_cita_codigo",
                        columnNames = "codigo"
                )
        }
)
public class EstadoCitaCatalogo {

    // =====================================================
    // IDENTIFICADOR
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_cita")
    private Long idEstadoCita;

    // =====================================================
    // CÓDIGO INTERNO
    // =====================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "codigo",
            nullable = false,
            unique = true,
            length = 50,
            updatable = false
    )
    private Cita.EstadoCita codigo;

    // =====================================================
    // NOMBRE VISIBLE
    // =====================================================

    @NotBlank(message = "El nombre del estado es obligatorio.")
    @Size(max = 100)
    @Column(
            name = "nombre",
            nullable = false,
            length = 100
    )
    private String nombre;

    // =====================================================
    // DESCRIPCIÓN
    // =====================================================

    @Size(max = 500)
    @Column(
            name = "descripcion",
            length = 500
    )
    private String descripcion;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public EstadoCitaCatalogo() {
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdEstadoCita() {
        return idEstadoCita;
    }

    public void setIdEstadoCita(Long idEstadoCita) {
        this.idEstadoCita = idEstadoCita;
    }

    public Cita.EstadoCita getCodigo() {
        return codigo;
    }

    public void setCodigo(Cita.EstadoCita codigo) {
        this.codigo = codigo;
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
}