
package com.hospital.sistemahospitalario.config;

import com.hospital.sistemahospitalario.interceptor.AdministradorInterceptor;
import com.hospital.sistemahospitalario.interceptor.CajaInterceptor;
import com.hospital.sistemahospitalario.interceptor.EnfermeriaInterceptor;
import com.hospital.sistemahospitalario.interceptor.LaboratorioInterceptor;
import com.hospital.sistemahospitalario.interceptor.MedicoInterceptor;
import com.hospital.sistemahospitalario.interceptor.MovimientoInventarioInterceptor;
import com.hospital.sistemahospitalario.interceptor.RecepcionInterceptor;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * =========================================================
 * CONFIGURACIÓN DE INTERCEPTORES
 * =========================================================
 *
 * Protege los módulos internos del Sistema Hospitalario.
 *
 * Módulos protegidos:
 *
 * - Recepción
 * - Caja
 * - Enfermería
 * - Médico
 * - Laboratorio
 * - Supervisión de Laboratorio por Administrador
 * - Configuración de Especialidades por Sede
 * - Farmacia
 *
 * CU-14:
 * - Mantenimiento de Especialidades
 *
 * CU-15:
 * - Bitácora de Movimientos de Inventario
 * - Acceso para Farmacéutico y Administrador
 *
 * =========================================================
 */
@Configuration
public class ConfiguracionInterceptors
        implements WebMvcConfigurer {

    // =====================================================
    // INTERCEPTORES
    // =====================================================

    private final RecepcionInterceptor
            recepcionInterceptor;

    private final CajaInterceptor
            cajaInterceptor;

    private final EnfermeriaInterceptor
            enfermeriaInterceptor;

    private final MedicoInterceptor
            medicoInterceptor;

    private final LaboratorioInterceptor
            laboratorioInterceptor;

    private final AdministradorInterceptor
            administradorInterceptor;

    /**
     * CU-11
     * Protege el módulo de Farmacia.
     */
    private final FarmaciaInterceptor
            farmaciaInterceptor;

    /**
     * CU-15
     * Protege la Bitácora de Movimientos de Inventario.
     *
     * Permite acceso a:
     * - Farmacéutico.
     * - Administrador.
     */
    private final MovimientoInventarioInterceptor
            movimientoInventarioInterceptor;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ConfiguracionInterceptors(
            RecepcionInterceptor recepcionInterceptor,
            CajaInterceptor cajaInterceptor,
            EnfermeriaInterceptor enfermeriaInterceptor,
            MedicoInterceptor medicoInterceptor,
            LaboratorioInterceptor laboratorioInterceptor,
            AdministradorInterceptor administradorInterceptor,
            FarmaciaInterceptor farmaciaInterceptor,
            MovimientoInventarioInterceptor movimientoInventarioInterceptor
    ) {

        this.recepcionInterceptor =
                recepcionInterceptor;

        this.cajaInterceptor =
                cajaInterceptor;

        this.enfermeriaInterceptor =
                enfermeriaInterceptor;

        this.medicoInterceptor =
                medicoInterceptor;

        this.laboratorioInterceptor =
                laboratorioInterceptor;

        this.administradorInterceptor =
                administradorInterceptor;

        this.farmaciaInterceptor =
                farmaciaInterceptor;

        this.movimientoInventarioInterceptor =
                movimientoInventarioInterceptor;
    }

    // =====================================================
    // REGISTRAR INTERCEPTORES
    // =====================================================

    @Override
    public void addInterceptors(
            InterceptorRegistry registry
    ) {

        // =================================================
        // CU-05
        // RECEPCIÓN
        // =================================================

        registry.addInterceptor(
                        recepcionInterceptor
                )
                .addPathPatterns(
                        "/recepcion",
                        "/recepcion/**"
                );

        // =================================================
        // CU-06
        // CAJA
        // =================================================

        registry.addInterceptor(
                        cajaInterceptor
                )
                .addPathPatterns(
                        "/caja",
                        "/caja/**"
                );

        // =================================================
        // CU-07
        // ENFERMERÍA
        // =================================================

        registry.addInterceptor(
                        enfermeriaInterceptor
                )
                .addPathPatterns(
                        "/enfermeria",
                        "/enfermeria/**"
                );

        // =================================================
        // CU-08
        // MÉDICO
        // =================================================

        registry.addInterceptor(
                        medicoInterceptor
                )
                .addPathPatterns(
                        "/medico",
                        "/medico/**"
                );

        // =================================================
        // CU-09
        // LABORATORISTA
        // =================================================

        registry.addInterceptor(
                        laboratorioInterceptor
                )
                .addPathPatterns(
                        "/laboratorio",
                        "/laboratorio/**"
                );

        // =================================================
        // CU-09 / CU-13 / CU-14
        // ADMINISTRADOR
        //
        // Protege:
        //
        // - Validación de resultados de laboratorio.
        // - Configuración de Especialidades por Sede.
        // - Mantenimiento de Especialidades.
        //
        // No estamos protegiendo todo /usuarios/**.
        // =================================================

        registry.addInterceptor(
                        administradorInterceptor
                )
                .addPathPatterns(
                        "/usuarios/laboratorio-validacion",
                        "/usuarios/laboratorio-validacion/**",
                        "/branch-specialty",
                        "/branch-specialty/**",

                        // CU-14 - MANTENIMIENTO DE ESPECIALIDADES
                        "/admin/especialidades",
                        "/admin/especialidades/**",

                        // CU-14 - MANTENIMIENTO DE SUCURSALES
                        "/admin/sucursales",
                        "/admin/sucursales/**",

                        // =================================================
                        // CU-14 - MANTENIMIENTO DE CATÁLOGOS
                        // =================================================
                        //
                        // Protege el menú principal y los catálogos
                        // administrativos del Sistema Hospitalario.
                        //
                        // Solo el Administrador puede ingresar.
                        //
                        // No modifica la seguridad de Caja, Recepción,
                        // Enfermería, Médico, Laboratorio ni Farmacia.
                        //
                        // =================================================

                        "/admin",
                        "/admin/**"
                );

        // =================================================
        // CU-11
        // FARMACIA
        // =================================================
        //
        // Protege todas las operaciones del módulo:
        //
        // /farmacia
        // /farmacia/**
        //
        // Solo un usuario cuya sesión tenga rol
        // Farmacéutico podrá atravesar esta primera
        // barrera de seguridad.
        //
        // Las operaciones críticas se vuelven a validar
        // contra la base de datos dentro de
        // DespachoMedicamentoService.
        //
        // =================================================

        registry.addInterceptor(
                        farmaciaInterceptor
                )
                .addPathPatterns(
                        "/farmacia",
                        "/farmacia/**"
                );

        // =================================================
        // CU-15
        // BITÁCORA DE MOVIMIENTOS DE INVENTARIO
        // =================================================
        //
        // Acceso permitido:
        //
        // - Farmacéutico.
        // - Administrador.
        //
        // Se protege:
        //
        // /movimientos-inventario
        // /movimientos-inventario/**
        //
        // Este interceptor es independiente del
        // FarmaciaInterceptor del CU-11.
        //
        // El Service vuelve a validar:
        //
        // - Usuario activo.
        // - Rol autorizado.
        // - Sucursal correspondiente.
        // - Permisos para ajustes de inventario.
        //
        // No se modifican las rutas ni los permisos
        // de los casos de uso anteriores.
        //
        // =================================================

        registry.addInterceptor(
                        movimientoInventarioInterceptor
                )
                .addPathPatterns(
                        "/movimientos-inventario",
                        "/movimientos-inventario/**"
                );
    }
}
