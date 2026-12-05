package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.DetalleRecetaMedica;
import com.hospital.sistemahospitalario.model.RecetaMedica;
import com.hospital.sistemahospitalario.service.RecetaMedicaService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * =========================================================
 * CONTROLLER: RecetaMedicaController
 * =========================================================
 *
 * CU-08 - FA04
 *
 * Permite al médico:
 *
 * - Abrir formulario de receta.
 * - Registrar uno o varios medicamentos.
 * - Crear la receta.
 * - Consultar la receta generada.
 *
 * La seguridad real vuelve a validarse en
 * RecetaMedicaService.
 *
 * =========================================================
 *
 * INTEGRACIÓN CU-11 - FARMACIA
 *
 * El formulario utiliza el catálogo de medicamentos
 * activos y ahora envía adicionalmente:
 *
 * - ID del medicamento.
 * - Cantidad recetada.
 *
 * El Controller ya envía al Service:
 *
 * - ID del medicamento.
 * - Cantidad recetada.
 * - Datos clínicos de la receta.
 *
 * RecetaMedicaService vuelve a consultar el medicamento
 * en la base de datos y persiste:
 *
 * - medicamentoCatalogo
 * - cantidad
 *
 * =========================================================
 */
@Controller
public class RecetaMedicaController {

    // =====================================================
    // SERVICE
    // =====================================================

    private final RecetaMedicaService
            recetaMedicaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public RecetaMedicaController(
            RecetaMedicaService recetaMedicaService
    ) {

        this.recetaMedicaService =
                recetaMedicaService;
    }


    // =====================================================
    // MOSTRAR FORMULARIO
    // =====================================================

    @GetMapping(
            "/medico/citas/{idCita}/receta"
    )
    public String mostrarFormularioReceta(
            @PathVariable Long idCita,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // DATOS DE SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            "idUsuario"
                    );


            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            "idSucursalUsuario"
                    );


            // =============================================
            // VALIDAR CITA
            // =============================================

            Cita cita =
                    recetaMedicaService
                            .prepararCitaParaReceta(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );


            model.addAttribute(
                    "cita",
                    cita
            );


            // =============================================
            // CU-11
            // CATÁLOGO DE MEDICAMENTOS ACTIVOS
            // =============================================

            model.addAttribute(
                    "medicamentosCatalogo",
                    recetaMedicaService
                            .listarMedicamentosActivos()
            );


            // =============================================
            // DATOS DEL MÉDICO
            // =============================================

            agregarDatosMedico(
                    session,
                    model
            );


            return "medico/receta";

        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );


            return "redirect:/medico";
        }
    }


    // =====================================================
    // CREAR RECETA
    // =====================================================
    //
    // CU-08 + INTEGRACIÓN CU-11
    //
    // Ahora recibimos:
    //
    // - idMedicamento
    // - medicamento
    // - cantidad
    // - dosis
    // - frecuencia
    // - duración
    // - indicaciones
    //
    // idMedicamento y cantidad se envían al Service para
    // que sean validados nuevamente y persistidos.
    //
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/receta"
    )
    public String crearReceta(
            @PathVariable Long idCita,


            // =============================================
            // CU-11
            // ID DEL MEDICAMENTO DEL CATÁLOGO
            // =============================================

            @RequestParam(
                    name = "idMedicamento",
                    required = false
            )
            List<Long> idsMedicamento,


            // =============================================
            // TEXTO CLÍNICO DEL MEDICAMENTO
            // =============================================
            //
            // Se mantiene temporalmente para compatibilidad
            // con CU-08 y firma digital.
            //
            // El Service NO confía en este valor como
            // fuente de verdad.
            //
            // =============================================

            @RequestParam(
                    name = "medicamento",
                    required = false
            )
            List<String> medicamentos,


            // =============================================
            // CU-11
            // CANTIDAD RECETADA
            // =============================================

            @RequestParam(
                    name = "cantidad",
                    required = false
            )
            List<Integer> cantidades,


            // =============================================
            // DOSIS
            // =============================================

            @RequestParam(
                    name = "dosis",
                    required = false
            )
            List<String> dosis,


            // =============================================
            // FRECUENCIA
            // =============================================

            @RequestParam(
                    name = "frecuencia",
                    required = false
            )
            List<String> frecuencias,


            // =============================================
            // DURACIÓN
            // =============================================

            @RequestParam(
                    name = "duracion",
                    required = false
            )
            List<String> duraciones,


            // =============================================
            // INDICACIONES
            // =============================================

            @RequestParam(
                    name = "indicaciones",
                    required = false
            )
            List<String> indicaciones,


            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            "idUsuario"
                    );


            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            "idSucursalUsuario"
                    );


            // =============================================
            // VALIDAR ESTRUCTURA CU-11
            // =============================================
            //
            // Esta validación sirve como primera barrera.
            //
            // La validación de seguridad y negocio definitiva
            // vuelve a realizarse en RecetaMedicaService.
            //
            // =============================================

            validarDatosFarmacia(
                    idsMedicamento,
                    cantidades,
                    medicamentos
            );


            // =============================================
            // CREAR RECETA
            // CU-08 + CU-11
            // =============================================
            //
            // Se utiliza el nuevo método del Service.
            //
            // El Service NO confía en el nombre recibido
            // desde el navegador: vuelve a consultar cada
            // medicamento por su ID y valida que esté activo.
            //
            // =============================================

            RecetaMedica receta =
                    recetaMedicaService
                            .crearReceta(
                                    idCita,
                                    idMedico,
                                    idSucursal,
                                    idsMedicamento,
                                    cantidades,
                                    medicamentos,
                                    dosis,
                                    frecuencias,
                                    duraciones,
                                    indicaciones
                            );


            // =============================================
            // ÉXITO
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeExito",
                            "Receta médica "
                                    + receta.getNumeroReceta()
                                    + " creada correctamente."
                    );


            return "redirect:/medico/recetas/"
                    + receta.getIdRecetaMedica();


        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            // =============================================
            // ERROR
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );


            // =============================================
            // RESTAURAR DATOS DEL FORMULARIO
            // =============================================

            redirectAttributes
                    .addFlashAttribute(
                            "idsMedicamentoIngresados",
                            idsMedicamento
                    );


            redirectAttributes
                    .addFlashAttribute(
                            "medicamentosIngresados",
                            medicamentos
                    );


            redirectAttributes
                    .addFlashAttribute(
                            "cantidadesIngresadas",
                            cantidades
                    );


            redirectAttributes
                    .addFlashAttribute(
                            "dosisIngresadas",
                            dosis
                    );


            redirectAttributes
                    .addFlashAttribute(
                            "frecuenciasIngresadas",
                            frecuencias
                    );


            redirectAttributes
                    .addFlashAttribute(
                            "duracionesIngresadas",
                            duraciones
                    );


            redirectAttributes
                    .addFlashAttribute(
                            "indicacionesIngresadas",
                            indicaciones
                    );


            return "redirect:/medico/citas/"
                    + idCita
                    + "/receta";
        }
    }


    // =====================================================
    // CU-11
    // VALIDAR DATOS RECIBIDOS DESDE EL FORMULARIO
    // =====================================================
    //
    // Primera barrera para evitar listas desalineadas.
    //
    // Ejemplo inválido:
    //
    // 2 medicamentos
    // 1 cantidad
    //
    // La validación definitiva sigue estando en el Service.
    //
    // =====================================================

    private void validarDatosFarmacia(
            List<Long> idsMedicamento,
            List<Integer> cantidades,
            List<String> medicamentos
    ) {

        // =================================================
        // EXISTENCIA DE LISTAS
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


        if (
                medicamentos == null
                        ||
                        medicamentos.isEmpty()
        ) {

            throw new IllegalStateException(
                    "La información de medicamentos "
                            + "está incompleta."
            );
        }


        // =================================================
        // MISMA CANTIDAD DE ELEMENTOS
        // =================================================

        int total =
                idsMedicamento.size();


        if (
                cantidades.size() != total
                        ||
                        medicamentos.size() != total
        ) {

            throw new IllegalStateException(
                    "La información de los medicamentos "
                            + "está incompleta o fue manipulada."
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
        }
    }


    // =====================================================
    // VER RECETA
    // =====================================================

    @GetMapping(
            "/medico/recetas/{idReceta}"
    )
    public String verReceta(
            @PathVariable Long idReceta,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico =
                    obtenerIdSesion(
                            session,
                            "idUsuario"
                    );


            Long idSucursal =
                    obtenerIdSesion(
                            session,
                            "idSucursalUsuario"
                    );


            // =============================================
            // RECETA SEGURA
            // =============================================

            RecetaMedica receta =
                    recetaMedicaService
                            .buscarRecetaDelMedico(
                                    idReceta,
                                    idMedico,
                                    idSucursal
                            );


            // =============================================
            // MEDICAMENTOS
            // =============================================

            List<DetalleRecetaMedica> detalles =
                    recetaMedicaService
                            .listarDetallesReceta(
                                    idReceta,
                                    idMedico,
                                    idSucursal
                            );


            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "receta",
                    receta
            );


            model.addAttribute(
                    "detalles",
                    detalles
            );


            agregarDatosMedico(
                    session,
                    model
            );


            return "medico/receta-generada";


        } catch (
                IllegalArgumentException
                |
                IllegalStateException ex
        ) {

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );


            return "redirect:/medico";
        }
    }


    // =====================================================
    // OBTENER ID DESDE SESIÓN
    // =====================================================

    private Long obtenerIdSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "La sesión del usuario no es válida."
            );
        }


        Object valor =
                session.getAttribute(
                        nombreAtributo
                );


        if (valor == null) {

            throw new IllegalStateException(
                    "La sesión ha expirado. "
                            + "Debe iniciar sesión nuevamente."
            );
        }


        // =================================================
        // LONG
        // =================================================

        if (valor instanceof Long valorLong) {

            if (valorLong <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }


            return valorLong;
        }


        // =================================================
        // OTRO NUMBER
        // =================================================

        if (valor instanceof Number numero) {

            long resultado =
                    numero.longValue();


            if (resultado <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }


            return resultado;
        }


        // =================================================
        // STRING
        // =================================================

        try {

            long resultado =
                    Long.parseLong(
                            valor.toString()
                    );


            if (resultado <= 0) {

                throw new IllegalStateException(
                        "La información de sesión no es válida."
                );
            }


            return resultado;


        } catch (NumberFormatException ex) {

            throw new IllegalStateException(
                    "La información de sesión no es válida."
            );
        }
    }


    // =====================================================
    // DATOS DEL MÉDICO PARA HTML
    // =====================================================

    private void agregarDatosMedico(
            HttpSession session,
            Model model
    ) {

        Object nombre =
                session.getAttribute(
                        "nombreCompleto"
                );


        Object usuario =
                session.getAttribute(
                        "nombreUsuario"
                );


        model.addAttribute(
                "nombreMedico",
                nombre != null
                        ? nombre.toString()
                        : "Médico"
        );


        model.addAttribute(
                "usuarioMedico",
                usuario != null
                        ? usuario.toString()
                        : ""
        );
    }
}