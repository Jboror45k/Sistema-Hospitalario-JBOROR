package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico;
import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico.TipoDocumentoClinico;
import com.hospital.sistemahospitalario.model.FirmaDocumentoClinico.VersionContenidoFirma;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.FirmaDocumentoClinicoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;

import java.security.spec.X509EncodedKeySpec;

import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * =========================================================
 * SERVICE: FirmaDigitalMedicaService
 * =========================================================
 *
 * CU-08 - RNF-031
 *
 * Firma criptográficamente documentos clínicos.
 *
 * Utiliza:
 *
 * - SHA-256 para integridad.
 * - RSA 2048 bits.
 * - SHA256withRSA para firma.
 *
 * La firma permite detectar si un documento fue
 * alterado después de haber sido firmado.
 *
 * VERSIONADO DEL CONTENIDO:
 *
 * - V1: formato original de documentos clínicos.
 * - V2: formato ampliado para recetas integradas con CU-11.
 *
 * IMPORTANTE:
 *
 * Este mecanismo implementa firma criptográfica interna
 * del sistema hospitalario.
 *
 * No representa por sí solo un certificado digital
 * emitido por una autoridad certificadora externa.
 *
 * =========================================================
 */
@Service
public class FirmaDigitalMedicaService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String ALGORITMO_FIRMA =
            "SHA256withRSA";

    private static final String ALGORITMO_LLAVE =
            "RSA";

    private static final String ALGORITMO_HASH =
            "SHA-256";

    private static final int TAMANO_LLAVE_RSA =
            2048;

    private static final String MODULO_AUDITORIA =
            "CONSULTA_MEDICA";


    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final FirmaDocumentoClinicoRepository
            firmaDocumentoClinicoRepository;

    private final AuditoriaService auditoriaService;


    // =====================================================
    // LLAVES POR MÉDICO
    // =====================================================
    //
    // Una clave independiente por médico durante
    // la ejecución actual de la aplicación.
    //
    // Las firmas antiguas continúan siendo verificables
    // porque la llave pública utilizada queda almacenada
    // dentro del registro de firma.
    //
    // =====================================================

    private final Map<Long, KeyPair>
            llavesMedicos =
            new ConcurrentHashMap<>();


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public FirmaDigitalMedicaService(
            FirmaDocumentoClinicoRepository firmaDocumentoClinicoRepository,
            AuditoriaService auditoriaService
    ) {

        this.firmaDocumentoClinicoRepository =
                firmaDocumentoClinicoRepository;

        this.auditoriaService =
                auditoriaService;
    }


    // =====================================================
    // FIRMAR DOCUMENTO
    // COMPATIBILIDAD V1
    // =====================================================
    //
    // Mantiene funcionando todo el código anterior.
    //
    // Si una clase todavía utiliza:
    //
    // firmarDocumento(
    //      medico,
    //      tipoDocumento,
    //      idDocumento,
    //      contenidoCanonico
    // )
    //
    // automáticamente se firma como V1.
    //
    // =====================================================

    @Transactional
    public FirmaDocumentoClinico firmarDocumento(
            Usuario medico,
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento,
            String contenidoCanonico
    ) {

        return firmarDocumento(
                medico,
                tipoDocumento,
                idDocumento,
                contenidoCanonico,
                VersionContenidoFirma.V1
        );
    }


    // =====================================================
    // FIRMAR DOCUMENTO VERSIONADO
    // =====================================================
    //
    // V1:
    // contenido canónico original.
    //
    // V2:
    // contenido canónico ampliado.
    //
    // En CU-11, V2 permitirá firmar también:
    //
    // - idMedicamento
    // - cantidad prescrita
    //
    // =====================================================

    @Transactional
    public FirmaDocumentoClinico firmarDocumento(
            Usuario medico,
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento,
            String contenidoCanonico,
            VersionContenidoFirma versionContenido
    ) {

        // =================================================
        // VALIDAR MÉDICO
        // =================================================

        validarMedico(
                medico
        );


        // =================================================
        // VALIDAR DOCUMENTO
        // =================================================

        validarDocumento(
                tipoDocumento,
                idDocumento,
                contenidoCanonico
        );


        // =================================================
        // VALIDAR VERSIÓN
        // =================================================

        if (versionContenido == null) {

            throw new IllegalArgumentException(
                    "La versión del contenido firmado "
                            + "es obligatoria."
            );
        }


        // =================================================
        // HASH ACTUAL
        // =================================================

        String hashContenido =
                calcularHashSha256(
                        contenidoCanonico
                );


        // =================================================
        // EVITAR FIRMA DUPLICADA
        // =================================================

        Optional<FirmaDocumentoClinico> existente =
                firmaDocumentoClinicoRepository
                        .findByTipoDocumentoAndIdDocumento(
                                tipoDocumento,
                                idDocumento
                        );


        if (existente.isPresent()) {

            FirmaDocumentoClinico firmaExistente =
                    existente.get();


            // =============================================
            // VALIDAR VERSIÓN EXISTENTE
            // =============================================
            //
            // Si la firma es histórica y posee NULL,
            // getVersionContenidoEfectiva() devuelve V1.
            //
            // =============================================

            VersionContenidoFirma versionExistente =
                    firmaExistente
                            .getVersionContenidoEfectiva();


            if (
                    versionExistente
                            != versionContenido
            ) {

                throw new IllegalStateException(
                        "El documento clínico ya fue firmado "
                                + "utilizando una versión diferente "
                                + "del contenido."
                );
            }


            // =============================================
            // MISMO DOCUMENTO
            // =============================================
            //
            // Si versión y hash coinciden, devolvemos
            // la firma existente.
            //
            // La operación sigue siendo idempotente.
            //
            // =============================================

            if (
                    hashContenido.equalsIgnoreCase(
                            firmaExistente.getHashContenido()
                    )
            ) {

                return firmaExistente;
            }


            // =============================================
            // DOCUMENTO MODIFICADO
            // =============================================

            throw new IllegalStateException(
                    "El documento clínico ya fue firmado "
                            + "y su contenido actual no coincide "
                            + "con el contenido firmado."
            );
        }


        // =================================================
        // OBTENER / CREAR LLAVE DEL MÉDICO
        // =================================================

        KeyPair keyPair =
                obtenerLlaveMedico(
                        medico.getIdUsuario()
                );


        // =================================================
        // GENERAR FIRMA
        // =================================================

        String firmaBase64 =
                generarFirma(
                        contenidoCanonico,
                        keyPair
                );


        // =================================================
        // LLAVE PÚBLICA
        // =================================================

        String llavePublicaBase64 =
                Base64.getEncoder()
                        .encodeToString(
                                keyPair
                                        .getPublic()
                                        .getEncoded()
                        );


        // =================================================
        // CREAR REGISTRO
        // =================================================

        FirmaDocumentoClinico firma =
                new FirmaDocumentoClinico();


        firma.setMedico(
                medico
        );


        firma.setTipoDocumento(
                tipoDocumento
        );


        firma.setIdDocumento(
                idDocumento
        );


        firma.setHashContenido(
                hashContenido
        );


        firma.setFirmaBase64(
                firmaBase64
        );


        firma.setLlavePublicaBase64(
                llavePublicaBase64
        );


        firma.setAlgoritmo(
                ALGORITMO_FIRMA
        );


        // =================================================
        // VERSIÓN DEL CONTENIDO
        // =================================================

        firma.setVersionContenido(
                versionContenido
        );


        // =================================================
        // GUARDAR
        // =================================================

        FirmaDocumentoClinico firmaGuardada =
                firmaDocumentoClinicoRepository
                        .saveAndFlush(
                                firma
                        );


        if (
                firmaGuardada
                        .getIdFirmaDocumento()
                        == null
        ) {

            throw new IllegalStateException(
                    "No fue posible registrar "
                            + "la firma digital del documento."
            );
        }


        // =================================================
        // VERIFICAR INMEDIATAMENTE
        // =================================================

        boolean firmaValida =
                verificarFirmaInterna(
                        firmaGuardada,
                        contenidoCanonico
                );


        if (!firmaValida) {

            throw new IllegalStateException(
                    "La firma digital generada "
                            + "no pudo ser verificada."
            );
        }


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                medico,
                firmaGuardada
        );


        return firmaGuardada;
    }


    // =====================================================
    // VERIFICAR DOCUMENTO
    // =====================================================

    @Transactional(readOnly = true)
    public boolean verificarDocumento(
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento,
            String contenidoCanonico
    ) {

        validarDocumento(
                tipoDocumento,
                idDocumento,
                contenidoCanonico
        );


        FirmaDocumentoClinico firma =
                firmaDocumentoClinicoRepository
                        .findByTipoDocumentoAndIdDocumento(
                                tipoDocumento,
                                idDocumento
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El documento clínico "
                                                        + "no posee firma digital."
                                        )
                        );


        return verificarFirmaInterna(
                firma,
                contenidoCanonico
        );
    }


    // =====================================================
    // VERIFICAR DOCUMENTO CON VERSIÓN
    // =====================================================
    //
    // Esta variante permite comprobar que el contenido
    // reconstruido corresponde también a la versión
    // utilizada cuando el documento fue firmado.
    //
    // =====================================================

    @Transactional(readOnly = true)
    public boolean verificarDocumento(
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento,
            String contenidoCanonico,
            VersionContenidoFirma versionContenido
    ) {

        validarDocumento(
                tipoDocumento,
                idDocumento,
                contenidoCanonico
        );


        if (versionContenido == null) {

            throw new IllegalArgumentException(
                    "La versión del contenido firmado "
                            + "es obligatoria."
            );
        }


        FirmaDocumentoClinico firma =
                firmaDocumentoClinicoRepository
                        .findByTipoDocumentoAndIdDocumento(
                                tipoDocumento,
                                idDocumento
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El documento clínico "
                                                        + "no posee firma digital."
                                        )
                        );


        if (
                firma.getVersionContenidoEfectiva()
                        != versionContenido
        ) {

            return false;
        }


        return verificarFirmaInterna(
                firma,
                contenidoCanonico
        );
    }


    // =====================================================
    // BUSCAR FIRMA
    // =====================================================

    @Transactional(readOnly = true)
    public Optional<FirmaDocumentoClinico>
    buscarFirma(
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento
    ) {

        if (
                tipoDocumento == null
                        ||
                        idDocumento == null
                        ||
                        idDocumento <= 0
        ) {

            return Optional.empty();
        }


        return firmaDocumentoClinicoRepository
                .findByTipoDocumentoAndIdDocumento(
                        tipoDocumento,
                        idDocumento
                );
    }


    // =====================================================
    // OBTENER LLAVE DEL MÉDICO
    // =====================================================

    private KeyPair obtenerLlaveMedico(
            Long idMedico
    ) {

        if (
                idMedico == null
                        ||
                        idMedico <= 0
        ) {

            throw new IllegalArgumentException(
                    "El identificador del médico "
                            + "no es válido."
            );
        }


        return llavesMedicos.computeIfAbsent(
                idMedico,
                id -> generarKeyPair()
        );
    }


    // =====================================================
    // GENERAR KEYPAIR RSA
    // =====================================================

    private KeyPair generarKeyPair() {

        try {

            KeyPairGenerator generador =
                    KeyPairGenerator
                            .getInstance(
                                    ALGORITMO_LLAVE
                            );


            generador.initialize(
                    TAMANO_LLAVE_RSA
            );


            return generador
                    .generateKeyPair();


        } catch (Exception ex) {

            throw new IllegalStateException(
                    "No fue posible generar "
                            + "la llave criptográfica del médico.",
                    ex
            );
        }
    }


    // =====================================================
    // GENERAR FIRMA
    // =====================================================

    private String generarFirma(
            String contenidoCanonico,
            KeyPair keyPair
    ) {

        try {

            Signature signature =
                    Signature.getInstance(
                            ALGORITMO_FIRMA
                    );


            signature.initSign(
                    keyPair.getPrivate()
            );


            signature.update(
                    contenidoCanonico
                            .getBytes(
                                    StandardCharsets.UTF_8
                            )
            );


            byte[] firma =
                    signature.sign();


            return Base64
                    .getEncoder()
                    .encodeToString(
                            firma
                    );


        } catch (Exception ex) {

            throw new IllegalStateException(
                    "No fue posible generar "
                            + "la firma digital del documento.",
                    ex
            );
        }
    }


    // =====================================================
    // VERIFICAR FIRMA
    // =====================================================

    private boolean verificarFirmaInterna(
            FirmaDocumentoClinico firma,
            String contenidoCanonico
    ) {

        try {

            if (
                    firma == null
                            ||
                            contenidoCanonico == null
            ) {

                return false;
            }


            // =============================================
            // VERIFICAR HASH
            // =============================================

            String hashActual =
                    calcularHashSha256(
                            contenidoCanonico
                    );


            if (
                    !hashActual.equalsIgnoreCase(
                            firma.getHashContenido()
                    )
            ) {

                return false;
            }


            // =============================================
            // RECONSTRUIR LLAVE PÚBLICA
            // =============================================

            byte[] bytesLlavePublica =
                    Base64.getDecoder()
                            .decode(
                                    firma
                                            .getLlavePublicaBase64()
                            );


            X509EncodedKeySpec spec =
                    new X509EncodedKeySpec(
                            bytesLlavePublica
                    );


            KeyFactory keyFactory =
                    KeyFactory.getInstance(
                            ALGORITMO_LLAVE
                    );


            PublicKey publicKey =
                    keyFactory.generatePublic(
                            spec
                    );


            // =============================================
            // VERIFICAR RSA
            // =============================================

            Signature verificador =
                    Signature.getInstance(
                            ALGORITMO_FIRMA
                    );


            verificador.initVerify(
                    publicKey
            );


            verificador.update(
                    contenidoCanonico
                            .getBytes(
                                    StandardCharsets.UTF_8
                            )
            );


            byte[] bytesFirma =
                    Base64.getDecoder()
                            .decode(
                                    firma.getFirmaBase64()
                            );


            return verificador.verify(
                    bytesFirma
            );


        } catch (Exception ex) {

            return false;
        }
    }


    // =====================================================
    // SHA-256
    // =====================================================

    private String calcularHashSha256(
            String contenido
    ) {

        try {

            MessageDigest digest =
                    MessageDigest
                            .getInstance(
                                    ALGORITMO_HASH
                            );


            byte[] hash =
                    digest.digest(
                            contenido.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );


            StringBuilder resultado =
                    new StringBuilder();


            for (byte valor : hash) {

                resultado.append(
                        String.format(
                                "%02x",
                                valor
                        )
                );
            }


            return resultado.toString();


        } catch (Exception ex) {

            throw new IllegalStateException(
                    "No fue posible calcular "
                            + "el hash del documento clínico.",
                    ex
            );
        }
    }


    // =====================================================
    // VALIDAR MÉDICO
    // =====================================================

    private void validarMedico(
            Usuario medico
    ) {

        if (
                medico == null
                        ||
                        medico.getIdUsuario() == null
                        ||
                        medico.getIdUsuario() <= 0
        ) {

            throw new IllegalArgumentException(
                    "El médico responsable "
                            + "de la firma no es válido."
            );
        }


        if (
                !Boolean.TRUE.equals(
                        medico.getEstado()
                )
        ) {

            throw new IllegalStateException(
                    "Un médico inactivo no puede "
                            + "firmar documentos clínicos."
            );
        }
    }


    // =====================================================
    // VALIDAR DOCUMENTO
    // =====================================================

    private void validarDocumento(
            TipoDocumentoClinico tipoDocumento,
            Long idDocumento,
            String contenidoCanonico
    ) {

        if (tipoDocumento == null) {

            throw new IllegalArgumentException(
                    "El tipo de documento clínico "
                            + "es obligatorio."
            );
        }


        if (
                idDocumento == null
                        ||
                        idDocumento <= 0
        ) {

            throw new IllegalArgumentException(
                    "El identificador del documento "
                            + "clínico no es válido."
            );
        }


        if (
                contenidoCanonico == null
                        ||
                        contenidoCanonico.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El contenido del documento "
                            + "clínico es obligatorio para firmarlo."
            );
        }
    }


    // =====================================================
    // AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario medico,
            FirmaDocumentoClinico firma
    ) {

        auditoriaService.registrar(

                medico.getIdUsuario(),

                medico.getNombreUsuario(),

                medico.getRol() != null
                        ? medico.getRol()
                        .getNombreRol()
                        : "Médico",

                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getIdSucursal()
                        : null,

                medico.getSucursal() != null
                        ? medico.getSucursal()
                        .getNombreSucursal()
                        : "Sin sucursal",

                MODULO_AUDITORIA,

                "DOCUMENTO_CLINICO_FIRMADO",

                firma.getTipoDocumento()
                        .name(),

                firma.getIdDocumento(),

                "Se firmó digitalmente el documento "
                        + firma.getTipoDocumento()
                        .name()
                        + " #"
                        + firma.getIdDocumento()
                        + ". Algoritmo: "
                        + firma.getAlgoritmo()
                        + ". Versión contenido: "
                        + firma
                        .getVersionContenidoEfectiva()
                        .name()
                        + "."
        );
    }
}