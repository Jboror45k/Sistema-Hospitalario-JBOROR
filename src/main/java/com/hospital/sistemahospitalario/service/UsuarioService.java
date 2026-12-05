package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.RegistroExternoDTO;
import com.hospital.sistemahospitalario.model.Usuario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Usuario
 * =========================================================
 * Define las operaciones necesarias para administrar
 * los usuarios del Sistema Hospitalario.
 *
 * Incluye:
 * - CU-01: Mantenimiento de usuarios internos.
 * - CU-02: Registro de usuarios externos.
 * - CU-03: Agendamiento de citas.
 * =========================================================
 */
public interface UsuarioService {

    /**
     * Obtiene todos los usuarios utilizando paginación.
     *
     * @param pageable configuración de la página
     * @return página de usuarios
     */
    Page<Usuario> listarUsuarios(
            Pageable pageable
    );

    /**
     * Búsqueda general existente.
     *
     * Busca por nombre, usuario, correo electrónico o DPI.
     *
     * Se conserva para no romper otras partes del proyecto
     * que todavía puedan utilizar esta búsqueda general.
     *
     * @param busqueda texto ingresado por el usuario
     * @param pageable configuración de la página
     * @return página de usuarios encontrados
     */
    Page<Usuario> buscarUsuarios(
            String busqueda,
            Pageable pageable
    );

    /**
     * =====================================================
     * CU-01 - RN-CU01-01
     * FILTRAR USUARIOS POR CAMPO
     * =====================================================
     *
     * Permite buscar usuarios según el campo seleccionado.
     *
     * Campos soportados:
     *
     * - id
     * - nombre
     * - usuario
     * - correo
     * - dpi
     * - nit
     * - rol
     * - sucursal
     *
     * @param campo campo seleccionado en el filtro
     * @param busqueda criterio ingresado por el administrador
     * @param pageable configuración de la página
     * @return página de usuarios encontrados
     */
    Page<Usuario> buscarUsuarios(
            String campo,
            String busqueda,
            Pageable pageable
    );

    /**
     * Busca un usuario mediante su identificador.
     *
     * @param idUsuario identificador del usuario
     * @return usuario encontrado, si existe
     */
    Optional<Usuario> buscarPorId(
            Long idUsuario
    );

    /**
     * Obtiene los médicos activos que pertenecen a la
     * sucursal y especialidad seleccionadas.
     *
     * Se utilizará en el paso 3 del asistente
     * para agendar citas.
     *
     * @param idSucursal identificador de la sucursal
     * @param idEspecialidad identificador de la especialidad
     * @return lista de médicos encontrados
     */
    List<Usuario> listarMedicosPorSucursalYEspecialidad(
            Long idSucursal,
            Long idEspecialidad
    );

    /**
     * Guarda un usuario nuevo o actualiza uno existente.
     *
     * Este método se utiliza principalmente en el
     * mantenimiento administrativo de usuarios.
     *
     * @param usuario usuario que se desea guardar
     * @return usuario guardado
     */
    Usuario guardar(
            Usuario usuario
    );

    /**
     * Registra a un usuario externo como paciente.
     *
     * El sistema deberá:
     * - Validar los datos recibidos.
     * - Comprobar duplicados.
     * - Asignar automáticamente el rol Paciente.
     * - Asignar una sucursal predeterminada.
     * - Establecer el estado como activo.
     *
     * @param registro datos enviados desde el formulario
     * @return paciente registrado
     */
    Usuario registrarUsuarioExterno(
            RegistroExternoDTO registro
    );

    /**
     * Desactiva lógicamente un usuario.
     *
     * El registro no se elimina físicamente.
     *
     * @param idUsuario identificador del usuario
     */
    void eliminar(
            Long idUsuario
    );

    /**
     * Reactiva un usuario previamente desactivado.
     *
     * @param idUsuario identificador del usuario
     */
    void reactivar(
            Long idUsuario
    );

    /**
     * Verifica si un nombre de usuario ya está registrado.
     *
     * @param nombreUsuario nombre de usuario
     * @return true cuando ya existe
     */
    boolean existeNombreUsuario(
            String nombreUsuario
    );

    /**
     * Verifica si un correo electrónico ya está registrado.
     *
     * @param correoElectronico correo electrónico
     * @return true cuando ya existe
     */
    boolean existeCorreoElectronico(
            String correoElectronico
    );

    /**
     * Verifica si un DPI ya está registrado.
     *
     * Esta validación evita que un paciente cree
     * más de una cuenta con el mismo documento.
     *
     * @param dpi Documento Personal de Identificación
     * @return true cuando ya existe
     */
    boolean existeDpi(
            String dpi
    );
}
