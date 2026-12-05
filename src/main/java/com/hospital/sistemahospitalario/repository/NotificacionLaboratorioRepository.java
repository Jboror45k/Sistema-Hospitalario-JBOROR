package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.NotificacionLaboratorio;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificacionLaboratorioRepository
        extends JpaRepository<NotificacionLaboratorio, Long> {

    // =====================================================
    // BUSCAR NOTIFICACIÓN DE UNA PUBLICACIÓN ESPECÍFICA
    //
    // Sirve para evitar duplicados.
    // Si el resultado se corrige y vuelve a publicarse,
    // tendrá otra fecha de publicación y podrá generar
    // una nueva notificación.
    // =====================================================

    Optional<NotificacionLaboratorio>
    findByResultadoLaboratorioIdResultadoLaboratorioAndFechaHoraPublicacionResultado(
            Long idResultadoLaboratorio,
            OffsetDateTime fechaHoraPublicacionResultado
    );


    // =====================================================
    // LISTAR NOTIFICACIONES DEL MÉDICO
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medico",
                    "ordenLaboratorio",
                    "resultadoLaboratorio",
                    "resultadoLaboratorio.detalleOrdenLaboratorio"
            }
    )
    @Query("""
            SELECT notificacion
            FROM NotificacionLaboratorio notificacion

            JOIN notificacion.ordenLaboratorio orden
            JOIN orden.cita cita
            JOIN cita.sucursal sucursal

            WHERE notificacion.medico.idUsuario = :idMedico

              AND sucursal.idSucursal = :idSucursal

            ORDER BY notificacion.fechaHoraCreacion DESC
            """)
    List<NotificacionLaboratorio> listarRecientes(
            @Param("idMedico")
            Long idMedico,

            @Param("idSucursal")
            Long idSucursal,

            Pageable pageable
    );


    // =====================================================
    // CONTAR NO LEÍDAS
    // =====================================================

    @Query("""
            SELECT COUNT(notificacion)
            FROM NotificacionLaboratorio notificacion

            JOIN notificacion.ordenLaboratorio orden
            JOIN orden.cita cita
            JOIN cita.sucursal sucursal

            WHERE notificacion.medico.idUsuario = :idMedico

              AND sucursal.idSucursal = :idSucursal

              AND notificacion.leida = false
            """)
    long contarNoLeidas(
            @Param("idMedico")
            Long idMedico,

            @Param("idSucursal")
            Long idSucursal
    );


    // =====================================================
    // BUSCAR NOTIFICACIÓN SEGURA
    //
    // Verifica:
    // - notificación;
    // - médico;
    // - sucursal.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "medico",
                    "ordenLaboratorio",
                    "resultadoLaboratorio",
                    "resultadoLaboratorio.detalleOrdenLaboratorio"
            }
    )
    @Query("""
            SELECT notificacion
            FROM NotificacionLaboratorio notificacion

            JOIN notificacion.ordenLaboratorio orden
            JOIN orden.cita cita
            JOIN cita.sucursal sucursal

            WHERE notificacion.idNotificacionLaboratorio =
                  :idNotificacion

              AND notificacion.medico.idUsuario =
                  :idMedico

              AND sucursal.idSucursal =
                  :idSucursal
            """)
    Optional<NotificacionLaboratorio> buscarSegura(
            @Param("idNotificacion")
            Long idNotificacion,

            @Param("idMedico")
            Long idMedico,

            @Param("idSucursal")
            Long idSucursal
    );
}