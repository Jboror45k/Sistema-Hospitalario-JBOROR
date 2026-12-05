package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.TarjetaSimulada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * =========================================================
 * REPOSITORIO: Tarjeta Simulada
 * =========================================================
 * Permite consultar las tarjetas ficticias utilizadas por
 * la pasarela de pago simulada del CU-04.
 *
 * El sistema nunca buscará utilizando el número completo
 * almacenado directamente, ya que PostgreSQL solamente
 * conservará el hash del número de tarjeta.
 * =========================================================
 */
@Repository
public interface TarjetaSimuladaRepository
        extends JpaRepository<TarjetaSimulada, Long> {

    /**
     * Busca una tarjeta simulada activa mediante el hash
     * generado a partir del número ingresado.
     *
     * @param numeroHash hash SHA-256 del número de tarjeta
     * @return tarjeta activa encontrada
     */
    Optional<TarjetaSimulada>
    findByNumeroHashAndActivaTrue(
            String numeroHash
    );

    /**
     * Comprueba si ya existe una tarjeta registrada
     * con determinado hash.
     *
     * Se utilizará principalmente al cargar las tarjetas
     * ficticias iniciales de prueba.
     *
     * @param numeroHash hash SHA-256
     * @return true cuando ya existe
     */
    boolean existsByNumeroHash(
            String numeroHash
    );
}