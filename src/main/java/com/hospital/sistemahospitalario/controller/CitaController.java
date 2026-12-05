package com.hospital.sistemahospitalario.controller;
import org.springframework.web.bind.annotation.PathVariable;
import com.hospital.sistemahospitalario.dto.AgendarCitaDTO;
import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.model.Especialidad;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.service.DisponibilidadMedicoService;
import com.hospital.sistemahospitalario.service.EspecialidadService;
import com.hospital.sistemahospitalario.service.SucursalService;
import com.hospital.sistemahospitalario.service.UsuarioService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * =========================================================
 * CONTROLADOR: Agendamiento de citas
 * =========================================================
 * Controla los cinco pasos del asistente utilizado por el
 * paciente para agendar una cita médica.
 *
 * Incluye:
 * - Paso 1: selección de sucursal.
 * - Paso 2: selección de especialidad.
 * - Paso 3: selección de médico.
 * - Paso 4: selección de fecha y horario.
 * - Paso 5: resumen y motivo de consulta.
 *
 * Todas las rutas requieren que exista un paciente
 * autenticado dentro de la sesión.
 * =========================================================
 */
@Controller
@RequestMapping("/citas")
@SessionAttributes("agendarCitaDTO")
public class CitaController {

    /**
     * Nombre utilizado por LoginController para guardar
     * el identificador del paciente autenticado.
     */
    private static final String SESION_ID_PACIENTE =
            "idPaciente";

    // =====================================================
// CU-05 - CONTEXTO WALK-IN
// =====================================================

    private static final String SESION_ID_PACIENTE_WALKIN =
            "idPacienteWalkIn";

    private static final String SESION_MODO_WALKIN =
            "modoWalkIn";

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ROL_USUARIO =
            "rolUsuario";

    private static final String ROL_RECEPCIONISTA =
            "Recepcionista";

    private final SucursalService sucursalService;
    private final EspecialidadService especialidadService;
    private final UsuarioService usuarioService;

    private final DisponibilidadMedicoService
            disponibilidadMedicoService;

    public CitaController(
            SucursalService sucursalService,
            EspecialidadService especialidadService,
            UsuarioService usuarioService,
            DisponibilidadMedicoService
                    disponibilidadMedicoService
    ) {
        this.sucursalService = sucursalService;
        this.especialidadService = especialidadService;
        this.usuarioService = usuarioService;
        this.disponibilidadMedicoService =
                disponibilidadMedicoService;
    }

    /**
     * Crea el DTO que conservará temporalmente
     * las selecciones del asistente.
     */
    @ModelAttribute("agendarCitaDTO")
    public AgendarCitaDTO crearDatosAgendamiento() {
        return new AgendarCitaDTO();
    }

    // =====================================================
// CU-05 - FA04
// INICIAR NUEVA CITA WALK-IN
// =====================================================

    @GetMapping("/walk-in/{idPaciente}")
    public String iniciarWalkIn(

            @PathVariable
            Long idPaciente,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        // =================================================
        // VALIDAR SESIÓN
        // =================================================

        if (!esRecepcionistaAutenticado(session)) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión como recepcionista "
                            + "para crear una cita Walk-in."
            );

            return "redirect:/login";
        }


        // =================================================
        // VALIDAR ID DEL PACIENTE
        // =================================================

        if (idPaciente == null
                || idPaciente <= 0) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El paciente seleccionado no es válido."
            );

            return "redirect:/recepcion";
        }


        // =================================================
        // BUSCAR PACIENTE
        // =================================================

        Optional<Usuario> pacienteOptional =
                usuarioService.buscarPorId(
                        idPaciente
                );


        if (pacienteOptional.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El paciente seleccionado no existe."
            );

            return "redirect:/recepcion";
        }


        Usuario paciente =
                pacienteOptional.get();


        // =================================================
        // VALIDAR CUENTA ACTIVA
        // =================================================

        if (!Boolean.TRUE.equals(
                paciente.getEstado()
        )) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El paciente seleccionado se encuentra inactivo."
            );

            return "redirect:/recepcion";
        }


        // =================================================
        // VALIDAR ROL PACIENTE
        // =================================================

        if (paciente.getRol() == null
                || paciente.getRol().getNombreRol() == null
                || !paciente.getRol()
                .getNombreRol()
                .trim()
                .equalsIgnoreCase(
                        "Paciente"
                )) {

            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "El usuario seleccionado no corresponde "
                            + "a un paciente."
            );

            return "redirect:/recepcion";
        }


        // =================================================
        // GUARDAR CONTEXTO WALK-IN
        // =================================================

        session.setAttribute(
                SESION_ID_PACIENTE_WALKIN,
                idPaciente
        );

        session.setAttribute(
                SESION_MODO_WALKIN,
                true
        );


        /*
         * IMPORTANTE:
         *
         * NO modificamos idUsuario.
         * NO modificamos rolUsuario.
         * NO creamos idPaciente falso.
         *
         * El usuario autenticado continúa siendo
         * el recepcionista.
         */


        redirectAttributes.addFlashAttribute(
                "mensajeInfo",
                "Agendando cita Walk-in para "
                        + paciente.getNombreCompleto()
                        + "."
        );


        return "redirect:/citas/agendar";
    }

    /**
     * =====================================================
     * PASO 1: MOSTRAR SUCURSALES
     * =====================================================
     */
    @GetMapping("/agendar")
    public String mostrarPasoSucursal(
            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        List<Sucursal> sucursalesActivas =
                sucursalService.listarActivas();

        model.addAttribute(
                "sucursales",
                sucursalesActivas
        );

        model.addAttribute(
                "pasoActual",
                1
        );

        return "citas/paso1-sucursal";
    }

    /**
     * =====================================================
     * PASO 1: PROCESAR SUCURSAL
     * =====================================================
     */
    @PostMapping("/paso1")
    public String procesarPasoSucursal(
            @RequestParam(
                    name = "idSucursal",
                    required = false
            )
            Long idSucursal,

            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        if (idSucursal == null) {

            agendarCitaDTO.setIdSucursal(null);
            agendarCitaDTO.limpiarDespuesDeSucursal();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe seleccionar una sucursal para continuar."
            );

            return "redirect:/citas/agendar";
        }

        Optional<Sucursal> sucursalEncontrada =
                sucursalService.buscarPorId(idSucursal);

        if (sucursalEncontrada.isEmpty()) {

            agendarCitaDTO.setIdSucursal(null);
            agendarCitaDTO.limpiarDespuesDeSucursal();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La sucursal seleccionada no existe."
            );

            return "redirect:/citas/agendar";
        }

        Sucursal sucursal =
                sucursalEncontrada.get();

        if (!Boolean.TRUE.equals(
                sucursal.getEstado()
        )) {

            agendarCitaDTO.setIdSucursal(null);
            agendarCitaDTO.limpiarDespuesDeSucursal();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La sucursal seleccionada está inactiva."
            );

            return "redirect:/citas/agendar";
        }

        agendarCitaDTO.setIdSucursal(idSucursal);
        agendarCitaDTO.limpiarDespuesDeSucursal();

        return "redirect:/citas/paso2";
    }

    /**
     * =====================================================
     * PASO 2: MOSTRAR ESPECIALIDADES
     * =====================================================
     */
    @GetMapping("/paso2")
    public String mostrarPasoEspecialidad(
            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        Long idSucursal =
                agendarCitaDTO.getIdSucursal();

        if (idSucursal == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una sucursal."
            );

            return "redirect:/citas/agendar";
        }

        Optional<Sucursal> sucursalEncontrada =
                sucursalService.buscarPorId(idSucursal);

        if (sucursalEncontrada.isEmpty()
                || !Boolean.TRUE.equals(
                sucursalEncontrada.get().getEstado()
        )) {

            agendarCitaDTO.reiniciar();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La sucursal seleccionada ya no está disponible."
            );

            return "redirect:/citas/agendar";
        }

        List<Especialidad> especialidades =
                especialidadService
                        .listarDisponiblesPorSucursal(
                                idSucursal
                        );

        model.addAttribute(
                "sucursalSeleccionada",
                sucursalEncontrada.get()
        );

        model.addAttribute(
                "especialidades",
                especialidades
        );

        model.addAttribute(
                "pasoActual",
                2
        );

        return "citas/paso2-especialidad";
    }

    /**
     * =====================================================
     * PASO 2: PROCESAR ESPECIALIDAD
     * =====================================================
     */
    @PostMapping("/paso2")
    public String procesarPasoEspecialidad(
            @RequestParam(
                    name = "idEspecialidad",
                    required = false
            )
            Long idEspecialidad,

            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        Long idSucursal =
                agendarCitaDTO.getIdSucursal();

        if (idSucursal == null) {

            agendarCitaDTO.reiniciar();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una sucursal."
            );

            return "redirect:/citas/agendar";
        }

        if (idEspecialidad == null) {

            agendarCitaDTO.setIdEspecialidad(null);
            agendarCitaDTO
                    .limpiarDespuesDeEspecialidad();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe seleccionar una especialidad."
            );

            return "redirect:/citas/paso2";
        }

        Optional<Especialidad> especialidadEncontrada =
                especialidadService.buscarPorId(
                        idEspecialidad
                );

        if (especialidadEncontrada.isEmpty()
                || !Boolean.TRUE.equals(
                especialidadEncontrada.get()
                        .getEstado()
        )) {

            agendarCitaDTO.setIdEspecialidad(null);
            agendarCitaDTO
                    .limpiarDespuesDeEspecialidad();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La especialidad seleccionada no está disponible."
            );

            return "redirect:/citas/paso2";
        }

        boolean especialidadDisponible =
                especialidadService
                        .listarDisponiblesPorSucursal(
                                idSucursal
                        )
                        .stream()
                        .anyMatch(especialidad ->
                                Objects.equals(
                                        especialidad
                                                .getIdEspecialidad(),
                                        idEspecialidad
                                )
                        );

        if (!especialidadDisponible) {

            agendarCitaDTO.setIdEspecialidad(null);
            agendarCitaDTO
                    .limpiarDespuesDeEspecialidad();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La especialidad no pertenece a la "
                            + "sucursal seleccionada."
            );

            return "redirect:/citas/paso2";
        }

        agendarCitaDTO.setIdEspecialidad(
                idEspecialidad
        );

        agendarCitaDTO
                .limpiarDespuesDeEspecialidad();

        return "redirect:/citas/paso3";
    }

    /**
     * =====================================================
     * PASO 3: MOSTRAR MÉDICOS
     * =====================================================
     */
    @GetMapping("/paso3")
    public String mostrarPasoMedico(
            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        Long idSucursal =
                agendarCitaDTO.getIdSucursal();

        Long idEspecialidad =
                agendarCitaDTO.getIdEspecialidad();

        if (idSucursal == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una sucursal."
            );

            return "redirect:/citas/agendar";
        }

        if (idEspecialidad == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una especialidad."
            );

            return "redirect:/citas/paso2";
        }

        Optional<Sucursal> sucursalEncontrada =
                sucursalService.buscarPorId(idSucursal);

        Optional<Especialidad> especialidadEncontrada =
                especialidadService.buscarPorId(
                        idEspecialidad
                );

        if (sucursalEncontrada.isEmpty()
                || especialidadEncontrada.isEmpty()) {

            agendarCitaDTO.reiniciar();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Las selecciones realizadas ya no están disponibles."
            );

            return "redirect:/citas/agendar";
        }

        List<Usuario> medicos =
                usuarioService
                        .listarMedicosPorSucursalYEspecialidad(
                                idSucursal,
                                idEspecialidad
                        );

        model.addAttribute(
                "sucursalSeleccionada",
                sucursalEncontrada.get()
        );

        model.addAttribute(
                "especialidadSeleccionada",
                especialidadEncontrada.get()
        );

        model.addAttribute(
                "medicos",
                medicos
        );

        model.addAttribute(
                "pasoActual",
                3
        );

        return "citas/paso3-medico";
    }

    /**
     * =====================================================
     * PASO 3: PROCESAR MÉDICO
     * =====================================================
     */
    @PostMapping("/paso3")
    public String procesarPasoMedico(
            @RequestParam(
                    name = "idMedico",
                    required = false
            )
            Long idMedico,

            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        Long idSucursal =
                agendarCitaDTO.getIdSucursal();

        Long idEspecialidad =
                agendarCitaDTO.getIdEspecialidad();

        if (idSucursal == null) {

            agendarCitaDTO.reiniciar();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una sucursal."
            );

            return "redirect:/citas/agendar";
        }

        if (idEspecialidad == null) {

            agendarCitaDTO.setIdMedico(null);
            agendarCitaDTO
                    .limpiarDespuesDeMedico();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una especialidad."
            );

            return "redirect:/citas/paso2";
        }

        if (idMedico == null) {

            agendarCitaDTO.setIdMedico(null);
            agendarCitaDTO
                    .limpiarDespuesDeMedico();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe seleccionar un médico."
            );

            return "redirect:/citas/paso3";
        }

        Optional<Usuario> medicoEncontrado =
                usuarioService.buscarPorId(idMedico);

        if (medicoEncontrado.isEmpty()
                || !Boolean.TRUE.equals(
                medicoEncontrado.get().getEstado()
        )) {

            agendarCitaDTO.setIdMedico(null);
            agendarCitaDTO
                    .limpiarDespuesDeMedico();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El médico seleccionado no está disponible."
            );

            return "redirect:/citas/paso3";
        }

        boolean medicoDisponible =
                usuarioService
                        .listarMedicosPorSucursalYEspecialidad(
                                idSucursal,
                                idEspecialidad
                        )
                        .stream()
                        .anyMatch(medico ->
                                Objects.equals(
                                        medico.getIdUsuario(),
                                        idMedico
                                )
                        );

        if (!medicoDisponible) {

            agendarCitaDTO.setIdMedico(null);
            agendarCitaDTO
                    .limpiarDespuesDeMedico();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El médico no pertenece a la sucursal "
                            + "o especialidad seleccionada."
            );

            return "redirect:/citas/paso3";
        }

        agendarCitaDTO.setIdMedico(idMedico);
        agendarCitaDTO.limpiarDespuesDeMedico();

        return "redirect:/citas/paso4";
    }

    /**
     * =====================================================
     * PASO 4: MOSTRAR FECHA Y HORARIOS
     * =====================================================
     *
     * El paciente primero selecciona una fecha.
     *
     * Después de seleccionar la fecha, el sistema:
     *
     * - valida que la fecha no sea anterior;
     * - bloquea los domingos;
     * - genera automáticamente los bloques oficiales;
     * - utiliza la misma agenda que CU-12;
     * - muestra únicamente horarios disponibles;
     * - elimina horarios del día actual que ya pasaron.
     *
     * Ya no es necesario insertar manualmente los horarios
     * desde DBeaver.
     *
     * =====================================================
     */
    @GetMapping("/paso4")
    public String mostrarPasoHorario(

            @RequestParam(
                    name = "fecha",
                    required = false
            )
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate fechaSeleccionada,

            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        // =================================================
        // VALIDAR SESIÓN
        // =================================================

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }


        // =================================================
        // RECUPERAR SELECCIONES ANTERIORES
        // =================================================

        Long idSucursal =
                agendarCitaDTO.getIdSucursal();

        Long idEspecialidad =
                agendarCitaDTO.getIdEspecialidad();

        Long idMedico =
                agendarCitaDTO.getIdMedico();


        // =================================================
        // VALIDAR SUCURSAL
        // =================================================

        if (idSucursal == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una sucursal."
            );

            return "redirect:/citas/agendar";
        }


        // =================================================
        // VALIDAR ESPECIALIDAD
        // =================================================

        if (idEspecialidad == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una especialidad."
            );

            return "redirect:/citas/paso2";
        }


        // =================================================
        // VALIDAR MÉDICO
        // =================================================

        if (idMedico == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar un médico."
            );

            return "redirect:/citas/paso3";
        }


        // =================================================
        // RECUPERAR ENTIDADES SELECCIONADAS
        // =================================================

        Optional<Sucursal> sucursalEncontrada =
                sucursalService.buscarPorId(
                        idSucursal
                );

        Optional<Especialidad> especialidadEncontrada =
                especialidadService.buscarPorId(
                        idEspecialidad
                );

        Optional<Usuario> medicoEncontrado =
                usuarioService.buscarPorId(
                        idMedico
                );


        // =================================================
        // VALIDAR QUE LAS SELECCIONES SIGAN EXISTIENDO
        // =================================================

        if (sucursalEncontrada.isEmpty()
                || especialidadEncontrada.isEmpty()
                || medicoEncontrado.isEmpty()) {

            agendarCitaDTO.reiniciar();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Las selecciones realizadas ya no están disponibles."
            );

            return "redirect:/citas/agendar";
        }


        // =================================================
        // VALIDAR QUE EL MÉDICO SIGA PERTENECIENDO
        // A LA SUCURSAL Y ESPECIALIDAD SELECCIONADAS
        // =================================================

        boolean medicoContinuaDisponible =
                usuarioService
                        .listarMedicosPorSucursalYEspecialidad(
                                idSucursal,
                                idEspecialidad
                        )
                        .stream()
                        .anyMatch(medico ->
                                Objects.equals(
                                        medico.getIdUsuario(),
                                        idMedico
                                )
                        );

        if (!medicoContinuaDisponible) {

            agendarCitaDTO.setIdMedico(null);

            agendarCitaDTO
                    .limpiarDespuesDeMedico();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El médico seleccionado ya no está disponible."
            );

            return "redirect:/citas/paso3";
        }


        // =================================================
        // FECHAS PERMITIDAS PARA CU-03
        // =================================================
        //
        // CU-03 conserva su comportamiento actual:
        //
        // - puede utilizar el día de hoy;
        // - puede utilizar fechas futuras;
        // - no puede utilizar fechas anteriores;
        // - domingo no tiene atención.
        //
        // =================================================

        LocalDate fechaMinima =
                LocalDate.now();

        model.addAttribute(
                "fechaMinima",
                fechaMinima
        );

        model.addAttribute(
                "fechaSeleccionada",
                fechaSeleccionada
        );


        // =================================================
        // HORARIOS
        // =================================================
        //
        // Si todavía no se seleccionó una fecha,
        // no generamos ninguna disponibilidad.
        //
        // El calendario del HTML será el encargado de
        // enviar nuevamente:
        //
        // /citas/paso4?fecha=AAAA-MM-DD
        //
        // =================================================

        List<DisponibilidadMedico> disponibilidades =
                List.of();


        if (fechaSeleccionada != null) {

            // =============================================
            // FECHA ANTERIOR
            // =============================================

            if (fechaSeleccionada.isBefore(
                    LocalDate.now()
            )) {

                model.addAttribute(
                        "error",
                        "No puede seleccionar una fecha anterior al día de hoy."
                );

            }

            // =============================================
            // DOMINGO
            // =============================================

            else if (DayOfWeek.SUNDAY.equals(
                    fechaSeleccionada.getDayOfWeek()
            )) {

                model.addAttribute(
                        "error",
                        "Los domingos no se generan horarios de atención."
                );

            }

            // =============================================
            // GENERAR HORARIOS AUTOMÁTICAMENTE
            // CU-03 / CU-12
            // =============================================

            else {

                try {

                    disponibilidades =
                            disponibilidadMedicoService
                                    .generarHorariosParaFecha(
                                            idMedico,
                                            idSucursal,
                                            idEspecialidad,
                                            fechaSeleccionada
                                    )
                                    .stream()

                                    /*
                                     * Si la fecha seleccionada es hoy,
                                     * elimina los bloques cuya hora
                                     * de inicio ya pasó.
                                     */
                                    .filter(
                                            this::horarioNoHaPasado
                                    )

                                    .toList();

                } catch (IllegalArgumentException
                         | IllegalStateException ex) {

                    model.addAttribute(
                            "error",
                            ex.getMessage()
                    );

                    disponibilidades =
                            List.of();
                }
            }
        }


        // =================================================
        // DATOS PARA LA VISTA
        // =================================================

        model.addAttribute(
                "sucursalSeleccionada",
                sucursalEncontrada.get()
        );

        model.addAttribute(
                "especialidadSeleccionada",
                especialidadEncontrada.get()
        );

        model.addAttribute(
                "medicoSeleccionado",
                medicoEncontrado.get()
        );

        model.addAttribute(
                "disponibilidades",
                disponibilidades
        );

        model.addAttribute(
                "pasoActual",
                4
        );


        return "citas/paso4-horario";
    }

    /**
     * =====================================================
     * PASO 4: PROCESAR FECHA Y HORARIO
     * =====================================================
     */
    @PostMapping("/paso4")
    public String procesarPasoHorario(
            @RequestParam(
                    name = "idDisponibilidad",
                    required = false
            )
            Long idDisponibilidad,

            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        Long idSucursal =
                agendarCitaDTO.getIdSucursal();

        Long idEspecialidad =
                agendarCitaDTO.getIdEspecialidad();

        Long idMedico =
                agendarCitaDTO.getIdMedico();

        if (idSucursal == null) {

            agendarCitaDTO.reiniciar();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una sucursal."
            );

            return "redirect:/citas/agendar";
        }

        if (idEspecialidad == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una especialidad."
            );

            return "redirect:/citas/paso2";
        }

        if (idMedico == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar un médico."
            );

            return "redirect:/citas/paso3";
        }

        if (idDisponibilidad == null) {

            agendarCitaDTO.setIdDisponibilidad(null);
            agendarCitaDTO.setMotivoConsulta(null);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe seleccionar una fecha y horario."
            );

            return "redirect:/citas/paso4";
        }

        Optional<DisponibilidadMedico>
                disponibilidadEncontrada =
                disponibilidadMedicoService
                        .buscarPorId(idDisponibilidad);

        if (disponibilidadEncontrada.isEmpty()) {

            agendarCitaDTO.setIdDisponibilidad(null);
            agendarCitaDTO.setMotivoConsulta(null);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El horario seleccionado no existe."
            );

            return "redirect:/citas/paso4";
        }

        DisponibilidadMedico disponibilidad =
                disponibilidadEncontrada.get();

        if (!disponibilidadValida(
                disponibilidad,
                idSucursal,
                idEspecialidad,
                idMedico
        )) {

            agendarCitaDTO.setIdDisponibilidad(null);
            agendarCitaDTO.setMotivoConsulta(null);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El horario seleccionado ya no está disponible."
            );

            return "redirect:/citas/paso4";
        }

        agendarCitaDTO.setIdDisponibilidad(
                idDisponibilidad
        );

        agendarCitaDTO.setMotivoConsulta(null);

        return "redirect:/citas/paso5";
    }

    /**
     * =====================================================
     * PASO 5: MOSTRAR RESUMEN
     * =====================================================
     */
    @GetMapping("/paso5")
    public String mostrarPasoResumen(
            @ModelAttribute("agendarCitaDTO")
            AgendarCitaDTO agendarCitaDTO,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        String redireccionLogin =
                validarSesionPaciente(
                        session,
                        redirectAttributes
                );

        if (redireccionLogin != null) {
            return redireccionLogin;
        }

        Long idSucursal =
                agendarCitaDTO.getIdSucursal();

        Long idEspecialidad =
                agendarCitaDTO.getIdEspecialidad();

        Long idMedico =
                agendarCitaDTO.getIdMedico();

        Long idDisponibilidad =
                agendarCitaDTO.getIdDisponibilidad();

        if (idSucursal == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una sucursal."
            );

            return "redirect:/citas/agendar";
        }

        if (idEspecialidad == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una especialidad."
            );

            return "redirect:/citas/paso2";
        }

        if (idMedico == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar un médico."
            );

            return "redirect:/citas/paso3";
        }

        if (idDisponibilidad == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Primero debe seleccionar una fecha y horario."
            );

            return "redirect:/citas/paso4";
        }

        Optional<Sucursal> sucursalEncontrada =
                sucursalService.buscarPorId(idSucursal);

        Optional<Especialidad> especialidadEncontrada =
                especialidadService.buscarPorId(
                        idEspecialidad
                );

        Optional<Usuario> medicoEncontrado =
                usuarioService.buscarPorId(idMedico);

        Optional<DisponibilidadMedico>
                disponibilidadEncontrada =
                disponibilidadMedicoService
                        .buscarPorId(idDisponibilidad);

        if (sucursalEncontrada.isEmpty()
                || especialidadEncontrada.isEmpty()
                || medicoEncontrado.isEmpty()) {

            agendarCitaDTO.reiniciar();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Las selecciones realizadas ya no están disponibles."
            );

            return "redirect:/citas/agendar";
        }

        if (disponibilidadEncontrada.isEmpty()
                || !disponibilidadValida(
                disponibilidadEncontrada.get(),
                idSucursal,
                idEspecialidad,
                idMedico
        )) {

            agendarCitaDTO.setIdDisponibilidad(null);
            agendarCitaDTO.setMotivoConsulta(null);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El horario seleccionado ya no está disponible."
            );

            return "redirect:/citas/paso4";
        }

        model.addAttribute(
                "sucursalSeleccionada",
                sucursalEncontrada.get()
        );

        model.addAttribute(
                "especialidadSeleccionada",
                especialidadEncontrada.get()
        );

        model.addAttribute(
                "medicoSeleccionado",
                medicoEncontrado.get()
        );

        model.addAttribute(
                "disponibilidadSeleccionada",
                disponibilidadEncontrada.get()
        );

        model.addAttribute(
                "pasoActual",
                5
        );

        return "citas/paso5-resumen";
    }

    /**
     * =====================================================
     * VALIDAR SESIÓN PARA AGENDAMIENTO
     * =====================================================
     *
     * Permite dos escenarios:
     *
     * 1. CU-03 normal:
     *    Paciente autenticado.
     *
     * 2. CU-05 Walk-in:
     *    Recepcionista autenticado +
     *    paciente Walk-in seleccionado.
     */
    private String validarSesionPaciente(
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        // =================================================
        // SIN SESIÓN
        // =================================================

        if (session == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Debe iniciar sesión para agendar una cita."
            );

            return "redirect:/login";
        }


        // =================================================
        // CU-03 - PACIENTE NORMAL
        // =================================================

        Object valorIdPaciente =
                session.getAttribute(
                        SESION_ID_PACIENTE
                );


        if (valorIdPaciente instanceof Number numeroPaciente
                && numeroPaciente.longValue() > 0) {

            /*
             * Si se trata de un paciente normal eliminamos
             * cualquier contexto Walk-in antiguo.
             */

            limpiarContextoWalkIn(
                    session
            );

            return null;
        }


        // =================================================
        // CU-05 - WALK-IN
        // =================================================

        if (esSesionWalkInValida(
                session
        )) {

            return null;
        }


        // =================================================
        // SIN AUTORIZACIÓN
        // =================================================

        redirectAttributes.addFlashAttribute(
                "error",
                "Debe iniciar sesión para agendar una cita."
        );

        return "redirect:/login";
    }
    // =====================================================
// VALIDAR RECEPCIONISTA
// =====================================================

    private boolean esRecepcionistaAutenticado(
            HttpSession session
    ) {

        if (session == null) {

            return false;
        }


        Object idUsuario =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

        Object rolUsuario =
                session.getAttribute(
                        SESION_ROL_USUARIO
                );


        boolean usuarioValido =
                idUsuario instanceof Number numero
                        && numero.longValue() > 0;


        boolean rolValido =
                rolUsuario instanceof String rol
                        && ROL_RECEPCIONISTA
                        .equalsIgnoreCase(
                                rol.trim()
                        );


        return usuarioValido
                && rolValido;
    }


// =====================================================
// VALIDAR CONTEXTO WALK-IN
// =====================================================

    private boolean esSesionWalkInValida(
            HttpSession session
    ) {

        if (!esRecepcionistaAutenticado(
                session
        )) {

            return false;
        }


        Object modoWalkIn =
                session.getAttribute(
                        SESION_MODO_WALKIN
                );

        Object idPacienteWalkIn =
                session.getAttribute(
                        SESION_ID_PACIENTE_WALKIN
                );


        boolean modoActivo =
                Boolean.TRUE.equals(
                        modoWalkIn
                );


        boolean pacienteValido =
                idPacienteWalkIn
                        instanceof Number numero
                        && numero.longValue() > 0;


        return modoActivo
                && pacienteValido;
    }


// =====================================================
// LIMPIAR WALK-IN
// =====================================================

    private void limpiarContextoWalkIn(
            HttpSession session
    ) {

        if (session == null) {

            return;
        }


        session.removeAttribute(
                SESION_ID_PACIENTE_WALKIN
        );

        session.removeAttribute(
                SESION_MODO_WALKIN
        );
    }
    /**
     * Comprueba que una disponibilidad pertenezca
     * a las selecciones realizadas.
     */
    private boolean disponibilidadValida(
            DisponibilidadMedico disponibilidad,
            Long idSucursal,
            Long idEspecialidad,
            Long idMedico
    ) {

        if (disponibilidad == null
                || !disponibilidad.estaDisponible()) {

            return false;
        }

        if (disponibilidad.getSucursal() == null
                || disponibilidad.getEspecialidad() == null
                || disponibilidad.getMedico() == null) {

            return false;
        }

        if (!Objects.equals(
                disponibilidad.getSucursal()
                        .getIdSucursal(),
                idSucursal
        )) {
            return false;
        }

        if (!Objects.equals(
                disponibilidad.getEspecialidad()
                        .getIdEspecialidad(),
                idEspecialidad
        )) {
            return false;
        }

        if (!Objects.equals(
                disponibilidad.getMedico()
                        .getIdUsuario(),
                idMedico
        )) {
            return false;
        }

        return horarioNoHaPasado(disponibilidad);
    }

    /**
     * Impide seleccionar fechas u horas pasadas.
     */
    private boolean horarioNoHaPasado(
            DisponibilidadMedico disponibilidad
    ) {

        if (disponibilidad == null
                || disponibilidad.getFecha() == null
                || disponibilidad.getHoraInicio() == null) {

            return false;
        }

        LocalDate fecha =
                disponibilidad.getFecha();

        if (fecha.isBefore(LocalDate.now())) {
            return false;
        }

        if (fecha.isAfter(LocalDate.now())) {
            return true;
        }

        return disponibilidad.getHoraInicio()
                .isAfter(LocalTime.now());
    }
}