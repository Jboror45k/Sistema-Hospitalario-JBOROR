package com.hospital.sistemahospitalario.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * =========================================================
 * INTERCEPTOR: RecepcionInterceptor
 * =========================================================
 *
 * Protege el CU-05:
 * Recepción y Verificación de Cita.
 *
 * Solo permite el acceso a usuarios autenticados
 * con rol Recepcionista.
 * =========================================================
 */
@Component
public class RecepcionInterceptor
        implements HandlerInterceptor {

    // =====================================================
    // DATOS GUARDADOS POR LoginController
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ROL =
            "rolUsuario";

    // =====================================================
    // ROL AUTORIZADO
    // =====================================================

    private static final String ROL_RECEPCIONISTA =
            "Recepcionista";

    // =====================================================
    // VALIDAR ACCESO
    // =====================================================

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {

        // =================================================
        // OBTENER SESIÓN EXISTENTE
        // =================================================

        HttpSession session =
                request.getSession(false);

        // =================================================
        // NO EXISTE SESIÓN
        // =================================================

        if (session == null) {

            response.sendRedirect(
                    request.getContextPath()
                            + "/login"
            );

            return false;
        }

        // =================================================
        // OBTENER ID DEL USUARIO
        // =================================================

        Object idUsuario =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

        // =================================================
        // OBTENER ROL
        // =================================================

        Object rolUsuario =
                session.getAttribute(
                        SESION_ROL
                );

        // =================================================
        // SESIÓN SIN USUARIO VÁLIDO
        // =================================================

        if (!(idUsuario instanceof Number numero)
                || numero.longValue() <= 0) {

            response.sendRedirect(
                    request.getContextPath()
                            + "/login"
            );

            return false;
        }

        // =================================================
        // SESIÓN SIN ROL VÁLIDO
        // =================================================

        if (!(rolUsuario instanceof String rol)
                || rol.isBlank()) {

            response.sendRedirect(
                    request.getContextPath()
                            + "/login"
            );

            return false;
        }

        // =================================================
        // SOLO RECEPCIONISTA
        // =================================================

        if (!ROL_RECEPCIONISTA.equalsIgnoreCase(
                rol.trim()
        )) {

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
}