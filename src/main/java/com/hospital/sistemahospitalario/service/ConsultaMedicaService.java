package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.ConsultaMedica;
import com.hospital.sistemahospitalario.model.ConsultaMedicaVersion;
import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.CitaRepository;
import com.hospital.sistemahospitalario.repository.ConsultaMedicaRepository;
import com.hospital.sistemahospitalario.repository.ConsultaMedicaVersionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Consulta Médica
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * Responsabilidades:
 *
 * - Validar la cita del médico autenticado.
 * - Validar que existan signos vitales.
 * - Evitar consultas duplicadas.
 * - Crear/preparar una consulta EN_CURSO.
 * - Guardar información clínica.
 * - Validar código CIE-10 contra catálogo.
 * - Mantener versionamiento clínico RNF-026.
 * - Firmar digitalmente la consulta finalizada RNF-031.
 * - Finalizar la consulta.
 * - Cambiar la cita a:
 *
 *   EVALUADA_PENDIENTE_CIERRE
 *
 * - Registrar auditoría.
 *
 * IMPORTANTE:
 *
 * Los datos relacionados con:
 *
 * - cita
 * - médico
 * - estado
 *
 * NO se toman directamente del formulario.
 *
 * Se recuperan y validan nuevamente contra la BD.
 *
 * =========================================================
 */
@Service
public class ConsultaMedicaService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String MODULO_AUDITORIA =
            "CONSULTA_MEDICA";

    private static final String ACCION_GUARDADO =
            "GUARDADO";

    private static final String ACCION_FINALIZACION =
            "FINALIZACION";

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final MedicoService medicoService;

    private final SignoVitalService signoVitalService;

    private final ConsultaMedicaRepository
            consultaMedicaRepository;

    private final ConsultaMedicaVersionRepository
            consultaMedicaVersionRepository;

    private final CitaRepository citaRepository;

    private final AuditoriaService auditoriaService;

    private final CatalogoCie10Service
            catalogoCie10Service;

    private final FirmaDigitalMedicaService
            firmaDigitalMedicaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ConsultaMedicaService(
            MedicoService medicoService,
            SignoVitalService signoVitalService,
            ConsultaMedicaRepository consultaMedicaRepository,
            ConsultaMedicaVersionRepository consultaMedicaVersionRepository,
            CitaRepository citaRepository,
            AuditoriaService auditoriaService,
            CatalogoCie10Service catalogoCie10Service,
            FirmaDigitalMedicaService firmaDigitalMedicaService
    ) {

        this.medicoService =
                medicoService;

        this.signoVitalService =
                signoVitalService;

        this.consultaMedicaRepository =
                consultaMedicaRepository;

        this.consultaMedicaVersionRepository =
                consultaMedicaVersionRepository;

        this.citaRepository =
                citaRepository;

        this.auditoriaService =
                auditoriaService;

        this.catalogoCie10Service =
                catalogoCie10Service;

        this.firmaDigitalMedicaService =
                firmaDigitalMedicaService;
    }

    // =====================================================
    // PREPARAR CONSULTA PARA FORMULARIO
    //
    // NO guarda una consulta vacía.
    //
    // Si ya existe:
    //     devuelve la existente.
    //
    // Si no existe:
    //     crea un objeto temporal EN_CURSO.
    // =====================================================

    @Transactional(readOnly = true)
    public ConsultaMedica prepararConsultaParaFormulario(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion
    ) {

        Cita cita =
                obtenerCitaValidaParaConsulta(
                        idCita,
                        idMedico,
                        idSucursalSesion
                );

        Optional<ConsultaMedica> existente =
                consultaMedicaRepository
                        .findByCitaIdCita(
                                idCita
                        );

        // =================================================
        // YA EXISTE
        // =================================================

        if (existente.isPresent()) {

            ConsultaMedica consulta =
                    existente.get();

            validarConsultaPerteneceAlMedico(
                    consulta,
                    cita
            );

            if (consulta.estaFinalizada()) {

                throw new IllegalStateException(
                        "La consulta médica ya se encuentra finalizada."
                );
            }

            return consulta;
        }

        // =================================================
        // NUEVA CONSULTA
        //
        // No se guarda todavía porque los campos clínicos
        // obligatorios aún se encuentran vacíos.
        // =================================================

        ConsultaMedica consulta =
                new ConsultaMedica();

        consulta.setCita(
                cita
        );

        consulta.setMedico(
                cita.getMedico()
        );

        consulta.setEstadoConsulta(
                ConsultaMedica.EstadoConsulta.EN_CURSO
        );

        return consulta;
    }

    // =====================================================
    // GUARDAR CONSULTA EN CURSO
    // =====================================================

    @Transactional
    public ConsultaMedica guardarEnCurso(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion,
            ConsultaMedica formulario
    ) {

        // =================================================
        // VALIDAR FORMULARIO
        // =================================================

        if (formulario == null) {

            throw new IllegalArgumentException(
                    "Los datos de la consulta médica "
                            + "son obligatorios."
            );
        }

        // =================================================
        // VALIDAR CITA / MÉDICO / SUCURSAL / SIGNOS
        // =================================================

        Cita cita =
                obtenerCitaValidaParaConsulta(
                        idCita,
                        idMedico,
                        idSucursalSesion
                );

        // =================================================
        // BUSCAR O CREAR CONSULTA
        // =================================================

        ConsultaMedica consulta =
                consultaMedicaRepository
                        .findByCitaIdCita(
                                idCita
                        )
                        .orElseGet(
                                ConsultaMedica::new
                        );

        // =================================================
        // SI YA EXISTÍA, VALIDAR PROPIETARIO
        // =================================================

        if (consulta.getIdConsultaMedica() != null) {

            validarConsultaPerteneceAlMedico(
                    consulta,
                    cita
            );

            if (consulta.estaFinalizada()) {

                throw new IllegalStateException(
                        "La consulta médica ya se encuentra finalizada "
                                + "y no puede modificarse."
                );
            }
        }

        // =================================================
        // RELACIONES SEGURAS
        //
        // Nunca confiamos en cita/medico recibidos
        // desde el formulario HTML.
        // =================================================

        consulta.setCita(
                cita
        );

        consulta.setMedico(
                cita.getMedico()
        );

        // =================================================
        // COPIAR ÚNICAMENTE DATOS CLÍNICOS PERMITIDOS
        // =================================================

        copiarDatosClinicos(
                formulario,
                consulta
        );

        // =================================================
        // CIE-10
        //
        // Es opcional.
        //
        // Si viene informado:
        // - Se normaliza.
        // - Debe existir.
        // - Debe estar activo.
        //
        // Impide códigos inventados desde DevTools.
        // =================================================

        validarYNormalizarCodigoCie10(
                consulta
        );

        // =================================================
        // ESTADO CONTROLADO POR BACKEND
        // =================================================

        consulta.setEstadoConsulta(
                ConsultaMedica.EstadoConsulta.EN_CURSO
        );

        // =================================================
        // VALIDACIONES
        // =================================================

        validarLongitudes(
                consulta
        );

        consulta.validarDatosObligatorios();

        // =================================================
        // GUARDAR
        // =================================================

        ConsultaMedica guardada =
                consultaMedicaRepository
                        .saveAndFlush(
                                consulta
                        );

        // =================================================
        // RNF-026
        // NUEVA VERSIÓN DEL HISTORIAL CLÍNICO
        // =================================================

        registrarVersionClinica(
                guardada,
                cita.getMedico(),
                ACCION_GUARDADO
        );

        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                cita.getMedico(),
                "CONSULTA_GUARDADA",
                guardada,
                "Se guardó información clínica de la cita #"
                        + cita.getIdCita()
                        + " como consulta en curso."
        );

        return guardada;
    }

    // =====================================================
    // FINALIZAR CONSULTA
    //
    // CONSULTA_MEDICA
    //      ↓
    // EVALUADA_PENDIENTE_CIERRE
    // =====================================================

    @Transactional
    public ConsultaMedica finalizarConsulta(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion,
            ConsultaMedica formulario
    ) {

        // =================================================
        // VALIDAR FORMULARIO
        // =================================================

        if (formulario == null) {

            throw new IllegalArgumentException(
                    "Los datos de la consulta médica "
                            + "son obligatorios."
            );
        }

        // =================================================
        // VALIDAR CITA
        // =================================================

        Cita cita =
                obtenerCitaValidaParaConsulta(
                        idCita,
                        idMedico,
                        idSucursalSesion
                );

        // =================================================
        // BUSCAR CONSULTA EXISTENTE
        //
        // Puede finalizar directamente desde el primer
        // envío del formulario. Si todavía no existe,
        // se crea aquí.
        // =================================================

        ConsultaMedica consulta =
                consultaMedicaRepository
                        .findByCitaIdCita(
                                idCita
                        )
                        .orElseGet(
                                ConsultaMedica::new
                        );

        if (consulta.getIdConsultaMedica() != null) {

            validarConsultaPerteneceAlMedico(
                    consulta,
                    cita
            );

            if (consulta.estaFinalizada()) {

                throw new IllegalStateException(
                        "La consulta médica ya se encuentra finalizada."
                );
            }
        }

        // =================================================
        // RELACIONES CONTROLADAS POR BACKEND
        // =================================================

        consulta.setCita(
                cita
        );

        consulta.setMedico(
                cita.getMedico()
        );

        // =================================================
        // DATOS CLÍNICOS
        // =================================================

        copiarDatosClinicos(
                formulario,
                consulta
        );

        // =================================================
        // VALIDAR CIE-10
        //
        // Se valida nuevamente al finalizar.
        // No confiamos en la validación del navegador.
        // =================================================

        validarYNormalizarCodigoCie10(
                consulta
        );

        // =================================================
        // VALIDACIONES DE LONGITUD
        // =================================================

        validarLongitudes(
                consulta
        );

        // =================================================
        // FINALIZAR
        //
        // Aquí ConsultaMedica valida:
        //
        // - motivo
        // - hallazgos
        // - plan
        // - diagnóstico obligatorio
        // - diagnóstico mínimo 10 caracteres
        // =================================================

        consulta.finalizar();

        // =================================================
        // GUARDAR CONSULTA FINALIZADA
        // =================================================

        ConsultaMedica guardada =
                consultaMedicaRepository
                        .saveAndFlush(
                                consulta
                        );

        // =================================================
        // RNF-031
        // FIRMA DIGITAL DE LA CONSULTA MÉDICA
        //
        // Solo se firma cuando la consulta ya fue
        // finalizada y persistida.
        // =================================================

        String contenidoCanonico =
                construirContenidoCanonicoConsulta(
                        guardada
                );

        firmaDigitalMedicaService
                .firmarDocumento(
                        cita.getMedico(),

                        FirmaDocumentoClinico
                                .TipoDocumentoClinico
                                .CONSULTA_MEDICA,

                        guardada.getIdConsultaMedica(),

                        contenidoCanonico
                );

        // =================================================
        // RNF-026
        // GUARDAR SNAPSHOT FINAL
        // =================================================

        registrarVersionClinica(
                guardada,
                cita.getMedico(),
                ACCION_FINALIZACION
        );

        // =================================================
        // TRANSICIÓN DE CITA
        //
        // CONSULTA_MEDICA
        //      ↓
        // EVALUADA_PENDIENTE_CIERRE
        // =================================================

        cita.marcarEvaluadaPendienteCierre();

        citaRepository.saveAndFlush(
                cita
        );

        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                cita.getMedico(),
                "CONSULTA_FINALIZADA",
                guardada,
                "Se finalizó la consulta médica de la cita #"
                        + cita.getIdCita()
                        + ". La atención quedó pendiente de cierre."
        );

        return guardada;
    }

    // =====================================================
    // BUSCAR CONSULTA EXISTENTE
    // =====================================================

    @Transactional(readOnly = true)
    public Optional<ConsultaMedica> buscarPorCita(
            Long idCita
    ) {

        if (idCita == null
                || idCita <= 0) {

            return Optional.empty();
        }

        return consultaMedicaRepository
                .findByCitaIdCita(
                        idCita
                );
    }

    // =====================================================
    // VALIDAR CITA PARA CONSULTA
    // =====================================================

    private Cita obtenerCitaValidaParaConsulta(
            Long idCita,
            Long idMedico,
            Long idSucursalSesion
    ) {

        // =================================================
        // MEDICO SERVICE VALIDA:
        //
        // - médico existente
        // - médico activo
        // - rol Médico
        // - sucursal
        // - especialidad
        // - cita asignada al médico
        // - misma sucursal
        // =================================================

        Cita cita =
                medicoService
                        .buscarCitaDelMedico(
                                idCita,
                                idMedico,
                                idSucursalSesion
                        );

        // =================================================
        // ESTADO REQUERIDO
        // =================================================

        if (!cita.estaEnConsultaMedica()) {

            throw new IllegalStateException(
                    "La cita debe encontrarse en Consulta Médica "
                            + "para registrar información clínica."
            );
        }

        // =================================================
        // PRECONDICIÓN CU-08
        // SIGNOS VITALES
        // =================================================

        if (!signoVitalService
                .existenSignosVitales(
                        idCita
                )) {

            throw new IllegalStateException(
                    "La cita no tiene signos vitales registrados. "
                            + "No es posible realizar la consulta médica."
            );
        }

        // =================================================
        // VALIDAR RELACIONES ESENCIALES
        // =================================================

        if (cita.getPaciente() == null) {

            throw new IllegalStateException(
                    "La cita no tiene un paciente válido asociado."
            );
        }

        if (cita.getMedico() == null
                ||
                cita.getMedico()
                        .getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La cita no tiene un médico válido asignado."
            );
        }

        return cita;
    }

    // =====================================================
    // VALIDAR CONSULTA VS MÉDICO
    // =====================================================

    private void validarConsultaPerteneceAlMedico(
            ConsultaMedica consulta,
            Cita cita
    ) {

        if (consulta == null) {

            throw new IllegalArgumentException(
                    "La consulta médica es obligatoria."
            );
        }

        if (cita == null
                ||
                cita.getIdCita() == null) {

            throw new IllegalArgumentException(
                    "La cita es obligatoria."
            );
        }

        // =================================================
        // VALIDAR CITA
        // =================================================

        if (consulta.getCita() == null
                ||
                consulta.getCita()
                        .getIdCita() == null
                ||
                !consulta.getCita()
                        .getIdCita()
                        .equals(
                                cita.getIdCita()
                        )) {

            throw new IllegalStateException(
                    "La consulta médica no pertenece "
                            + "a la cita solicitada."
            );
        }

        // =================================================
        // VALIDAR MÉDICO
        // =================================================

        if (consulta.getMedico() == null
                ||
                consulta.getMedico()
                        .getIdUsuario() == null
                ||
                cita.getMedico() == null
                ||
                cita.getMedico()
                        .getIdUsuario() == null
                ||
                !consulta.getMedico()
                        .getIdUsuario()
                        .equals(
                                cita.getMedico()
                                        .getIdUsuario()
                        )) {

            throw new IllegalStateException(
                    "La consulta médica pertenece "
                            + "a otro médico."
            );
        }
    }

    // =====================================================
    // COPIAR DATOS CLÍNICOS
    //
    // Evita mass assignment.
    // =====================================================

    private void copiarDatosClinicos(
            ConsultaMedica origen,
            ConsultaMedica destino
    ) {

        destino.setMotivoVisita(
                origen.getMotivoVisita()
        );

        destino.setHallazgosClinicos(
                origen.getHallazgosClinicos()
        );

        destino.setCodigoCie10(
                origen.getCodigoCie10()
        );

        destino.setDiagnostico(
                origen.getDiagnostico()
        );

        destino.setPlanTratamiento(
                origen.getPlanTratamiento()
        );

        destino.setNotasAdicionales(
                origen.getNotasAdicionales()
        );
    }

    // =====================================================
    // CU-08
    // VALIDAR Y NORMALIZAR CIE-10
    //
    // REGLAS:
    //
    // - CIE-10 es opcional.
    // - Vacío -> se guarda NULL.
    // - Informado -> debe existir.
    // - Debe estar activo.
    // - Se normaliza a mayúsculas.
    // =====================================================

    private void validarYNormalizarCodigoCie10(
            ConsultaMedica consulta
    ) {

        if (consulta == null) {

            throw new IllegalArgumentException(
                    "La consulta médica es obligatoria."
            );
        }

        String codigoValidado =
                catalogoCie10Service
                        .validarCodigoOpcional(
                                consulta.getCodigoCie10()
                        );

        consulta.setCodigoCie10(
                codigoValidado
        );
    }

    // =====================================================
    // RNF-031
    // CONSTRUIR CONTENIDO CANÓNICO DE LA CONSULTA
    //
    // Mismos datos clínicos = mismo contenido = mismo hash.
    //
    // No se incluyen valores variables como la hora actual.
    // =====================================================

    private String construirContenidoCanonicoConsulta(
            ConsultaMedica consulta
    ) {

        if (consulta == null
                ||
                consulta.getIdConsultaMedica() == null
                ||
                consulta.getIdConsultaMedica() <= 0) {

            throw new IllegalArgumentException(
                    "La consulta debe estar guardada "
                            + "antes de generar su firma digital."
            );
        }

        if (consulta.getCita() == null
                ||
                consulta.getCita()
                        .getIdCita() == null
                ||
                consulta.getCita()
                        .getIdCita() <= 0) {

            throw new IllegalStateException(
                    "La consulta médica no tiene "
                            + "una cita válida asociada."
            );
        }

        if (consulta.getMedico() == null
                ||
                consulta.getMedico()
                        .getIdUsuario() == null
                ||
                consulta.getMedico()
                        .getIdUsuario() <= 0) {

            throw new IllegalStateException(
                    "La consulta médica no tiene "
                            + "un médico válido asociado."
            );
        }

        if (consulta.getEstadoConsulta() == null) {

            throw new IllegalStateException(
                    "La consulta médica no tiene "
                            + "un estado válido."
            );
        }

        return String.join(
                "\n",

                "TIPO=CONSULTA_MEDICA",

                "ID_CONSULTA="
                        + consulta.getIdConsultaMedica(),

                "ID_CITA="
                        + consulta.getCita()
                        .getIdCita(),

                "ID_MEDICO="
                        + consulta.getMedico()
                        .getIdUsuario(),

                "ESTADO="
                        + consulta.getEstadoConsulta()
                        .name(),

                "MOTIVO="
                        + valorCanonico(
                        consulta.getMotivoVisita()
                ),

                "HALLAZGOS="
                        + valorCanonico(
                        consulta.getHallazgosClinicos()
                ),

                "CIE10="
                        + valorCanonico(
                        consulta.getCodigoCie10()
                ),

                "DIAGNOSTICO="
                        + valorCanonico(
                        consulta.getDiagnostico()
                ),

                "PLAN_TRATAMIENTO="
                        + valorCanonico(
                        consulta.getPlanTratamiento()
                ),

                "NOTAS="
                        + valorCanonico(
                        consulta.getNotasAdicionales()
                )
        );
    }

    // =====================================================
    // RNF-031
    // NORMALIZAR TEXTO PARA FIRMA
    // =====================================================

    private String valorCanonico(
            String valor
    ) {

        if (valor == null) {

            return "";
        }

        return valor
                .replace(
                        "\r\n",
                        "\n"
                )
                .replace(
                        '\r',
                        '\n'
                )
                .trim();
    }

    // =====================================================
    // VALIDAR LONGITUDES
    //
    // La validación se repite en Service para que las
    // reglas no dependan solamente del formulario HTML.
    // =====================================================

    private void validarLongitudes(
            ConsultaMedica consulta
    ) {

        validarLongitudMaxima(
                consulta.getMotivoVisita(),
                5000,
                "El motivo de visita no puede superar "
                        + "los 5000 caracteres."
        );

        validarLongitudMaxima(
                consulta.getHallazgosClinicos(),
                5000,
                "Los hallazgos clínicos no pueden superar "
                        + "los 5000 caracteres."
        );

        validarLongitudMaxima(
                consulta.getCodigoCie10(),
                20,
                "El código CIE-10 no puede superar "
                        + "los 20 caracteres."
        );

        validarLongitudMaxima(
                consulta.getDiagnostico(),
                5000,
                "El diagnóstico no puede superar "
                        + "los 5000 caracteres."
        );

        validarLongitudMaxima(
                consulta.getPlanTratamiento(),
                5000,
                "El plan de tratamiento no puede superar "
                        + "los 5000 caracteres."
        );

        validarLongitudMaxima(
                consulta.getNotasAdicionales(),
                5000,
                "Las notas adicionales no pueden superar "
                        + "los 5000 caracteres."
        );
    }

    // =====================================================
    // VALIDAR LONGITUD MÁXIMA
    // =====================================================

    private void validarLongitudMaxima(
            String valor,
            int maximo,
            String mensaje
    ) {

        if (valor != null
                &&
                valor.length() > maximo) {

            throw new IllegalArgumentException(
                    mensaje
            );
        }
    }

    // =====================================================
    // RNF-026
    // REGISTRAR VERSIÓN CLÍNICA
    // =====================================================

    private void registrarVersionClinica(
            ConsultaMedica consulta,
            Usuario medico,
            String accion
    ) {

        Long siguienteVersion =
                obtenerSiguienteNumeroVersion(
                        consulta.getIdConsultaMedica()
                );

        ConsultaMedicaVersion version =
                ConsultaMedicaVersion
                        .crearDesde(
                                consulta,
                                siguienteVersion,
                                medico,
                                accion
                        );

        consultaMedicaVersionRepository
                .saveAndFlush(
                        version
                );
    }

    // =====================================================
    // SIGUIENTE NÚMERO DE VERSIÓN
    // =====================================================

    private Long obtenerSiguienteNumeroVersion(
            Long idConsultaMedica
    ) {

        if (idConsultaMedica == null
                || idConsultaMedica <= 0) {

            throw new IllegalArgumentException(
                    "La consulta médica debe estar guardada "
                            + "antes de generar una versión."
            );
        }

        return consultaMedicaVersionRepository
                .findTopByConsultaMedicaIdConsultaMedicaOrderByNumeroVersionDesc(
                        idConsultaMedica
                )
                .map(
                        version -> {

                            Long numero =
                                    version.getNumeroVersion();

                            if (numero == null
                                    || numero < 1) {

                                return 1L;
                            }

                            return numero + 1L;
                        }
                )
                .orElse(
                        1L
                );
    }

    // =====================================================
    // AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario medico,
            String accion,
            ConsultaMedica consulta,
            String descripcion
    ) {

        if (medico == null) {

            throw new IllegalStateException(
                    "No fue posible identificar al médico "
                            + "responsable de la operación."
            );
        }

        auditoriaService.registrar(
                medico.getIdUsuario(),

                medico.getNombreUsuario(),

                medico.getRol() != null
                        ? medico.getRol()
                        .getNombreRol()
                        : "Médico",

                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getIdSucursal()
                        : null,

                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getNombreSucursal()
                        : "Sin sucursal",

                MODULO_AUDITORIA,

                accion,

                "CONSULTA_MEDICA",

                consulta != null
                        ? consulta.getIdConsultaMedica()
                        : null,

                descripcion
        );
    }
}
