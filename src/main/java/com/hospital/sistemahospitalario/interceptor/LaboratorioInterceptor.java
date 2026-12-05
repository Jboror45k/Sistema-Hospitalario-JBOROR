package com.hospital.sistemahospitalario.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * =========================================================
 * INTERCEPTOR: Laboratorio
 * =========================================================
 *
 * CU-09 - Gestión de Laboratorio
 *
 * Protege:
 *
 * /laboratorio
 * /laboratorio/**
 *
 * Solo permite acceso a usuarios autenticados
 * con rol Laboratorista.
 *
 * =========================================================
 */
@Component
public class LaboratorioInterceptor
        implements HandlerInterceptor {

    // =====================================================
    // CONSTANTES DE SESIÓN
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ROL =
            "rolUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    private static final String ROL_LABORATORISTA =
            "Laboratorista";

    // =====================================================
    // PRE HANDLE
    // =====================================================

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {

        // =================================================
        // OBTENER SESIÓN
        // =================================================

        HttpSession session =
                request.getSession(false);

        // =================================================
        // SIN SESIÓN
        // =================================================

        if (session == null) {

            redirigirLogin(
                    request,
                    response
            );

            return false;
        }

        // =================================================
        // VALIDAR ID USUARIO
        // =================================================

        Object idUsuarioSesion =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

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
        // VALIDAR SUCURSAL
        // =================================================

        Object idSucursalSesion =
                session.getAttribute(
                        SESION_ID_SUCURSAL
                );

        if (!(idSucursalSesion instanceof Number numeroSucursal)
                ||
                numeroSucursal.longValue() <= 0) {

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

        Object rolSesion =
                session.getAttribute(
                        SESION_ROL
                );

        if (!(rolSesion instanceof String rol)
                ||
                rol.isBlank()) {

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
        // SOLO LABORATORISTA
        // =================================================

        if (!ROL_LABORATORISTA
                .equalsIgnoreCase(
                        rol.trim()
                )) {

            /*
             * Existe una sesión válida,
             * pero pertenece a otro rol.
             *
             * No destruimos la sesión.
             */
            response.sendRedirect(
                    request.getContextPath()
                            + "/"
            );

            return false;
        }

        // =================================================
        // ACCESO PERMITIDO
        // =================================================

        return true;
    }

    // =====================================================
    // REDIRIGIR AL LOGIN
    // =====================================================

    private void redirigirLogin(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws Exception {

        response.sendRedirect(
                request.getContextPath()
                        + "/login?sesionExpirada=true"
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