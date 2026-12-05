package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.ConsultaMedica;
import com.hospital.sistemahospitalario.model.DetalleRecetaMedica;
import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico;
import com.hospital.sistemahospitalario.model.Medicamento;
import com.hospital.sistemahospitalario.model.RecetaMedica;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.ConsultaMedicaRepository;
import com.hospital.sistemahospitalario.repository.DetalleRecetaMedicaRepository;
import com.hospital.sistemahospitalario.repository.MedicamentoRepository;
import com.hospital.sistemahospitalario.repository.RecetaMedicaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * =========================================================
 * SERVICE: RecetaMedicaService
 * =========================================================
 *
 * CU-08 - Receta Médica
 * Integración con CU-11 - Despacho de Medicamentos.
 *
 * Responsabilidades:
 *
 * - Validar médico, cita, consulta y sucursal.
 * - Crear la receta médica.
 * - Registrar detalles de medicamentos.
 * - Relacionar medicamentos con el catálogo.
 * - Registrar cantidad prescrita.
 * - Firmar digitalmente la receta.
 * - Registrar auditoría.
 *
 * IMPORTANTE:
 *
 * El medicamento recibido desde HTML no se considera
 * confiable. Para recetas nuevas el medicamento real
 * se vuelve a cargar desde PostgreSQL mediante su ID.
 *
 * =========================================================
 */
@Service
public class RecetaMedicaService {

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

    private final RecetaMedicaRepository
            recetaMedicaRepository;

    private final DetalleRecetaMedicaRepository
            detalleRecetaMedicaRepository;

    private final MedicamentoRepository
            medicamentoRepository;

    private final AuditoriaService
            auditoriaService;

    private final FirmaDigitalMedicaService
            firmaDigitalMedicaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public RecetaMedicaService(
            MedicoService medicoService,
            ConsultaMedicaRepository consultaMedicaRepository,
            RecetaMedicaRepository recetaMedicaRepository,
            DetalleRecetaMedicaRepository detalleRecetaMedicaRepository,
            MedicamentoRepository medicamentoRepository,
            AuditoriaService auditoriaService,
            FirmaDigitalMedicaService firmaDigitalMedicaService
    ) {

        this.medicoService =
                medicoService;

        this.consultaMedicaRepository =
                consultaMedicaRepository;

        this.recetaMedicaRepository =
                recetaMedicaRepository;

        this.detalleRecetaMedicaRepository =
                detalleRecetaMedicaRepository;

        this.medicamentoRepository =
                medicamentoRepository;

        this.auditoriaService =
                auditoriaService;

        this.firmaDigitalMedicaService =
                firmaDigitalMedicaService;
    }


    // =====================================================
    // PREPARAR CITA PARA FORMULARIO
    // =====================================================

    @Transactional(readOnly = true)
    public Cita prepararCitaParaReceta(
            Long idCita,
            Long idMedico,
            Long idSucursal
    ) {

        DatosReceta datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );

        return datos.cita();
    }


    // =====================================================
    // CU-11
    // LISTAR MEDICAMENTOS ACTIVOS
    // =====================================================

    @Transactional(readOnly = true)
    public List<Medicamento> listarMedicamentosActivos() {

        return medicamentoRepository
                .findByEstadoTrueOrderByNombreMedicamentoAsc();
    }


    // =====================================================
    // CU-11
    // BUSCAR MEDICAMENTO ACTIVO
    // =====================================================

    @Transactional(readOnly = true)
    public Medicamento buscarMedicamentoActivo(
            Long idMedicamento
    ) {

        validarId(
                idMedicamento,
                "medicamento"
        );

        return medicamentoRepository
                .findByIdMedicamentoAndEstadoTrue(
                        idMedicamento
                )
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "El medicamento seleccionado no existe "
                                                + "o se encuentra inactivo."
                                )
                );
    }


    // =====================================================
    // CREAR RECETA
    // NUEVO FLUJO CU-08 + CU-11
    // =====================================================
    //
    // Este es el método que utilizaremos finalmente desde
    // RecetaMedicaController.
    //
    // Guarda:
    //
    // - medicamentoCatalogo
    // - cantidad
    // - medicamento como texto histórico
    // - dosis
    // - frecuencia
    // - duración
    // - indicaciones
    //
    // =====================================================

    @Transactional
    public RecetaMedica crearReceta(
            Long idCita,
            Long idMedico,
            Long idSucursal,

            List<Long> idsMedicamento,
            List<Integer> cantidades,

            List<String> medicamentos,

            List<String> dosis,
            List<String> frecuencias,
            List<String> duraciones,
            List<String> indicaciones
    ) {

        // =================================================
        // VALIDAR CITA / MÉDICO / CONSULTA
        // =================================================

        DatosReceta datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );


        // =================================================
        // VALIDAR INFORMACIÓN RECIBIDA
        // =================================================

        validarListasMedicamentosCU11(
                idsMedicamento,
                cantidades,
                medicamentos,
                dosis,
                frecuencias,
                duraciones,
                indicaciones
        );


        // =================================================
        // CARGAR MEDICAMENTOS DESDE POSTGRESQL
        // =================================================
        //
        // No confiamos en el nombre recibido desde HTML.
        //
        // La fuente real es idMedicamento.
        //
        // =================================================

        List<Medicamento> medicamentosCatalogo =
                new ArrayList<>();

        List<String> nombresMedicamentosSeguros =
                new ArrayList<>();


        for (
                int i = 0;
                i < idsMedicamento.size();
                i++
        ) {

            Long idMedicamento =
                    idsMedicamento.get(i);


            Medicamento medicamentoCatalogo =
                    buscarMedicamentoActivo(
                            idMedicamento
                    );


            medicamentosCatalogo.add(
                    medicamentoCatalogo
            );


            /*
             * El nombre que guardamos como texto histórico
             * también sale de la base de datos.
             *
             * Así no pueden cambiarlo desde F12 o Postman.
             */
            nombresMedicamentosSeguros.add(
                    medicamentoCatalogo
                            .getNombreMedicamento()
            );
        }


        // =================================================
        // CREAR CABECERA DE RECETA
        // =================================================

        RecetaMedica receta =
                new RecetaMedica();


        receta.setCita(
                datos.cita()
        );


        receta.setConsultaMedica(
                datos.consultaMedica()
        );


        receta.setMedico(
                datos.medico()
        );


        receta.validar();


        /*
         * Primero guardamos la cabecera para obtener
         * id_receta_medica.
         */
        receta =
                recetaMedicaRepository
                        .saveAndFlush(
                                receta
                        );


        // =================================================
        // CREAR DETALLES
        // =================================================

        List<DetalleRecetaMedica> detalles =
                new ArrayList<>();


        for (
                int i = 0;
                i < medicamentosCatalogo.size();
                i++
        ) {

            DetalleRecetaMedica detalle =
                    new DetalleRecetaMedica();


            detalle.setRecetaMedica(
                    receta
            );


            // =============================================
            // TEXTO HISTÓRICO
            // =============================================

            detalle.setMedicamento(
                    nombresMedicamentosSeguros.get(i)
            );


            // =============================================
            // REFERENCIA AL CATÁLOGO
            // =============================================

            detalle.setMedicamentoCatalogo(
                    medicamentosCatalogo.get(i)
            );


            // =============================================
            // CANTIDAD
            // =============================================

            detalle.setCantidad(
                    cantidades.get(i)
            );


            // =============================================
            // DATOS CLÍNICOS
            // =============================================

            detalle.setDosis(
                    dosis.get(i)
            );


            detalle.setFrecuencia(
                    frecuencias.get(i)
            );


            detalle.setDuracion(
                    duraciones.get(i)
            );


            String indicacion =
                    indicaciones != null
                            && i < indicaciones.size()
                            ? indicaciones.get(i)
                            : null;


            detalle.setIndicaciones(
                    indicacion
            );


            // =============================================
            // VALIDACIONES DE LA ENTIDAD
            // =============================================

            detalle.validar();


            if (!detalle.tieneMedicamentoCatalogo()) {

                throw new IllegalStateException(
                        "No fue posible asociar el medicamento "
                                + "con el catálogo."
                );
            }


            if (!detalle.tieneCantidadValida()) {

                throw new IllegalStateException(
                        "La cantidad recetada debe ser mayor a cero."
                );
            }


            detalles.add(
                    detalle
            );
        }


        // =================================================
        // GUARDAR DETALLES
        // =================================================

        detalleRecetaMedicaRepository
                .saveAll(
                        detalles
                );


        detalleRecetaMedicaRepository
                .flush();


        // =================================================
        // VERIFICAR QUE TODOS SE GUARDARON
        // =================================================

        long cantidadGuardada =
                detalleRecetaMedicaRepository
                        .countByRecetaMedicaIdRecetaMedica(
                                receta.getIdRecetaMedica()
                        );


        if (
                cantidadGuardada
                        != detalles.size()
        ) {

            throw new IllegalStateException(
                    "No fue posible guardar correctamente "
                            + "todos los medicamentos de la receta."
            );
        }


        if (cantidadGuardada <= 0) {

            throw new IllegalStateException(
                    "La receta médica debe contener "
                            + "al menos un medicamento."
            );
        }


        // =================================================
        // RNF-031
        // FIRMA DIGITAL V2
        // =================================================
        //
        // Las recetas nuevas integradas con CU-11 utilizan
        // el formato V2.
        //
        // Además de los datos clínicos originales, V2 firma:
        //
        // - id del medicamento del catálogo;
        // - cantidad prescrita.
        //
        // Esto protege también los datos que posteriormente
        // utilizará Farmacia durante el despacho.
        //
        // =================================================

        String contenidoCanonico =
                construirContenidoCanonicoRecetaV2(
                        receta,
                        datos,
                        medicamentosCatalogo,
                        cantidades,
                        nombresMedicamentosSeguros,
                        dosis,
                        frecuencias,
                        duraciones,
                        indicaciones
                );


        firmaDigitalMedicaService
                .firmarDocumento(
                        datos.medico(),

                        FirmaDocumentoClinico
                                .TipoDocumentoClinico
                                .RECETA_MEDICA,

                        receta.getIdRecetaMedica(),

                        contenidoCanonico,

                        FirmaDocumentoClinico
                                .VersionContenidoFirma
                                .V2
                );


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoriaCreacion(
                receta,
                datos.medico()
        );


        return receta;
    }


    // =====================================================
    // CREAR RECETA
    // MÉTODO ANTERIOR DE CU-08
    // =====================================================
    //
    // IMPORTANTE:
    //
    // Lo conservamos temporalmente porque actualmente
    // RecetaMedicaController todavía llama a esta versión.
    //
    // En el siguiente paso cambiaremos el Controller para
    // que utilice el método nuevo.
    //
    // =====================================================

    @Transactional
    public RecetaMedica crearReceta(
            Long idCita,
            Long idMedico,
            Long idSucursal,

            List<String> medicamentos,
            List<String> dosis,
            List<String> frecuencias,
            List<String> duraciones,
            List<String> indicaciones
    ) {

        // =================================================
        // VALIDAR CITA / MÉDICO / CONSULTA
        // =================================================

        DatosReceta datos =
                obtenerDatosValidos(
                        idCita,
                        idMedico,
                        idSucursal
                );


        // =================================================
        // VALIDAR LISTAS
        // =================================================

        validarListasMedicamentos(
                medicamentos,
                dosis,
                frecuencias,
                duraciones,
                indicaciones
        );


        // =================================================
        // CREAR CABECERA
        // =================================================

        RecetaMedica receta =
                new RecetaMedica();


        receta.setCita(
                datos.cita()
        );


        receta.setConsultaMedica(
                datos.consultaMedica()
        );


        receta.setMedico(
                datos.medico()
        );


        receta.validar();


        receta =
                recetaMedicaRepository
                        .saveAndFlush(
                                receta
                        );


        // =================================================
        // CREAR DETALLES
        // =================================================

        List<DetalleRecetaMedica> detalles =
                new ArrayList<>();


        for (
                int i = 0;
                i < medicamentos.size();
                i++
        ) {

            DetalleRecetaMedica detalle =
                    new DetalleRecetaMedica();


            detalle.setRecetaMedica(
                    receta
            );


            detalle.setMedicamento(
                    medicamentos.get(i)
            );


            detalle.setDosis(
                    dosis.get(i)
            );


            detalle.setFrecuencia(
                    frecuencias.get(i)
            );


            detalle.setDuracion(
                    duraciones.get(i)
            );


            String indicacion =
                    indicaciones != null
                            && i < indicaciones.size()
                            ? indicaciones.get(i)
                            : null;


            detalle.setIndicaciones(
                    indicacion
            );


            /*
             * En este método antiguo:
             *
             * medicamentoCatalogo = null
             * cantidad = null
             *
             * Esto se mantiene únicamente para compatibilidad.
             */
            detalle.validar();


            detalles.add(
                    detalle
            );
        }


        // =================================================
        // GUARDAR DETALLES
        // =================================================

        detalleRecetaMedicaRepository
                .saveAll(
                        detalles
                );


        detalleRecetaMedicaRepository
                .flush();


        // =================================================
        // VERIFICACIÓN
        // =================================================

        long cantidadGuardada =
                detalleRecetaMedicaRepository
                        .countByRecetaMedicaIdRecetaMedica(
                                receta.getIdRecetaMedica()
                        );


        if (
                cantidadGuardada
                        != detalles.size()
        ) {

            throw new IllegalStateException(
                    "No fue posible guardar correctamente "
                            + "todos los medicamentos de la receta."
            );
        }


        if (cantidadGuardada <= 0) {

            throw new IllegalStateException(
                    "La receta médica debe contener "
                            + "al menos un medicamento."
            );
        }


        // =================================================
        // FIRMA DIGITAL
        // =================================================

        String contenidoCanonico =
                construirContenidoCanonicoReceta(
                        receta,
                        datos,
                        medicamentos,
                        dosis,
                        frecuencias,
                        duraciones,
                        indicaciones
                );


        firmaDigitalMedicaService
                .firmarDocumento(
                        datos.medico(),

                        FirmaDocumentoClinico
                                .TipoDocumentoClinico
                                .RECETA_MEDICA,

                        receta.getIdRecetaMedica(),

                        contenidoCanonico
                );


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoriaCreacion(
                receta,
                datos.medico()
        );


        return receta;
    }


    // =====================================================
    // BUSCAR RECETA DEL MÉDICO
    // =====================================================

    @Transactional(readOnly = true)
    public RecetaMedica buscarRecetaDelMedico(
            Long idRecetaMedica,
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idRecetaMedica,
                "receta médica"
        );


        validarId(
                idMedico,
                "médico"
        );


        validarId(
                idSucursal,
                "sucursal"
        );


        medicoService
                .validarMedicoAutenticado(
                        idMedico,
                        idSucursal
                );


        return recetaMedicaRepository
                .findByIdRecetaMedicaAndMedicoIdUsuarioAndCitaSucursalIdSucursal(
                        idRecetaMedica,
                        idMedico,
                        idSucursal
                )
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "La receta médica no existe, "
                                                + "no pertenece al médico autenticado "
                                                + "o corresponde a otra sucursal."
                                )
                );
    }


    // =====================================================
    // LISTAR DETALLES DE RECETA
    // =====================================================

    @Transactional(readOnly = true)
    public List<DetalleRecetaMedica>
    listarDetallesReceta(
            Long idRecetaMedica,
            Long idMedico,
            Long idSucursal
    ) {

        RecetaMedica receta =
                buscarRecetaDelMedico(
                        idRecetaMedica,
                        idMedico,
                        idSucursal
                );


        return detalleRecetaMedicaRepository
                .findByRecetaMedicaIdRecetaMedicaOrderByIdDetalleRecetaMedicaAsc(
                        receta.getIdRecetaMedica()
                );
    }


    // =====================================================
    // VALIDAR DATOS DE CITA / MÉDICO / CONSULTA
    // =====================================================

    private DatosReceta obtenerDatosValidos(
            Long idCita,
            Long idMedico,
            Long idSucursal
    ) {

        // =================================================
        // VALIDAR IDS
        // =================================================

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
        // CITA DEL MÉDICO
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
                            + "una receta médica."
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
                                                "La cita no tiene una "
                                                        + "consulta médica registrada."
                                        )
                        );


        // =================================================
        // CONSULTA FINALIZADA
        // =================================================

        if (!consulta.estaFinalizada()) {

            throw new IllegalStateException(
                    "La consulta médica debe estar "
                            + "finalizada antes de emitir "
                            + "una receta."
            );
        }


        // =================================================
        // VALIDAR MÉDICO PROPIETARIO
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


        return new DatosReceta(
                cita,
                consulta,
                medico
        );
    }


    // =====================================================
    // CU-11
    // VALIDAR LISTAS DEL NUEVO FLUJO
    // =====================================================

    private void validarListasMedicamentosCU11(
            List<Long> idsMedicamento,
            List<Integer> cantidades,
            List<String> medicamentos,
            List<String> dosis,
            List<String> frecuencias,
            List<String> duraciones,
            List<String> indicaciones
    ) {

        // =================================================
        // MEDICAMENTOS
        // =================================================

        if (
                idsMedicamento == null
                        ||
                        idsMedicamento.isEmpty()
        ) {

            throw new IllegalStateException(
                    "Debe seleccionar al menos "
                            + "un medicamento del catálogo."
            );
        }


        // =================================================
        // CANTIDADES
        // =================================================

        if (
                cantidades == null
                        ||
                        cantidades.isEmpty()
        ) {

            throw new IllegalStateException(
                    "Debe indicar la cantidad "
                            + "de cada medicamento."
            );
        }


        // =================================================
        // CAMPOS CLÍNICOS
        // =================================================

        if (
                dosis == null
                        ||
                        frecuencias == null
                        ||
                        duraciones == null
        ) {

            throw new IllegalStateException(
                    "La información clínica de los medicamentos "
                            + "está incompleta."
            );
        }


        int total =
                idsMedicamento.size();


        // =================================================
        // TODAS LAS LISTAS DEBEN COINCIDIR
        // =================================================

        if (
                medicamentos == null
                        ||
                        medicamentos.size() != total
                        ||
                        cantidades.size() != total
                        ||
                        dosis.size() != total
                        ||
                        frecuencias.size() != total
                        ||
                        duraciones.size() != total
        ) {

            throw new IllegalStateException(
                    "La información de la receta fue "
                            + "manipulada o está incompleta."
            );
        }


        if (
                indicaciones != null
                        &&
                        indicaciones.size() > total
        ) {

            throw new IllegalStateException(
                    "La información de indicaciones "
                            + "de la receta no es válida."
            );
        }


        // =================================================
        // VALIDAR CADA FILA
        // =================================================

        for (
                int i = 0;
                i < total;
                i++
        ) {

            Long idMedicamento =
                    idsMedicamento.get(i);


            Integer cantidad =
                    cantidades.get(i);


            if (
                    idMedicamento == null
                            ||
                            idMedicamento <= 0
            ) {

                throw new IllegalStateException(
                        "Debe seleccionar un medicamento válido."
                );
            }


            if (
                    cantidad == null
                            ||
                            cantidad <= 0
            ) {

                throw new IllegalStateException(
                        "La cantidad de cada medicamento "
                                + "debe ser mayor a cero."
                );
            }


            validarTexto(
                    dosis.get(i),
                    "La dosis es obligatoria.",
                    150,
                    "La dosis no puede superar "
                            + "los 150 caracteres."
            );


            validarTexto(
                    frecuencias.get(i),
                    "La frecuencia es obligatoria.",
                    150,
                    "La frecuencia no puede superar "
                            + "los 150 caracteres."
            );


            validarTexto(
                    duraciones.get(i),
                    "La duración es obligatoria.",
                    150,
                    "La duración no puede superar "
                            + "los 150 caracteres."
            );


            // =============================================
            // INDICACIONES OPCIONALES
            // =============================================

            if (
                    indicaciones != null
                            &&
                            i < indicaciones.size()
            ) {

                String indicacion =
                        indicaciones.get(i);


                if (
                        indicacion != null
                                &&
                                indicacion.trim()
                                        .length() > 1000
                ) {

                    throw new IllegalStateException(
                            "Las indicaciones no pueden "
                                    + "superar los 1000 caracteres."
                    );
                }
            }
        }
    }


    // =====================================================
    // VALIDAR LISTAS
    // MÉTODO ANTERIOR
    // =====================================================

    private void validarListasMedicamentos(
            List<String> medicamentos,
            List<String> dosis,
            List<String> frecuencias,
            List<String> duraciones,
            List<String> indicaciones
    ) {

        if (
                medicamentos == null
                        ||
                        medicamentos.isEmpty()
        ) {

            throw new IllegalStateException(
                    "Debe registrar al menos "
                            + "un medicamento."
            );
        }


        if (
                dosis == null
                        ||
                        frecuencias == null
                        ||
                        duraciones == null
        ) {

            throw new IllegalStateException(
                    "La información de los medicamentos "
                            + "está incompleta."
            );
        }


        int cantidad =
                medicamentos.size();


        if (
                dosis.size() != cantidad
                        ||
                        frecuencias.size() != cantidad
                        ||
                        duraciones.size() != cantidad
        ) {

            throw new IllegalStateException(
                    "La información de la receta fue "
                            + "manipulada o está incompleta."
            );
        }


        if (
                indicaciones != null
                        &&
                        indicaciones.size() > cantidad
        ) {

            throw new IllegalStateException(
                    "La información de indicaciones "
                            + "de la receta no es válida."
            );
        }


        // =================================================
        // VALIDAR CADA FILA
        // =================================================

        for (
                int i = 0;
                i < cantidad;
                i++
        ) {

            validarTexto(
                    medicamentos.get(i),
                    "El medicamento es obligatorio.",
                    200,
                    "El medicamento no puede superar "
                            + "los 200 caracteres."
            );


            validarTexto(
                    dosis.get(i),
                    "La dosis es obligatoria.",
                    150,
                    "La dosis no puede superar "
                            + "los 150 caracteres."
            );


            validarTexto(
                    frecuencias.get(i),
                    "La frecuencia es obligatoria.",
                    150,
                    "La frecuencia no puede superar "
                            + "los 150 caracteres."
            );


            validarTexto(
                    duraciones.get(i),
                    "La duración es obligatoria.",
                    150,
                    "La duración no puede superar "
                            + "los 150 caracteres."
            );


            if (
                    indicaciones != null
                            &&
                            i < indicaciones.size()
            ) {

                String indicacion =
                        indicaciones.get(i);


                if (
                        indicacion != null
                                &&
                                indicacion.trim()
                                        .length() > 1000
                ) {

                    throw new IllegalStateException(
                            "Las indicaciones no pueden "
                                    + "superar los 1000 caracteres."
                    );
                }
            }
        }
    }


    // =====================================================
    // RNF-031
    // CONTENIDO CANÓNICO V2 DE LA RECETA
    // =====================================================
    //
    // Utilizado únicamente por el flujo nuevo CU-08 + CU-11.
    //
    // Mantiene los datos del formato V1 y agrega:
    //
    // - ID_MEDICAMENTO_n
    // - CANTIDAD_n
    //
    // El ID y el nombre del medicamento provienen de
    // PostgreSQL, no del HTML.
    //
    // =====================================================

    private String construirContenidoCanonicoRecetaV2(
            RecetaMedica receta,
            DatosReceta datos,
            List<Medicamento> medicamentosCatalogo,
            List<Integer> cantidades,
            List<String> medicamentos,
            List<String> dosis,
            List<String> frecuencias,
            List<String> duraciones,
            List<String> indicaciones
    ) {

        // =================================================
        // VALIDAR RECETA
        // =================================================

        if (
                receta == null
                        ||
                        receta.getIdRecetaMedica() == null
                        ||
                        receta.getIdRecetaMedica() <= 0
        ) {

            throw new IllegalArgumentException(
                    "La receta médica debe estar guardada "
                            + "antes de generar su firma digital."
            );
        }


        // =================================================
        // VALIDAR RELACIONES
        // =================================================

        if (
                datos == null
                        ||
                        datos.cita() == null
                        ||
                        datos.consultaMedica() == null
                        ||
                        datos.medico() == null
        ) {

            throw new IllegalStateException(
                    "No fue posible construir el documento "
                            + "clínico de la receta médica."
            );
        }


        if (
                datos.cita().getIdCita() == null
                        ||
                        datos.consultaMedica()
                                .getIdConsultaMedica() == null
                        ||
                        datos.medico()
                                .getIdUsuario() == null
        ) {

            throw new IllegalStateException(
                    "La receta médica contiene "
                            + "relaciones clínicas inválidas."
            );
        }


        // =================================================
        // VALIDAR LISTAS V2
        // =================================================

        if (
                medicamentosCatalogo == null
                        ||
                        medicamentosCatalogo.isEmpty()
                        ||
                        cantidades == null
                        ||
                        medicamentos == null
                        ||
                        dosis == null
                        ||
                        frecuencias == null
                        ||
                        duraciones == null
        ) {

            throw new IllegalStateException(
                    "La receta médica no contiene "
                            + "información válida para generar "
                            + "la firma V2."
            );
        }


        int total =
                medicamentosCatalogo.size();


        if (
                cantidades.size() != total
                        ||
                        medicamentos.size() != total
                        ||
                        dosis.size() != total
                        ||
                        frecuencias.size() != total
                        ||
                        duraciones.size() != total
        ) {

            throw new IllegalStateException(
                    "La información de la receta no coincide "
                            + "para generar la firma V2."
            );
        }


        // =================================================
        // CONSTRUIR CABECERA
        // =================================================

        StringBuilder contenido =
                new StringBuilder();


        contenido.append(
                "TIPO=RECETA_MEDICA\n"
        );


        contenido.append(
                "VERSION_CONTENIDO=V2\n"
        );


        contenido.append(
                "ID_RECETA="
        ).append(
                receta.getIdRecetaMedica()
        ).append(
                "\n"
        );


        contenido.append(
                "NUMERO_RECETA="
        ).append(
                valorCanonico(
                        receta.getNumeroReceta()
                )
        ).append(
                "\n"
        );


        contenido.append(
                "ID_CITA="
        ).append(
                datos.cita()
                        .getIdCita()
        ).append(
                "\n"
        );


        contenido.append(
                "ID_CONSULTA="
        ).append(
                datos.consultaMedica()
                        .getIdConsultaMedica()
        ).append(
                "\n"
        );


        contenido.append(
                "ID_MEDICO="
        ).append(
                datos.medico()
                        .getIdUsuario()
        ).append(
                "\n"
        );


        contenido.append(
                "CANTIDAD_MEDICAMENTOS="
        ).append(
                total
        ).append(
                "\n"
        );


        // =================================================
        // DETALLES
        // =================================================

        for (
                int i = 0;
                i < total;
                i++
        ) {

            Medicamento medicamentoCatalogo =
                    medicamentosCatalogo.get(i);


            Integer cantidad =
                    cantidades.get(i);


            if (
                    medicamentoCatalogo == null
                            ||
                            medicamentoCatalogo
                                    .getIdMedicamento() == null
                            ||
                            medicamentoCatalogo
                                    .getIdMedicamento() <= 0
            ) {

                throw new IllegalStateException(
                        "Existe un medicamento sin identificador "
                                + "válido para generar la firma V2."
                );
            }


            if (
                    cantidad == null
                            ||
                            cantidad <= 0
            ) {

                throw new IllegalStateException(
                        "Existe una cantidad inválida "
                                + "para generar la firma V2."
                );
            }


            String indicacion =
                    indicaciones != null
                            && i < indicaciones.size()
                            ? indicaciones.get(i)
                            : null;


            contenido.append(
                    "ID_MEDICAMENTO_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    medicamentoCatalogo
                            .getIdMedicamento()
            ).append(
                    "\n"
            );


            contenido.append(
                    "CANTIDAD_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    cantidad
            ).append(
                    "\n"
            );


            contenido.append(
                    "MEDICAMENTO_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            medicamentos.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "DOSIS_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            dosis.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "FRECUENCIA_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            frecuencias.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "DURACION_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            duraciones.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "INDICACIONES_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            indicacion
                    )
            );


            if (
                    i
                            <
                            total - 1
            ) {

                contenido.append(
                        "\n"
                );
            }
        }


        return contenido.toString();
    }


    // =====================================================
    // RNF-031
    // CONTENIDO CANÓNICO DE LA RECETA
    // =====================================================
    //
    // Se conserva el formato anterior para no cambiar
    // inesperadamente la validación de firmas existentes.
    //
    // =====================================================

    private String construirContenidoCanonicoReceta(
            RecetaMedica receta,
            DatosReceta datos,
            List<String> medicamentos,
            List<String> dosis,
            List<String> frecuencias,
            List<String> duraciones,
            List<String> indicaciones
    ) {

        // =================================================
        // VALIDAR RECETA
        // =================================================

        if (
                receta == null
                        ||
                        receta.getIdRecetaMedica() == null
                        ||
                        receta.getIdRecetaMedica() <= 0
        ) {

            throw new IllegalArgumentException(
                    "La receta médica debe estar guardada "
                            + "antes de generar su firma digital."
            );
        }


        // =================================================
        // VALIDAR RELACIONES
        // =================================================

        if (
                datos == null
                        ||
                        datos.cita() == null
                        ||
                        datos.consultaMedica() == null
                        ||
                        datos.medico() == null
        ) {

            throw new IllegalStateException(
                    "No fue posible construir el documento "
                            + "clínico de la receta médica."
            );
        }


        if (
                datos.cita().getIdCita() == null
                        ||
                        datos.consultaMedica()
                                .getIdConsultaMedica() == null
                        ||
                        datos.medico()
                                .getIdUsuario() == null
        ) {

            throw new IllegalStateException(
                    "La receta médica contiene "
                            + "relaciones clínicas inválidas."
            );
        }


        // =================================================
        // MEDICAMENTOS
        // =================================================

        if (
                medicamentos == null
                        ||
                        medicamentos.isEmpty()
        ) {

            throw new IllegalStateException(
                    "La receta médica no contiene "
                            + "medicamentos para firmar."
            );
        }


        // =================================================
        // CONSTRUIR CONTENIDO
        // =================================================

        StringBuilder contenido =
                new StringBuilder();


        contenido.append(
                "TIPO=RECETA_MEDICA\n"
        );


        contenido.append(
                "ID_RECETA="
        ).append(
                receta.getIdRecetaMedica()
        ).append(
                "\n"
        );


        contenido.append(
                "NUMERO_RECETA="
        ).append(
                valorCanonico(
                        receta.getNumeroReceta()
                )
        ).append(
                "\n"
        );


        contenido.append(
                "ID_CITA="
        ).append(
                datos.cita()
                        .getIdCita()
        ).append(
                "\n"
        );


        contenido.append(
                "ID_CONSULTA="
        ).append(
                datos.consultaMedica()
                        .getIdConsultaMedica()
        ).append(
                "\n"
        );


        contenido.append(
                "ID_MEDICO="
        ).append(
                datos.medico()
                        .getIdUsuario()
        ).append(
                "\n"
        );


        contenido.append(
                "CANTIDAD_MEDICAMENTOS="
        ).append(
                medicamentos.size()
        ).append(
                "\n"
        );


        // =================================================
        // DETALLE
        // =================================================

        for (
                int i = 0;
                i < medicamentos.size();
                i++
        ) {

            String indicacion =
                    indicaciones != null
                            && i < indicaciones.size()
                            ? indicaciones.get(i)
                            : null;


            contenido.append(
                    "MEDICAMENTO_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            medicamentos.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "DOSIS_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            dosis.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "FRECUENCIA_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            frecuencias.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "DURACION_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            duraciones.get(i)
                    )
            ).append(
                    "\n"
            );


            contenido.append(
                    "INDICACIONES_"
            ).append(
                    i + 1
            ).append(
                    "="
            ).append(
                    valorCanonico(
                            indicacion
                    )
            );


            if (
                    i
                            <
                            medicamentos.size() - 1
            ) {

                contenido.append(
                        "\n"
                );
            }
        }


        return contenido.toString();
    }


    // =====================================================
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
    // VALIDAR TEXTO
    // =====================================================

    private void validarTexto(
            String valor,
            String mensajeObligatorio,
            int maximo,
            String mensajeLongitud
    ) {

        if (
                valor == null
                        ||
                        valor.isBlank()
        ) {

            throw new IllegalStateException(
                    mensajeObligatorio
            );
        }


        if (
                valor.trim()
                        .length() > maximo
        ) {

            throw new IllegalStateException(
                    mensajeLongitud
            );
        }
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
            RecetaMedica receta,
            Usuario medico
    ) {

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


        auditoriaService.registrar(
                medico.getIdUsuario(),
                medico.getNombreUsuario(),
                nombreRol,
                idSucursal,
                nombreSucursal,
                MODULO_AUDITORIA,
                "RECETA_MEDICA_CREADA",
                "RECETA_MEDICA",
                receta.getIdRecetaMedica(),

                "Se creó la receta médica "
                        + receta.getNumeroReceta()
                        + " para la cita #"
                        + receta.getCita()
                        .getIdCita()
                        + "."
        );
    }


    // =====================================================
    // RECORD INTERNO
    // =====================================================

    private record DatosReceta(
            Cita cita,
            ConsultaMedica consultaMedica,
            Usuario medico
    ) {
    }
}
