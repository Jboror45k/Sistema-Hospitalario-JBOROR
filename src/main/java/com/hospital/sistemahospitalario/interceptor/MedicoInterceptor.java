package com.hospital.sistemahospitalario.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * =========================================================
 * INTERCEPTOR: MedicoInterceptor
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * Protege todas las rutas pertenecientes al módulo médico.
 *
 * Solo permite el acceso a usuarios:
 *
 * - Con sesión activa.
 * - Con identificador de usuario válido.
 * - Con rol Médico.
 * - Con sucursal válida asignada.
 *
 * La validación detallada de:
 *
 * - médico activo;
 * - cita asignada al médico;
 * - cita perteneciente a la sucursal;
 * - estados permitidos;
 *
 * se realiza adicionalmente en los servicios de CU-08.
 *
 * RN-GLOBAL-007:
 *
 * Cuando la sesión no existe o ya no contiene un usuario válido,
 * se redirige al login con una bandera fija de sesión expirada.
 * El LoginController mostrará el mensaje oficial.
 *
 * =========================================================
 */
@Component
public class MedicoInterceptor
        implements HandlerInterceptor {

    // =====================================================
    // DATOS GUARDADOS POR LoginController
    // =====================================================

    private static final String SESION_ID_USUARIO =
            "idUsuario";

    private static final String SESION_ROL =
            "rolUsuario";

    private static final String SESION_ID_SUCURSAL =
            "idSucursalUsuario";

    // =====================================================
    // ROL AUTORIZADO
    // =====================================================

    private static final String ROL_MEDICO =
            "Médico";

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
        //
        // false evita crear una sesión nueva únicamente
        // por intentar acceder a una ruta protegida.
        // =================================================

        HttpSession session =
                request.getSession(
                        false
                );

        // =================================================
        // SESIÓN INEXISTENTE O EXPIRADA
        // =================================================

        if (session == null) {

            redirigirSesionExpirada(
                    request,
                    response
            );

            return false;
        }

        // =================================================
        // OBTENER DATOS DE SESIÓN
        // =================================================

        Object idUsuario =
                session.getAttribute(
                        SESION_ID_USUARIO
                );

        Object rolUsuario =
                session.getAttribute(
                        SESION_ROL
                );

        Object idSucursal =
                session.getAttribute(
                        SESION_ID_SUCURSAL
                );

        // =================================================
        // VALIDAR USUARIO
        //
        // Si la sesión existe pero perdió el identificador
        // del usuario, se considera inválida.
        // =================================================

        if (!(idUsuario instanceof Number numeroUsuario)
                || numeroUsuario.longValue() <= 0) {

            invalidarSesionSilenciosamente(
                    session
            );

            redirigirSesionExpirada(
                    request,
                    response
            );

            return false;
        }

        // =================================================
        // VALIDAR ROL
        // =================================================

        if (!(rolUsuario instanceof String rol)
                || rol.isBlank()) {

            invalidarSesionSilenciosamente(
                    session
            );

            redirigirSesionExpirada(
                    request,
                    response
            );

            return false;
        }

        // =================================================
        // SOLO MÉDICO
        //
        // Una sesión válida de otro rol no está expirada;
        // simplemente no está autorizada para este módulo.
        // =================================================

        if (!ROL_MEDICO.equalsIgnoreCase(
                rol.trim()
        )) {

            response.sendRedirect(
                    request.getContextPath()
                            + "/"
            );

            return false;
        }

        // =================================================
        // VALIDAR SUCURSAL
        //
        // El CU-08 trabaja por médico y sucursal.
        // Un médico sin sucursal válida no puede acceder
        // al módulo clínico.
        // =================================================

        if (!(idSucursal instanceof Number numeroSucursal)
                || numeroSucursal.longValue() <= 0) {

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
    // REDIRIGIR POR SESIÓN EXPIRADA
    // =====================================================

    private void redirigirSesionExpirada(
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

    private void invalidarSesionSilenciosamente(
            HttpSession session
    ) {

        if (session == null) {
            return;
        }

        try {

            session.invalidate();

        } catch (IllegalStateException ignored) {

            /*
             * La sesión ya estaba invalidada.
             * No se realiza ninguna acción adicional.
             */
        }
    }
}
