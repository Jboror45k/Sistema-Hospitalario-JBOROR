
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Sucursal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * =========================================================
 * REPOSITORY: Sucursal
 * =========================================================
 * Permite realizar operaciones CRUD y consultas sobre la
 * tabla "sucursales" utilizando Spring Data JPA.
 *
 * En el CU-03 se utilizará para mostrar únicamente las
 * sucursales activas en el primer paso del wizard.
 *
 * =========================================================
 * CU-14 - MANTENIMIENTO DE CATÁLOGOS
 * =========================================================
 *
 * Se agregan consultas administrativas para:
 *
 * - Validar nombres duplicados.
 * - Buscar sucursales por nombre.
 * - Filtrar por estado.
 * - Listar registros con paginación.
 *
 * Se conserva la consulta original del CU-03.
 *
 * =========================================================
 */
@Repository
public interface SucursalRepository
        extends JpaRepository<Sucursal, Long> {

    /**
     * Obtiene todas las sucursales activas ordenadas
     * alfabéticamente por nombre.
     *
     * Spring Data JPA genera automáticamente la consulta
     * utilizando el nombre de este método.
     *
     * @return lista de sucursales activas
     */
    List<Sucursal>
    findByEstadoTrueOrderByNombreSucursalAsc();


    // =====================================================
    // CU-14 - VALIDAR NOMBRE DUPLICADO AL CREAR
    // =====================================================

    /**
     * Verifica si existe una sucursal con ese nombre,
     * sin distinguir mayúsculas y minúsculas.
     */
    boolean existsByNombreSucursalIgnoreCase(
            String nombreSucursal
    );


    // =====================================================
    // CU-14 - VALIDAR NOMBRE DUPLICADO AL EDITAR
    // =====================================================

    /**
     * Comprueba si otra sucursal ya utiliza ese nombre.
     *
     * Excluye el registro que estamos modificando.
     */
    boolean existsByNombreSucursalIgnoreCaseAndIdSucursalNot(
            String nombreSucursal,
            Long idSucursal
    );


    // =====================================================
    // CU-14 - LISTADO ADMINISTRATIVO CON FILTROS
    // =====================================================

    /**
     * Permite buscar por nombre, filtrar por estado
     * y consultar sucursales con paginación.
     *
     * El parámetro nombre debe enviarse como texto,
     * utilizando una cadena vacía cuando no hay filtro.
     *
     * El parámetro estado puede ser NULL.
     *
     * Se utiliza CAST para evitar que PostgreSQL
     * interprete incorrectamente parámetros de texto.
     */
    @Query("""
           SELECT s
           FROM Sucursal s
           WHERE LOWER(s.nombreSucursal)
                 LIKE LOWER(CONCAT('%', CAST(:nombre AS string), '%'))
             AND (
                 :estado IS NULL
                 OR s.estado = :estado
             )
           """)
    Page<Sucursal> buscarParaMantenimiento(
            @Param("nombre") String nombre,
            @Param("estado") Boolean estado,
            Pageable pageable
    );
}
