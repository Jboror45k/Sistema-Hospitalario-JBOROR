package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.ConsultaMedica;
import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.ExamenLaboratorio;
import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.ConsultaMedicaRepository;
import com.hospital.sistemahospitalario.repository.DetalleOrdenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.ExamenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.OrdenLaboratorioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * =========================================================
 * SERVICE: OrdenLaboratorioService
 * =========================================================
 *
 * CU-08 - FA01
 * CU-09 - FA01
 *
 * Responsable de generar órdenes de laboratorio
 * desde una consulta médica finalizada.
 *
 * Seguridad y reglas aplicadas:
 *
 * - Médico autenticado.
 * - Médico activo y válido.
 * - Misma sucursal.
 * - Cita asignada al médico.
 * - Cita en EVALUADA_PENDIENTE_CIERRE.
 * - Consulta médica FINALIZADA.
 * - Consulta perteneciente al mismo médico.
 * - Al menos un examen.
 * - Exámenes existentes y activos.
 * - Sin IDs duplicados.
 * - Observaciones máximo 5000 caracteres.
 * - Permite indicar si la orden es interna o externa.
 * - Firma digital del documento RNF-031.
 * - Auditoría de creación.
 *
 * =========================================================
 */
@Service
public class OrdenLaboratorioService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String MODULO_AUDITORIA =
            "CONSULTA_MEDICA";

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final MedicoService medicoService;

    private final ConsultaMedicaRepository
            consultaMedicaRepository;

    private final ExamenLaboratorioRepository
            examenLaboratorioRepository;

    private final OrdenLaboratorioRepository
            ordenLaboratorioRepository;

    private final DetalleOrdenLaboratorioRepository
            detalleOrdenLaboratorioRepository;

    private final AuditoriaService auditoriaService;

    private final FirmaDigitalMedicaService
            firmaDigitalMedicaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public OrdenLaboratorioService(
            MedicoService medicoService,
            ConsultaMedicaRepository consultaMedicaRepository,
            ExamenLaboratorioRepository examenLaboratorioRepository,
            OrdenLaboratorioRepository ordenLaboratorioRepository,
            DetalleOrdenLaboratorioRepository detalleOrdenLaboratorioRepository,
            AuditoriaService auditoriaService,
            FirmaDigitalMedicaService firmaDigitalMedicaService
    ) {

        this.medicoService =
                medicoService;

        this.consultaMedicaRepository =
                consultaMedicaRepository;

        this.examenLaboratorioRepository =
                examenLaboratorioRepository;

        this.ordenLaboratorioRepository =
                ordenLaboratorioRepository;

        this.detalleOrdenLaboratorioRepository =
                detalleOrdenLaboratorioRepository;

        this.auditoriaService =
                auditoriaService;

        this.firmaDigitalMedicaService =
                firmaDigitalMedicaService;
    }

    // =====================================================
    // LISTAR CATÁLOGO
    // =====================================================

    /**
     * Devuelve únicamente exámenes activos.
     */
    @Transactional(
            readOnly = true
    )
    public List<ExamenLaboratorio>
    listarExamenesActivos() {

        return examenLaboratorioRepository
                .findByActivoTrueOrderByNombreAsc();
    }

    // =====================================================
    // PREPARAR CITA PARA FORMULARIO
    // =====================================================

    /**
     * Valida que la cita pueda generar una orden.
     *
     * Se utilizará antes de mostrar el formulario HTML.
     */
    @Transactional(
            readOnly = true
    )
    public Cita prepararCitaParaOrden(
            Long idCita,
            Long idMedico,
            Long idSucursal
    ) {

        DatosOrden datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );

        return datos.cita();
    }

    // =====================================================
    // CREAR ORDEN
    // COMPATIBILIDAD CON CÓDIGO ANTERIOR
    //
    // Si todavía existe algún Controller que utiliza la
    // versión anterior, se considera orden INTERNA.
    // =====================================================

    @Transactional
    public OrdenLaboratorio crearOrden(
            Long idCita,
            Long idMedico,
            Long idSucursal,
            List<Long> idsExamenes,
            String observaciones
    ) {

        return crearOrden(
                idCita,
                idMedico,
                idSucursal,
                idsExamenes,
                observaciones,
                false
        );
    }

    // =====================================================
    // CU-08 / CU-09
    // CREAR ORDEN
    //
    // ordenExterna:
    //
    // false = examen realizado dentro del hospital.
    // true  = examen realizado en laboratorio externo.
    // =====================================================

    @Transactional
    public OrdenLaboratorio crearOrden(
            Long idCita,
            Long idMedico,
            Long idSucursal,
            List<Long> idsExamenes,
            String observaciones,
            boolean ordenExterna
    ) {

        // =================================================
        // VALIDAR CITA / MÉDICO / CONSULTA
        // =================================================

        DatosOrden datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );

        // =================================================
        // VALIDAR OBSERVACIONES
        // =================================================

        String observacionesLimpias =
                limpiarObservaciones(
                        observaciones
                );

        // =================================================
        // VALIDAR EXÁMENES
        // =================================================

        List<ExamenLaboratorio> examenes =
                obtenerExamenesValidos(
                        idsExamenes
                );

        // =================================================
        // CREAR CABECERA
        // =================================================

        OrdenLaboratorio orden =
                new OrdenLaboratorio();

        orden.setCita(
                datos.cita()
        );

        orden.setConsultaMedica(
                datos.consultaMedica()
        );

        orden.setMedico(
                datos.medico()
        );

        orden.setObservaciones(
                observacionesLimpias
        );

        // =================================================
        // CU-09 - FA01
        // TIPO DE ORDEN
        // =================================================

        orden.setOrdenExterna(
                ordenExterna
        );

        /*
         * Validación de dominio antes de persistir.
         */
        orden.validar();

        /*
         * Necesitamos saveAndFlush porque
         * DetalleOrdenLaboratorio exige una orden
         * previamente guardada con ID.
         */
        orden =
                ordenLaboratorioRepository
                        .saveAndFlush(
                                orden
                        );

        // =================================================
        // CREAR DETALLES
        //
        // DetalleOrdenLaboratorio toma el snapshot de:
        //
        // - código
        // - nombre
        // - precio
        // - unidad
        // - rango de referencia
        // =================================================

        List<DetalleOrdenLaboratorio> detalles =
                new ArrayList<>();

        for (
                ExamenLaboratorio examen
                : examenes
        ) {

            DetalleOrdenLaboratorio detalle =
                    new DetalleOrdenLaboratorio(
                            orden,
                            examen
                    );

            detalle.validar();

            detalles.add(
                    detalle
            );
        }

        detalleOrdenLaboratorioRepository
                .saveAll(
                        detalles
                );

        /*
         * Fuerza la escritura ahora para detectar
         * restricciones de BD antes de continuar.
         */
        detalleOrdenLaboratorioRepository
                .flush();

        // =================================================
        // VERIFICACIÓN FINAL
        // =================================================

        long cantidadGuardada =
                detalleOrdenLaboratorioRepository
                        .countByOrdenLaboratorioIdOrdenLaboratorio(
                                orden.getIdOrdenLaboratorio()
                        );

        if (
                cantidadGuardada
                        != examenes.size()
        ) {

            throw new IllegalStateException(
                    "No fue posible guardar correctamente "
                            + "todos los exámenes de la orden."
            );
        }

        if (cantidadGuardada <= 0) {

            throw new IllegalStateException(
                    "La orden de laboratorio debe contener "
                            + "al menos un examen."
            );
        }

        // =================================================
        // RNF-031
        // FIRMA DIGITAL DE LA ORDEN DE LABORATORIO
        //
        // Se firma únicamente después de comprobar que
        // cabecera y detalles quedaron persistidos.
        //
        // También se incluye si la orden es interna o
        // externa para proteger esa característica.
        // =================================================

        String contenidoCanonico =
                construirContenidoCanonicoOrden(
                        orden,
                        datos,
                        idsExamenes,
                        observacionesLimpias
                );

        firmaDigitalMedicaService
                .firmarDocumento(
                        datos.medico(),

                        FirmaDocumentoClinico
                                .TipoDocumentoClinico
                                .ORDEN_LABORATORIO,

                        orden.getIdOrdenLaboratorio(),

                        contenidoCanonico
                );

        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoriaCreacion(
                orden,
                datos.medico()
        );

        return orden;
    }

    // =====================================================
    // BUSCAR ORDEN SEGURA
    // =====================================================

    /**
     * Impide consultar órdenes de otro médico
     * o de otra sucursal manipulando el ID.
     */
    @Transactional(
            readOnly = true
    )
    public OrdenLaboratorio buscarOrdenDelMedico(
            Long idOrdenLaboratorio,
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idOrdenLaboratorio,
                "orden de laboratorio"
        );

        validarId(
                idMedico,
                "médico"
        );

        validarId(
                idSucursal,
                "sucursal"
        );

        /*
         * También valida que la sesión represente
         * realmente un médico válido.
         */
        medicoService
                .validarMedicoAutenticado(
                        idMedico,
                        idSucursal
                );

        return ordenLaboratorioRepository
                .findByIdOrdenLaboratorioAndMedicoIdUsuarioAndCitaSucursalIdSucursal(
                        idOrdenLaboratorio,
                        idMedico,
                        idSucursal
                )
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "La orden de laboratorio no existe, "
                                                + "no pertenece al médico autenticado "
                                                + "o corresponde a otra sucursal."
                                )
                );
    }

    // =====================================================
    // HISTORIAL DE ÓRDENES DEL MÉDICO
    //
    // Devuelve únicamente órdenes:
    //
    // - pertenecientes al médico autenticado;
    // - pertenecientes a la misma sucursal;
    // - ordenadas de la más reciente a la más antigua.
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public List<OrdenLaboratorio>
    listarOrdenesDelMedico(
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idMedico,
                "médico"
        );

        validarId(
                idSucursal,
                "sucursal"
        );

        /*
         * Valida que la sesión realmente corresponda
         * a un médico activo de la misma sucursal.
         */
        medicoService
                .validarMedicoAutenticado(
                        idMedico,
                        idSucursal
                );

        return ordenLaboratorioRepository
                .findByMedicoIdUsuarioAndCitaSucursalIdSucursalOrderByFechaHoraCreacionDesc(
                        idMedico,
                        idSucursal
                );
    }

    // =====================================================
    // LISTAR DETALLES DE ORDEN SEGURA
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public List<DetalleOrdenLaboratorio>
    listarDetallesOrden(
            Long idOrdenLaboratorio,
            Long idMedico,
            Long idSucursal
    ) {

        OrdenLaboratorio orden =
                buscarOrdenDelMedico(
                        idOrdenLaboratorio,
                        idMedico,
                        idSucursal
                );

        return detalleOrdenLaboratorioRepository
                .findByOrdenLaboratorioIdOrdenLaboratorioOrderByNombreExamenAsc(
                        orden.getIdOrdenLaboratorio()
                );
    }

    // =====================================================
    // OBTENER DATOS VÁLIDOS
    // =====================================================

    private DatosOrden obtenerDatosValidos(
            Long idCita,
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idCita,
                "cita"
        );

        validarId(
                idMedico,
                "médico"
        );

        validarId(
                idSucursal,
                "sucursal"
        );

        // =================================================
        // MÉDICO AUTENTICADO
        // =================================================

        Usuario medico =
                medicoService
                        .validarMedicoAutenticado(
                                idMedico,
                                idSucursal
                        );

        // =================================================
        // CITA SEGURA
        // =================================================

        Cita cita =
                medicoService
                        .buscarCitaDelMedico(
                                idCita,
                                idMedico,
                                idSucursal
                        );

        // =================================================
        // ESTADO DE CITA
        // =================================================

        if (!cita.estaEvaluadaPendienteCierre()) {

            throw new IllegalStateException(
                    "Solo una cita evaluada y pendiente "
                            + "de cierre puede generar "
                            + "órdenes de laboratorio."
            );
        }

        // =================================================
        // CONSULTA MÉDICA
        // =================================================

        ConsultaMedica consulta =
                consultaMedicaRepository
                        .findByCitaIdCita(
                                cita.getIdCita()
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "La cita no tiene una consulta "
                                                        + "médica registrada."
                                        )
                        );

        // =================================================
        // CONSULTA FINALIZADA
        // =================================================

        if (!consulta.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica debe estar "
                            + "finalizada antes de solicitar "
                            + "exámenes de laboratorio."
            );
        }

        // =================================================
        // MÉDICO DE LA CONSULTA
        // =================================================

        if (
                consulta.getMedico() == null
                        ||
                        consulta.getMedico()
                                .getIdUsuario() == null
                        ||
                        !Objects.equals(
                                consulta.getMedico()
                                        .getIdUsuario(),
                                medico.getIdUsuario()
                        )
        ) {

            throw new IllegalStateException(
                    "La consulta médica no pertenece "
                            + "al médico autenticado."
            );
        }

        return new DatosOrden(
                cita,
                consulta,
                medico
        );
    }

    // =====================================================
    // VALIDAR EXÁMENES
    // =====================================================

    private List<ExamenLaboratorio>
    obtenerExamenesValidos(
            List<Long> idsExamenes
    ) {

        if (
                idsExamenes == null
                        ||
                        idsExamenes.isEmpty()
        ) {

            throw new IllegalStateException(
                    "Debe seleccionar al menos "
                            + "un examen de laboratorio."
            );
        }

        // =================================================
        // DETECTAR DUPLICADOS
        // =================================================

        Set<Long> idsUnicos =
                new HashSet<>();

        List<ExamenLaboratorio> examenes =
                new ArrayList<>();

        for (
                Long idExamen
                : idsExamenes
        ) {

            validarId(
                    idExamen,
                    "examen de laboratorio"
            );

            /*
             * No aceptamos duplicados manipulados
             * desde HTML, Postman o DevTools.
             */
            if (!idsUnicos.add(idExamen)) {

                throw new IllegalStateException(
                        "No se puede seleccionar el mismo "
                                + "examen de laboratorio "
                                + "más de una vez."
                );
            }

            ExamenLaboratorio examen =
                    examenLaboratorioRepository
                            .findByIdExamenLaboratorioAndActivoTrue(
                                    idExamen
                            )
                            .orElseThrow(
                                    () ->
                                            new IllegalStateException(
                                                    "Uno de los exámenes seleccionados "
                                                            + "no existe o se encuentra inactivo."
                                            )
                            );

            /*
             * ExamenLaboratorio.validar() también valida:
             *
             * - código
             * - nombre
             * - descripción
             * - precio
             * - unidad
             * - rango
             */
            examen.validar();

            if (!examen.estaActivo()) {

                throw new IllegalStateException(
                        "No se pueden solicitar "
                                + "exámenes inactivos."
                );
            }

            examenes.add(
                    examen
            );
        }

        if (examenes.isEmpty()) {

            throw new IllegalStateException(
                    "Debe seleccionar al menos "
                            + "un examen de laboratorio."
            );
        }

        return examenes;
    }

    // =====================================================
    // RNF-031
    // CONTENIDO CANÓNICO DE LA ORDEN
    //
    // Incluye:
    //
    // - Identificadores clínicos.
    // - Tipo interno/externo.
    // - Observaciones.
    // - Exámenes solicitados ordenados.
    // =====================================================

    private String construirContenidoCanonicoOrden(
            OrdenLaboratorio orden,
            DatosOrden datos,
            List<Long> idsExamenes,
            String observaciones
    ) {

        if (orden == null
                ||
                orden.getIdOrdenLaboratorio() == null
                ||
                orden.getIdOrdenLaboratorio() <= 0) {

            throw new IllegalArgumentException(
                    "La orden de laboratorio debe estar guardada "
                            + "antes de generar su firma digital."
            );
        }

        if (datos == null
                ||
                datos.cita() == null
                ||
                datos.consultaMedica() == null
                ||
                datos.medico() == null) {

            throw new IllegalStateException(
                    "No fue posible construir el documento "
                            + "clínico de la orden de laboratorio."
            );
        }

        if (datos.cita().getIdCita() == null
                ||
                datos.consultaMedica().getIdConsultaMedica() == null
                ||
                datos.medico().getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La orden de laboratorio contiene "
                            + "relaciones clínicas inválidas."
            );
        }

        if (idsExamenes == null
                ||
                idsExamenes.isEmpty()) {

            throw new IllegalStateException(
                    "La orden de laboratorio no contiene "
                            + "exámenes para firmar."
            );
        }

        List<Long> idsOrdenados =
                new ArrayList<>(
                        idsExamenes
                );

        idsOrdenados.sort(
                Long::compareTo
        );

        StringBuilder examenesCanonicos =
                new StringBuilder();

        for (int i = 0;
             i < idsOrdenados.size();
             i++) {

            if (i > 0) {

                examenesCanonicos.append(
                        ","
                );
            }

            examenesCanonicos.append(
                    idsOrdenados.get(i)
            );
        }

        return String.join(
                "\n",

                "TIPO=ORDEN_LABORATORIO",

                "ID_ORDEN="
                        + orden.getIdOrdenLaboratorio(),

                "NUMERO_ORDEN="
                        + valorCanonico(
                        orden.getNumeroOrden()
                ),

                "ID_CITA="
                        + datos.cita()
                        .getIdCita(),

                "ID_CONSULTA="
                        + datos.consultaMedica()
                        .getIdConsultaMedica(),

                "ID_MEDICO="
                        + datos.medico()
                        .getIdUsuario(),

                // =========================================
                // CU-09 - FA01
                // =========================================

                "ORDEN_EXTERNA="
                        + orden.isOrdenExterna(),

                "OBSERVACIONES="
                        + valorCanonico(
                        observaciones
                ),

                "EXAMENES="
                        + examenesCanonicos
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
    // OBSERVACIONES
    // =====================================================

    private String limpiarObservaciones(
            String observaciones
    ) {

        if (
                observaciones == null
                        ||
                        observaciones.isBlank()
        ) {

            return null;
        }

        String valor =
                observaciones.trim();

        if (valor.length() > 5000) {

            throw new IllegalStateException(
                    "Las observaciones no pueden superar "
                            + "los 5000 caracteres."
            );
        }

        return valor;
    }

    // =====================================================
    // VALIDAR ID
    // =====================================================

    private void validarId(
            Long id,
            String nombre
    ) {

        if (
                id == null
                        ||
                        id <= 0
        ) {

            throw new IllegalArgumentException(
                    "El identificador de "
                            + nombre
                            + " no es válido."
            );
        }
    }

    // =====================================================
    // AUDITORÍA
    // =====================================================

    private void registrarAuditoriaCreacion(
            OrdenLaboratorio orden,
            Usuario medico
    ) {

        String nombreUsuario =
                medico.getNombreUsuario();

        String nombreRol =
                medico.getRol() != null
                        ? medico.getRol()
                        .getNombreRol()
                        : "Médico";

        Long idSucursal =
                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getIdSucursal()
                        : null;

        String nombreSucursal =
                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getNombreSucursal()
                        : null;

        String tipoOrden =
                orden.isOrdenExterna()
                        ? "EXTERNA"
                        : "INTERNA";

        auditoriaService.registrar(
                medico.getIdUsuario(),
                nombreUsuario,
                nombreRol,
                idSucursal,
                nombreSucursal,
                MODULO_AUDITORIA,
                "ORDEN_LABORATORIO_CREADA",
                "ORDEN_LABORATORIO",
                orden.getIdOrdenLaboratorio(),
                "Se creó la orden de laboratorio "
                        + orden.getNumeroOrden()
                        + " para la cita #"
                        + orden.getCita()
                        .getIdCita()
                        + ". Tipo: "
                        + tipoOrden
                        + "."
        );
    }

    // =====================================================
    // DATOS INTERNOS
    // =====================================================

    private record DatosOrden(
            Cita cita,
            ConsultaMedica consultaMedica,
            Usuario medico
    ) {
    }
}
