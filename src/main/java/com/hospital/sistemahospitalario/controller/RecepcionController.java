package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.recepcion.RecepcionBusquedaDTO;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Cita.EstadoCita;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.service.AuditoriaService;
import com.hospital.sistemahospitalario.service.RecepcionCitaService;

import jakarta.servlet.http.HttpSession;

import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.stereotype.Controller;

import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CONTROLLER: RecepcionController
 * =========================================================
 *
 * CU-05:
 * Recepción y Verificación de Cita.
 *
 * Responsabilidades:
 *
 * - Mostrar pantalla de recepción.
 * - Mostrar datos del recepcionista autenticado.
 * - Buscar cita por número.
 * - Buscar paciente/citas mediante DPI.
 * - Diferenciar flujos alternos.
 * - Registrar llegada.
 * - FA01 / FA08: clasificar emergencia.
 * - FA07: reasignar médico.
 * - FA09: manejar conflictos de concurrencia.
 *
 * El acceso a /recepcion/** se encuentra protegido
 * mediante RecepcionInterceptor.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/recepcion")
public class RecepcionController {

    // =====================================================
    // DATOS DE SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_NOMBRE_COMPLETO =
            "nombreCompleto";

    private static final String SESION_NOMBRE_USUARIO =
            "nombreUsuario";

    private static final String SESION_ROL =
            "rolUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String SESION_NOMBRE_SUCURSAL =
            "nombreSucursalUsuario";

    // =====================================================
    // DEPENDENCIA
    // =====================================================

    private final RecepcionCitaService recepcionCitaService;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public RecepcionController(
            RecepcionCitaService recepcionCitaService,
            AuditoriaService auditoriaService
    ) {

        this.recepcionCitaService =
                recepcionCitaService;

        this.auditoriaService =
                auditoriaService;
    }

    // =====================================================
    // DATOS DEL RECEPCIONISTA AUTENTICADO
    // =====================================================

    @ModelAttribute
    public void cargarDatosRecepcionista(
            HttpSession session,
            Model model
    ) {

        // =================================================
        // ID
        // =================================================

        model.addAttribute(
                "idRecepcionista",
                obtenerLongSesion(
                        session,
                        SESION_ID_USUARIO
                )
        );

        // =================================================
        // NOMBRE
        // =================================================

        model.addAttribute(
                "nombreRecepcionista",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_COMPLETO,
                        "Recepcionista"
                )
        );

        // =================================================
        // USUARIO
        // =================================================

        model.addAttribute(
                "usuarioRecepcionista",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_USUARIO,
                        ""
                )
        );

        // =================================================
        // ROL
        // =================================================

        model.addAttribute(
                "rolRecepcionista",
                obtenerTextoSesion(
                        session,
                        SESION_ROL,
                        "Recepcionista"
                )
        );

        // =================================================
        // ID SUCURSAL
        // =================================================

        model.addAttribute(
                "idSucursalRecepcionista",
                obtenerLongSesion(
                        session,
                        SESION_ID_SUCURSAL
                )
        );

        // =================================================
        // NOMBRE SUCURSAL
        // =================================================

        model.addAttribute(
                "sucursalRecepcionista",
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_SUCURSAL,
                        "Sin sucursal asignada"
                )
        );
    }

    // =====================================================
    // PANTALLA PRINCIPAL
    // =====================================================

    @GetMapping
    public String mostrarRecepcion(
            Model model
    ) {

        model.addAttribute(
                "busqueda",
                new RecepcionBusquedaDTO()
        );

        return "recepcion/recepcion";
    }

    // =====================================================
    // BUSCAR CITA
    // =====================================================

    @PostMapping("/buscar")
    public String buscarCita(

            @ModelAttribute("busqueda")
            RecepcionBusquedaDTO busqueda,

            HttpSession session,

            Model model
    ) {

        // =================================================
        // VALIDAR DTO
        // =================================================

        if (busqueda == null) {

            model.addAttribute(
                    "busqueda",
                    new RecepcionBusquedaDTO()
            );

            model.addAttribute(
                    "mensajeError",
                    "Debe ingresar un número de cita o DPI para buscar."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // BUSCAR POR NÚMERO
        // =================================================

        if (busqueda.buscarPorNumeroCita()) {

            return buscarPorNumeroCita(
                    busqueda,
                    session,
                    model
            );
        }

        // =================================================
        // BUSCAR POR DPI
        // =================================================

        if (busqueda.buscarPorDpi()) {

            return buscarPorDpi(
                    busqueda,
                    session,
                    model
            );
        }

        // =================================================
        // TIPO INVÁLIDO
        // =================================================

        model.addAttribute(
                "mensajeError",
                "Debe seleccionar un tipo de búsqueda válido."
        );

        return "recepcion/recepcion";
    }

    // =====================================================
    // FA01 / FA08
    // CLASIFICAR COMO EMERGENCIA
    // =====================================================

    @PostMapping(
            "/citas/{idCita}/clasificar-emergencia"
    )
    public String clasificarComoEmergencia(

            @PathVariable
            Long idCita,

            HttpSession session,

            Model model
    ) {

        model.addAttribute(
                "busqueda",
                new RecepcionBusquedaDTO()
        );

        try {

            Long idSucursal =
                    obtenerIdSucursalObligatoria(
                            session
                    );

            // =============================================
            // BUSCAR CITA
            // =============================================

            Cita citaActual =
                    recepcionCitaService
                            .buscarPorNumeroCita(
                                    idCita,
                                    idSucursal
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "La cita indicada no existe."
                                    )
                            );

            // =============================================
            // SEGURIDAD POR SUCURSAL
            // =============================================

            validarSucursalRecepcionista(
                    citaActual,
                    session
            );

            // =============================================
            // CLASIFICAR
            // =============================================

            Cita citaActualizada =
                    recepcionCitaService
                            .clasificarComoEmergencia(
                                    idCita,
                                    idSucursal
                            );

            registrarAuditoriaRecepcion(
                    session,
                    "CLASIFICAR_EMERGENCIA",
                    citaActualizada,
                    "La cita #"
                            + citaActualizada.getIdCita()
                            + " fue clasificada con prioridad de EMERGENCIA."
            );

            // =============================================
            // MOSTRAR CITA
            // =============================================

            model.addAttribute(
                    "cita",
                    citaActualizada
            );

            model.addAttribute(
                    "resultadoEncontrado",
                    true
            );

            model.addAttribute(
                    "esEmergencia",
                    true
            );

            String nombrePaciente =
                    obtenerNombrePaciente(
                            citaActualizada
                    );

            // =============================================
            // MENSAJE FA01
            // =============================================

            model.addAttribute(
                    "mensajeExito",
                    "Paciente "
                            + nombrePaciente
                            + " registrado con prioridad de EMERGENCIA. "
                            + "El paciente debe pasar directamente "
                            + "a toma de signos vitales."
            );

            configurarEstadoCita(
                    citaActualizada,
                    model
            );

            return "recepcion/recepcion";

        } catch (
                OptimisticLockingFailureException ex
        ) {

            // =============================================
            // FA09
            // =============================================

            cargarCitaActual(
                    idCita,
                    session,
                    model
            );

            model.addAttribute(
                    "mensajeError",
                    "Operación no permitida. "
                            + "La cita fue actualizada por otro usuario. "
                            + "Verifique el estado actual e intente nuevamente."
            );

            return "recepcion/recepcion";

        } catch (
                IllegalStateException ex
        ) {

            cargarCitaActual(
                    idCita,
                    session,
                    model
            );

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "recepcion/recepcion";

        } catch (
                IllegalArgumentException ex
        ) {

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "recepcion/recepcion";

        } catch (
                Exception ex
        ) {

            cargarCitaActual(
                    idCita,
                    session,
                    model
            );

            model.addAttribute(
                    "mensajeError",
                    "Error al clasificar la cita como emergencia."
            );

            return "recepcion/recepcion";
        }
    }

    // =====================================================
    // FA07
    // MOSTRAR REASIGNACIÓN
    // =====================================================

    @GetMapping(
            "/citas/{idCita}/reasignar-medico"
    )
    public String mostrarReasignacionMedico(

            @PathVariable
            Long idCita,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idSucursal =
                    obtenerIdSucursalObligatoria(
                            session
                    );

            // =============================================
            // BUSCAR CITA
            // =============================================

            Cita cita =
                    recepcionCitaService
                            .buscarPorNumeroCita(
                                    idCita,
                                    idSucursal
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "La cita indicada no existe."
                                    )
                            );

            // =============================================
            // SEGURIDAD POR SUCURSAL
            // =============================================

            validarSucursalRecepcionista(
                    cita,
                    session
            );

            // =============================================
            // MÉDICOS DISPONIBLES
            // =============================================

            List<Usuario> medicosDisponibles =
                    recepcionCitaService
                            .buscarMedicosDisponiblesParaReasignacion(
                                    idCita,
                                    idSucursal
                            );

            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "cita",
                    cita
            );

            model.addAttribute(
                    "medicosDisponibles",
                    medicosDisponibles
            );

            model.addAttribute(
                    "sinMedicosDisponibles",
                    medicosDisponibles.isEmpty()
            );

            return "recepcion/reasignar-medico";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "redirect:/recepcion";

        } catch (
                Exception ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No fue posible cargar la reasignación "
                            + "del médico."
            );

            return "redirect:/recepcion";
        }
    }

    // =====================================================
    // FA07
    // CONFIRMAR REASIGNACIÓN
    // =====================================================

    @PostMapping(
            "/citas/{idCita}/reasignar-medico"
    )
    public String confirmarReasignacionMedico(

            @PathVariable
            Long idCita,

            @RequestParam(
                    name = "idNuevoMedico",
                    required = false
            )
            String idNuevoMedicoTexto,

            @RequestParam(
                    name = "notaReasignacion",
                    required = false
            )
            String notaReasignacion,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        try {

            Long idSucursal =
                    obtenerIdSucursalObligatoria(
                            session
                    );

            // =============================================
            // VALIDAR ID
            // =============================================

            Long idNuevoMedico =
                    convertirIdPositivo(
                            idNuevoMedicoTexto,
                            "Debe seleccionar un médico válido."
                    );

            // =============================================
            // BUSCAR CITA
            // =============================================

            Cita cita =
                    recepcionCitaService
                            .buscarPorNumeroCita(
                                    idCita,
                                    idSucursal
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "La cita indicada no existe."
                                    )
                            );

            // =============================================
            // SEGURIDAD POR SUCURSAL
            // =============================================

            validarSucursalRecepcionista(
                    cita,
                    session
            );

            // =============================================
            // REASIGNAR
            // =============================================

            Cita citaActualizada =
                    recepcionCitaService
                            .reasignarMedico(
                                    idCita,
                                    idNuevoMedico,
                                    notaReasignacion,
                                    idSucursal
                            );

            registrarAuditoriaRecepcion(
                    session,
                    "REASIGNAR_MEDICO",
                    citaActualizada,
                    "La cita #"
                            + citaActualizada.getIdCita()
                            + " fue reasignada al médico con ID "
                            + idNuevoMedico
                            + "."
            );

            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Médico reasignado correctamente."
            );

            return "redirect:/recepcion";

        } catch (
                OptimisticLockingFailureException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "Operación no permitida. "
                            + "La cita fue actualizada por otro usuario. "
                            + "Verifique el estado actual e intente nuevamente."
            );

            return "redirect:/recepcion/citas/"
                    + idCita
                    + "/reasignar-medico";

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            redirectAttributes.addFlashAttribute(
                    "notaReasignacion",
                    notaReasignacion
            );

            return "redirect:/recepcion/citas/"
                    + idCita
                    + "/reasignar-medico";

        } catch (
                Exception ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No fue posible realizar la reasignación "
                            + "del médico."
            );

            return "redirect:/recepcion/citas/"
                    + idCita
                    + "/reasignar-medico";
        }
    }

    // =====================================================
    // REGISTRAR LLEGADA
    // FLUJO NORMAL / FA08
    // =====================================================

    @PostMapping(
            "/citas/{idCita}/registrar-llegada"
    )
    public String registrarLlegada(

            @PathVariable
            Long idCita,

            HttpSession session,

            Model model
    ) {

        model.addAttribute(
                "busqueda",
                new RecepcionBusquedaDTO()
        );

        try {

            Long idSucursal =
                    obtenerIdSucursalObligatoria(
                            session
                    );

            // =============================================
            // BUSCAR CITA ANTES DE MODIFICAR
            // =============================================

            Cita citaAntes =
                    recepcionCitaService
                            .buscarPorNumeroCita(
                                    idCita,
                                    idSucursal
                            )
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "La cita indicada no existe."
                                    )
                            );

            // =============================================
            // SEGURIDAD POR SUCURSAL
            // =============================================

            validarSucursalRecepcionista(
                    citaAntes,
                    session
            );

            // =============================================
            // REGISTRAR LLEGADA
            // =============================================

            Cita citaActualizada =
                    recepcionCitaService
                            .registrarLlegada(
                                    idCita,
                                    idSucursal
                            );

            registrarAuditoriaRecepcion(
                    session,
                    "REGISTRAR_LLEGADA",
                    citaActualizada,
                    "Se registró la llegada del paciente para la cita #"
                            + citaActualizada.getIdCita()
                            + "."
            );

            // =============================================
            // MOSTRAR CITA ACTUALIZADA
            // =============================================

            model.addAttribute(
                    "cita",
                    citaActualizada
            );

            model.addAttribute(
                    "resultadoEncontrado",
                    true
            );

            // =============================================
            // FA08
            // EMERGENCIA
            // =============================================

            if (citaActualizada.esEmergencia()) {

                String nombrePaciente =
                        obtenerNombrePaciente(
                                citaActualizada
                        );

                model.addAttribute(
                        "mensajeExito",
                        "Paciente "
                                + nombrePaciente
                                + " registrado con prioridad de EMERGENCIA. "
                                + "El paciente debe pasar directamente "
                                + "a toma de signos vitales."
                );

                model.addAttribute(
                        "mostrarSignosVitalesUrgente",
                        true
                );

            } else {

                // =========================================
                // FLUJO NORMAL
                // =========================================

                String nombrePaciente =
                        obtenerNombrePaciente(
                                citaActualizada
                        );

                model.addAttribute(
                        "mensajeExito",
                        "La llegada del paciente "
                                + nombrePaciente
                                + " ha sido registrada exitosamente. "
                                + "El paciente debe pasar a la sala de espera."
                );
            }

            // =============================================
            // CONFIGURAR ACCIONES
            // =============================================

            configurarEstadoCita(
                    citaActualizada,
                    model
            );

            return "recepcion/recepcion";

        } catch (
                OptimisticLockingFailureException ex
        ) {

            // =============================================
            // FA09
            // =============================================

            cargarCitaActual(
                    idCita,
                    session,
                    model
            );

            model.addAttribute(
                    "mensajeError",
                    "Operación no permitida. "
                            + "La cita fue actualizada por otro usuario. "
                            + "Verifique el estado actual e intente nuevamente."
            );

            return "recepcion/recepcion";

        } catch (
                IllegalStateException ex
        ) {

            cargarCitaActual(
                    idCita,
                    session,
                    model
            );

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "recepcion/recepcion";

        } catch (
                IllegalArgumentException ex
        ) {

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "recepcion/recepcion";

        } catch (
                Exception ex
        ) {

            cargarCitaActual(
                    idCita,
                    session,
                    model
            );

            model.addAttribute(
                    "mensajeError",
                    "Error al registrar la llegada."
            );

            return "recepcion/recepcion";
        }
    }

    // =====================================================
    // BUSCAR POR NÚMERO
    // =====================================================

    private String buscarPorNumeroCita(
            RecepcionBusquedaDTO busqueda,
            HttpSession session,
            Model model
    ) {

        // =================================================
        // CAMPO VACÍO
        // =================================================

        if (!busqueda.tieneNumeroCita()) {

            model.addAttribute(
                    "mensajeError",
                    "Debe ingresar un número de cita o DPI para buscar."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // FORMATO
        // =================================================

        if (!busqueda.numeroCitaValido()) {

            model.addAttribute(
                    "mensajeError",
                    "El número de cita debe contener únicamente números."
            );

            return "recepcion/recepcion";
        }

        Long idCita;

        try {

            idCita =
                    Long.valueOf(
                            busqueda
                                    .getNumeroCita()
                                    .trim()
                    );

        } catch (
                NumberFormatException ex
        ) {

            model.addAttribute(
                    "mensajeError",
                    "El número de cita ingresado no es válido."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // POSITIVO
        // =================================================

        if (idCita <= 0) {

            model.addAttribute(
                    "mensajeError",
                    "El número de cita ingresado no es válido."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // SUCURSAL DEL RECEPCIONISTA
        // =================================================

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursalObligatoria(
                            session
                    );

        } catch (IllegalStateException ex) {

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // BUSCAR
        // =================================================

        Optional<Cita> citaOptional =
                recepcionCitaService
                        .buscarPorNumeroCita(
                                idCita,
                                idSucursal
                        );

        if (citaOptional.isEmpty()) {

            model.addAttribute(
                    "mensajeError",
                    "No se encontró una cita asociada "
                            + "a los parámetros ingresados. "
                            + "Verifique los datos e intente nuevamente."
            );

            return "recepcion/recepcion";
        }

        Cita cita =
                citaOptional.get();

        model.addAttribute(
                "cita",
                cita
        );

        model.addAttribute(
                "resultadoEncontrado",
                true
        );

        configurarEstadoCita(
                cita,
                model
        );

        return "recepcion/recepcion";
    }

    // =====================================================
    // BUSCAR POR DPI
    // =====================================================

    private String buscarPorDpi(
            RecepcionBusquedaDTO busqueda,
            HttpSession session,
            Model model
    ) {

        String dpi =
                busqueda.getDpi();

        // =================================================
        // DPI OBLIGATORIO
        // =================================================

        if (!busqueda.tieneDpi()) {

            model.addAttribute(
                    "mensajeError",
                    "El campo DPI es obligatorio. "
                            + "Por favor, ingrese su número de DPI."
            );

            return "recepcion/recepcion";
        }

        dpi =
                dpi.trim();

        // =================================================
        // SOLO NÚMEROS
        // =================================================

        if (!dpi.matches(
                "^[0-9]+$"
        )) {

            model.addAttribute(
                    "mensajeError",
                    "El DPI debe contener únicamente números. "
                            + "No se permiten letras ni caracteres especiales."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // 13 DÍGITOS
        // =================================================

        if (dpi.length() != 13) {

            model.addAttribute(
                    "mensajeError",
                    "El DPI debe contener exactamente 13 dígitos. "
                            + "Usted ingresó "
                            + dpi.length()
                            + " dígitos."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // SUCURSAL DEL RECEPCIONISTA
        // =================================================

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursalObligatoria(
                            session
                    );

        } catch (IllegalStateException ex) {

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // FA03
        // PACIENTE NO REGISTRADO
        // =================================================

        Optional<Usuario> pacienteOptional =
                recepcionCitaService
                        .buscarPacientePorDpi(
                                dpi
                        );

        if (pacienteOptional.isEmpty()) {

            model.addAttribute(
                    "pacienteNoRegistrado",
                    true
            );

            model.addAttribute(
                    "mensajeAdvertencia",
                    "No se encontró ningún paciente con ese DPI."
            );

            model.addAttribute(
                    "subMensaje",
                    "Es necesario registrar al paciente antes de continuar."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // PACIENTE EXISTENTE
        // =================================================

        Usuario paciente =
                pacienteOptional.get();

        model.addAttribute(
                "paciente",
                paciente
        );

        // =================================================
        // CITAS ACTIVAS
        // =================================================

        List<Cita> citasActivas =
                recepcionCitaService
                        .buscarCitasActivasPorDpi(
                                dpi,
                                idSucursal
                        );

        // =================================================
        // FA04
        // SIN CITAS ACTIVAS
        // =================================================

        if (citasActivas.isEmpty()) {

            model.addAttribute(
                    "pacienteSinCitas",
                    true
            );

            model.addAttribute(
                    "mensajeAdvertencia",
                    "El paciente "
                            + obtenerNombreUsuario(
                            paciente
                    )
                            + " está registrado "
                            + "pero no tiene citas activas."
            );

            model.addAttribute(
                    "subMensaje",
                    "Puede crear una nueva cita para este paciente."
            );

            return "recepcion/recepcion";
        }

        // =================================================
        // CITAS ENCONTRADAS
        // =================================================

        model.addAttribute(
                "citas",
                citasActivas
        );

        model.addAttribute(
                "resultadoEncontrado",
                true
        );

        /*
         * Si solamente existe una cita activa,
         * también se envía como cita individual.
         */
        if (citasActivas.size() == 1) {

            Cita cita =
                    citasActivas.getFirst();

            model.addAttribute(
                    "cita",
                    cita
            );

            configurarEstadoCita(
                    cita,
                    model
            );
        }

        return "recepcion/recepcion";
    }

    // =====================================================
    // CONFIGURAR ACCIONES SEGÚN ESTADO
    // =====================================================

    private void configurarEstadoCita(
            Cita cita,
            Model model
    ) {

        if (cita == null
                || cita.getEstado() == null) {

            return;
        }

        EstadoCita estado =
                cita.getEstado();

        // =================================================
        // FA01 / FA08
        // POSIBILIDAD DE CLASIFICAR EMERGENCIA
        // =================================================

        boolean estadoPermiteEmergencia =
                EstadoCita.PENDIENTE_PAGO.equals(
                        estado
                )
                        ||
                        EstadoCita.PAGADA.equals(
                                estado
                        )
                        ||
                        EstadoCita.PACIENTE_PRESENTE.equals(
                                estado
                        );

        if (estadoPermiteEmergencia
                && !cita.esEmergencia()) {

            model.addAttribute(
                    "puedeClasificarEmergencia",
                    true
            );
        }

        if (cita.esEmergencia()) {

            model.addAttribute(
                    "esEmergencia",
                    true
            );
        }

        // =================================================
        // PENDIENTE DE PAGO
        // FA05
        // =================================================

        if (EstadoCita.PENDIENTE_PAGO.equals(
                estado
        )) {

            model.addAttribute(
                    "citaPendientePago",
                    true
            );

            model.addAttribute(
                    "mensajeEstado",
                    "La cita del paciente tiene estado "
                            + "'Pendiente de pago'. "
                            + "Debe realizar el pago en caja "
                            + "antes de ser atendido."
            );

            return;
        }

        // =================================================
        // PAGADA
        // =================================================

        if (EstadoCita.PAGADA.equals(
                estado
        )) {

            model.addAttribute(
                    "puedeRegistrarLlegada",
                    true
            );

            model.addAttribute(
                    "puedeReasignarMedico",
                    true
            );

            return;
        }

        // =================================================
        // PACIENTE PRESENTE
        // =================================================

        if (EstadoCita.PACIENTE_PRESENTE.equals(
                estado
        )) {

            model.addAttribute(
                    "puedeReasignarMedico",
                    true
            );

            model.addAttribute(
                    "llegadaRegistrada",
                    true
            );

            // =============================================
            // FA08
            // PACIENTE PRESENTE + EMERGENCIA
            // =============================================

            if (cita.esEmergencia()) {

                model.addAttribute(
                        "mensajeEstado",
                        "Paciente con prioridad de EMERGENCIA — "
                                + "pasar directamente a toma de signos vitales."
                );

                model.addAttribute(
                        "mostrarSignosVitalesUrgente",
                        true
                );

                return;
            }

            // =============================================
            // FLUJO NORMAL
            // =============================================

            model.addAttribute(
                    "mensajeEstado",
                    "Llegada registrada — "
                            + "esperando llamado de enfermería."
            );

            return;
        }

        // =================================================
        // CANCELADA
        // FA06
        // =================================================

        if (EstadoCita.CANCELADA.equals(
                estado
        )) {

            model.addAttribute(
                    "citaCancelada",
                    true
            );

            model.addAttribute(
                    "mensajeEstado",
                    "La cita fue cancelada. "
                            + "El paciente debe agendar una nueva cita."
            );

            return;
        }

        // =================================================
        // EXPIRADA
        // =================================================

        if (EstadoCita.EXPIRADA.equals(
                estado
        )) {

            model.addAttribute(
                    "citaExpirada",
                    true
            );

            model.addAttribute(
                    "mensajeEstado",
                    "La cita se encuentra expirada."
            );

            return;
        }

        // =================================================
        // ATENDIDA
        // =================================================

        if (EstadoCita.ATENDIDA.equals(
                estado
        )) {

            model.addAttribute(
                    "citaAtendida",
                    true
            );

            model.addAttribute(
                    "mensajeEstado",
                    "La cita ya fue atendida."
            );
        }
    }

    // =====================================================
    // RECARGAR CITA DESPUÉS DE ERROR
    // =====================================================

    private void cargarCitaActual(
            Long idCita,
            HttpSession session,
            Model model
    ) {

        if (idCita == null
                || idCita <= 0) {

            return;
        }

        Long idSucursal;

        try {

            idSucursal =
                    obtenerIdSucursalObligatoria(
                            session
                    );

        } catch (IllegalStateException ex) {

            return;
        }

        Optional<Cita> citaOptional =
                recepcionCitaService
                        .buscarPorNumeroCita(
                                idCita,
                                idSucursal
                        );

        if (citaOptional.isEmpty()) {

            return;
        }

        Cita cita =
                citaOptional.get();

        model.addAttribute(
                "cita",
                cita
        );

        model.addAttribute(
                "resultadoEncontrado",
                true
        );

        configurarEstadoCita(
                cita,
                model
        );
    }

    // =====================================================
    // OBTENER NOMBRE DEL PACIENTE
    // =====================================================

    private String obtenerNombrePaciente(
            Cita cita
    ) {

        if (cita == null
                || cita.getPaciente() == null) {

            return "Paciente";
        }

        return obtenerNombreUsuario(
                cita.getPaciente()
        );
    }

    // =====================================================
    // OBTENER NOMBRE DEL USUARIO
    // =====================================================

    private String obtenerNombreUsuario(
            Usuario usuario
    ) {

        if (usuario == null
                || usuario.getNombreCompleto() == null
                || usuario.getNombreCompleto()
                .isBlank()) {

            return "Paciente";
        }

        return usuario
                .getNombreCompleto()
                .trim();
    }

    // =====================================================
    // VALIDAR SUCURSAL DEL RECEPCIONISTA
    // =====================================================

    private void validarSucursalRecepcionista(
            Cita cita,
            HttpSession session
    ) {

        Long idSucursalRecepcionista =
                obtenerLongSesion(
                        session,
                        SESION_ID_SUCURSAL
                );

        if (idSucursalRecepcionista == null) {

            throw new IllegalStateException(
                    "El usuario autenticado no tiene "
                            + "una sucursal válida asignada."
            );
        }

        if (cita == null
                || cita.getSucursal() == null
                || cita.getSucursal()
                .getIdSucursal() == null) {

            throw new IllegalStateException(
                    "La cita no tiene una sucursal válida."
            );
        }

        Long idSucursalCita =
                cita.getSucursal()
                        .getIdSucursal();

        if (!idSucursalRecepcionista.equals(
                idSucursalCita
        )) {

            throw new IllegalStateException(
                    "No tiene autorización para operar "
                            + "citas pertenecientes a otra sucursal."
            );
        }
    }

    // =====================================================
    // OBTENER SUCURSAL OBLIGATORIA DE LA SESIÓN
    // =====================================================

    private Long obtenerIdSucursalObligatoria(
            HttpSession session
    ) {

        Long idSucursal =
                obtenerLongSesion(
                        session,
                        SESION_ID_SUCURSAL
                );

        if (idSucursal == null) {

            throw new IllegalStateException(
                    "El usuario autenticado no tiene "
                            + "una sucursal válida asignada."
            );
        }

        return idSucursal;
    }

    // =====================================================
    // VALIDAR IDENTIFICADOR
    // =====================================================

    private Long convertirIdPositivo(
            String valor,
            String mensajeError
    ) {

        if (valor == null
                || valor.isBlank()) {

            throw new IllegalArgumentException(
                    mensajeError
            );
        }

        String valorLimpio =
                valor.trim();

        if (!valorLimpio.matches(
                "^[0-9]{1,19}$"
        )) {

            throw new IllegalArgumentException(
                    mensajeError
            );
        }

        try {

            Long resultado =
                    Long.valueOf(
                            valorLimpio
                    );

            if (resultado <= 0) {

                throw new IllegalArgumentException(
                        mensajeError
                );
            }

            return resultado;

        } catch (
                NumberFormatException ex
        ) {

            throw new IllegalArgumentException(
                    mensajeError
            );
        }
    }

    // =====================================================
    // AUDITORÍA DE RECEPCIÓN
    // =====================================================

    private void registrarAuditoriaRecepcion(
            HttpSession session,
            String accion,
            Cita cita,
            String descripcion
    ) {

        Long idUsuario =
                obtenerLongSesion(
                        session,
                        SESION_ID_USUARIO
                );

        String nombreUsuario =
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_USUARIO,
                        null
                );

        String rol =
                obtenerTextoSesion(
                        session,
                        SESION_ROL,
                        "Recepcionista"
                );

        Long idSucursal =
                obtenerLongSesion(
                        session,
                        SESION_ID_SUCURSAL
                );

        String nombreSucursal =
                obtenerTextoSesion(
                        session,
                        SESION_NOMBRE_SUCURSAL,
                        "Sin sucursal"
                );

        auditoriaService.registrar(
                idUsuario,
                nombreUsuario,
                rol,
                idSucursal,
                nombreSucursal,
                "RECEPCION",
                accion,
                "CITA",
                cita != null
                        ? cita.getIdCita()
                        : null,
                descripcion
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

        if (valor instanceof String texto
                && !texto.isBlank()) {

            return texto.trim();
        }

        return valorPredeterminado;
    }

    // =====================================================
    // OBTENER LONG DESDE SESIÓN
    // =====================================================

    private Long obtenerLongSesion(
            HttpSession session,
            String nombreAtributo
    ) {

        if (session == null) {

            return null;
        }

        Object valor =
                session.getAttribute(
                        nombreAtributo
                );

        if (valor instanceof Number numero) {

            long resultado =
                    numero.longValue();

            if (resultado > 0) {

                return resultado;
            }
        }

        return null;
    }
}