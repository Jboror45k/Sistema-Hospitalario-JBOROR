package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.ConsultaMedica;
import com.hospital.sistemahospitalario.model.SignoVital;

import com.hospital.sistemahospitalario.service.ConsultaMedicaService;
import com.hospital.sistemahospitalario.service.MedicoService;
import com.hospital.sistemahospitalario.service.SignoVitalService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * =========================================================
 * CONTROLLER: Médico
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * Permite:
 *
 * - Visualizar el panel médico.
 * - Visualizar pacientes en espera.
 * - Visualizar pacientes en consulta.
 * - Visualizar evaluados pendientes de cierre.
 * - Iniciar una consulta.
 * - Marcar No Asistió.
 * - Abrir el formulario clínico.
 * - Visualizar signos vitales.
 * - Guardar una consulta EN_CURSO.
 * - Finalizar la consulta médica.
 * - Finalizar definitivamente la atención.
 *
 * SEGURIDAD:
 *
 * /medico/**
 *
 * está protegido mediante MedicoInterceptor.
 *
 * Además, MedicoService y ConsultaMedicaService
 * vuelven a validar:
 *
 * - Médico.
 * - Estado activo.
 * - Rol.
 * - Sucursal.
 * - Especialidad.
 * - Cita asignada.
 * - Estado de la cita.
 * - Signos vitales.
 *
 * =========================================================
 */
@Controller
public class MedicoController {

    // =====================================================
    // SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String SESION_NOMBRE_COMPLETO =
            "nombreCompleto";

    private static final String SESION_NOMBRE_USUARIO =
            "nombreUsuario";

    // =====================================================
    // SERVICIOS
    // =====================================================

    private final MedicoService medicoService;

    private final ConsultaMedicaService
            consultaMedicaService;

    private final SignoVitalService
            signoVitalService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public MedicoController(
            MedicoService medicoService,
            ConsultaMedicaService consultaMedicaService,
            SignoVitalService signoVitalService
    ) {

        this.medicoService =
                medicoService;

        this.consultaMedicaService =
                consultaMedicaService;

        this.signoVitalService =
                signoVitalService;
    }

    // =====================================================
    // CU-08
    // PANEL DEL MÉDICO
    // =====================================================

    @GetMapping("/medico")
    public String mostrarPanel(
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // DATOS DE SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdUsuario(
                            session
                    );

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            // =============================================
            // VALIDAR MÉDICO Y OBTENER CITAS
            // =============================================

            List<Cita> citasPanel =
                    medicoService
                            .listarCitasPanel(
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // SEPARAR LAS TRES COLAS
            // =============================================

            List<Cita> citasEnEspera =
                    medicoService
                            .obtenerCitasEnEspera(
                                    citasPanel
                            );

            List<Cita> citasEnConsulta =
                    medicoService
                            .obtenerCitasEnConsulta(
                                    citasPanel
                            );

            List<Cita> citasEvaluadas =
                    medicoService
                            .obtenerCitasEvaluadasPendientes(
                                    citasPanel
                            );

            // =============================================
            // ENVIAR LISTAS
            // =============================================

            model.addAttribute(
                    "citasEnEspera",
                    citasEnEspera
            );

            model.addAttribute(
                    "citasEnConsulta",
                    citasEnConsulta
            );

            model.addAttribute(
                    "citasEvaluadas",
                    citasEvaluadas
            );

            // =============================================
            // CABECERA DEL MÉDICO
            // =============================================

            agregarDatosMedicoCabecera(
                    session,
                    model
            );

            return "medico/panel";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/login";
        }
    }

    // =====================================================
    // CU-08
    // INICIAR CONSULTA
    //
    // ESPERA_CONSULTA
    //      ↓
    // CONSULTA_MEDICA
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/iniciar"
    )
    public String iniciarConsulta(
            @PathVariable Long idCita,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdUsuario(
                            session
                    );

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            // =============================================
            // INICIAR CONSULTA
            // =============================================

            Cita cita =
                    medicoService
                            .iniciarConsulta(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // PACIENTE
            // =============================================

            String nombrePaciente =
                    obtenerNombrePaciente(
                            cita
                    );

            // =============================================
            // MENSAJE
            // =============================================

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Consulta médica iniciada para paciente "
                            + nombrePaciente
                            + "."
            );

            // =============================================
            // TTS
            //
            // Solo se envían estos datos después de que
            // la transición fue guardada correctamente.
            // =============================================

            redirectAttributes.addFlashAttribute(
                    "reproducirTts",
                    true
            );

            redirectAttributes.addFlashAttribute(
                    "ttsTurno",
                    cita.getIdCita()
            );

            redirectAttributes.addFlashAttribute(
                    "ttsPaciente",
                    nombrePaciente
            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return "redirect:/medico";
    }

    // =====================================================
    // CU-08 - FA06
    // NO ASISTIÓ
    //
    // ESPERA_CONSULTA
    //      ↓
    // NO_ASISTIO
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/no-asistio"
    )
    public String marcarNoAsistio(
            @PathVariable Long idCita,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idMedico =
                    obtenerIdUsuario(
                            session
                    );

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            Cita cita =
                    medicoService
                            .marcarNoAsistio(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Cita #"
                            + cita.getIdCita()
                            + " marcada como No Asistió."
            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        return "redirect:/medico";
    }

    // =====================================================
    // CU-08
    // VER / COMPLETAR CONSULTA
    // =====================================================

    @GetMapping(
            "/medico/citas/{idCita}/consulta"
    )
    public String mostrarConsulta(
            @PathVariable Long idCita,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdUsuario(
                            session
                    );

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            // =============================================
            // PREPARAR CONSULTA
            //
            // Valida:
            //
            // - médico
            // - sucursal
            // - cita
            // - estado CONSULTA_MEDICA
            // - signos vitales existentes
            // =============================================

            ConsultaMedica consultaMedica =
                    consultaMedicaService
                            .prepararConsultaParaFormulario(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // SIGNOS VITALES
            // =============================================

            SignoVital signosVitales =
                    signoVitalService
                            .buscarPorCita(
                                    idCita
                            );

            // =============================================
            // CITA
            // =============================================

            Cita cita =
                    consultaMedica
                            .getCita();

            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "cita",
                    cita
            );

            model.addAttribute(
                    "signosVitales",
                    signosVitales
            );

            model.addAttribute(
                    "consultaMedica",
                    consultaMedica
            );

            agregarDatosMedicoCabecera(
                    session,
                    model
            );

            return "medico/consulta";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/medico";
        }
    }

    // =====================================================
    // CU-08
    // GUARDAR CONSULTA EN CURSO
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/consulta/guardar"
    )
    public String guardarConsulta(
            @PathVariable Long idCita,

            @Valid
            ConsultaMedica consultaMedica,

            BindingResult bindingResult,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        Long idMedico;
        Long idSucursal;

        // =================================================
        // VALIDAR SESIÓN
        // =================================================

        try {

            idMedico =
                    obtenerIdUsuario(
                            session
                    );

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/login";
        }

        // =================================================
        // VALIDACIONES DE BEAN VALIDATION
        // =================================================

        if (bindingResult.hasErrors()) {

            return mostrarFormularioConDatos(
                    idCita,
                    idMedico,
                    idSucursal,
                    consultaMedica,
                    session,
                    model,
                    "Revise los campos obligatorios "
                            + "de la consulta médica."
            );
        }

        // =================================================
        // GUARDAR
        // =================================================

        try {

            consultaMedicaService
                    .guardarEnCurso(
                            idCita,
                            idMedico,
                            idSucursal,
                            consultaMedica
                    );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La consulta médica fue guardada correctamente."
            );

            return "redirect:/medico/citas/"
                    + idCita
                    + "/consulta";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            return mostrarFormularioConDatos(
                    idCita,
                    idMedico,
                    idSucursal,
                    consultaMedica,
                    session,
                    model,
                    ex.getMessage()
            );
        }
    }

    // =====================================================
    // CU-08
    // FINALIZAR CONSULTA
    //
    // ConsultaMedica:
    // EN_CURSO
    //      ↓
    // FINALIZADA
    //
    // Cita:
    // CONSULTA_MEDICA
    //      ↓
    // EVALUADA_PENDIENTE_CIERRE
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/consulta/finalizar"
    )
    public String finalizarConsulta(
            @PathVariable Long idCita,

            @Valid
            ConsultaMedica consultaMedica,

            BindingResult bindingResult,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        Long idMedico;
        Long idSucursal;

        // =================================================
        // SESIÓN
        // =================================================

        try {

            idMedico =
                    obtenerIdUsuario(
                            session
                    );

            idSucursal =
                    obtenerIdSucursal(
                            session
                    );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/login";
        }

        // =================================================
        // FA05 - DIAGNÓSTICO OBLIGATORIO PARA FINALIZAR
        // =================================================
        //
        // Se valida de forma explícita antes del resto de
        // Bean Validation para mostrar exactamente el mensaje
        // requerido por el CU-08.
        // =================================================

        if (consultaMedica.getDiagnostico() == null
                || consultaMedica.getDiagnostico().isBlank()) {

            return mostrarFormularioConDatos(
                    idCita,
                    idMedico,
                    idSucursal,
                    consultaMedica,
                    session,
                    model,
                    "No es posible finalizar la consulta sin registrar "
                            + "un diagnóstico. El campo Diagnóstico es obligatorio."
            );
        }

        // =================================================
        // BEAN VALIDATION
        // =================================================

        if (bindingResult.hasErrors()) {

            return mostrarFormularioConDatos(
                    idCita,
                    idMedico,
                    idSucursal,
                    consultaMedica,
                    session,
                    model,
                    "Debe completar todos los campos obligatorios "
                            + "para cerrar la consulta."
            );
        }

        // =================================================
        // FINALIZAR CONSULTA CLÍNICA
        // =================================================

        try {

            consultaMedicaService
                    .finalizarConsulta(
                            idCita,
                            idMedico,
                            idSucursal,
                            consultaMedica
                    );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "La consulta ha sido finalizada exitosamente. "
                            + "El paciente puede proceder a las siguientes "
                            + "indicaciones médicas."
            );

            return "redirect:/medico";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            return mostrarFormularioConDatos(
                    idCita,
                    idMedico,
                    idSucursal,
                    consultaMedica,
                    session,
                    model,
                    ex.getMessage()
            );
        }
    }

    // =====================================================
    // CU-08
    // FINALIZAR ATENCIÓN
    //
    // IMPORTANTE:
    //
    // Esta operación NO es lo mismo que finalizar
    // la consulta médica.
    //
    // La consulta clínica ya debe estar FINALIZADA.
    //
    // Cita:
    //
    // EVALUADA_PENDIENTE_CIERRE
    //          ↓
    // ATENCION_FINALIZADA
    // =====================================================

    @PostMapping(
            "/medico/citas/{idCita}/finalizar-atencion"
    )
    public String finalizarAtencion(
            @PathVariable Long idCita,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // SESIÓN
            // =============================================

            Long idMedico =
                    obtenerIdUsuario(
                            session
                    );

            Long idSucursal =
                    obtenerIdSucursal(
                            session
                    );

            // =============================================
            // FINALIZAR ATENCIÓN
            //
            // MedicoService valida:
            //
            // - médico activo
            // - rol Médico
            // - sucursal
            // - cita asignada
            // - estado EVALUADA_PENDIENTE_CIERRE
            // - consulta existente
            // - consulta FINALIZADA
            // - consulta perteneciente al médico
            // =============================================

            Cita cita =
                    medicoService
                            .finalizarAtencion(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );

            // =============================================
            // MENSAJE DEL CU-08
            // =============================================

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Atención finalizada para cita #"
                            + cita.getIdCita()
                            + "."
            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );
        }

        // =============================================
        // VOLVER AL PANEL
        //
        // ATENCION_FINALIZADA ya no pertenece a las
        // tres colas visibles del panel médico.
        // =============================================

        return "redirect:/medico";
    }

    // =====================================================
    // RECARGAR FORMULARIO CON DATOS
    //
    // Se utiliza cuando:
    //
    // - Bean Validation falla.
    // - Falta diagnóstico.
    // - Diagnóstico tiene menos de 10 caracteres.
    // - Ocurre otra validación clínica.
    //
    // Mantiene lo escrito por el médico.
    // =====================================================

    private String mostrarFormularioConDatos(
            Long idCita,
            Long idMedico,
            Long idSucursal,
            ConsultaMedica formulario,
            HttpSession session,
            Model model,
            String mensajeError
    ) {

        try {

            // =============================================
            // VOLVER A VALIDAR CITA / MÉDICO / SIGNOS
            // =============================================

            ConsultaMedica consultaSegura =
                    consultaMedicaService
                            .prepararConsultaParaFormulario(
                                    idCita,
                                    idMedico,
                                    idSucursal
                            );

            SignoVital signosVitales =
                    signoVitalService
                            .buscarPorCita(
                                    idCita
                            );

            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "cita",
                    consultaSegura.getCita()
            );

            model.addAttribute(
                    "signosVitales",
                    signosVitales
            );

            /*
             * Se devuelve el formulario recibido para
             * no borrar lo que el médico ya escribió.
             */
            model.addAttribute(
                    "consultaMedica",
                    formulario
            );

            model.addAttribute(
                    "mensajeError",
                    mensajeError
            );

            agregarDatosMedicoCabecera(
                    session,
                    model
            );

            return "medico/consulta";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/medico";
        }
    }

    // =====================================================
    // NOMBRE DEL PACIENTE
    // =====================================================

    private String obtenerNombrePaciente(
            Cita cita
    ) {

        if (cita == null
                ||
                cita.getPaciente() == null
                ||
                cita.getPaciente()
                        .getNombreCompleto() == null
                ||
                cita.getPaciente()
                        .getNombreCompleto()
                        .isBlank()) {

            return "Paciente";
        }

        return cita
                .getPaciente()
                .getNombreCompleto()
                .trim();
    }

    // =====================================================
    // ID DEL MÉDICO DESDE SESIÓN
    // =====================================================

    private Long obtenerIdUsuario(
            HttpSession session
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "Su sesión ha expirado por inactividad. "
                            + "Por favor, inicie sesión nuevamente."
            );
        }

        Object idUsuarioSesion =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

        if (!(idUsuarioSesion instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "Su sesión ha expirado por inactividad. "
                            + "Por favor, inicie sesión nuevamente."
            );
        }

        return numero.longValue();
    }

    // =====================================================
    // SUCURSAL DESDE SESIÓN
    // =====================================================

    private Long obtenerIdSucursal(
            HttpSession session
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "Su sesión ha expirado por inactividad. "
                            + "Por favor, inicie sesión nuevamente."
            );
        }

        Object idSucursalSesion =
                session.getAttribute(
                        SESION_ID_SUCURSAL
                );

        if (!(idSucursalSesion instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new IllegalStateException(
                    "No fue posible identificar la sucursal "
                            + "del médico autenticado."
            );
        }

        return numero.longValue();
    }

    // =====================================================
    // DATOS DEL MÉDICO PARA LAS VISTAS
    // =====================================================

    private void agregarDatosMedicoCabecera(
            HttpSession session,
            Model model
    ) {

        model.addAttribute(
                "nombreMedico",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_COMPLETO,
                        "Médico"
                )
        );

        model.addAttribute(
                "usuarioMedico",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_USUARIO,
                        ""
                )
        );
    }

    // =====================================================
    // OBTENER TEXTO DESDE SESIÓN
    // =====================================================

    private String obtenerTextoSesion(
            HttpSession session,
            String nombreAtributo,
            String valorPredeterminado
    ) {

        if (session == null) {

            return valorPredeterminado;
        }

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (valor == null
                ||
                valor.toString()
                        .isBlank()) {

            return valorPredeterminado;
        }

        return valor
                .toString()
                .trim();
    }
}