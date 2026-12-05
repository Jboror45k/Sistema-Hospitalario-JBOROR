package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.dto.SeguimientoCitaForm;
import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.ConsultaMedica;
import com.hospital.sistemahospitalario.model.DisponibilidadMedico;
import com.hospital.sistemahospitalario.service.SeguimientoCitaService;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * =========================================================
 * CONTROLLER: Citas de Seguimiento
 * =========================================================
 *
 * CU-12: Agendamiento de Cita de Seguimiento.
 *
 * Rutas:
 *
 * GET
 * /medico/seguimiento/nuevo/{idConsulta}
 *
 * GET
 * /medico/seguimiento/nuevo/{idConsulta}/horarios
 *
 * POST
 * /medico/seguimiento/nuevo/{idConsulta}
 *
 * SEGURIDAD:
 *
 * - Protegido por MedicoInterceptor.
 * - El idMedico y la sucursal se obtienen de sesión.
 * - Paciente, médico, sucursal y especialidad
 *   NO se reciben desde el formulario.
 * - El service vuelve a validar la consulta de origen.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/medico/seguimiento")
public class SeguimientoController {

    private static final String ATRIBUTO_ID_USUARIO =
            "idUsuario";

    private static final String ATRIBUTO_ID_SUCURSAL =
            "idSucursalUsuario";

    private final SeguimientoCitaService
            seguimientoCitaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public SeguimientoController(
            SeguimientoCitaService seguimientoCitaService
    ) {

        this.seguimientoCitaService =
                seguimientoCitaService;
    }


    // =====================================================
    // CU-12
    // MOSTRAR FORMULARIO
    // =====================================================

    @GetMapping("/nuevo/{idConsulta}")
    public String mostrarFormulario(
            @PathVariable Long idConsulta,
            HttpSession session,
            Model model,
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


            // =============================================
            // CONSULTA ORIGEN SEGURA
            // =============================================

            ConsultaMedica consulta =
                    seguimientoCitaService
                            .prepararSeguimiento(
                                    idConsulta,
                                    idMedico,
                                    idSucursal
                            );


            // =============================================
            // HORARIOS DISPONIBLES
            // =============================================
            //
            // Se conserva este listado para no romper
            // el comportamiento actual mientras terminamos
            // de integrar el calendario por fecha.
            //
            // Posteriormente el HTML utilizará la ruta
            // /horarios para consultar únicamente el día
            // seleccionado.
            // =============================================

            List<DisponibilidadMedico> disponibilidades =
                    seguimientoCitaService
                            .listarDisponibilidades(
                                    idConsulta,
                                    idMedico,
                                    idSucursal
                            );


            // =============================================
            // FORMULARIO VACÍO
            // =============================================

            SeguimientoCitaForm formulario =
                    new SeguimientoCitaForm();


            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "consultaOrigen",
                    consulta
            );

            model.addAttribute(
                    "citaOrigen",
                    consulta.getCita()
            );

            model.addAttribute(
                    "seguimientoForm",
                    formulario
            );

            model.addAttribute(
                    "disponibilidades",
                    disponibilidades
            );

            model.addAttribute(
                    "tiposSeguimiento",
                    Cita.TipoSeguimiento.values()
            );

            model.addAttribute(
                    "prioridades",
                    Cita.PrioridadCita.values()
            );


            return "medico/seguimiento-form";


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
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
    // CU-12
    // CONSULTAR HORARIOS POR FECHA
    // =====================================================
    //
    // Esta ruta será utilizada por el calendario del HTML.
    //
    // Ejemplo:
    //
    // /medico/seguimiento/nuevo/2/horarios
    // ?fecha=2026-10-06
    //
    // IMPORTANTE:
    //
    // - No crea citas.
    // - No reserva horarios.
    // - No modifica la base de datos.
    // - El médico se obtiene desde la sesión.
    // - La sucursal se obtiene desde la sesión.
    // - El paciente, especialidad y médico real se validan
    //   nuevamente en SeguimientoCitaService.
    //
    // =====================================================

    @GetMapping("/nuevo/{idConsulta}/horarios")
    @ResponseBody
    public Map<String, Object> obtenerHorariosPorFecha(
            @PathVariable Long idConsulta,

            @RequestParam("fecha")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,

            HttpSession session
    ) {

        Map<String, Object> respuesta =
                new LinkedHashMap<>();

        try {

            // =============================================
            // VALIDAR SESIÓN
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
            // CONSULTAR HORARIOS
            // =============================================

            List<DisponibilidadMedico> disponibilidades =
                    seguimientoCitaService
                            .listarHorariosPorFechaSeguimiento(
                                    idConsulta,
                                    idMedico,
                                    idSucursal,
                                    fecha
                            );


            // =============================================
            // PREPARAR JSON SEGURO
            // =============================================
            //
            // No enviamos la entidad completa al navegador.
            //
            // Esto evita:
            //
            // - exponer relaciones innecesarias;
            // - problemas con relaciones LAZY;
            // - ciclos de serialización;
            // - enviar información del paciente/médico que
            //   el calendario no necesita.
            //
            // El navegador solamente necesita:
            //
            // - idDisponibilidad;
            // - fecha;
            // - horaInicio;
            // - horaFin.
            //
            // =============================================

            List<Map<String, Object>> horarios =
                    new ArrayList<>();

            for (
                    DisponibilidadMedico disponibilidad
                    : disponibilidades
            ) {

                if (disponibilidad == null
                        ||
                        disponibilidad.getIdDisponibilidad() == null
                        ||
                        disponibilidad.getFecha() == null
                        ||
                        disponibilidad.getHoraInicio() == null
                        ||
                        disponibilidad.getHoraFin() == null) {

                    continue;
                }


                Map<String, Object> horario =
                        new LinkedHashMap<>();

                horario.put(
                        "idDisponibilidad",
                        disponibilidad.getIdDisponibilidad()
                );

                horario.put(
                        "fecha",
                        disponibilidad
                                .getFecha()
                                .toString()
                );

                horario.put(
                        "horaInicio",
                        disponibilidad
                                .getHoraInicio()
                                .toString()
                );

                horario.put(
                        "horaFin",
                        disponibilidad
                                .getHoraFin()
                                .toString()
                );


                horarios.add(
                        horario
                );
            }


            // =============================================
            // RESPUESTA CORRECTA
            // =============================================

            respuesta.put(
                    "ok",
                    true
            );

            respuesta.put(
                    "fecha",
                    fecha.toString()
            );

            respuesta.put(
                    "cantidad",
                    horarios.size()
            );

            respuesta.put(
                    "horarios",
                    horarios
            );

            return respuesta;


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            // =============================================
            // RESPUESTA DE ERROR
            // =============================================

            respuesta.put(
                    "ok",
                    false
            );

            respuesta.put(
                    "mensaje",
                    ex.getMessage()
            );

            respuesta.put(
                    "cantidad",
                    0
            );

            respuesta.put(
                    "horarios",
                    List.of()
            );

            return respuesta;
        }
    }


    // =====================================================
    // CU-12
    // CREAR CITA DE SEGUIMIENTO
    // =====================================================

    @PostMapping("/nuevo/{idConsulta}")
    public String crearSeguimiento(
            @PathVariable Long idConsulta,

            @Valid
            @ModelAttribute("seguimientoForm")
            SeguimientoCitaForm formulario,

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

            redirectAttributes
                    .addFlashAttribute(
                            "mensajeError",
                            ex.getMessage()
                    );

            return "redirect:/login";
        }


        // =================================================
        // BEAN VALIDATION
        // =================================================

        if (bindingResult.hasErrors()) {

            return recargarFormulario(
                    idConsulta,
                    idMedico,
                    idSucursal,
                    formulario,
                    model,
                    "Revise los datos ingresados."
            );
        }


        // =================================================
        // CREAR SEGUIMIENTO
        // =================================================

        try {

            Cita citaSeguimiento =
                    seguimientoCitaService
                            .crearSeguimiento(
                                    idConsulta,
                                    idMedico,
                                    idSucursal,
                                    formulario
                            );


            redirectAttributes
                    .addFlashAttribute(
                            "mensajeExito",
                            "La cita de seguimiento #"
                                    + citaSeguimiento.getIdCita()
                                    + " fue agendada correctamente."
                    );


            /*
             * La cita queda PENDIENTE_PAGO.
             *
             * Por ahora regresamos al panel médico.
             *
             * Luego podemos dirigir al detalle o
             * comprobante si tu flujo final lo requiere.
             */
            return "redirect:/medico";


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            return recargarFormulario(
                    idConsulta,
                    idMedico,
                    idSucursal,
                    formulario,
                    model,
                    ex.getMessage()
            );
        }
    }


    // =====================================================
    // RECARGAR FORMULARIO CON DATOS
    // =====================================================

    private String recargarFormulario(
            Long idConsulta,
            Long idMedico,
            Long idSucursal,
            SeguimientoCitaForm formulario,
            Model model,
            String mensajeError
    ) {

        try {

            ConsultaMedica consulta =
                    seguimientoCitaService
                            .prepararSeguimiento(
                                    idConsulta,
                                    idMedico,
                                    idSucursal
                            );

            List<DisponibilidadMedico> disponibilidades =
                    seguimientoCitaService
                            .listarDisponibilidades(
                                    idConsulta,
                                    idMedico,
                                    idSucursal
                            );


            model.addAttribute(
                    "consultaOrigen",
                    consulta
            );

            model.addAttribute(
                    "citaOrigen",
                    consulta.getCita()
            );

            model.addAttribute(
                    "seguimientoForm",
                    formulario
            );

            model.addAttribute(
                    "disponibilidades",
                    disponibilidades
            );

            model.addAttribute(
                    "tiposSeguimiento",
                    Cita.TipoSeguimiento.values()
            );

            model.addAttribute(
                    "prioridades",
                    Cita.PrioridadCita.values()
            );

            model.addAttribute(
                    "mensajeError",
                    mensajeError
            );


            return "medico/seguimiento-form";


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            model.addAttribute(
                    "mensajeError",
                    ex.getMessage()
            );

            return "medico/seguimiento-form";
        }
    }


    // =====================================================
    // OBTENER ID DE USUARIO DE SESIÓN
    // =====================================================

    private Long obtenerIdUsuario(
            HttpSession session
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "La sesión del médico no se encuentra disponible."
            );
        }

        Object valor =
                session.getAttribute(
                        ATRIBUTO_ID_USUARIO
                );

        if (valor == null) {

            throw new IllegalStateException(
                    "No existe un médico autenticado en la sesión."
            );
        }

        Long idUsuario;

        if (valor instanceof Long) {

            idUsuario =
                    (Long) valor;

        } else if (valor instanceof Integer) {

            idUsuario =
                    ((Integer) valor)
                            .longValue();

        } else if (valor instanceof Number) {

            idUsuario =
                    ((Number) valor)
                            .longValue();

        } else {

            try {

                idUsuario =
                        Long.valueOf(
                                valor.toString()
                        );

            } catch (NumberFormatException ex) {

                throw new IllegalStateException(
                        "El identificador del médico en sesión no es válido."
                );
            }
        }

        if (idUsuario <= 0) {

            throw new IllegalStateException(
                    "El identificador del médico en sesión no es válido."
            );
        }

        return idUsuario;
    }


    // =====================================================
    // OBTENER SUCURSAL DE SESIÓN
    // =====================================================

    private Long obtenerIdSucursal(
            HttpSession session
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "La sesión del médico no se encuentra disponible."
            );
        }

        Object valor =
                session.getAttribute(
                        ATRIBUTO_ID_SUCURSAL
                );

        if (valor == null) {

            throw new IllegalStateException(
                    "No existe una sucursal asociada a la sesión."
            );
        }

        Long idSucursal;

        if (valor instanceof Long) {

            idSucursal =
                    (Long) valor;

        } else if (valor instanceof Integer) {

            idSucursal =
                    ((Integer) valor)
                            .longValue();

        } else if (valor instanceof Number) {

            idSucursal =
                    ((Number) valor)
                            .longValue();

        } else {

            try {

                idSucursal =
                        Long.valueOf(
                                valor.toString()
                        );

            } catch (NumberFormatException ex) {

                throw new IllegalStateException(
                        "La sucursal almacenada en sesión no es válida."
                );
            }
        }

        if (idSucursal <= 0) {

            throw new IllegalStateException(
                    "La sucursal almacenada en sesión no es válida."
            );
        }

        return idSucursal;
    }
}