package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.ResultadoLaboratorio;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface ResultadoLaboratorioNotificacionRepository
        extends Repository<ResultadoLaboratorio, Long> {

    // =====================================================
    // RESULTADOS PUBLICADOS SIN NOTIFICACIÓN
    // =====================================================

    @Query("""
            SELECT DISTINCT resultado
            FROM ResultadoLaboratorio resultado

            JOIN FETCH resultado.detalleOrdenLaboratorio detalle
            JOIN FETCH detalle.ordenLaboratorio orden
            JOIN FETCH orden.medico medico
            JOIN FETCH orden.cita cita
            JOIN FETCH cita.sucursal sucursal

            WHERE resultado.publicado = true

              AND resultado.fechaHoraPublicacion IS NOT NULL

              AND orden.ordenExterna = false

              AND NOT EXISTS (

                    SELECT notificacion.idNotificacionLaboratorio
                    FROM NotificacionLaboratorio notificacion

                    WHERE notificacion.resultadoLaboratorio = resultado

                      AND notificacion.fechaHoraPublicacionResultado =
                          resultado.fechaHoraPublicacion
              )

            ORDER BY resultado.fechaHoraPublicacion ASC
            """)
    List<ResultadoLaboratorio>
    listarPublicadosSinNotificacion();
}