package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.DocumentoCita;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * =========================================================
 * SERVICIO: DocumentoCitaService
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 *
 * Define las operaciones relacionadas con los documentos
 * adjuntos de una cita médica.
 *
 * Responsabilidades:
 *
 * - Validar el documento recibido.
 * - Guardar el PDF asociado a una cita.
 * - Consultar documentos asociados a una cita.
 *
 * La implementación concreta estará en:
 *
 * DocumentoCitaServiceImpl
 *
 * =========================================================
 */
public interface DocumentoCitaService {

    /**
     * =====================================================
     * VALIDAR DOCUMENTO
     * =====================================================
     *
     * Valida las reglas correspondientes al archivo:
     *
     * - El documento es opcional.
     * - Si existe, no puede estar vacío.
     * - Debe ser PDF.
     * - Debe tener máximo 2 MB.
     *
     * @param documento archivo recibido desde el formulario.
     *
     * @throws IllegalArgumentException si el documento
     *         incumple alguna regla.
     */
    void validarDocumento(
            MultipartFile documento
    );


    /**
     * =====================================================
     * GUARDAR DOCUMENTO
     * =====================================================
     *
     * Guarda el documento asociado a una cita.
     *
     * Si no se adjuntó ningún archivo, simplemente
     * no realiza ninguna operación.
     *
     * @param cita cita previamente creada.
     * @param documento archivo PDF recibido.
     *
     * @return documento almacenado o null si no se adjuntó
     *         ningún archivo.
     */
    DocumentoCita guardarDocumento(
            Cita cita,
            MultipartFile documento
    );


    /**
     * =====================================================
     * BUSCAR DOCUMENTOS POR CITA
     * =====================================================
     *
     * Retorna todos los documentos asociados a la cita.
     *
     * @param idCita identificador de la cita.
     *
     * @return lista de documentos asociados.
     */
    List<DocumentoCita> buscarPorCita(
            Long idCita
    );


    /**
     * =====================================================
     * VERIFICAR SI UNA CITA TIENE DOCUMENTOS
     * =====================================================
     *
     * @param idCita identificador de la cita.
     *
     * @return true cuando existe al menos un documento.
     */
    boolean tieneDocumentos(
            Long idCita
    );
}