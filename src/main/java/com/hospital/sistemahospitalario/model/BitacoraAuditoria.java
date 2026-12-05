package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: BitacoraAuditoria
 * =========================================================
 *
 * Registra las acciones importantes realizadas dentro
 * del Sistema Hospitalario.
 *
 * Permite conocer:
 *
 * - Quién realizó la acción.
 * - Qué rol tenía.
 * - En qué sucursal trabajaba.
 * - Qué módulo utilizó.
 * - Qué acción realizó.
 * - Sobre qué entidad o registro actuó.
 * - Cuándo ocurrió.
 *
 * =========================================================
 */
@Entity
@Table(name = "bitacora_auditoria")
public class BitacoraAuditoria {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bitacora")
    private Long idBitacora;


    // =====================================================
    // FECHA Y HORA
    // =====================================================

    @Column(
            name = "fecha_hora",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaHora;


    // =====================================================
    // USUARIO
    // =====================================================

    @Column(name = "id_usuario")
    private Long idUsuario;


    @Column(
            name = "nombre_usuario",
            length = 100
    )
    private String nombreUsuario;


    // =====================================================
    // ROL
    // =====================================================

    @Column(
            name = "rol",
            length = 100
    )
    private String rol;


    // =====================================================
    // SUCURSAL
    // =====================================================

    @Column(name = "id_sucursal")
    private Long idSucursal;


    @Column(
            name = "nombre_sucursal",
            length = 150
    )
    private String nombreSucursal;


    // =====================================================
    // MÓDULO
    // =====================================================

    @Column(
            name = "modulo",
            nullable = false,
            length = 100
    )
    private String modulo;


    // =====================================================
    // ACCIÓN
    // =====================================================

    @Column(
            name = "accion",
            nullable = false,
            length = 100
    )
    private String accion;


    // =====================================================
    // ENTIDAD AFECTADA
    // =====================================================

    @Column(
            name = "entidad",
            length = 100
    )
    private String entidad;


    // =====================================================
    // ID DEL REGISTRO AFECTADO
    // =====================================================

    @Column(name = "id_entidad")
    private Long idEntidad;


    // =====================================================
    // DESCRIPCIÓN
    // =====================================================

    @Column(
            name = "descripcion",
            nullable = false,
            length = 1000
    )
    private String descripcion;


    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public BitacoraAuditoria() {
    }


    // =====================================================
    // FECHA AUTOMÁTICA
    // =====================================================

    @PrePersist
    public void asignarFechaHora() {

        if (fechaHora == null) {

            fechaHora =
                    LocalDateTime.now();
        }
    }


    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdBitacora() {
        return idBitacora;
    }

    public void setIdBitacora(
            Long idBitacora
    ) {
        this.idBitacora = idBitacora;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(
            LocalDateTime fechaHora
    ) {
        this.fechaHora = fechaHora;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(
            Long idUsuario
    ) {
        this.idUsuario = idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(
            String nombreUsuario
    ) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(
            String rol
    ) {
        this.rol = rol;
    }

    public Long getIdSucursal() {
        return idSucursal;
    }

    public void setIdSucursal(
            Long idSucursal
    ) {
        this.idSucursal = idSucursal;
    }

    public String getNombreSucursal() {
        return nombreSucursal;
    }

    public void setNombreSucursal(
            String nombreSucursal
    ) {
        this.nombreSucursal = nombreSucursal;
    }

    public String getModulo() {
        return modulo;
    }

    public void setModulo(
            String modulo
    ) {
        this.modulo = modulo;
    }

    public String getAccion() {
        return accion;
    }

    public void setAccion(
            String accion
    ) {
        this.accion = accion;
    }

    public String getEntidad() {
        return entidad;
    }

    public void setEntidad(
            String entidad
    ) {
        this.entidad = entidad;
    }

    public Long getIdEntidad() {
        return idEntidad;
    }

    public void setIdEntidad(
            Long idEntidad
    ) {
        this.idEntidad = idEntidad;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(
            String descripcion
    ) {
        this.descripcion = descripcion;
    }
}