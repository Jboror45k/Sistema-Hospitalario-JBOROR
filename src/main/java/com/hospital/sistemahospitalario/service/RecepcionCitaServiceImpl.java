package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.Cita.PrioridadCita;
import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE IMPLEMENTATION:
 * RecepcionCitaServiceImpl
 * =========================================================
 *
 * CU-05: Recepción y Verificación de Cita.
 *
 * Incluye:
 *
 * - Búsqueda de cita por sucursal.
 * - Búsqueda por DPI y sucursal.
 * - Verificación global del paciente.
 * - Registro de llegada.
 * - Clasificación de emergencia.
 * - Reasignación de médico.
 * - Seguridad entre sucursales.
 *
 * =========================================================
 */
@Service
public class RecepcionCitaServiceImpl
        implements RecepcionCitaService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String ROL_MEDICO =
            "Médico";

    private static final int MAX_NOTA_REASIGNACION =
            500;

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final CitaRepository citaRepository;

    private final UsuarioRepository usuarioRepository;

    private final DisponibilidadMedicoService
            disponibilidadMedicoService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public RecepcionCitaServiceImpl(
            CitaRepository citaRepository,
            UsuarioRepository usuarioRepository,
            DisponibilidadMedicoService disponibilidadMedicoService
    ) {

        this.citaRepository =
                citaRepository;

        this.usuarioRepository =
                usuarioRepository;

        this.disponibilidadMedicoService =
                disponibilidadMedicoService;
    }

    // =====================================================
    // BUSCAR POR NÚMERO DE CITA Y SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Cita> buscarPorNumeroCita(
            Long idCita,
            Long idSucursal
    ) {

        if (idCita == null
                || idCita <= 0) {

            return Optional.empty();
        }

        validarSucursal(
                idSucursal
        );

        return citaRepository
                .findByIdCitaAndSucursalIdSucursal(
                        idCita,
                        idSucursal
                );
    }

    // =====================================================
    // BUSCAR CITAS ACTIVAS POR DPI Y SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<Cita> buscarCitasActivasPorDpi(
            String dpi,
            Long idSucursal
    ) {

        if (!dpiValido(
                dpi
        )) {

            return List.of();
        }

        validarSucursal(
                idSucursal
        );

        List<EstadoCita> estadosActivos =
                List.of(
                        EstadoCita.PENDIENTE_PAGO,
                        EstadoCita.PAGADA,
                        EstadoCita.PACIENTE_PRESENTE
                );

        return citaRepository
                .findByPacienteDpiAndSucursalIdSucursalAndEstadoInOrderByFechaCreacionDesc(
                        dpi.trim(),
                        idSucursal,
                        estadosActivos
                );
    }

    // =====================================================
    // BUSCAR TODAS LAS CITAS POR DPI Y SUCURSAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<Cita> buscarTodasPorDpi(
            String dpi,
            Long idSucursal
    ) {

        if (!dpiValido(
                dpi
        )) {

            return List.of();
        }

        validarSucursal(
                idSucursal
        );

        return citaRepository
                .findByPacienteDpiAndSucursalIdSucursalOrderByFechaCreacionDesc(
                        dpi.trim(),
                        idSucursal
                );
    }

    // =====================================================
    // BUSCAR PACIENTE POR DPI
    // GLOBAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPacientePorDpi(
            String dpi
    ) {

        if (!dpiValido(
                dpi
        )) {

            return Optional.empty();
        }

        return usuarioRepository
                .findByDpi(
                        dpi.trim()
                );
    }

    // =====================================================
    // VERIFICAR EXISTENCIA DEL PACIENTE
    // GLOBAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public boolean existePacientePorDpi(
            String dpi
    ) {

        if (!dpiValido(
                dpi
        )) {

            return false;
        }

        return usuarioRepository
                .existsByDpi(
                        dpi.trim()
                );
    }

    // =====================================================
    // REGISTRAR LLEGADA
    // CU-05
    // =====================================================

    @Override
    @Transactional
    public Cita registrarLlegada(
            Long idCita,
            Long idSucursal
    ) {

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El número de cita es inválido."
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
                                () ->
                                        new IllegalArgumentException(
                                                "No se encontró una cita "
                                                        + "asociada a los parámetros "
                                                        + "ingresados dentro de "
                                                        + "su sucursal."
                                        )
                        );

        /*
         * La propia entidad protege:
         *
         * PAGADA
         *    ↓
         * PACIENTE_PRESENTE
         */

        cita.registrarLlegada();

        /*
         * saveAndFlush permite detectar inmediatamente
         * conflictos relacionados con @Version.
         */

        return citaRepository
                .saveAndFlush(
                        cita
                );
    }

    // =====================================================
    // FA01 / FA08
    // CLASIFICAR CITA COMO EMERGENCIA
    // =====================================================

    @Override
    @Transactional
    public Cita clasificarComoEmergencia(
            Long idCita,
            Long idSucursal
    ) {

        // =================================================
        // VALIDAR IDENTIFICADOR
        // =================================================

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El número de cita es inválido."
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
                                () ->
                                        new IllegalArgumentException(
                                                "La cita indicada no existe "
                                                        + "o no pertenece "
                                                        + "a su sucursal."
                                        )
                        );

        // =================================================
        // VALIDAR ESTADOS BLOQUEADOS
        // =================================================

        if (EstadoCita.CANCELADA.equals(
                cita.getEstado()
        )) {

            throw new IllegalStateException(
                    "Una cita cancelada no puede "
                            + "clasificarse como emergencia."
            );
        }

        if (EstadoCita.EXPIRADA.equals(
                cita.getEstado()
        )) {

            throw new IllegalStateException(
                    "Una cita expirada no puede "
                            + "clasificarse como emergencia."
            );
        }

        if (EstadoCita.ATENDIDA.equals(
                cita.getEstado()
        )) {

            throw new IllegalStateException(
                    "Una cita atendida no puede "
                            + "clasificarse como emergencia."
            );
        }

        // =================================================
        // OPERACIÓN IDEMPOTENTE
        // =================================================

        if (PrioridadCita.EMERGENCIA.equals(
                cita.getPrioridad()
        )) {

            return cita;
        }

        // =================================================
        // CLASIFICAR
        // =================================================

        cita.setPrioridad(
                PrioridadCita.EMERGENCIA
        );

        // =================================================
        // GUARDAR
        // =================================================

        return citaRepository
                .saveAndFlush(
                        cita
                );
    }

    // =====================================================
    // FA07
    // BUSCAR MÉDICOS DISPONIBLES PARA REASIGNACIÓN
    // =====================================================

    @Override
    @Transactional
    public List<Usuario>
    buscarMedicosDisponiblesParaReasignacion(
            Long idCita,
            Long idSucursal
    ) {

        // =================================================
        // BUSCAR CITA DE LA SUCURSAL
        // =================================================

        Cita cita =
                obtenerCitaParaReasignacion(
                        idCita,
                        idSucursal
                );

        validarDatosBaseReasignacion(
                cita
        );

        Long idEspecialidad =
                cita.getEspecialidad()
                        .getIdEspecialidad();

        Long idMedicoActual =
                cita.getMedico()
                        .getIdUsuario();

        DisponibilidadMedico horarioActual =
                cita.getDisponibilidad();

        // =================================================
        // MÉDICOS DE LA MISMA SUCURSAL Y ESPECIALIDAD
        // =================================================

        List<Usuario> candidatos =
                usuarioRepository
                        .buscarMedicosPorSucursalYEspecialidad(
                                idSucursal,
                                idEspecialidad,
                                ROL_MEDICO
                        );

        // =================================================
// GENERAR HORARIOS FALTANTES PARA REASIGNACIÓN
// =================================================

        for (Usuario medico : candidatos) {

            if (medico.getIdUsuario() == null
                    || medico.getIdUsuario().equals(idMedicoActual)) {
                continue;
            }

            disponibilidadMedicoService.generarHorariosParaFecha(
                    medico.getIdUsuario(),
                    idSucursal,
                    idEspecialidad,
                    horarioActual.getFecha()
            );
        }

        // =================================================
        // FILTRAR POR MISMO HORARIO
        // =================================================

        return candidatos
                .stream()

                // Médico diferente al actual.
                .filter(
                        medico ->
                                medico.getIdUsuario() != null
                                        &&
                                        !medico.getIdUsuario()
                                                .equals(
                                                        idMedicoActual
                                                )
                )

                // Debe tener exactamente el mismo horario.
                .filter(
                        medico ->
                                tieneMismoHorarioDisponible(
                                        medico,
                                        cita,
                                        horarioActual
                                )
                )

                .toList();
    }

    // =====================================================
    // FA07
    // REASIGNAR MÉDICO
    // =====================================================

    @Override
    @Transactional
    public Cita reasignarMedico(
            Long idCita,
            Long idNuevoMedico,
            String notaReasignacion,
            Long idSucursal
    ) {

        // =================================================
        // VALIDAR PARÁMETROS
        // =================================================

        if (idNuevoMedico == null
                || idNuevoMedico <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un médico válido."
            );
        }

        validarSucursal(
                idSucursal
        );

        validarNotaReasignacion(
                notaReasignacion
        );

        // =================================================
        // BUSCAR Y VALIDAR CITA DENTRO DE SUCURSAL
        // =================================================

        Cita cita =
                obtenerCitaParaReasignacion(
                        idCita,
                        idSucursal
                );

        validarDatosBaseReasignacion(
                cita
        );

        Long idMedicoActual =
                cita.getMedico()
                        .getIdUsuario();

        if (idNuevoMedico.equals(
                idMedicoActual
        )) {

            throw new IllegalStateException(
                    "El nuevo médico debe ser diferente "
                            + "al médico actualmente asignado."
            );
        }

        // =================================================
        // VALIDAR MÉDICO CONTRA BACKEND
        //
        // Nunca se confía únicamente en el ID
        // enviado desde el navegador.
        // =================================================

        List<Usuario> medicosPermitidos =
                usuarioRepository
                        .buscarMedicosPorSucursalYEspecialidad(
                                idSucursal,

                                cita.getEspecialidad()
                                        .getIdEspecialidad(),

                                ROL_MEDICO
                        );

        Usuario nuevoMedico =
                medicosPermitidos
                        .stream()

                        .filter(
                                medico ->
                                        idNuevoMedico.equals(
                                                medico.getIdUsuario()
                                        )
                        )

                        .findFirst()

                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El médico seleccionado "
                                                        + "no pertenece a la "
                                                        + "sucursal o especialidad "
                                                        + "de la cita, está inactivo "
                                                        + "o no posee el rol Médico."
                                        )
                        );

        // =================================================
// ASEGURAR HORARIOS DEL MÉDICO SELECCIONADO
// =================================================

        disponibilidadMedicoService.generarHorariosParaFecha(
                nuevoMedico.getIdUsuario(),
                idSucursal,
                cita.getEspecialidad().getIdEspecialidad(),
                cita.getDisponibilidad().getFecha()
        );

        // =================================================
        // BUSCAR DISPONIBILIDAD DEL NUEVO MÉDICO
        // =================================================

        DisponibilidadMedico disponibilidadActual =
                cita.getDisponibilidad();

        DisponibilidadMedico nuevaDisponibilidad =
                buscarMismaDisponibilidad(
                        nuevoMedico,
                        cita,
                        disponibilidadActual
                )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El médico seleccionado "
                                                        + "no tiene disponible "
                                                        + "el horario de esta cita."
                                        )
                        );

        // =================================================
        // CAMBIAR DISPONIBILIDADES
        //
        // - libera anterior;
        // - ocupa nueva;
        // - todo dentro de la transacción.
        // =================================================

        DisponibilidadMedico nuevaOcupada =
                disponibilidadMedicoService
                        .cambiarDisponibilidadPorReasignacion(
                                disponibilidadActual
                                        .getIdDisponibilidad(),

                                nuevaDisponibilidad
                                        .getIdDisponibilidad()
                        );

        // =================================================
        // ACTUALIZAR CITA
        // =================================================

        cita.reasignarMedico(
                nuevoMedico,
                nuevaOcupada,
                notaReasignacion
        );

        // =================================================
        // GUARDAR
        //
        // @Version protege frente a concurrencia.
        // =================================================

        return citaRepository
                .saveAndFlush(
                        cita
                );
    }

    // =====================================================
    // OBTENER CITA PARA REASIGNACIÓN
    // =====================================================

    private Cita obtenerCitaParaReasignacion(
            Long idCita,
            Long idSucursal
    ) {

        if (idCita == null
                || idCita <= 0) {

            throw new IllegalArgumentException(
                    "El número de cita es inválido."
            );
        }

        validarSucursal(
                idSucursal
        );

        Cita cita =
                citaRepository
                        .findByIdCitaAndSucursalIdSucursal(
                                idCita,
                                idSucursal
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalArgumentException(
                                                "La cita indicada no existe "
                                                        + "o no pertenece "
                                                        + "a su sucursal."
                                        )
                        );

        /*
         * En el documento se utiliza el concepto:
         *
         * Confirmada = PAGADA
         */

        boolean estadoPermitido =
                EstadoCita.PAGADA.equals(
                        cita.getEstado()
                )
                        ||
                        EstadoCita.PACIENTE_PRESENTE.equals(
                                cita.getEstado()
                        );

        if (!estadoPermitido) {

            throw new IllegalStateException(
                    "Solo una cita pagada o con el "
                            + "paciente presente puede "
                            + "reasignar médico."
            );
        }

        return cita;
    }

    // =====================================================
    // VALIDAR INFORMACIÓN BASE DE REASIGNACIÓN
    // =====================================================

    private void validarDatosBaseReasignacion(
            Cita cita
    ) {

        if (cita == null) {

            throw new IllegalArgumentException(
                    "La cita es obligatoria."
            );
        }

        if (cita.getMedico() == null
                || cita.getMedico()
                .getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La cita no tiene un médico "
                            + "asignado correctamente."
            );
        }

        if (cita.getSucursal() == null
                || cita.getSucursal()
                .getIdSucursal() == null) {

            throw new IllegalStateException(
                    "La cita no tiene una sucursal válida."
            );
        }

        if (cita.getEspecialidad() == null
                || cita.getEspecialidad()
                .getIdEspecialidad() == null) {

            throw new IllegalStateException(
                    "La cita no tiene una especialidad válida."
            );
        }

        if (cita.getDisponibilidad() == null
                || cita.getDisponibilidad()
                .getIdDisponibilidad() == null
                || cita.getDisponibilidad()
                .getFecha() == null
                || cita.getDisponibilidad()
                .getHoraInicio() == null
                || cita.getDisponibilidad()
                .getHoraFin() == null) {

            throw new IllegalStateException(
                    "La cita no tiene un horario válido."
            );
        }
    }

    // =====================================================
    // VERIFICAR MISMO HORARIO
    // =====================================================

    private boolean tieneMismoHorarioDisponible(
            Usuario medico,
            Cita cita,
            DisponibilidadMedico horarioActual
    ) {

        if (medico == null
                || medico.getIdUsuario() == null) {

            return false;
        }

        return buscarMismaDisponibilidad(
                medico,
                cita,
                horarioActual
        ).isPresent();
    }

    // =====================================================
    // BUSCAR DISPONIBILIDAD EQUIVALENTE
    // =====================================================

    private Optional<DisponibilidadMedico>
    buscarMismaDisponibilidad(
            Usuario medico,
            Cita cita,
            DisponibilidadMedico horarioActual
    ) {

        if (medico == null
                || medico.getIdUsuario() == null
                || cita == null
                || cita.getSucursal() == null
                || cita.getEspecialidad() == null
                || horarioActual == null
                || horarioActual.getFecha() == null
                || horarioActual.getHoraInicio() == null
                || horarioActual.getHoraFin() == null) {

            return Optional.empty();
        }

        return disponibilidadMedicoService
                .listarHorariosDisponibles(
                        medico.getIdUsuario(),

                        cita.getSucursal()
                                .getIdSucursal(),

                        cita.getEspecialidad()
                                .getIdEspecialidad(),

                        horarioActual.getFecha()
                )

                .stream()

                // Mismo inicio.
                .filter(
                        disponibilidad ->
                                horarioActual
                                        .getHoraInicio()
                                        .equals(
                                                disponibilidad
                                                        .getHoraInicio()
                                        )
                )

                // Mismo fin.
                .filter(
                        disponibilidad ->
                                horarioActual
                                        .getHoraFin()
                                        .equals(
                                                disponibilidad
                                                        .getHoraFin()
                                        )
                )

                .findFirst();
    }

    // =====================================================
    // VALIDAR NOTA DE REASIGNACIÓN
    // =====================================================

    private void validarNotaReasignacion(
            String notaReasignacion
    ) {

        // La nota es opcional.
        if (notaReasignacion == null
                || notaReasignacion.isBlank()) {

            return;
        }

        String notaLimpia =
                notaReasignacion.trim();

        if (notaLimpia.length()
                > MAX_NOTA_REASIGNACION) {

            throw new IllegalArgumentException(
                    "La nota de reasignación no puede "
                            + "superar los "
                            + MAX_NOTA_REASIGNACION
                            + " caracteres."
            );
        }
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
                    "La sucursal del recepcionista "
                            + "es obligatoria."
            );
        }
    }

    // =====================================================
    // VALIDACIÓN INTERNA DE DPI
    // =====================================================

    private boolean dpiValido(
            String dpi
    ) {

        if (dpi == null) {

            return false;
        }

        String dpiLimpio =
                dpi.trim();

        return dpiLimpio.matches(
                "^[0-9]{13}$"
        );
    }
}