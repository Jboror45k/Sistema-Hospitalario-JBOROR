
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.ExamenLaboratorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: ExamenLaboratorio
 * =========================================================
 *
 * CU-08 - FA01
 * CU-14 - Mantenimiento de Exámenes de Laboratorio
 *
 * Permite trabajar con el catálogo de exámenes
 * disponibles para generar órdenes de laboratorio.
 *
 * Responsabilidades:
 *
 * - Listar exámenes activos.
 * - Buscar un examen activo por ID.
 * - Buscar por código.
 * - Evitar códigos duplicados.
 *
 * CU-14:
 *
 * - Listar con filtros y paginación.
 * - Buscar por nombre y código.
 * - Filtrar por estado.
 * - Validar nombres activos duplicados.
 * - Consultar exámenes asociados a un laboratorio.
 *
 * =========================================================
 */
@Repository
public interface ExamenLaboratorioRepository
        extends JpaRepository<ExamenLaboratorio, Long> {

    // =====================================================
    // LISTAR CATÁLOGO ACTIVO
    // =====================================================

    /**
     * Devuelve todos los exámenes activos
     * ordenados alfabéticamente.
     */
    List<ExamenLaboratorio>
    findByActivoTrueOrderByNombreAsc();

    // =====================================================
    // BUSCAR EXAMEN ACTIVO POR ID
    // =====================================================

    /**
     * Se utilizará cuando el médico seleccione
     * un examen desde el formulario.
     *
     * No permite utilizar un examen inactivo.
     */
    Optional<ExamenLaboratorio>
    findByIdExamenLaboratorioAndActivoTrue(
            Long idExamenLaboratorio
    );

    // =====================================================
    // BUSCAR POR CÓDIGO
    // =====================================================

    Optional<ExamenLaboratorio>
    findByCodigoIgnoreCase(
            String codigo
    );

    // =====================================================
    // EVITAR CÓDIGOS DUPLICADOS
    // =====================================================

    boolean existsByCodigoIgnoreCase(
            String codigo
    );

    // =====================================================
    // CU-14 - LISTAR TODOS LOS ESTADOS
    //
    // Permite búsqueda por nombre o código.
    //
    // No utiliza parámetros NULL.
    //
    // El servicio envía "%" cuando no hay búsqueda.
    //
    // Se carga también el laboratorio para evitar
    // errores de LAZY al mostrar el listado.
    // =====================================================

    @EntityGraph(attributePaths = {"laboratorio"})
    @Query("""
            SELECT e
            FROM ExamenLaboratorio e
            WHERE (
                LOWER(e.nombre) LIKE :texto
                OR LOWER(e.codigo) LIKE :texto
            )
            """)
    Page<ExamenLaboratorio> buscarParaMantenimiento(
            @Param("texto") String texto,
            Pageable pageable
    );

    // =====================================================
    // CU-14 - LISTAR FILTRANDO POR ESTADO
    //
    // Se utiliza cuando el Administrador selecciona:
    //
    // - Activos
    // - Inactivos
    //
    // El parámetro activo siempre tendrá un valor
    // booleano válido, evitando problemas con NULL.
    // =====================================================

    @EntityGraph(attributePaths = {"laboratorio"})
    @Query("""
            SELECT e
            FROM ExamenLaboratorio e
            WHERE (
                LOWER(e.nombre) LIKE :texto
                OR LOWER(e.codigo) LIKE :texto
            )
            AND e.activo = :activo
            """)
    Page<ExamenLaboratorio> buscarParaMantenimientoPorEstado(
            @Param("texto") String texto,
            @Param("activo") boolean activo,
            Pageable pageable
    );

    // =====================================================
    // CU-14 - VALIDAR NOMBRE ACTIVO DUPLICADO
    // =====================================================

    /**
     * Se utiliza al crear un examen activo.
     *
     * No permite que existan dos exámenes activos
     * con el mismo nombre.
     */
    boolean existsByNombreIgnoreCaseAndActivoTrue(
            String nombre
    );

    // =====================================================
    // CU-14 - VALIDAR DUPLICADO AL EDITAR
    // =====================================================

    /**
     * Permite excluir el registro que se está
     * modificando de la comprobación.
     */
    boolean existsByNombreIgnoreCaseAndActivoTrueAndIdExamenLaboratorioNot(
            String nombre,
            Long idExamenLaboratorio
    );

    // =====================================================
    // CU-14 - VALIDAR CÓDIGO AL EDITAR
    // =====================================================

    boolean existsByCodigoIgnoreCaseAndIdExamenLaboratorioNot(
            String codigo,
            Long idExamenLaboratorio
    );

    // =====================================================
    // CU-14 - CONSULTAR EXÁMENES POR LABORATORIO
    // =====================================================

    /**
     * Consulta los exámenes correspondientes
     * a un laboratorio específico.
     *
     * Puede utilizarse para verificar asociaciones
     * antes de desactivar un laboratorio.
     */
    List<ExamenLaboratorio>
    findByLaboratorio_IdLaboratorio(
            Long idLaboratorio
    );
}
