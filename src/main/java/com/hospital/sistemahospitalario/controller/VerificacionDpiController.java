package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.service.AutenticacionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * =========================================================
 * CONTROLADOR: Verificación de DPI
 * =========================================================
 * Recibe el DPI ingresado desde el modal del portal.
 *
 * Dependiendo del resultado:
 *
 * - Paciente con sesión iniciada:
 *   envía directamente al agendamiento.
 *
 * - DPI registrado:
 *   envía al inicio de sesión.
 *
 * - DPI no registrado:
 *   envía al formulario de registro.
 * =========================================================
 */
@Controller
public class VerificacionDpiController {

    private static final String SESION_ID_PACIENTE =
            "idPaciente";

    private final AutenticacionService autenticacionService;

    public VerificacionDpiController(
            AutenticacionService autenticacionService
    ) {
        this.autenticacionService =
                autenticacionService;
    }

    /**
     * Verifica el DPI utilizando PostgreSQL.
     *
     * URL:
     * POST /verificar-dpi
     */
    @PostMapping("/verificar-dpi")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> verificarDpi(
            @RequestParam(name = "dpi", required = false)
            String dpi,

            HttpSession session
    ) {

        Map<String, Object> respuesta =
                new LinkedHashMap<>();

        /*
         * Si ya existe una sesión autenticada,
         * no es necesario volver a verificar la cuenta.
         */
        if (
                session.getAttribute(
                        SESION_ID_PACIENTE
                ) != null
        ) {

            respuesta.put(
                    "exito",
                    true
            );

            respuesta.put(
                    "mensaje",
                    "La sesión del paciente ya está activa."
            );

            respuesta.put(
                    "destino",
                    "/citas/agendar"
            );

            return ResponseEntity.ok(
                    respuesta
            );
        }

        /*
         * Limpia el DPI recibido.
         */
        String dpiLimpio =
                dpi == null
                        ? ""
                        : dpi.trim();

        /*
         * Validación del formato.
         */
        if (!dpiLimpio.matches("\\d{13}")) {

            respuesta.put(
                    "exito",
                    false
            );

            respuesta.put(
                    "mensaje",
                    "El DPI debe contener exactamente 13 dígitos."
            );

            return ResponseEntity
                    .badRequest()
                    .body(respuesta);
        }

        try {

            Optional<Usuario> pacienteEncontrado =
                    autenticacionService
                            .buscarPacientePorDpi(
                                    dpiLimpio
                            );

            /*
             * El DPI pertenece a un paciente registrado.
             */
            if (pacienteEncontrado.isPresent()) {

                respuesta.put(
                        "exito",
                        true
                );

                respuesta.put(
                        "registrado",
                        true
                );

                respuesta.put(
                        "mensaje",
                        "Cuenta localizada. Será dirigido al inicio de sesión."
                );

                respuesta.put(
                        "destino",
                        "/login?dpi=" + dpiLimpio
                );

                return ResponseEntity.ok(
                        respuesta
                );
            }

            /*
             * No existe una cuenta de paciente con ese DPI.
             */
            respuesta.put(
                    "exito",
                    true
            );

            respuesta.put(
                    "registrado",
                    false
            );

            respuesta.put(
                    "mensaje",
                    "No existe una cuenta con este DPI. "
                            + "Será dirigido al registro."
            );

            respuesta.put(
                    "destino",
                    "/registro?dpi=" + dpiLimpio
            );

            return ResponseEntity.ok(
                    respuesta
            );

        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            respuesta.put(
                    "exito",
                    false
            );

            respuesta.put(
                    "mensaje",
                    ex.getMessage()
            );

            return ResponseEntity
                    .badRequest()
                    .body(respuesta);
        }
    }
}