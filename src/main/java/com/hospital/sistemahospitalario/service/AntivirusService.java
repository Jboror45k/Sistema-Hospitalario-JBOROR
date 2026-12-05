package com.hospital.sistemahospitalario.service;

/**
 * =========================================================
 * SERVICIO: AntivirusService
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 *
 * Define el contrato para analizar documentos adjuntos
 * antes de almacenarlos en el sistema.
 *
 * RNF-028:
 *
 * Los documentos adjuntos deben pasar una validación
 * antivirus antes de almacenarse.
 *
 * La implementación concreta utilizará ClamAV.
 *
 * =========================================================
 */
public interface AntivirusService {

    /**
     * =====================================================
     * VALIDAR ARCHIVO
     * =====================================================
     *
     * Analiza el contenido de un archivo mediante el motor
     * antivirus configurado.
     *
     * Si el archivo está limpio, el método finaliza
     * normalmente.
     *
     * Si se detecta malware o el análisis no puede
     * completarse de forma segura, lanza una excepción.
     *
     * @param contenido bytes del archivo que será analizado.
     *
     * @throws IllegalArgumentException cuando el archivo
     *         contiene una amenaza.
     *
     * @throws IllegalStateException cuando el servicio
     *         antivirus no se encuentra disponible o no
     *         puede completar el análisis.
     */
    void validarArchivo(
            byte[] contenido
    );
}