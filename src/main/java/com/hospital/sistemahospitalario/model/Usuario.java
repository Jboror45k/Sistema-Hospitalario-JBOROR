package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: Usuario
 * =========================================================
 *
 * Representa a los usuarios del Sistema Hospitalario.
 *
 * Incluye:
 *
 * - Datos personales.
 * - Credenciales.
 * - Rol.
 * - Sucursal.
 * - Especialidad.
 * - Estado.
 * - Control de intentos fallidos.
 * - Bloqueo temporal del login.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "usuarios",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_usuario_nombre_usuario",
                        columnNames = "nombre_usuario"
                ),
                @UniqueConstraint(
                        name = "uk_usuario_correo",
                        columnNames = "correo_electronico"
                ),
                @UniqueConstraint(
                        name = "uk_usuario_dpi",
                        columnNames = "dpi"
                )
        }
)
public class Usuario {

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long idUsuario;

    // =====================================================
    // NOMBRE COMPLETO
    // =====================================================

    @Pattern(
            regexp = "^(?=.{10,100}$)[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$",
            message = "El nombre es obligatorio, debe contener entre 10 y 100 caracteres y únicamente letras."
    )
    @Column(
            name = "nombre_completo",
            nullable = false,
            length = 100
    )
    private String nombreCompleto;

    // =====================================================
    // CORREO
    // =====================================================

    @NotBlank(
            message = "El correo electrónico es obligatorio."
    )
    @Email(
            message = "El formato del correo electrónico no es válido."
    )
    @Size(
            max = 150,
            message = "El correo electrónico no puede exceder los 150 caracteres."
    )
    @Column(
            name = "correo_electronico",
            nullable = false,
            unique = true,
            length = 150
    )
    private String correoElectronico;

    // =====================================================
    // NOMBRE DE USUARIO
    // =====================================================

    @Pattern(
            regexp = "^[a-zA-Z0-9]{8,9}$",
            message = "El usuario es obligatorio y debe contener entre 8 y 9 caracteres alfanuméricos."
    )
    @Column(
            name = "nombre_usuario",
            nullable = false,
            unique = true,
            length = 9
    )
    private String nombreUsuario;

    // =====================================================
    // CONTRASEÑA
    // =====================================================

    @Pattern(
            regexp = "^(?=.*\\S).{12,100}$",
            message = "La contraseña es obligatoria y debe contener entre 12 y 100 caracteres."
    )
    @Column(
            name = "contrasena",
            nullable = false,
            length = 100
    )
    private String contrasena;

    // =====================================================
    // DPI
    // =====================================================

    @Pattern(
            regexp = "^$|^[0-9]{13}$",
            message = "El DPI debe contener exactamente 13 dígitos numéricos."
    )
    @Column(
            name = "dpi",
            length = 13
    )
    private String dpi;

    // =====================================================
    // TELÉFONO
    // =====================================================

    @Pattern(
            regexp = "^$|^[0-9]{8}$",
            message = "El teléfono debe contener exactamente 8 dígitos numéricos."
    )
    @Column(
            name = "telefono",
            length = 8
    )
    private String telefono;

    // =====================================================
    // NIT
    // =====================================================

    @Pattern(
            regexp = "^$|^[a-zA-Z0-9]{8,9}$",
            message = "El NIT debe contener entre 8 y 9 caracteres alfanuméricos."
    )
    @Column(
            name = "nit",
            length = 9
    )
    private String nit;

    // =====================================================
    // NÚMERO DE SEGURO
    // =====================================================

    @Pattern(
            regexp = "^$|^[0-9]{5,50}$",
            message = "El número de seguro debe contener entre 5 y 50 dígitos numéricos."
    )
    @Column(
            name = "numero_seguro",
            length = 50
    )
    private String numeroSeguro;

    // =====================================================
    // ESTADO
    // =====================================================

    @Column(
            name = "estado",
            nullable = false
    )
    private Boolean estado = true;

    // =====================================================
    // INTENTOS FALLIDOS
    // RN: MÁXIMO 5 INTENTOS
    // =====================================================

    @Column(
            name = "intentos_fallidos",
            nullable = false
    )
    private Integer intentosFallidos = 0;

    // =====================================================
    // BLOQUEO TEMPORAL
    // 15 MINUTOS
    // =====================================================

    @Column(
            name = "bloqueado_hasta"
    )
    private LocalDateTime bloqueadoHasta;

    // =====================================================
    // ROL
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_rol",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_usuario_rol"
            )
    )
    private Rol rol;

    // =====================================================
    // SUCURSAL
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_sucursal",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_usuario_sucursal"
            )
    )
    private Sucursal sucursal;

    // =====================================================
    // ESPECIALIDAD
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_especialidad",
            foreignKey = @ForeignKey(
                    name = "fk_usuario_especialidad"
            )
    )
    private Especialidad especialidad;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public Usuario() {
    }

    // =====================================================
    // CONSTRUCTOR PRINCIPAL
    // =====================================================

    public Usuario(
            String nombreCompleto,
            String correoElectronico,
            String nombreUsuario,
            String contrasena,
            Boolean estado,
            Rol rol,
            Sucursal sucursal
    ) {

        this.nombreCompleto =
                nombreCompleto;

        this.correoElectronico =
                correoElectronico;

        this.nombreUsuario =
                nombreUsuario;

        this.contrasena =
                contrasena;

        this.estado =
                estado;

        this.rol =
                rol;

        this.sucursal =
                sucursal;

        this.intentosFallidos =
                0;

        this.bloqueadoHasta =
                null;
    }

    // =====================================================
    // GETTERS / SETTERS
    // =====================================================

    public Long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(
            Long idUsuario
    ) {
        this.idUsuario = idUsuario;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public void setNombreCompleto(
            String nombreCompleto
    ) {
        this.nombreCompleto = nombreCompleto;
    }

    public String getCorreoElectronico() {
        return correoElectronico;
    }

    public void setCorreoElectronico(
            String correoElectronico
    ) {
        this.correoElectronico = correoElectronico;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(
            String nombreUsuario
    ) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(
            String contrasena
    ) {
        this.contrasena = contrasena;
    }

    public String getDpi() {
        return dpi;
    }

    public void setDpi(
            String dpi
    ) {
        this.dpi = dpi;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(
            String telefono
    ) {
        this.telefono = telefono;
    }

    public String getNit() {
        return nit;
    }

    public void setNit(
            String nit
    ) {
        this.nit = nit;
    }

    public String getNumeroSeguro() {
        return numeroSeguro;
    }

    public void setNumeroSeguro(
            String numeroSeguro
    ) {
        this.numeroSeguro = numeroSeguro;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(
            Boolean estado
    ) {
        this.estado = estado;
    }

    public Integer getIntentosFallidos() {
        return intentosFallidos;
    }

    public void setIntentosFallidos(
            Integer intentosFallidos
    ) {
        this.intentosFallidos = intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public void setBloqueadoHasta(
            LocalDateTime bloqueadoHasta
    ) {
        this.bloqueadoHasta = bloqueadoHasta;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(
            Rol rol
    ) {
        this.rol = rol;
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

    @Override
    public String toString() {
        return nombreUsuario;
    }
}