package com.hospital.sistemahospitalario.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * =========================================================
 * IMPLEMENTACIÓN: ClamAvAntivirusServiceImpl
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 *
 * Implementación del servicio antivirus utilizando
 * ClamAV mediante el daemon clamd.
 *
 * El archivo se envía directamente en memoria mediante
 * el protocolo INSTREAM.
 *
 * El documento NO se almacena mientras no haya superado
 * satisfactoriamente la validación antivirus.
 *
 * =========================================================
 */
@Service
public class ClamAvAntivirusServiceImpl
        implements AntivirusService {

    /**
     * Tamaño de cada bloque enviado hacia ClamAV.
     */
    private static final int TAMANO_BLOQUE =
            8192;


    /**
     * Tamaño máximo permitido para la respuesta del daemon.
     */
    private static final int MAXIMO_RESPUESTA =
            8192;


    /**
     * Host de ClamAV.
     */
    private final String host;


    /**
     * Puerto TCP de clamd.
     */
    private final int puerto;


    /**
     * Tiempo máximo para establecer conexión.
     */
    private final int timeoutConexion;


    /**
     * Tiempo máximo esperando respuesta.
     */
    private final int timeoutLectura;


    /**
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     *
     * Los valores se obtienen desde application.properties.
     */
    public ClamAvAntivirusServiceImpl(

            @Value("${hospital.antivirus.clamav.host:localhost}")
            String host,

            @Value("${hospital.antivirus.clamav.port:3310}")
            int puerto,

            @Value("${hospital.antivirus.clamav.connect-timeout:3000}")
            int timeoutConexion,

            @Value("${hospital.antivirus.clamav.read-timeout:10000}")
            int timeoutLectura
    ) {

        this.host =
                host;

        this.puerto =
                puerto;

        this.timeoutConexion =
                timeoutConexion;

        this.timeoutLectura =
                timeoutLectura;
    }


    /**
     * =====================================================
     * VALIDAR ARCHIVO
     * =====================================================
     *
     * Envía el archivo a ClamAV mediante INSTREAM.
     *
     * Posibles resultados:
     *
     * OK
     *      El archivo está limpio.
     *
     * FOUND
     *      Se detectó una amenaza.
     *
     * ERROR
     *      ClamAV no pudo completar el análisis.
     */
    @Override
    public void validarArchivo(
            byte[] contenido
    ) {

        /*
         * =================================================
         * VALIDAR CONTENIDO
         * =================================================
         */
        if (
                contenido == null
                        || contenido.length == 0
        ) {

            throw new IllegalArgumentException(
                    "No es posible analizar un documento vacío."
            );
        }


        /*
         * =================================================
         * CONECTAR CON CLAMAV
         * =================================================
         */
        try (
                Socket socket =
                        new Socket()
        ) {

            socket.connect(
                    new InetSocketAddress(
                            host,
                            puerto
                    ),
                    timeoutConexion
            );


            socket.setSoTimeout(
                    timeoutLectura
            );


            try (
                    OutputStream salidaSocket =
                            socket.getOutputStream();

                    InputStream entradaSocket =
                            socket.getInputStream();

                    DataOutputStream salida =
                            new DataOutputStream(
                                    salidaSocket
                            )
            ) {

                /*
                 * =========================================
                 * INICIAR INSTREAM
                 * =========================================
                 *
                 * El prefijo z indica que la respuesta
                 * terminará con byte nulo.
                 */
                salida.write(
                        "zINSTREAM\0"
                                .getBytes(
                                        StandardCharsets.US_ASCII
                                )
                );


                /*
                 * =========================================
                 * ENVIAR CONTENIDO POR BLOQUES
                 * =========================================
                 */
                int posicion =
                        0;


                while (
                        posicion
                                < contenido.length
                ) {

                    int cantidad =
                            Math.min(
                                    TAMANO_BLOQUE,
                                    contenido.length
                                            - posicion
                            );


                    /*
                     * ClamAV requiere primero un entero
                     * de 4 bytes indicando el tamaño
                     * del bloque.
                     */
                    salida.writeInt(
                            cantidad
                    );


                    salida.write(
                            contenido,
                            posicion,
                            cantidad
                    );


                    posicion +=
                            cantidad;
                }


                /*
                 * Tamaño 0 indica fin del archivo.
                 */
                salida.writeInt(
                        0
                );


                salida.flush();


                /*
                 * =========================================
                 * LEER RESPUESTA
                 * =========================================
                 */
                String respuesta =
                        leerRespuesta(
                                entradaSocket
                        );


                /*
                 * =========================================
                 * MOSTRAR RESPUESTA EN CONSOLA
                 * =========================================
                 *
                 * Esto es temporal para verificar
                 * exactamente qué está respondiendo ClamAV.
                 */
                System.out.println(
                        ">>> RESPUESTA CLAMAV: ["
                                + respuesta
                                + "]"
                );


                /*
                 * =========================================
                 * VALIDAR RESPUESTA
                 * =========================================
                 */
                validarRespuestaClamAv(
                        respuesta
                );
            }


        } catch (IOException ex) {

            /*
             * Fail-closed:
             *
             * Si ClamAV no está disponible, el documento
             * no debe almacenarse.
             */
            throw new IllegalStateException(
                    "No fue posible completar la validación "
                            + "antivirus del documento.",
                    ex
            );
        }
    }


    /**
     * =====================================================
     * LEER RESPUESTA
     * =====================================================
     */
    private String leerRespuesta(
            InputStream entrada
    ) throws IOException {

        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();


        int dato;


        while (
                (
                        dato =
                                entrada.read()
                ) != -1
        ) {

            /*
             * Terminador de respuesta.
             */
            if (dato == 0) {
                break;
            }


            buffer.write(
                    dato
            );


            if (
                    buffer.size()
                            > MAXIMO_RESPUESTA
            ) {

                throw new IOException(
                        "ClamAV devolvió una respuesta demasiado grande."
                );
            }
        }


        return buffer.toString(
                        StandardCharsets.UTF_8
                )
                .trim();
    }


    /**
     * =====================================================
     * INTERPRETAR RESPUESTA DE CLAMAV
     * =====================================================
     */
    private void validarRespuestaClamAv(
            String respuesta
    ) {

        /*
         * Respuesta vacía.
         */
        if (
                respuesta == null
                        || respuesta.isBlank()
        ) {

            throw new IllegalStateException(
                    "El servicio antivirus no devolvió "
                            + "una respuesta válida."
            );
        }


        /*
         * =================================================
         * ARCHIVO LIMPIO
         * =================================================
         */
        if (
                respuesta.endsWith(
                        "OK"
                )
        ) {

            return;
        }


        /*
         * =================================================
         * AMENAZA DETECTADA
         * =================================================
         */
        if (
                respuesta.contains(
                        "FOUND"
                )
        ) {

            throw new IllegalArgumentException(
                    "El documento adjunto no superó "
                            + "la validación de seguridad."
            );
        }


        /*
         * =================================================
         * ERROR DE CLAMAV
         * =================================================
         */
        if (
                respuesta.contains(
                        "ERROR"
                )
        ) {

            throw new IllegalStateException(
                    "El servicio antivirus no pudo "
                            + "analizar el documento."
            );
        }


        /*
         * =================================================
         * RESPUESTA DESCONOCIDA
         * =================================================
         */
        throw new IllegalStateException(
                "El servicio antivirus devolvió "
                        + "una respuesta no reconocida."
        );
    }
}