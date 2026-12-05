package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.SignoVital;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SignoVitalRepository
        extends JpaRepository<SignoVital, Long> {

    Optional<SignoVital> findByCita(
            Cita cita
    );

    Optional<SignoVital> findByCitaIdCita(
            Long idCita
    );

    boolean existsByCita(
            Cita cita
    );

    boolean existsByCitaIdCita(
            Long idCita
    );
}