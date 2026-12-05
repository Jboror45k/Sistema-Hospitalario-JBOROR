package com.hospital.sistemahospitalario.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * =========================================================
 * INTERCEPTOR: FarmaciaInterceptor
 * =========================================================
 *
 * CU-11 - Despacho de Medicamentos
 *
 * Protege las rutas:
 *
 * /farmacia
 * /farmacia/**
 *
 * Solo permite acceso a usuarios autenticados
 * con rol Farmacéutico.
 *
 * IMPORTANTE:
 *
 * Este interceptor protege la navegación.
 *
 * Las operaciones sensibles, como:
 *
 * - descontar inventario;
 * - confirmar despacho;
 * - validar sucursal;
 *
 * también se vuelven a validar contra la base
 * de datos dentro de DespachoMedicamentoService.
 *
 * =========================================================
 */
@Component
public class FarmaciaInterceptor
        implements HandlerInterceptor {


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
        // OBTENER SESIÓN EXISTENTE
        // =================================================

        HttpSession session =
                request.getSession(false);


        // =================================================
        // VALIDAR SESIÓN
        // =================================================

        if (session == null) {

            response.sendRedirect(
                    request.getContextPath()
                            + "/login-interno"
            );

            return false;
        }


        // =================================================
        // OBTENER DATOS DE SESIÓN
        // =================================================

        Object idUsuario =
                session.getAttribute(
                        "idUsuario"
                );

        Object rolUsuario =
                session.getAttribute(
                        "rolUsuario"
                );


        // =================================================
        // VALIDAR USUARIO AUTENTICADO
        // =================================================

        if (idUsuario == null) {

            session.invalidate();

            response.sendRedirect(
                    request.getContextPath()
                            + "/login-interno"
            );

            return false;
        }


        // =================================================
        // VALIDAR ROL
        // =================================================

        if (
                rolUsuario == null
                        ||
                        !rolUsuario
                                .toString()
                                .trim()
                                .equalsIgnoreCase(
                                        "Farmacéutico"
                                )
        ) {

            response.sendRedirect(
                    request.getContextPath()
                            + "/acceso-denegado"
            );

            return false;
        }


        // =================================================
        // ACCESO PERMITIDO
        // =================================================

        return true;
    }
}