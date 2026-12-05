
package com.hospital.sistemahospitalario.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * =========================================================
 * CU-15 - INTERCEPTOR: MOVIMIENTOS DE INVENTARIO
 * =========================================================
 *
 * Permite acceso únicamente a:
 *
 * - Farmacéutico.
 * - Administrador.
 *
 * La seguridad por sucursal y las validaciones
 * de permisos se refuerzan en el Service.
 *
 * =========================================================
 */
@Component
public class MovimientoInventarioInterceptor
        implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws Exception {

        HttpSession session = request.getSession(false);

        if (session == null
                || session.getAttribute("idUsuario") == null) {

            response.sendRedirect(
                    request.getContextPath() + "/login-interno"
            );

            return false;
        }

        Object rolSesion = session.getAttribute("rolUsuario");

        if (!(rolSesion instanceof String rol)) {

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN
            );

            return false;
        }

        boolean administrador =
                rol.trim().equalsIgnoreCase("Administrador");

        boolean farmaceutico =
                rol.trim().equalsIgnoreCase("Farmacéutico");

        if (!administrador && !farmaceutico) {

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN
            );

            return false;
        }

        return true;
    }
}
