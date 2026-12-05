package com.hospital.sistemahospitalario.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * =========================================================
 * INTERCEPTOR: Administrador
 * =========================================================
 *
 * Protege funciones exclusivas del Administrador.
 *
 * CU-09:
 *
 * - Validación de resultados de laboratorio.
 * - Evita que Laboratoristas, Médicos, Cajeros,
 *   Enfermeros u otros roles accedan a la
 *   supervisión de resultados.
 *
 * RN-GLOBAL-007:
 *
 * - El usuario debe estar autenticado.
 *
 * =========================================================
 */
@Component
public class AdministradorInterceptor
        implements HandlerInterceptor {

    // =====================================================
    // SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ROL =
            "rolUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String ROL_ADMINISTRADOR =
            "Administrador";


    // =====================================================
    // PRE HANDLE
    // =====================================================

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {

        HttpSession session =
                request.getSession(
                        false
                );


        // =================================================
        // NO EXISTE SESIÓN
        // =================================================

        if (session == null) {

            redirigirLogin(
                    request,
                    response
            );

            return false;
        }


        // =================================================
        // OBTENER DATOS
        // =================================================

        Object idUsuarioSesion =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

        Object rolSesion =
                session.getAttribute(
                        SESION_ROL
                );

        Object idSucursalSesion =
                session.getAttribute(
                        SESION_ID_SUCURSAL
                );


        // =================================================
        // VALIDAR USUARIO
        // =================================================

        if (!(idUsuarioSesion instanceof Number numeroUsuario)
                ||
                numeroUsuario.longValue() <= 0) {

            invalidarSesion(
                    session
            );

            redirigirLogin(
                    request,
                    response
            );

            return false;
        }


        // =================================================
        // VALIDAR ROL
        // =================================================

        if (!(rolSesion instanceof String rol)
                ||
                rol.isBlank()
                ||
                !ROL_ADMINISTRADOR
                        .equalsIgnoreCase(
                                rol.trim()
                        )) {

            redirigirSegunRol(
                    request,
                    response,
                    rolSesion
            );

            return false;
        }


        // =================================================
        // VALIDAR SUCURSAL
        //
        // La supervisión de laboratorio es por sede.
        // =================================================

        if (!(idSucursalSesion instanceof Number numeroSucursal)
                ||
                numeroSucursal.longValue() <= 0) {

            response.sendRedirect(
                    request.getContextPath()
                            + "/usuarios"
            );

            return false;
        }


        // =================================================
        // ACCESO PERMITIDO
        // =================================================

        return true;
    }


    // =====================================================
    // REDIRECCIÓN A LOGIN
    // =====================================================

    private void redirigirLogin(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws Exception {

        response.sendRedirect(
                request.getContextPath()
                        + "/login"
        );
    }


    // =====================================================
    // REDIRECCIÓN SEGÚN ROL
    // =====================================================

    private void redirigirSegunRol(
            HttpServletRequest request,
            HttpServletResponse response,
            Object rolSesion
    ) throws Exception {

        String ruta =
                "/";

        if (rolSesion instanceof String rol
                &&
                !rol.isBlank()) {

            String rolNormalizado =
                    rol.trim()
                            .toLowerCase();

            ruta =
                    switch (
                            rolNormalizado
                            ) {

                        case "administrador",
                             "admin" ->
                                "/usuarios";

                        case "recepcionista" ->
                                "/recepcion";

                        case "cajero" ->
                                "/caja/cobro-consulta";

                        case "enfermero" ->
                                "/enfermeria";

                        case "médico",
                             "medico" ->
                                "/medico";

                        case "laboratorista" ->
                                "/laboratorio";

                        case "paciente" ->
                                "/citas/agendar";

                        default ->
                                "/";
                    };
        }


        response.sendRedirect(
                request.getContextPath()
                        + ruta
        );
    }


    // =====================================================
    // INVALIDAR SESIÓN
    // =====================================================

    private void invalidarSesion(
            HttpSession session
    ) {

        if (session == null) {

            return;
        }

        try {

            session.invalidate();

        } catch (
                IllegalStateException ignored
        ) {

            /*
             * La sesión ya estaba invalidada.
             */
        }
    }
}