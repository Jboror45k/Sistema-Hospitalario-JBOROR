
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Sucursal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Sucursal
 * =========================================================
 * Define las operaciones relacionadas con las sucursales
 * del Sistema Hospitalario.
 *
 * Se utiliza en:
 * - CU-01: Administración de usuarios.
 * - CU-03: Agendamiento de citas.
 *
 * =========================================================
 * CU-14 - MANTENIMIENTO DE CATÁLOGOS
 * =========================================================
 *
 * Se agregan operaciones administrativas para:
 *
 * - Buscar sucursales con filtros y paginación.
 * - Crear nuevas sucursales.
 * - Actualizar sus datos.
 * - Desactivar sucursales.
 * - Reactivar sucursales.
 *
 * Se mantienen todos los métodos originales.
 *
 * =========================================================
 */
public interface SucursalService {

    /**
     * Obtiene todas las sucursales registradas,
     * sin importar si están activas o inactivas.
     *
     * @return lista completa de sucursales
     */
    List<Sucursal> listarTodas();

    /**
     * Obtiene únicamente las sucursales activas,
     * ordenadas alfabéticamente.
     *
     * Este método será utilizado en el paso 1
     * del wizard para agendar citas.
     *
     * @return lista de sucursales activas
     */
    List<Sucursal> listarActivas();

    /**
     * Busca una sucursal mediante su identificador.
     *
     * @param idSucursal identificador de la sucursal
     * @return sucursal encontrada, si existe
     */
    Optional<Sucursal> buscarPorId(Long idSucursal);

    /**
     * Guarda una sucursal nueva o actualiza
     * una sucursal existente.
     *
     * @param sucursal sucursal que se desea guardar
     * @return sucursal guardada
     */
    Sucursal guardar(Sucursal sucursal);


    // =====================================================
    // CU-14 - LISTADO ADMINISTRATIVO
    // =====================================================

    /**
     * Permite consultar todas las sucursales
     * aplicando filtros por nombre y estado,
     * con paginación.
     */
    Page<Sucursal> buscarParaMantenimiento(
            String nombre,
            Boolean estado,
            Pageable pageable
    );


    // =====================================================
    // CU-14 - CREAR SUCURSAL
    // =====================================================

    /**
     * Crea una sucursal validando el administrador,
     * los datos y los nombres duplicados.
     */
    Sucursal crearParaMantenimiento(
            String nombre,
            String direccion,
            String telefono,
            String descripcion,
            Long idAdministrador
    );


    // =====================================================
    // CU-14 - ACTUALIZAR SUCURSAL
    // =====================================================

    /**
     * Actualiza una sucursal existente,
     * conservando su identificador y estado.
     */
    Sucursal actualizarParaMantenimiento(
            Long idSucursal,
            String nombre,
            String direccion,
            String telefono,
            String descripcion,
            Long idAdministrador
    );


    // =====================================================
    // CU-14 - DESACTIVAR SUCURSAL
    // =====================================================

    /**
     * Realiza una desactivación lógica.
     * No elimina registros de PostgreSQL.
     */
    void desactivarParaMantenimiento(
            Long idSucursal,
            Long idAdministrador
    );


    // =====================================================
    // CU-14 - REACTIVAR SUCURSAL
    // =====================================================

    /**
     * Reactiva una sucursal previamente desactivada.
     */
    void reactivarParaMantenimiento(
            Long idSucursal,
            Long idAdministrador
    );
}
