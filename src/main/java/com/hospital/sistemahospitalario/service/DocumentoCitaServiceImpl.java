package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.DocumentoCita;
import com.hospital.sistemahospitalario.repository.DocumentoCitaRepository;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * =========================================================
 * IMPLEMENTACIÓN: DocumentoCitaServiceImpl
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 *
 * Implementa la lógica de negocio relacionada con los
 * documentos PDF adjuntos a una cita médica.
 *
 * Responsabilidades:
 *
 * - Validar el documento recibido.
 * - Verificar formato PDF.
 * - Verificar tamaño máximo de 2 MB.
 * - Detectar archivos vacíos.
 * - Detectar PDF inválido o corrupto.
 * - Detectar PDF encriptado.
 * - Validar el archivo mediante antivirus.
 * - Convertir MultipartFile a byte[].
 * - Persistir el documento en PostgreSQL.
 * - Consultar documentos asociados a una cita.
 *
 * =========================================================
 */
@Service
public class DocumentoCitaServiceImpl
        implements DocumentoCitaService {

    /**
     * Tamaño máximo permitido:
     *
     * 2 MB = 2 * 1024 * 1024 bytes.
     */
    private static final long TAMANO_MAXIMO_BYTES =
            2L * 1024L * 1024L;


    /**
     * Tipo MIME permitido.
     */
    private static final String TIPO_PDF =
            "application/pdf";


    /**
     * Mensaje definido por RN-CU03-04.
     */
    private static final String MENSAJE_DOCUMENTO_INVALIDO =
            "El documento debe ser un archivo PDF válido, "
                    + "no encriptado y con tamaño máximo de 2 MB.";


    private final DocumentoCitaRepository
            documentoCitaRepository;

    private final AntivirusService
            antivirusService;


    /**
     * Inyección de dependencias mediante constructor.
     */
    public DocumentoCitaServiceImpl(
            DocumentoCitaRepository documentoCitaRepository,
            AntivirusService antivirusService
    ) {

        this.documentoCitaRepository =
                documentoCitaRepository;

        this.antivirusService =
                antivirusService;
    }


    /**
     * =====================================================
     * VALIDAR DOCUMENTO
     * =====================================================
     *
     * El documento es opcional.
     *
     * Si NO se seleccionó ningún archivo:
     *
     * - Se permite continuar.
     *
     * Si se seleccionó un archivo:
     *
     * - No puede estar vacío.
     * - Debe tener nombre válido.
     * - Debe tener extensión .pdf.
     * - Debe tener MIME application/pdf.
     * - Debe medir máximo 2 MB.
     * - Debe contener datos.
     * - Debe ser un PDF real.
     * - Debe contener al menos una página.
     * - No debe estar corrupto.
     * - No debe estar encriptado.
     */
    @Override
    public void validarDocumento(
            MultipartFile documento
    ) {

        /*
         * =================================================
         * DOCUMENTO OPCIONAL
         * =================================================
         *
         * Si Spring no envía ningún MultipartFile,
         * significa que el paciente no adjuntó documento.
         */
        if (documento == null) {
            return;
        }


        /*
         * Obtenemos el nombre original ANTES de utilizar
         * isEmpty(), porque necesitamos diferenciar entre:
         *
         * 1. No seleccionó ningún archivo.
         * 2. Seleccionó un archivo que tiene 0 bytes.
         */
        String nombreArchivo =
                documento.getOriginalFilename();


        /*
         * =================================================
         * NO SE SELECCIONÓ ARCHIVO
         * =================================================
         *
         * Si no existe nombre y el archivo está vacío,
         * significa que el usuario simplemente no adjuntó
         * ningún documento.
         *
         * Como el documento es opcional, se permite.
         */
        if (
                documento.isEmpty()
                        && (
                        nombreArchivo == null
                                || nombreArchivo.isBlank()
                )
        ) {

            return;
        }


        /*
         * =================================================
         * ARCHIVO SELECCIONADO PERO VACÍO
         * =================================================
         *
         * Si existe un nombre de archivo pero tiene
         * tamaño 0, entonces sí se seleccionó un archivo,
         * pero el archivo está vacío.
         *
         * Ejemplo:
         *
         * 07_archivo_vacio.pdf
         *
         * Este archivo debe ser rechazado.
         */
        if (
                documento.isEmpty()
                        || documento.getSize() == 0
        ) {

            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO
            );
        }


        /*
         * =================================================
         * VALIDAR NOMBRE
         * =================================================
         */
        if (
                nombreArchivo == null
                        || nombreArchivo.isBlank()
        ) {

            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO
            );
        }


        /*
         * =================================================
         * VALIDAR EXTENSIÓN
         * =================================================
         */
        String nombreNormalizado =
                nombreArchivo
                        .trim()
                        .toLowerCase();


        if (!nombreNormalizado.endsWith(".pdf")) {

            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO
            );
        }


        /*
         * =================================================
         * VALIDAR MIME
         * =================================================
         */
        String tipoContenido =
                documento.getContentType();


        if (
                tipoContenido == null
                        || !TIPO_PDF.equalsIgnoreCase(
                        tipoContenido
                )
        ) {

            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO
            );
        }


        /*
         * =================================================
         * VALIDAR TAMAÑO
         * =================================================
         */
        if (
                documento.getSize()
                        > TAMANO_MAXIMO_BYTES
        ) {

            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO
            );
        }


        /*
         * =================================================
         * VALIDAR CONTENIDO REAL DEL PDF
         * =================================================
         */
        try {

            byte[] contenido =
                    documento.getBytes();


            /*
             * Protección adicional.
             *
             * Aunque ya comprobamos getSize(),
             * también verificamos los bytes reales.
             */
            if (
                    contenido == null
                            || contenido.length == 0
            ) {

                throw new IllegalArgumentException(
                        MENSAJE_DOCUMENTO_INVALIDO
                );
            }


            /*
             * PDFBox comprobará que:
             *
             * - Realmente sea un PDF.
             * - No esté corrupto.
             * - No esté protegido.
             * - Contenga páginas.
             */
            validarPdfRealYNoEncriptado(
                    contenido
            );


        } catch (IOException ex) {

            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO,
                    ex
            );
        }
    }


    /**
     * =====================================================
     * VALIDAR PDF REAL Y NO ENCRIPTADO
     * =====================================================
     *
     * PDFBox intenta interpretar realmente el contenido.
     *
     * Esto evita aceptar un archivo que solamente haya
     * sido renombrado con extensión .pdf.
     */
    private void validarPdfRealYNoEncriptado(
            byte[] contenido
    ) {

        try (
                PDDocument documentoPdf =
                        Loader.loadPDF(
                                contenido
                        )
        ) {

            /*
             * =================================================
             * RECHAZAR PDF ENCRIPTADO
             * =================================================
             */
            if (documentoPdf.isEncrypted()) {

                throw new IllegalArgumentException(
                        MENSAJE_DOCUMENTO_INVALIDO
                );
            }


            /*
             * =================================================
             * RECHAZAR PDF SIN PÁGINAS
             * =================================================
             *
             * Un PDF válido para el sistema debe contener
             * al menos una página.
             */
            if (
                    documentoPdf.getNumberOfPages()
                            <= 0
            ) {

                throw new IllegalArgumentException(
                        MENSAJE_DOCUMENTO_INVALIDO
                );
            }


        } catch (InvalidPasswordException ex) {

            /*
             * PDF protegido mediante contraseña.
             */
            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO,
                    ex
            );


        } catch (IOException ex) {

            /*
             * Archivo corrupto o contenido que realmente
             * no corresponde a un PDF válido.
             */
            throw new IllegalArgumentException(
                    MENSAJE_DOCUMENTO_INVALIDO,
                    ex
            );
        }
    }


    /**
     * =====================================================
     * GUARDAR DOCUMENTO
     * =====================================================
     *
     * Orden:
     *
     * 1. Validar cita.
     * 2. Determinar si realmente existe un adjunto.
     * 3. Validar PDF.
     * 4. Obtener bytes.
     * 5. Analizar con antivirus.
     * 6. Crear DocumentoCita.
     * 7. Guardar en PostgreSQL.
     */
    @Override
    public DocumentoCita guardarDocumento(
            Cita cita,
            MultipartFile documento
    ) {

        /*
         * =================================================
         * VALIDAR CITA
         * =================================================
         */
        if (cita == null) {

            throw new IllegalArgumentException(
                    "La cita asociada al documento es obligatoria."
            );
        }


        /*
         * =================================================
         * DOCUMENTO OPCIONAL
         * =================================================
         *
         * Si directamente no existe MultipartFile,
         * no existe nada que almacenar.
         */
        if (documento == null) {
            return null;
        }


        String nombreOriginal =
                documento.getOriginalFilename();


        /*
         * Si está vacío Y tampoco tiene nombre,
         * el paciente no seleccionó ningún archivo.
         *
         * No debe confundirse esto con un archivo
         * seleccionado de 0 bytes.
         */
        if (
                documento.isEmpty()
                        && (
                        nombreOriginal == null
                                || nombreOriginal.isBlank()
                )
        ) {

            return null;
        }


        /*
         * =================================================
         * VALIDAR DOCUMENTO
         * =================================================
         *
         * Desde este punto sabemos que existe intención
         * de adjuntar un archivo.
         *
         * Si tiene 0 bytes, validarDocumento()
         * lo rechazará.
         */
        validarDocumento(
                documento
        );


        try {

            String nombreArchivo =
                    documento.getOriginalFilename();


            if (nombreArchivo != null) {

                nombreArchivo =
                        nombreArchivo.trim();
            }


            byte[] contenido =
                    documento.getBytes();


            /*
             * =================================================
             * PROTECCIÓN ADICIONAL
             * =================================================
             */
            if (
                    contenido == null
                            || contenido.length == 0
            ) {

                throw new IllegalArgumentException(
                        MENSAJE_DOCUMENTO_INVALIDO
                );
            }


            /*
             * =================================================
             * VALIDACIÓN ANTIVIRUS
             * =================================================
             *
             * MUY IMPORTANTE:
             *
             * El documento todavía NO ha sido almacenado.
             *
             * ClamAV debe aprobarlo antes de llegar al
             * repository.save(...).
             */
            antivirusService.validarArchivo(
                    contenido
            );


            /*
             * =================================================
             * CREAR DOCUMENTO
             * =================================================
             */
            DocumentoCita documentoCita =
                    new DocumentoCita(
                            cita,
                            nombreArchivo,
                            documento.getContentType(),
                            documento.getSize(),
                            contenido
                    );


            /*
             * =================================================
             * GUARDAR EN POSTGRESQL
             * =================================================
             *
             * Solo llegamos aquí si:
             *
             * - No está vacío.
             * - Es PDF real.
             * - Tiene páginas.
             * - No está cifrado.
             * - No está corrupto.
             * - ClamAV lo aprobó.
             */
            return documentoCitaRepository.save(
                    documentoCita
            );


        } catch (IOException ex) {

            throw new IllegalStateException(
                    "No fue posible leer el documento adjunto.",
                    ex
            );
        }
    }


    /**
     * =====================================================
     * BUSCAR DOCUMENTOS POR CITA
     * =====================================================
     */
    @Override
    public List<DocumentoCita> buscarPorCita(
            Long idCita
    ) {

        if (idCita == null) {

            return Collections.emptyList();
        }


        return documentoCitaRepository
                .findByCita_IdCita(
                        idCita
                );
    }


    /**
     * =====================================================
     * VERIFICAR DOCUMENTOS
     * =====================================================
     */
    @Override
    public boolean tieneDocumentos(
            Long idCita
    ) {

        if (idCita == null) {
            return false;
        }


        return documentoCitaRepository
                .existsByCita_IdCita(
                        idCita
                );
    }
}