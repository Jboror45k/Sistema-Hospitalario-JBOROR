package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.RecordatorioCitaSeguimiento;
import com.hospital.sistemahospitalario.model.RecordatorioCitaSeguimiento.EstadoRecordatorio;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface RecordatorioCitaSeguimientoRepository
        extends JpaRepository<RecordatorioCitaSeguimiento, Long> {


    // =====================================================
    // BUSCAR POR CITA
    //
    // Sirve para evitar duplicados.
    // Una cita de seguimiento solo debe tener
    // un recordatorio persistente.
    // =====================================================

    Optional<RecordatorioCitaSeguimiento>
    findByCitaIdCita(
            Long idCita
    );


    // =====================================================
    // VERIFICAR EXISTENCIA POR CITA
    // =====================================================

    boolean existsByCitaIdCita(
            Long idCita
    );


    // =====================================================
    // LISTAR RECORDATORIOS LISTOS PARA PROCESAR
    //
    // Se consideran:
    // - PENDIENTE
    // - FALLIDO
    //
    // y cuya fecha programada ya llegó.
    //
    // Se utiliza Pageable para procesar por lotes
    // y evitar cargar demasiados registros.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.medico",
                    "cita.sucursal",
                    "cita.especialidad",
                    "cita.disponibilidad",
                    "cita.consultaOrigen"
            }
    )
    @Query("""
            SELECT recordatorio
            FROM RecordatorioCitaSeguimiento recordatorio

            WHERE recordatorio.estado IN (
                :estadoPendiente,
                :estadoFallido
            )

              AND recordatorio.fechaHoraProgramada <= :fechaActual

            ORDER BY recordatorio.fechaHoraProgramada ASC,
                     recordatorio.idRecordatorio ASC
            """)
    List<RecordatorioCitaSeguimiento>
    listarListosParaProcesar(
            @Param("estadoPendiente")
            EstadoRecordatorio estadoPendiente,

            @Param("estadoFallido")
            EstadoRecordatorio estadoFallido,

            @Param("fechaActual")
            OffsetDateTime fechaActual,

            Pageable pageable
    );


    // =====================================================
    // BUSCAR RECORDATORIO CON DATOS DE LA CITA
    //
    // Útil cuando necesitamos procesar un registro
    // individual y asegurar que las relaciones LAZY
    // estén disponibles.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.medico",
                    "cita.sucursal",
                    "cita.especialidad",
                    "cita.disponibilidad",
                    "cita.consultaOrigen"
            }
    )
    @Query("""
            SELECT recordatorio
            FROM RecordatorioCitaSeguimiento recordatorio

            WHERE recordatorio.idRecordatorio =
                  :idRecordatorio
            """)
    Optional<RecordatorioCitaSeguimiento>
    buscarConCita(
            @Param("idRecordatorio")
            Long idRecordatorio
    );


    // =====================================================
    // LISTAR POR ESTADO
    //
    // Puede servir después para administración,
    // revisión de fallos o auditoría.
    // =====================================================

    List<RecordatorioCitaSeguimiento>
    findByEstadoOrderByFechaHoraProgramadaAsc(
            EstadoRecordatorio estado
    );
}