package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Pago;
import com.hospital.sistemahospitalario.model.Pago.EstadoPago;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORIO: Pago
 * =========================================================
 *
 * Gestiona las consultas relacionadas con los intentos
 * de pago realizados dentro del Sistema Hospitalario.
 *
 * Utilizado en:
 *
 * - CU-04: Pago en Línea con Tarjeta.
 * - CU-06: Cobro de Consulta en Caja.
 * - CU-10: Cobro de Laboratorio en Caja.
 *
 * IMPORTANTE:
 *
 * - Los pagos de consulta tienen ordenLaboratorio = NULL.
 * - Los pagos de laboratorio tienen una OrdenLaboratorio.
 *
 * =========================================================
 */
@Repository
public interface PagoRepository
        extends JpaRepository<Pago, Long> {

    // =====================================================
    // UUID DE IDEMPOTENCIA
    // CU-04 / CU-06 / CU-10
    // =====================================================

    Optional<Pago> findByUuidIdempotencia(
            String uuidIdempotencia
    );

    // =====================================================
    // CONSULTAS EXISTENTES POR CITA
    // CU-04 / CU-06
    //
    // Se conservan para compatibilidad.
    // =====================================================

    boolean existsByCitaIdCitaAndEstado(
            Long idCita,
            EstadoPago estado
    );

    Optional<Pago>
    findFirstByCitaIdCitaAndEstadoOrderByFechaCreacionDesc(
            Long idCita,
            EstadoPago estado
    );

    List<Pago>
    findByCitaIdCitaOrderByFechaCreacionDesc(
            Long idCita
    );

    // =====================================================
    // NÚMERO DE TRANSACCIÓN
    // CU-04 / CU-06 / CU-10
    // =====================================================

    boolean existsByNumeroTransaccion(
            String numeroTransaccion
    );

    Optional<Pago> findByNumeroTransaccion(
            String numeroTransaccion
    );

    // =====================================================
    // CU-06
    // CONSULTAS EXISTENTES POR CITA Y SUCURSAL
    //
    // Se conservan para no romper código existente.
    // =====================================================

    Optional<Pago>
    findFirstByCitaIdCitaAndCitaSucursalIdSucursalAndEstadoOrderByFechaCreacionDesc(
            Long idCita,
            Long idSucursal,
            EstadoPago estado
    );

    Optional<Pago>
    findByNumeroTransaccionAndCitaSucursalIdSucursal(
            String numeroTransaccion,
            Long idSucursal
    );

    boolean
    existsByCitaIdCitaAndCitaSucursalIdSucursalAndEstado(
            Long idCita,
            Long idSucursal,
            EstadoPago estado
    );

    // =====================================================
    // CU-06
    // PAGO DE CONSULTA EXCLUSIVAMENTE
    //
    // Estas consultas excluyen pagos de laboratorio.
    // =====================================================

    boolean
    existsByCitaIdCitaAndCitaSucursalIdSucursalAndEstadoAndOrdenLaboratorioIsNull(
            Long idCita,
            Long idSucursal,
            EstadoPago estado
    );

    Optional<Pago>
    findFirstByCitaIdCitaAndCitaSucursalIdSucursalAndEstadoAndOrdenLaboratorioIsNullOrderByFechaCreacionDesc(
            Long idCita,
            Long idSucursal,
            EstadoPago estado
    );

    /**
     * Busca un comprobante correspondiente
     * exclusivamente al pago de una consulta.
     *
     * ordenLaboratorio debe ser NULL.
     */
    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal"
            }
    )
    Optional<Pago>
    findByNumeroTransaccionAndCitaSucursalIdSucursalAndOrdenLaboratorioIsNull(
            String numeroTransaccion,
            Long idSucursal
    );

    // =====================================================
    // CU-10
    // COMPROBAR PAGO APROBADO DE UNA ORDEN
    // =====================================================

    boolean
    existsByOrdenLaboratorioIdOrdenLaboratorioAndEstado(
            Long idOrdenLaboratorio,
            EstadoPago estado
    );

    // =====================================================
    // CU-10
    // COMPROBAR PAGO DE ORDEN POR SUCURSAL
    //
    // Seguridad contra acceso o cobro entre sedes.
    // =====================================================

    boolean
    existsByOrdenLaboratorioIdOrdenLaboratorioAndCitaSucursalIdSucursalAndEstado(
            Long idOrdenLaboratorio,
            Long idSucursal,
            EstadoPago estado
    );

    // =====================================================
    // CU-10
    // OBTENER PAGO DE UNA ORDEN
    // =====================================================

    Optional<Pago>
    findFirstByOrdenLaboratorioIdOrdenLaboratorioAndEstadoOrderByFechaCreacionDesc(
            Long idOrdenLaboratorio,
            EstadoPago estado
    );

    // =====================================================
    // CU-10
    // OBTENER PAGO DE UNA ORDEN Y SUCURSAL
    //
    // Se cargan las relaciones necesarias para evitar
    // problemas con relaciones LAZY.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "ordenLaboratorio"
            }
    )
    Optional<Pago>
    findFirstByOrdenLaboratorioIdOrdenLaboratorioAndCitaSucursalIdSucursalAndEstadoOrderByFechaCreacionDesc(
            Long idOrdenLaboratorio,
            Long idSucursal,
            EstadoPago estado
    );

    // =====================================================
    // CU-10
    // HISTORIAL DE INTENTOS DE PAGO DE UNA ORDEN
    // =====================================================

    List<Pago>
    findByOrdenLaboratorioIdOrdenLaboratorioOrderByFechaCreacionDesc(
            Long idOrdenLaboratorio
    );

    // =====================================================
    // CU-10
    // COMPROBANTE DE LABORATORIO
    //
    // Requiere:
    //
    // - Número de transacción.
    // - Misma sucursal del cajero.
    // - Orden de laboratorio asociada.
    //
    // Se cargan:
    //
    // - Cita.
    // - Paciente.
    // - Sucursal.
    // - OrdenLaboratorio.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.sucursal",
                    "ordenLaboratorio"
            }
    )
    Optional<Pago>
    findByNumeroTransaccionAndCitaSucursalIdSucursalAndOrdenLaboratorioIsNotNull(
            String numeroTransaccion,
            Long idSucursal
    );
}
