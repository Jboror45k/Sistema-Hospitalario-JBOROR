package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.model.DisponibilidadMedico.EstadoDisponibilidad;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DisponibilidadMedicoRepository
        extends JpaRepository<DisponibilidadMedico, Long> {

    List<DisponibilidadMedico>
    findBySucursalIdSucursalAndEspecialidadIdEspecialidadAndEstadoOrderByFechaAscHoraInicioAsc(
            Long idSucursal,
            Long idEspecialidad,
            EstadoDisponibilidad estado
    );

    List<DisponibilidadMedico>
    findByMedicoIdUsuarioAndFechaAndEstadoOrderByHoraInicioAsc(
            Long idMedico,
            LocalDate fecha,
            EstadoDisponibilidad estado
    );

    List<DisponibilidadMedico>
    findByMedicoIdUsuarioAndSucursalIdSucursalAndEspecialidadIdEspecialidadAndFechaGreaterThanEqualAndEstadoOrderByFechaAscHoraInicioAsc(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fechaDesde,
            EstadoDisponibilidad estado
    );

    List<DisponibilidadMedico>
    findByMedicoIdUsuarioAndSucursalIdSucursalAndEspecialidadIdEspecialidadAndFechaAndEstadoOrderByHoraInicioAsc(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fecha,
            EstadoDisponibilidad estado
    );

    boolean existsByMedicoIdUsuarioAndFechaAndHoraInicioAndHoraFin(
            Long idMedico,
            LocalDate fecha,
            LocalTime horaInicio,
            LocalTime horaFin
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT d
            FROM DisponibilidadMedico d
            WHERE d.idDisponibilidad = :idDisponibilidad
            """)
    Optional<DisponibilidadMedico> buscarPorIdParaActualizar(
            @Param("idDisponibilidad") Long idDisponibilidad
    );

    List<DisponibilidadMedico>
    findByEstadoAndReservadoHastaLessThanEqual(
            EstadoDisponibilidad estado,
            LocalDateTime fechaHora
    );
}