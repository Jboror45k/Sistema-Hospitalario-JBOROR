package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.SignoVital;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.SignoVitalRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * =========================================================
 * SERVICE: SignoVitalService
 * =========================================================
 *
 * CU-07: Toma de Signos Vitales.
 *
 * Responsabilidades:
 *
 * - Buscar signos vitales por cita.
 * - Verificar si una cita ya tiene signos registrados.
 * - Validar la cita.
 * - Validar al enfermero.
 * - Validar la sucursal del enfermero.
 * - Evitar acceso entre sucursales.
 * - Evitar registros duplicados.
 * - Calcular alertas clínicas.
 * - Guardar los signos vitales.
 * - Finalizar la toma de signos.
 * - Cambiar la cita a ESPERA_CONSULTA.
 *
 * =========================================================
 */
@Service
public class SignoVitalService {

    // =====================================================
    // REPOSITORIES
    // =====================================================

    private final SignoVitalRepository signoVitalRepository;

    private final CitaRepository citaRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public SignoVitalService(
            SignoVitalRepository signoVitalRepository,
            CitaRepository citaRepository
    ) {

        this.signoVitalRepository =
                signoVitalRepository;

        this.citaRepository =
                citaRepository;
    }

    // =====================================================
    // BUSCAR SIGNOS POR CITA
    // =====================================================

    @Transactional(readOnly = true)
    public SignoVital buscarPorCita(
            Long idCita
    ) {

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de la cita es obligatorio."
            );
        }

        return signoVitalRepository
                .findByCitaIdCita(
                        idCita
                )
                .orElseThrow(
                        () -> new IllegalStateException(
                                "No se encontraron signos vitales "
                                        + "para la cita indicada."
                        )
                );
    }

    // =====================================================
    // VERIFICAR SI YA EXISTEN SIGNOS
    // =====================================================

    @Transactional(readOnly = true)
    public boolean existenSignosVitales(
            Long idCita
    ) {

        if (idCita == null
                || idCita <= 0) {

            return false;
        }

        return signoVitalRepository
                .existsByCitaIdCita(
                        idCita
                );
    }

    // =====================================================
    // REGISTRAR SIGNOS VITALES
    // CU-07
    // =====================================================

    @Transactional
    public SignoVital registrarSignosVitales(
            Long idCita,
            Usuario enfermero,
            SignoVital signoVital
    ) {

        // =================================================
        // VALIDAR ID DE CITA
        // =================================================

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de la cita es obligatorio."
            );
        }

        // =================================================
        // VALIDAR ENFERMERO
        // =================================================

        if (enfermero == null
                || enfermero.getIdUsuario() == null
                || enfermero.getIdUsuario() <= 0) {

            throw new IllegalArgumentException(
                    "El enfermero es obligatorio."
            );
        }

        // =================================================
        // VALIDAR SUCURSAL DEL ENFERMERO
        // =================================================

        if (enfermero.getSucursal() == null
                || enfermero.getSucursal()
                .getIdSucursal() == null
                || enfermero.getSucursal()
                .getIdSucursal() <= 0) {

            throw new IllegalStateException(
                    "El enfermero no tiene una sucursal válida asignada."
            );
        }

        Long idSucursal =
                enfermero.getSucursal()
                        .getIdSucursal();

        // =================================================
        // VALIDAR OBJETO SIGNOS VITALES
        // =================================================

        if (signoVital == null) {

            throw new IllegalArgumentException(
                    "Los signos vitales son obligatorios."
            );
        }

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
                                                + "a la sucursal del enfermero."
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

        // =================================================
        // EVITAR DUPLICADOS
        // =================================================

        if (signoVitalRepository
                .existsByCitaIdCita(
                        idCita
                )) {

            throw new IllegalStateException(
                    "Los signos vitales de esta cita "
                            + "ya fueron registrados."
            );
        }

        // =================================================
        // ASIGNAR CITA
        // =================================================

        signoVital.setCita(
                cita
        );

        // =================================================
        // ASIGNAR ENFERMERO
        // =================================================

        signoVital.setEnfermero(
                enfermero
        );

        // =================================================
        // CALCULAR ALERTAS CLÍNICAS
        // =================================================

        signoVital.calcularAlertasClinicas();

        // =================================================
        // GUARDAR SIGNOS VITALES
        // =================================================

        SignoVital signosGuardados =
                signoVitalRepository
                        .save(
                                signoVital
                        );

        // =================================================
        // ACTUALIZAR PRIORIDAD SI ES EMERGENCIA
        // =================================================

        if (Boolean.TRUE.equals(
                signoVital.getEsEmergencia()
        )) {

            cita.setPrioridad(
                    Cita.PrioridadCita.EMERGENCIA
            );
        }

        // =================================================
        // FINALIZAR TOMA DE SIGNOS
        //
        // SIGNOS_VITALES -> ESPERA_CONSULTA
        // =================================================

        cita.finalizarTomaSignosVitales();

        // =================================================
        // GUARDAR NUEVO ESTADO DE LA CITA
        // =================================================

        citaRepository.save(
                cita
        );

        // =================================================
        // DEVOLVER SIGNOS GUARDADOS
        // =================================================

        return signosGuardados;
    }
}