package com.hospital.sistemahospitalario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(
        name = "catalogo_cie10",
        indexes = {
                @Index(
                        name = "idx_cie10_codigo",
                        columnList = "codigo"
                ),
                @Index(
                        name = "idx_cie10_activo",
                        columnList = "activo"
                )
        }
)
public class CatalogoCie10 {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cie10")
    private Long idCie10;

    @Column(
            name = "codigo",
            nullable = false,
            unique = true,
            length = 20
    )
    private String codigo;

    @Column(
            name = "descripcion",
            nullable = false,
            length = 500
    )
    private String descripcion;

    @Column(
            name = "activo",
            nullable = false
    )
    private Boolean activo = true;

    public CatalogoCie10() {
    }

    @PrePersist
    @PreUpdate
    private void validar() {

        if (codigo == null
                || codigo.isBlank()) {

            throw new IllegalStateException(
                    "El código CIE-10 es obligatorio."
            );
        }

        if (descripcion == null
                || descripcion.isBlank()) {

            throw new IllegalStateException(
                    "La descripción CIE-10 es obligatoria."
            );
        }

        codigo =
                codigo.trim()
                        .toUpperCase();

        descripcion =
                descripcion.trim();

        if (codigo.length() > 20) {

            throw new IllegalStateException(
                    "El código CIE-10 no puede superar 20 caracteres."
            );
        }

        if (descripcion.length() > 500) {

            throw new IllegalStateException(
                    "La descripción CIE-10 no puede superar 500 caracteres."
            );
        }

        if (activo == null) {

            activo = true;
        }
    }

    public Long getIdCie10() {
        return idCie10;
    }

    public void setIdCie10(Long idCie10) {
        this.idCie10 = idCie10;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}