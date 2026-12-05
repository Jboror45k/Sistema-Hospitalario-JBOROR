package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.ResultadoLaboratorio;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: ResultadoLaboratorio
 * =========================================================
 *
 * Permite:
 *
 * - Buscar resultado por ID.
 * - Buscar resultado por detalle de examen.
 * - Evitar duplicados.
 * - Listar resultados de una orden.
 * - Contar resultados publicados.
 * - Detectar resultados pendientes.
 * - Listar resultados pendientes de validación.
 * - Listar resultados publicados para supervisión.
 *
 * =========================================================
 */
public interface ResultadoLaboratorioRepository
        extends JpaRepository<ResultadoLaboratorio, Long> {

    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "detalleOrdenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita.sucursal",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita.paciente",
                    "detalleOrdenLaboratorio.ordenLaboratorio.medico",
                    "usuarioRegistro",
                    "usuarioValidador",
                    "usuarioAutorizaCorreccion"
            }
    )
    Optional<ResultadoLaboratorio>
    findByIdResultadoLaboratorio(
            Long idResultadoLaboratorio
    );


    // =====================================================
    // BUSCAR POR DETALLE
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "detalleOrdenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio",
                    "usuarioRegistro",
                    "usuarioValidador",
                    "usuarioAutorizaCorreccion"
            }
    )
    Optional<ResultadoLaboratorio>
    findByDetalleOrdenLaboratorioIdDetalleOrdenLaboratorio(
            Long idDetalleOrdenLaboratorio
    );


    // =====================================================
    // EVITAR RESULTADO DUPLICADO
    // =====================================================

    boolean
    existsByDetalleOrdenLaboratorioIdDetalleOrdenLaboratorio(
            Long idDetalleOrdenLaboratorio
    );


    // =====================================================
    // LISTAR RESULTADOS DE UNA ORDEN
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "detalleOrdenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio",
                    "usuarioRegistro",
                    "usuarioValidador",
                    "usuarioAutorizaCorreccion"
            }
    )
    List<ResultadoLaboratorio>
    findByDetalleOrdenLaboratorioOrdenLaboratorioIdOrdenLaboratorioOrderByDetalleOrdenLaboratorioNombreExamenAsc(
            Long idOrdenLaboratorio
    );


    // =====================================================
    // CONTAR PUBLICADOS
    // =====================================================

    long
    countByDetalleOrdenLaboratorioOrdenLaboratorioIdOrdenLaboratorioAndPublicadoTrue(
            Long idOrdenLaboratorio
    );


    // =====================================================
    // CONTAR NO PUBLICADOS
    // =====================================================

    long
    countByDetalleOrdenLaboratorioOrdenLaboratorioIdOrdenLaboratorioAndPublicadoFalse(
            Long idOrdenLaboratorio
    );


    // =====================================================
    // EXISTE ALGÚN RESULTADO NO PUBLICADO
    // =====================================================

    boolean
    existsByDetalleOrdenLaboratorioOrdenLaboratorioIdOrdenLaboratorioAndPublicadoFalse(
            Long idOrdenLaboratorio
    );


    // =====================================================
    // RESULTADOS PENDIENTES DE VALIDACIÓN
    //
    // Devuelve únicamente:
    //
    // - misma sucursal;
    // - orden interna;
    // - orden EN_PROCESO;
    // - resultado no validado;
    // - resultado no publicado.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "detalleOrdenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita.sucursal",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita.paciente",
                    "detalleOrdenLaboratorio.ordenLaboratorio.medico",
                    "usuarioRegistro",
                    "usuarioValidador",
                    "usuarioAutorizaCorreccion"
            }
    )
    @Query("""
            SELECT resultado
            FROM ResultadoLaboratorio resultado

            JOIN resultado.detalleOrdenLaboratorio detalle
            JOIN detalle.ordenLaboratorio orden
            JOIN orden.cita cita
            JOIN cita.sucursal sucursal

            WHERE sucursal.idSucursal = :idSucursal

              AND orden.ordenExterna = false

              AND orden.estado = :estado

              AND resultado.validado = false

              AND resultado.publicado = false

            ORDER BY
                orden.fechaHoraCreacion ASC,
                detalle.nombreExamen ASC
            """)
    List<ResultadoLaboratorio>
    listarPendientesValidacionPorSucursal(
            @Param("idSucursal")
            Long idSucursal,

            @Param("estado")
            OrdenLaboratorio.EstadoOrdenLaboratorio estado
    );


    // =====================================================
    // RESULTADOS PUBLICADOS POR SUCURSAL
    //
    // Se utiliza en la pantalla del Administrador para
    // permitir la autorización de una corrección.
    //
    // Puede devolver resultados pertenecientes a órdenes:
    //
    // - EN_PROCESO:
    //   cuando algunos resultados ya fueron publicados
    //   pero todavía existen exámenes pendientes.
    //
    // - COMPLETADA:
    //   cuando todos los resultados ya fueron publicados.
    //
    // No incluye:
    //
    // - órdenes externas;
    // - resultados no publicados;
    // - otras sucursales.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "detalleOrdenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita.sucursal",
                    "detalleOrdenLaboratorio.ordenLaboratorio.cita.paciente",
                    "detalleOrdenLaboratorio.ordenLaboratorio.medico",
                    "usuarioRegistro",
                    "usuarioValidador",
                    "usuarioAutorizaCorreccion"
            }
    )
    @Query("""
            SELECT resultado
            FROM ResultadoLaboratorio resultado

            JOIN resultado.detalleOrdenLaboratorio detalle
            JOIN detalle.ordenLaboratorio orden
            JOIN orden.cita cita
            JOIN cita.sucursal sucursal

            WHERE sucursal.idSucursal = :idSucursal

              AND orden.ordenExterna = false

              AND (
                    orden.estado = :estadoEnProceso
                    OR
                    orden.estado = :estadoCompletada
                  )

              AND resultado.publicado = true

            ORDER BY
                resultado.fechaHoraPublicacion DESC,
                orden.fechaHoraCreacion DESC,
                detalle.nombreExamen ASC
            """)
    List<ResultadoLaboratorio>
    listarPublicadosPorSucursal(
            @Param("idSucursal")
            Long idSucursal,

            @Param("estadoEnProceso")
            OrdenLaboratorio.EstadoOrdenLaboratorio estadoEnProceso,

            @Param("estadoCompletada")
            OrdenLaboratorio.EstadoOrdenLaboratorio estadoCompletada
    );
}