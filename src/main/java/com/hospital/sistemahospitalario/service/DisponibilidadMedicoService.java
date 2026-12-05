package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.DisponibilidadMedico;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Disponibilidad médica
 * =========================================================
 *
 * Define las operaciones necesarias para consultar,
 * generar, reservar, liberar y reasignar horarios médicos.
 *
 * Se utiliza en:
 *
 * - CU-03: Agendamiento de citas.
 * - CU-05: Recepción y Verificación de Cita.
 * - CU-12: Agendamiento de Cita de Seguimiento.
 *
 * =========================================================
 */
public interface DisponibilidadMedicoService {

    // =====================================================
    // CONSULTAR DISPONIBILIDADES FUTURAS
    // =====================================================

    List<DisponibilidadMedico> listarDisponibilidadesFuturas(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad
    );


    // =====================================================
    // CONSULTAR HORARIOS POR FECHA
    // =====================================================

    List<DisponibilidadMedico> listarHorariosDisponibles(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fecha
    );


    // =====================================================
    // CU-03 / CU-12
    // GENERAR HORARIOS OFICIALES DEL MÉDICO
    // =====================================================
    //
    // Genera únicamente los horarios faltantes para una
    // fecha determinada.
    //
    // Esta operación representa la agenda común utilizada
    // tanto por:
    //
    // - CU-03: Agendamiento de cita normal.
    // - CU-12: Agendamiento de cita de seguimiento.
    //
    // Ambos casos de uso utilizan exactamente los mismos
    // bloques horarios.
    //
    // LUNES A VIERNES:
    //
    // 07:00 - 08:00
    // 08:00 - 09:00
    //
    // 09:00 - 09:30
    // DESAYUNO - NO SE GENERA CITA
    //
    // 09:30 - 10:30
    // 10:30 - 11:30
    // 11:30 - 12:30
    //
    // 12:30 - 13:30
    // ALMUERZO - NO SE GENERA CITA
    //
    // 13:30 - 14:30
    // 14:30 - 15:30
    // 15:30 - 16:30
    //
    // 16:30 - 17:00
    // MARGEN ADMINISTRATIVO - NO SE GENERA CITA
    //
    // SÁBADO:
    //
    // 08:00 - 09:00
    // 09:00 - 10:00
    // 10:00 - 11:00
    // 11:00 - 12:00
    //
    // DOMINGO:
    //
    // No se generan horarios.
    //
    // =====================================================

    List<DisponibilidadMedico> generarHorariosParaFecha(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fecha
    );


    // =====================================================
    // CU-12
    // GENERAR HORARIOS FIJOS PARA SEGUIMIENTO
    // =====================================================
    //
    // Se conserva este método para no romper CU-12.
    //
    // Internamente utilizará la misma agenda general
    // definida en generarHorariosParaFecha().
    //
    // CU-12 mantiene además sus propias reglas:
    //
    // - La fecha debe ser posterior al día actual.
    // - No se permiten domingos.
    // - Médico, sucursal y especialidad deben coincidir.
    //
    // =====================================================

    List<DisponibilidadMedico> generarHorariosSeguimientoParaFecha(
            Long idMedico,
            Long idSucursal,
            Long idEspecialidad,
            LocalDate fecha
    );


    // =====================================================
    // BUSCAR POR ID
    // =====================================================

    Optional<DisponibilidadMedico> buscarPorId(
            Long idDisponibilidad
    );


    // =====================================================
    // RESERVAR TEMPORALMENTE
    // CU-03 / CU-12
    // =====================================================

    DisponibilidadMedico reservarTemporalmente(
            Long idDisponibilidad
    );


    // =====================================================
    // LIBERAR RESERVA
    // CU-03 / CU-12
    // =====================================================

    void liberarReserva(
            Long idDisponibilidad
    );


    // =====================================================
    // LIBERAR RESERVAS VENCIDAS
    // CU-03 / CU-12
    // =====================================================

    void liberarReservasVencidas();


    // =====================================================
    // FA07
    // CAMBIAR DISPONIBILIDAD POR REASIGNACIÓN
    // =====================================================

    /**
     * Cambia de forma atómica el horario asociado
     * a una cita durante una reasignación médica.
     *
     * La operación:
     *
     * 1. Bloquea la disponibilidad anterior.
     * 2. Bloquea la nueva disponibilidad.
     * 3. Comprueba nuevamente que el nuevo horario
     *    continúe DISPONIBLE.
     * 4. Libera el horario anterior.
     * 5. Marca como OCUPADO el nuevo horario.
     *
     * Los bloqueos se adquieren siempre en orden de ID
     * para disminuir el riesgo de interbloqueos.
     *
     * La operación se ejecuta dentro de una transacción,
     * por lo que ante cualquier error se realizará rollback.
     *
     * @param idDisponibilidadActual horario actual
     * @param idNuevaDisponibilidad nuevo horario
     * @return nueva disponibilidad ocupada
     */
    DisponibilidadMedico cambiarDisponibilidadPorReasignacion(
            Long idDisponibilidadActual,
            Long idNuevaDisponibilidad
    );
}