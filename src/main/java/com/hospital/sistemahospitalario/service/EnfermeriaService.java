package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.repository.CitaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * =========================================================
 * SERVICE: Enfermeria
 * =========================================================
 *
 * CU-07: Toma de Signos Vitales.
 *
 * Controla la cola de pacientes que deben ser atendidos
 * por enfermería.
 *
 * SEGURIDAD POR SUCURSAL:
 *
 * - El enfermero únicamente visualiza pacientes
 *   pertenecientes a su sucursal.
 *
 * - No puede llamar pacientes de otra sucursal.
 *
 * - No puede abrir la toma de signos de una cita
 *   perteneciente a otra sucursal.
 *
 * =========================================================
 */
@Service
public class EnfermeriaService {

    private final CitaRepository citaRepository;

    public EnfermeriaService(
            CitaRepository citaRepository
    ) {

        this.citaRepository =
                citaRepository;
    }

    // =====================================================
    // VALIDAR SUCURSAL
    // =====================================================

    private void validarSucursal(
            Long idSucursal
    ) {

        if (idSucursal == null
                || idSucursal <= 0) {

            throw new IllegalArgumentException(
                    "La sucursal del usuario es obligatoria."
            );
        }
    }

    // =====================================================
    // PACIENTES PRESENTES DE LA SUCURSAL
    // =====================================================

    @Transactional(readOnly = true)
    public List<Cita> listarPacientesPresentes(
            Long idSucursal
    ) {

        validarSucursal(
                idSucursal
        );

        return citaRepository
                .findBySucursalIdSucursalAndEstadoOrderByFechaHoraLlegadaAsc(
                        idSucursal,
                        EstadoCita.PACIENTE_PRESENTE
                );
    }

    // =====================================================
    // PACIENTES EN TOMA DE SIGNOS DE LA SUCURSAL
    // =====================================================

    @Transactional(readOnly = true)
    public List<Cita> listarPacientesEnSignosVitales(
            Long idSucursal
    ) {

        validarSucursal(
                idSucursal
        );

        return citaRepository
                .findBySucursalIdSucursalAndEstadoOrderByFechaHoraLlegadaAsc(
                        idSucursal,
                        EstadoCita.SIGNOS_VITALES
                );
    }

    // =====================================================
    // BUSCAR CITA PARA TOMA DE SIGNOS
    // CU-07
    // =====================================================

    @Transactional(readOnly = true)
    public Cita buscarCitaParaSignosVitales(
            Long idCita,
            Long idSucursal
    ) {

        // =================================================
        // VALIDAR IDENTIFICADOR
        // =================================================

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de la cita es obligatorio."
            );
        }

        validarSucursal(
                idSucursal
        );

        // =================================================
        // BUSCAR CITA DENTRO DE LA SUCURSAL
        // =================================================

        Cita cita =
                citaRepository
                        .findByIdCitaAndSucursalIdSucursal(
                                idCita,
                                idSucursal
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La cita no existe o no pertenece "
                                                + "a su sucursal."
                                )
                        );

        // =================================================
        // VALIDAR ESTADO
        // =================================================

        if (!cita.estaEnSignosVitales()) {

            throw new IllegalStateException(
                    "La cita no se encuentra en proceso "
                            + "de toma de signos vitales."
            );
        }

        return cita;
    }

    // =====================================================
    // LLAMAR Y TOMAR SIGNOS
    // CU-07 PASO 1
    // =====================================================

    @Transactional
    public Cita llamarPaciente(
            Long idCita,
            Long idSucursal
    ) {

        // =================================================
        // VALIDAR IDENTIFICADOR
        // =================================================

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de la cita es obligatorio."
            );
        }

        validarSucursal(
                idSucursal
        );

        // =================================================
        // BUSCAR CITA DENTRO DE LA SUCURSAL
        // =================================================

        Cita cita =
                citaRepository
                        .findByIdCitaAndSucursalIdSucursal(
                                idCita,
                                idSucursal
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La cita no existe o no pertenece "
                                                + "a su sucursal."
                                )
                        );

        // =================================================
        // VALIDAR ESTADO
        // =================================================

        if (!cita.estaPacientePresente()) {

            throw new IllegalStateException(
                    "Solo se puede llamar a un paciente "
                            + "que se encuentre presente."
            );
        }

        // =================================================
        // TRANSICIÓN
        // PACIENTE_PRESENTE -> SIGNOS_VITALES
        // =================================================

        cita.iniciarTomaSignosVitales();

        // =================================================
        // GUARDAR
        // =================================================

        return citaRepository.save(
                cita
        );
    }
}