
package com.hospital.sistemahospitalario.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/dashboard")
public class DashboardController {

    private final JdbcTemplate jdbc;

    public DashboardController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public String dashboard() {
        return "admin/dashboard";
    }

    @GetMapping("/sedes")
    @ResponseBody
    public List<Map<String, Object>> sedes() {
        return jdbc.queryForList("""
            SELECT id_sucursal AS id,
                   nombre_sucursal AS nombre
            FROM sucursales
            ORDER BY nombre_sucursal
            """);
    }

    @GetMapping("/datos")
    @ResponseBody
    public Map<String, Object> datos(
            @RequestParam(required = false) Long sedeId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha) {

        Map<String, Object> resultado = new LinkedHashMap<>();

        resultado.put("pagos", pagos(sedeId, fecha));
        resultado.put("citas", citas(sedeId, fecha));
        resultado.put("inventario", inventario(sedeId, fecha));
        resultado.put("recepcion", recepcion(sedeId, fecha));
        resultado.put("especialidades", especialidades(sedeId, fecha));
        resultado.put("ingresos", ingresos(sedeId, fecha));
        resultado.put("medicos", medicos(sedeId, fecha));
        resultado.put("laboratorio", laboratorio(sedeId, fecha));
        resultado.put("farmacia", farmacia(sedeId, fecha));

        return resultado;
    }

    private List<Map<String, Object>> consultar(
            StringBuilder sql, List<Object> parametros) {
        return jdbc.queryForList(sql.toString(), parametros.toArray());
    }

    private void filtrarFecha(
            StringBuilder sql,
            List<Object> parametros,
            String columna,
            LocalDate fecha) {

        if (fecha != null) {
            sql.append(" AND ").append(columna)
                    .append(" >= ? AND ").append(columna)
                    .append(" < ? ");

            parametros.add(Date.valueOf(fecha));
            parametros.add(Date.valueOf(fecha.plusDays(1)));
        }
    }

    private void filtrarSede(
            StringBuilder sql,
            List<Object> parametros,
            String columna,
            Long sedeId) {

        if (sedeId != null) {
            sql.append(" AND ").append(columna).append(" = ? ");
            parametros.add(sedeId);
        }
    }

    // 1. METODOS DE PAGO - VISA, MASTERCARD Y EFECTIVO
    private List<Map<String, Object>> pagos(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT m.metodo_pago AS nombre,
                   COUNT(p.id_pago) AS cantidad
            FROM (
                VALUES ('VISA'), ('MASTERCARD'), ('EFECTIVO')
            ) AS m(metodo_pago)
            LEFT JOIN (
                SELECT p.id_pago, p.metodo_pago
                FROM pagos p
                LEFT JOIN citas c ON c.id_cita = p.id_cita
                LEFT JOIN ordenes_laboratorio ol
                    ON ol.id_orden_laboratorio =
                       p.id_orden_laboratorio
                LEFT JOIN citas cl
                    ON cl.id_cita = ol.id_cita
                WHERE p.estado = 'APROBADO'
            """);

        List<Object> params = new ArrayList<>();

        if (sedeId != null) {
            sql.append("""
                AND COALESCE(c.id_sucursal, cl.id_sucursal) = ?
                """);
            params.add(sedeId);
        }

        filtrarFecha(sql, params, "p.fecha_procesamiento", fecha);

        sql.append("""
                ) p ON p.metodo_pago = m.metodo_pago
            GROUP BY m.metodo_pago
            ORDER BY CASE m.metodo_pago
                WHEN 'VISA' THEN 1
                WHEN 'MASTERCARD' THEN 2
                WHEN 'EFECTIVO' THEN 3
            END
            """);

        return consultar(sql, params);
    }

    // 2. CITAS POR ESTADO
    private List<Map<String, Object>> citas(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT c.estado AS nombre,
                   COUNT(*) AS cantidad
            FROM citas c
            WHERE 1 = 1
            """);

        List<Object> params = new ArrayList<>();
        filtrarSede(sql, params, "c.id_sucursal", sedeId);
        filtrarFecha(sql, params, "c.fecha_creacion", fecha);

        sql.append("""
            GROUP BY c.estado
            ORDER BY cantidad DESC
            """);

        return consultar(sql, params);
    }

    // 3. MOVIMIENTOS DE INVENTARIO
    private List<Map<String, Object>> inventario(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT m.tipo_movimiento AS nombre,
                   COUNT(*) AS cantidad
            FROM movimientos_inventario m
            WHERE m.estado = TRUE
            """);

        List<Object> params = new ArrayList<>();

        filtrarSede(sql, params, "m.id_sucursal_origen", sedeId);
        filtrarFecha(sql, params, "m.fecha_movimiento", fecha);

        sql.append("""
            GROUP BY m.tipo_movimiento
            ORDER BY cantidad DESC
            """);

        return consultar(sql, params);
    }

    // 4. RECEPCION DE PACIENTES
    private List<Map<String, Object>> recepcion(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT 'Pacientes recibidos' AS nombre,
                   COUNT(*) AS cantidad
            FROM citas c
            WHERE c.fecha_hora_llegada IS NOT NULL
            """);

        List<Object> params = new ArrayList<>();

        filtrarSede(sql, params, "c.id_sucursal", sedeId);
        filtrarFecha(sql, params, "c.fecha_hora_llegada", fecha);

        return consultar(sql, params);
    }

    // 5. CITAS POR ESPECIALIDAD
    private List<Map<String, Object>> especialidades(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT e.nombre_especialidad AS nombre,
                   COUNT(*) AS cantidad
            FROM citas c
            INNER JOIN especialidades e
                ON e.id_especialidad = c.id_especialidad
            WHERE 1 = 1
            """);

        List<Object> params = new ArrayList<>();

        filtrarSede(sql, params, "c.id_sucursal", sedeId);
        filtrarFecha(sql, params, "c.fecha_creacion", fecha);

        sql.append("""
            GROUP BY e.nombre_especialidad
            ORDER BY cantidad DESC
            """);

        return consultar(sql, params);
    }

    // 6. INGRESOS ECONOMICOS
    private List<Map<String, Object>> ingresos(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT p.metodo_pago AS nombre,
                   COALESCE(SUM(p.monto), 0) AS cantidad
            FROM pagos p
            LEFT JOIN citas c
                ON c.id_cita = p.id_cita
            LEFT JOIN ordenes_laboratorio ol
                ON ol.id_orden_laboratorio =
                   p.id_orden_laboratorio
            LEFT JOIN citas cl
                ON cl.id_cita = ol.id_cita
            WHERE p.estado = 'APROBADO'
              AND p.metodo_pago IS NOT NULL
            """);

        List<Object> params = new ArrayList<>();

        if (sedeId != null) {
            sql.append("""
                AND COALESCE(c.id_sucursal, cl.id_sucursal) = ?
                """);
            params.add(sedeId);
        }

        filtrarFecha(sql, params, "p.fecha_procesamiento", fecha);

        sql.append("""
            GROUP BY p.metodo_pago
            ORDER BY cantidad DESC
            """);

        return consultar(sql, params);
    }

    // 7. CONSULTAS POR MEDICO
    private List<Map<String, Object>> medicos(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT u.nombre_completo AS nombre,
                   COUNT(*) AS cantidad
            FROM consultas_medicas cm
            INNER JOIN usuarios u
                ON u.id_usuario = cm.id_medico
            INNER JOIN citas c
                ON c.id_cita = cm.id_cita
            WHERE cm.fecha_hora_finalizacion IS NOT NULL
            """);

        List<Object> params = new ArrayList<>();

        filtrarSede(sql, params, "c.id_sucursal", sedeId);
        filtrarFecha(sql, params,
                "cm.fecha_hora_finalizacion", fecha);

        sql.append("""
            GROUP BY u.id_usuario, u.nombre_completo
            ORDER BY cantidad DESC
            """);

        return consultar(sql, params);
    }

    // 8. RESULTADOS DE LABORATORIO
    private List<Map<String, Object>> laboratorio(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT 'Resultados publicados' AS nombre,
                   COUNT(*) AS cantidad
            FROM resultados_laboratorio r
            INNER JOIN detalle_orden_laboratorio d
                ON d.id_detalle_orden_laboratorio =
                   r.id_detalle_orden_laboratorio
            INNER JOIN ordenes_laboratorio ol
                ON ol.id_orden_laboratorio =
                   d.id_orden_laboratorio
            LEFT JOIN consultas_medicas cm
                ON cm.id_consulta_medica =
                   ol.id_consulta_medica
            LEFT JOIN citas c
                ON c.id_cita = COALESCE(
                    ol.id_cita, cm.id_cita
                )
            WHERE r.publicado = TRUE
            """);

        List<Object> params = new ArrayList<>();

        filtrarSede(sql, params, "c.id_sucursal", sedeId);
        filtrarFecha(sql, params,
                "r.fecha_hora_publicacion", fecha);

        return consultar(sql, params);
    }

    // 9. DESPACHOS DE FARMACIA
    private List<Map<String, Object>> farmacia(
            Long sedeId, LocalDate fecha) {

        StringBuilder sql = new StringBuilder("""
            SELECT 'Despachos registrados' AS nombre,
                   COUNT(*) AS cantidad
            FROM despachos d
            WHERE d.fecha_hora_despacho IS NOT NULL
            """);

        List<Object> params = new ArrayList<>();

        filtrarSede(sql, params, "d.id_sucursal", sedeId);
        filtrarFecha(sql, params,
                "d.fecha_hora_despacho", fecha);

        return consultar(sql, params);
    }
}
