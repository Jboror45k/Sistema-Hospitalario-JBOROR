package com.hospital.sistemahospitalario.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * =========================================================
 * MANEJADOR GLOBAL DE EXCEPCIONES
 * =========================================================
 * Evita que los usuarios vean información técnica,
 * trazas internas o páginas de error poco amigables
 * cuando ocurre un problema inesperado.
 *
 * Los detalles reales del error quedan registrados
 * únicamente en la consola del servidor.
 * =========================================================
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    GlobalExceptionHandler.class
            );

    /**
     * Controla cualquier excepción inesperada que no haya
     * sido atendida por los controladores del sistema.
     *
     * @param excepcion error producido
     * @return página HTML amigable
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> manejarErrorGeneral(
            Exception excepcion
    ) {

        /*
         * El detalle técnico se guarda únicamente en la
         * consola para que el desarrollador pueda revisarlo.
         */
        LOGGER.error(
                "Ocurrió un error inesperado en el sistema.",
                excepcion
        );

        String paginaError = """
                <!DOCTYPE html>
                <html lang="es">

                <head>
                    <meta charset="UTF-8">

                    <meta name="viewport"
                          content="width=device-width,
                                   initial-scale=1.0">

                    <title>Error | Sistema Hospitalario</title>

                    <style>
                        * {
                            box-sizing: border-box;
                        }

                        body {
                            min-height: 100vh;
                            margin: 0;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                            padding: 20px;
                            background-color: #eef5f7;
                            font-family: Arial, Helvetica, sans-serif;
                            color: #17324d;
                        }

                        .tarjeta {
                            width: 100%;
                            max-width: 540px;
                            padding: 40px;
                            text-align: center;
                            background-color: #ffffff;
                            border-radius: 16px;
                            box-shadow:
                                0 10px 30px
                                rgba(23, 50, 77, 0.15);
                        }

                        .icono {
                            width: 74px;
                            height: 74px;
                            margin: 0 auto 22px;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                            border-radius: 50%;
                            background-color: #fff1f1;
                            color: #c62828;
                            font-size: 40px;
                            font-weight: bold;
                        }

                        h1 {
                            margin: 0 0 14px;
                            font-size: 27px;
                        }

                        p {
                            margin: 0 0 28px;
                            color: #5f7180;
                            font-size: 16px;
                            line-height: 1.6;
                        }

                        a {
                            display: inline-block;
                            padding: 12px 24px;
                            border-radius: 8px;
                            background-color: #1098a5;
                            color: #ffffff;
                            font-weight: bold;
                            text-decoration: none;
                        }

                        a:hover {
                            background-color: #0c7e89;
                        }
                    </style>
                </head>

                <body>

                    <main class="tarjeta">

                        <div class="icono">!</div>

                        <h1>No fue posible completar la operación</h1>

                        <p>
                            Ocurrió un problema inesperado.
                            Intente nuevamente en unos momentos.
                            Si el problema continúa, comuníquese
                            con el administrador del sistema.
                        </p>

                        <a href="/">
                            Volver al portal
                        </a>

                    </main>

                </body>

                </html>
                """;

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .header(
                        "Content-Type",
                        "text/html; charset=UTF-8"
                )
                .body(paginaError);
    }
}