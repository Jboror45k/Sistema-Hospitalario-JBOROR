package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.Pago;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Correo electrónico
 * =========================================================
 *
 * Envía correos HTML mediante el servidor SMTP configurado
 * en application.properties.
 *
 * Se utiliza en:
 *
 * - CU-00: confirmación de cita médica.
 * - CU-02: correo de bienvenida.
 * - CU-04: comprobante de pago.
 *
 * =========================================================
 */
@Service
public class CorreoServiceImpl implements CorreoService {

    private final JavaMailSender javaMailSender;

    /**
     * Dirección utilizada como remitente.
     *
     * Se obtiene de:
     *
     * spring.mail.username
     */
    @Value("${spring.mail.username}")
    private String correoRemitente;

    /**
     * Spring Boot inyecta JavaMailSender.
     */
    public CorreoServiceImpl(
            JavaMailSender javaMailSender
    ) {

        this.javaMailSender =
                javaMailSender;
    }

    /**
     * =====================================================
     * CU-00
     * CORREO DE CONFIRMACIÓN DE CITA
     * =====================================================
     * Envía la confirmación cuando la cita fue agendada.
     */
    @Override
    public void enviarConfirmacionCita(
            Cita cita
    ) {

        validarDatosConfirmacionCita(
                cita
        );

        final int maximoIntentos = 3;
        MailException ultimoError = null;

        for (int intento = 1;
             intento <= maximoIntentos;
             intento++) {

            try {

                enviarConfirmacionCitaUnaVez(
                        cita
                );

                return;

            } catch (MailException ex) {

                ultimoError = ex;

                System.err.println(
                        "Error al enviar confirmación de cita al paciente "
                                + cita.getPaciente().getNombreCompleto()
                                + ". Intento "
                                + intento
                                + " de "
                                + maximoIntentos
                                + "."
                );
            }
        }

        throw new MailSendException(
                "Error al enviar notificación por correo electrónico al paciente "
                        + cita.getPaciente().getNombreCompleto()
                        + ". Se agotaron los reintentos automáticos.",
                ultimoError
        );
    }

    private void enviarConfirmacionCitaUnaVez(
            Cita cita
    ) {

        String destinatario =
                cita.getPaciente()
                        .getCorreoElectronico()
                        .trim();

        String nombrePaciente =
                cita.getPaciente()
                        .getNombreCompleto()
                        .trim();

        String nombrePacienteSeguro =
                HtmlUtils.htmlEscape(
                        nombrePaciente
                );

        String medicoSeguro =
                HtmlUtils.htmlEscape(
                        cita.getMedico()
                                .getNombreCompleto()
                                .trim()
                );

        String especialidadSegura =
                HtmlUtils.htmlEscape(
                        cita.getEspecialidad()
                                .getNombreEspecialidad()
                                .trim()
                );

        String sucursalSegura =
                HtmlUtils.htmlEscape(
                        cita.getSucursal()
                                .getNombreSucursal()
                                .trim()
                );

        DateTimeFormatter formatoFecha =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy"
                );

        DateTimeFormatter formatoHora =
                DateTimeFormatter.ofPattern(
                        "HH:mm"
                );

        String fechaCita =
                cita.getDisponibilidad()
                        .getFecha()
                        .format(formatoFecha);

        String horaCita =
                cita.getDisponibilidad()
                        .getHoraInicio()
                        .format(formatoHora);

        MimeMessage mensaje =
                javaMailSender.createMimeMessage();

        try {

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            mensaje,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(
                    correoRemitente
            );

            helper.setTo(
                    destinatario
            );

            helper.setSubject(
                    "Confirmación de Cita Médica - Hospital Jboror"
            );

            String textoPlano =
                    "Estimado(a) "
                            + nombrePaciente
                            + ":\n\n"
                            + "Su cita ha sido agendada exitosamente.\n\n"
                            + "Número de cita: #"
                            + cita.getIdCita()
                            + "\nPaciente: "
                            + nombrePaciente
                            + "\nEspecialidad: "
                            + cita.getEspecialidad().getNombreEspecialidad()
                            + "\nMédico: "
                            + cita.getMedico().getNombreCompleto()
                            + "\nFecha: "
                            + fechaCita
                            + "\nHora: "
                            + horaCita
                            + "\nSucursal: "
                            + cita.getSucursal().getNombreSucursal()
                            + "\n\nEstado: PENDIENTE DE PAGO.\n"
                            + "Complete el pago dentro del tiempo de reserva para conservar el horario.\n\n"
                            + "Este es un correo automático del Sistema Informático Hospitalario. "
                            + "No responda a este mensaje. Para consultas, comuníquese al teléfono 2222-2222.";

            String contenidoHtml = """
                    <!DOCTYPE html>
                    <html lang="es">
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport" content="width=device-width, initial-scale=1.0">
                        <title>Confirmación de Cita Médica</title>
                    </head>
                    <body style="margin:0;padding:0;background:#eef5f7;font-family:Arial,Helvetica,sans-serif;color:#17324d;">
                    <table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="background:#eef5f7;padding:35px 15px;">
                        <tr>
                            <td align="center">
                                <table role="presentation" width="620" cellspacing="0" cellpadding="0" border="0" style="width:100%;max-width:620px;background:#ffffff;border-radius:16px;overflow:hidden;box-shadow:0 8px 24px rgba(23,50,77,0.14);">
                                    <tr>
                                        <td style="background:#173b5c;padding:28px 35px;">
                                            <div style="color:#ffffff;font-size:22px;font-weight:bold;">Sistema Hospitalario</div>
                                            <div style="color:#69d0d7;font-size:18px;font-weight:bold;margin-top:4px;">Jboror</div>
                                        </td>
                                    </tr>
                                    <tr>
                                        <td style="padding:38px;">
                                            <div style="color:#1098a5;font-size:14px;font-weight:bold;letter-spacing:1px;text-transform:uppercase;margin-bottom:12px;">✓ Cita agendada</div>
                                            <h1 style="margin:0 0 18px;color:#17324d;font-size:30px;">Confirmación de Cita Médica</h1>
                                            <p style="color:#445d72;font-size:16px;line-height:1.7;">Estimado(a) <strong>{{PACIENTE}}</strong>, su cita ha sido agendada exitosamente.</p>
                                            <table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="margin-top:25px;border:1px solid #dce7ed;border-radius:10px;overflow:hidden;">
                                                <tr><td style="padding:12px 18px;color:#607789;">Número de cita</td><td align="right" style="padding:12px 18px;font-weight:bold;">#{{CITA}}</td></tr>
                                                <tr><td style="padding:12px 18px;color:#607789;">Paciente</td><td align="right" style="padding:12px 18px;font-weight:bold;">{{PACIENTE}}</td></tr>
                                                <tr><td style="padding:12px 18px;color:#607789;">Especialidad</td><td align="right" style="padding:12px 18px;font-weight:bold;">{{ESPECIALIDAD}}</td></tr>
                                                <tr><td style="padding:12px 18px;color:#607789;">Médico</td><td align="right" style="padding:12px 18px;font-weight:bold;">{{MEDICO}}</td></tr>
                                                <tr><td style="padding:12px 18px;color:#607789;">Fecha</td><td align="right" style="padding:12px 18px;font-weight:bold;">{{FECHA}}</td></tr>
                                                <tr><td style="padding:12px 18px;color:#607789;">Hora</td><td align="right" style="padding:12px 18px;font-weight:bold;">{{HORA}}</td></tr>
                                                <tr><td style="padding:12px 18px;color:#607789;">Sucursal</td><td align="right" style="padding:12px 18px;font-weight:bold;">{{SUCURSAL}}</td></tr>
                                            </table>
                                            <div style="margin-top:25px;padding:18px;background:#fff8e6;border:1px solid #f0d898;border-radius:9px;color:#6d5718;line-height:1.6;">
                                                Su cita se encuentra <strong>PENDIENTE DE PAGO</strong>. Complete el pago dentro del tiempo de reserva para conservar el horario.
                                            </div>
                                        </td>
                                    </tr>
                                    <tr>
                                        <td align="center" style="background:#f5f8fa;padding:22px 30px;color:#718392;font-size:12px;line-height:1.7;">
                                            <strong style="color:#17324d;">Sistema Hospitalario Jboror</strong><br><br>
                                            Este es un correo automático del Sistema Informático Hospitalario.<br>
                                            No responda a este mensaje.<br>
                                            Para consultas, comuníquese al teléfono 2222-2222.
                                        </td>
                                    </tr>
                                </table>
                            </td>
                        </tr>
                    </table>
                    </body>
                    </html>
                    """;

            contenidoHtml =
                    contenidoHtml
                            .replace("{{PACIENTE}}", nombrePacienteSeguro)
                            .replace("{{CITA}}", String.valueOf(cita.getIdCita()))
                            .replace("{{ESPECIALIDAD}}", especialidadSegura)
                            .replace("{{MEDICO}}", medicoSeguro)
                            .replace("{{FECHA}}", fechaCita)
                            .replace("{{HORA}}", horaCita)
                            .replace("{{SUCURSAL}}", sucursalSegura);

            helper.setText(
                    textoPlano,
                    contenidoHtml
            );

            javaMailSender.send(
                    mensaje
            );

        } catch (MessagingException ex) {

            throw new MailSendException(
                    "No fue posible construir el correo de confirmación de cita.",
                    ex
            );
        }
    }

    private void validarDatosConfirmacionCita(
            Cita cita
    ) {

        if (cita == null) {
            throw new IllegalArgumentException(
                    "La cita es obligatoria para enviar la confirmación."
            );
        }

        if (cita.getPaciente() == null
                || cita.getPaciente().getCorreoElectronico() == null
                || cita.getPaciente().getCorreoElectronico().isBlank()
                || cita.getPaciente().getNombreCompleto() == null
                || cita.getPaciente().getNombreCompleto().isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee un paciente con correo electrónico válido."
            );
        }

        if (cita.getMedico() == null
                || cita.getMedico().getNombreCompleto() == null
                || cita.getMedico().getNombreCompleto().isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee un médico válido."
            );
        }

        if (cita.getEspecialidad() == null
                || cita.getEspecialidad().getNombreEspecialidad() == null
                || cita.getEspecialidad().getNombreEspecialidad().isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee una especialidad válida."
            );
        }

        if (cita.getSucursal() == null
                || cita.getSucursal().getNombreSucursal() == null
                || cita.getSucursal().getNombreSucursal().isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee una sucursal válida."
            );
        }

        if (cita.getDisponibilidad() == null
                || cita.getDisponibilidad().getFecha() == null
                || cita.getDisponibilidad().getHoraInicio() == null) {

            throw new IllegalArgumentException(
                    "La cita no posee información válida de fecha y horario."
            );
        }
    }

    /**
     * =====================================================
     * CU-02
     * CORREO DE BIENVENIDA
     * =====================================================
     */
    @Override
    public void enviarCorreoBienvenida(
            String destinatario,
            String nombreCompleto
    ) {

        /*
         * Validar destinatario.
         */
        if (
                destinatario == null
                        || destinatario.trim().isEmpty()
        ) {

            throw new IllegalArgumentException(
                    "El correo del destinatario es obligatorio."
            );
        }

        /*
         * Validar nombre.
         */
        if (
                nombreCompleto == null
                        || nombreCompleto.trim().isEmpty()
        ) {

            throw new IllegalArgumentException(
                    "El nombre del paciente es obligatorio."
            );
        }

        String destinatarioLimpio =
                destinatario.trim();

        String nombreSeguro =
                HtmlUtils.htmlEscape(
                        nombreCompleto.trim()
                );

        MimeMessage mensaje =
                javaMailSender.createMimeMessage();

        try {

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            mensaje,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(
                    correoRemitente
            );

            helper.setTo(
                    destinatarioLimpio
            );

            helper.setSubject(
                    "Bienvenido al Sistema de Citas - Hospital Jboror"
            );

            /*
             * Versión de texto plano.
             */
            String textoPlano =
                    "Estimado(a) "
                            + nombreCompleto.trim()
                            + ":\n\n"
                            + "Su registro ha sido completado "
                            + "exitosamente.\n\n"
                            + "Su cuenta está activa y ya puede "
                            + "agendar sus citas médicas a través "
                            + "de nuestro portal.\n\n"
                            + "Gracias por utilizar el Sistema "
                            + "Hospitalario Jboror.";

            /*
             * Plantilla HTML.
             */
            String contenidoHtml = """
                    <!DOCTYPE html>
                    <html lang="es">

                    <head>

                        <meta charset="UTF-8">

                        <meta name="viewport"
                              content="width=device-width, initial-scale=1.0">

                        <title>
                            Bienvenido al Sistema Hospitalario Jboror
                        </title>

                    </head>

                    <body style="
                        margin:0;
                        padding:0;
                        background-color:#eef5f7;
                        font-family:Arial,Helvetica,sans-serif;
                        color:#17324d;
                    ">

                    <table role="presentation"
                           width="100%"
                           cellspacing="0"
                           cellpadding="0"
                           border="0"
                           style="
                               width:100%;
                               background-color:#eef5f7;
                               padding:35px 15px;
                           ">

                        <tr>

                            <td align="center">

                                <table role="presentation"
                                       width="620"
                                       cellspacing="0"
                                       cellpadding="0"
                                       border="0"
                                       style="
                                           width:100%;
                                           max-width:620px;
                                           background-color:#ffffff;
                                           border-radius:16px;
                                           overflow:hidden;
                                           box-shadow:
                                               0 8px 24px
                                               rgba(23,50,77,0.14);
                                       ">

                                    <!-- ENCABEZADO -->
                                    <tr>

                                        <td style="
                                            background-color:#173b5c;
                                            padding:28px 35px;
                                        ">

                                            <table role="presentation"
                                                   width="100%"
                                                   cellspacing="0"
                                                   cellpadding="0"
                                                   border="0">

                                                <tr>

                                                    <td width="72"
                                                        valign="middle">

                                                        <div style="
                                                            width:58px;
                                                            height:58px;
                                                            line-height:58px;
                                                            background-color:#ffffff;
                                                            color:#1098a5;
                                                            border-radius:50%;
                                                            text-align:center;
                                                            font-size:38px;
                                                            font-weight:bold;
                                                        ">
                                                            ✚
                                                        </div>

                                                    </td>

                                                    <td valign="middle">

                                                        <div style="
                                                            color:#ffffff;
                                                            font-size:22px;
                                                            font-weight:bold;
                                                            line-height:1.3;
                                                        ">
                                                            Sistema Hospitalario
                                                        </div>

                                                        <div style="
                                                            color:#69d0d7;
                                                            font-size:18px;
                                                            font-weight:bold;
                                                            margin-top:3px;
                                                        ">
                                                            Jboror
                                                        </div>

                                                    </td>

                                                </tr>

                                            </table>

                                        </td>

                                    </tr>

                                    <!-- CONTENIDO -->
                                    <tr>

                                        <td style="
                                            padding:38px 38px 25px;
                                        ">

                                            <div style="
                                                color:#1098a5;
                                                font-size:13px;
                                                font-weight:bold;
                                                letter-spacing:1.5px;
                                                text-transform:uppercase;
                                                margin-bottom:12px;
                                            ">
                                                Registro completado
                                            </div>

                                            <h1 style="
                                                margin:0 0 18px;
                                                color:#17324d;
                                                font-size:30px;
                                                line-height:1.25;
                                            ">
                                                ¡Bienvenido(a)!
                                            </h1>

                                            <p style="
                                                margin:0 0 18px;
                                                color:#445d72;
                                                font-size:16px;
                                                line-height:1.7;
                                            ">

                                                Estimado(a)

                                                <strong style="
                                                    color:#17324d;
                                                ">
                                                    {{NOMBRE}}
                                                </strong>:

                                            </p>

                                            <p style="
                                                margin:0 0 24px;
                                                color:#445d72;
                                                font-size:16px;
                                                line-height:1.7;
                                            ">

                                                Su registro ha sido completado
                                                exitosamente. Su cuenta ya se
                                                encuentra disponible para utilizar
                                                los servicios del hospital.

                                            </p>

                                            <!-- INFORMACIÓN -->
                                            <table role="presentation"
                                                   width="100%"
                                                   cellspacing="0"
                                                   cellpadding="0"
                                                   border="0"
                                                   style="
                                                       width:100%;
                                                       background-color:#eef9fa;
                                                       border:1px solid #bee8eb;
                                                       border-radius:10px;
                                                       margin-bottom:28px;
                                                   ">

                                                <tr>

                                                    <td style="
                                                        padding:20px 22px;
                                                    ">

                                                        <div style="
                                                            color:#17324d;
                                                            font-size:16px;
                                                            font-weight:bold;
                                                            margin-bottom:14px;
                                                        ">
                                                            Información de su cuenta
                                                        </div>

                                                        <table role="presentation"
                                                               width="100%"
                                                               cellspacing="0"
                                                               cellpadding="0"
                                                               border="0">

                                                            <tr>

                                                                <td style="
                                                                    padding:7px 0;
                                                                    color:#5e7283;
                                                                    font-size:15px;
                                                                ">
                                                                    Estado
                                                                </td>

                                                                <td align="right"
                                                                    style="
                                                                        padding:7px 0;
                                                                        color:#168142;
                                                                        font-size:15px;
                                                                        font-weight:bold;
                                                                    ">
                                                                    ● Activa
                                                                </td>

                                                            </tr>

                                                            <tr>

                                                                <td style="
                                                                    padding:7px 0;
                                                                    color:#5e7283;
                                                                    font-size:15px;
                                                                ">
                                                                    Tipo de usuario
                                                                </td>

                                                                <td align="right"
                                                                    style="
                                                                        padding:7px 0;
                                                                        color:#17324d;
                                                                        font-size:15px;
                                                                        font-weight:bold;
                                                                    ">
                                                                    Paciente
                                                                </td>

                                                            </tr>

                                                        </table>

                                                    </td>

                                                </tr>

                                            </table>

                                            <p style="
                                                margin:0 0 28px;
                                                color:#445d72;
                                                font-size:16px;
                                                line-height:1.7;
                                            ">

                                                Ya puede ingresar al portal y
                                                continuar con el proceso de
                                                agendamiento de sus citas médicas.

                                            </p>

                                            <!-- BOTÓN -->
                                            <table role="presentation"
                                                   cellspacing="0"
                                                   cellpadding="0"
                                                   border="0"
                                                   align="center">

                                                <tr>

                                                    <td align="center"
                                                        bgcolor="#1098a5"
                                                        style="
                                                            border-radius:8px;
                                                        ">

                                                        <a href="http://localhost:8080/"
                                                           style="
                                                               display:inline-block;
                                                               padding:14px 28px;
                                                               color:#ffffff;
                                                               font-size:16px;
                                                               font-weight:bold;
                                                               text-decoration:none;
                                                               border-radius:8px;
                                                           ">

                                                            Ir al portal

                                                        </a>

                                                    </td>

                                                </tr>

                                            </table>

                                        </td>

                                    </tr>

                                    <!-- SEGURIDAD -->
                                    <tr>

                                        <td style="
                                            padding:0 38px 30px;
                                        ">

                                            <div style="
                                                border-top:1px solid #e2e8ed;
                                                padding-top:22px;
                                                color:#718392;
                                                font-size:13px;
                                                line-height:1.6;
                                            ">

                                                Por seguridad, el hospital nunca
                                                solicitará su contraseña por
                                                correo electrónico.

                                            </div>

                                        </td>

                                    </tr>

                                    <!-- PIE -->
                                    <tr>

                                        <td align="center"
                                            style="
                                                background-color:#f5f8fa;
                                                padding:22px 30px;
                                                color:#718392;
                                                font-size:12px;
                                                line-height:1.6;
                                            ">

                                            <strong style="
                                                color:#17324d;
                                            ">
                                                Sistema Hospitalario Jboror
                                            </strong>

                                            <br>

                                            Cuidado médico y tecnología al
                                            servicio de su salud y bienestar.

                                            <br><br>

                                            Este es un mensaje automático.
                                            No responda directamente a este correo.

                                        </td>

                                    </tr>

                                </table>

                            </td>

                        </tr>

                    </table>

                    </body>

                    </html>
                    """;

            /*
             * Insertar nombre seguro.
             */
            contenidoHtml =
                    contenidoHtml.replace(
                            "{{NOMBRE}}",
                            nombreSeguro
                    );

            helper.setText(
                    textoPlano,
                    contenidoHtml
            );

            javaMailSender.send(
                    mensaje
            );

        } catch (MessagingException ex) {

            throw new MailSendException(
                    "No fue posible construir el correo "
                            + "de bienvenida.",
                    ex
            );
        }
    }

    /**
     * =====================================================
     * CU-04
     * ENVIAR COMPROBANTE DE PAGO
     * =====================================================
     *
     * Envía el comprobante al correo registrado
     * del paciente.
     *
     * Seguridad:
     *
     * - No incluye PAN completo.
     * - No incluye CVV.
     * - Solo muestra últimos cuatro dígitos.
     *
     * Si falla el correo se realizan tres intentos.
     */
    @Override
    public void enviarComprobantePago(
            Cita cita,
            Pago pago
    ) {

        validarDatosComprobante(
                cita,
                pago
        );

        final int maximoIntentos =
                3;

        MailException ultimoError =
                null;

        /*
         * =================================================
         * REINTENTOS AUTOMÁTICOS
         * =================================================
         */
        for (
                int intento = 1;
                intento <= maximoIntentos;
                intento++
        ) {

            try {

                enviarComprobantePagoUnaVez(
                        cita,
                        pago
                );

                /*
                 * Enviado correctamente.
                 */
                return;

            } catch (MailException ex) {

                ultimoError =
                        ex;

                System.err.println(
                        "Error al enviar notificación por "
                                + "correo electrónico al paciente "
                                + cita.getPaciente()
                                .getNombreCompleto()
                                + ". Intento "
                                + intento
                                + " de "
                                + maximoIntentos
                                + "."
                );
            }
        }

        /*
         * El pago NO se revierte si falla el correo.
         */
        throw new MailSendException(
                "Error al enviar notificación por correo "
                        + "electrónico al paciente "
                        + cita.getPaciente()
                        .getNombreCompleto()
                        + ". Se agotaron los reintentos "
                        + "automáticos.",
                ultimoError
        );
    }

    /**
     * =====================================================
     * ENVÍO INDIVIDUAL DEL COMPROBANTE
     * =====================================================
     */
    private void enviarComprobantePagoUnaVez(
            Cita cita,
            Pago pago
    ) {

        /*
         * =================================================
         * DATOS DEL PACIENTE
         * =================================================
         */
        String destinatario =
                cita.getPaciente()
                        .getCorreoElectronico()
                        .trim();

        String nombrePaciente =
                cita.getPaciente()
                        .getNombreCompleto()
                        .trim();

        /*
         * =================================================
         * DATOS PROTEGIDOS PARA HTML
         * =================================================
         */
        String nombrePacienteSeguro =
                HtmlUtils.htmlEscape(
                        nombrePaciente
                );

        String medicoSeguro =
                HtmlUtils.htmlEscape(
                        cita.getMedico()
                                .getNombreCompleto()
                                .trim()
                );

        String especialidadSegura =
                HtmlUtils.htmlEscape(
                        cita.getEspecialidad()
                                .getNombreEspecialidad()
                                .trim()
                );

        String sucursalSegura =
                HtmlUtils.htmlEscape(
                        cita.getSucursal()
                                .getNombreSucursal()
                                .trim()
                );

        String numeroTransaccionSeguro =
                HtmlUtils.htmlEscape(
                        pago.getNumeroTransaccion()
                );

        String ultimos4Seguro =
                HtmlUtils.htmlEscape(
                        pago.getUltimos4Tarjeta()
                );

        /*
         * =================================================
         * FORMATOS
         * =================================================
         */
        DateTimeFormatter formatoFecha =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy"
                );

        DateTimeFormatter formatoHora =
                DateTimeFormatter.ofPattern(
                        "HH:mm"
                );

        DateTimeFormatter formatoFechaHora =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy HH:mm"
                );

        String fechaCita =
                cita.getDisponibilidad()
                        .getFecha()
                        .format(
                                formatoFecha
                        );

        String horaCita =
                cita.getDisponibilidad()
                        .getHoraInicio()
                        .format(
                                formatoHora
                        );

        String fechaPago =
                pago.getFechaProcesamiento() != null

                        ? pago.getFechaProcesamiento()
                        .format(
                                formatoFechaHora
                        )

                        : "No disponible";

        String monto =
                pago.getMonto()
                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        )
                        .toPlainString();

        /*
         * =================================================
         * CREAR CORREO
         * =================================================
         */
        MimeMessage mensaje =
                javaMailSender.createMimeMessage();

        try {

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            mensaje,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(
                    correoRemitente
            );

            helper.setTo(
                    destinatario
            );

            helper.setSubject(
                    "Comprobante de Pago - Cita #"
                            + cita.getIdCita()
                            + " - Hospital Jboror"
            );

            /*
             * =================================================
             * TEXTO PLANO
             * =================================================
             */
            String textoPlano =
                    "Estimado(a) "
                            + nombrePaciente
                            + ":\n\n"

                            + "Su pago fue procesado "
                            + "correctamente.\n\n"

                            + "COMPROBANTE DE PAGO\n"
                            + "================================\n"

                            + "Número de cita: #"
                            + cita.getIdCita()
                            + "\n"

                            + "Número de transacción: "
                            + pago.getNumeroTransaccion()
                            + "\n"

                            + "Paciente: "
                            + nombrePaciente
                            + "\n"

                            + "Médico: "
                            + cita.getMedico()
                            .getNombreCompleto()
                            + "\n"

                            + "Especialidad: "
                            + cita.getEspecialidad()
                            .getNombreEspecialidad()
                            + "\n"

                            + "Sucursal: "
                            + cita.getSucursal()
                            .getNombreSucursal()
                            + "\n"

                            + "Fecha de cita: "
                            + fechaCita
                            + "\n"

                            + "Hora de cita: "
                            + horaCita
                            + "\n"

                            + "Monto pagado: Q"
                            + monto
                            + "\n"

                            + "Forma de pago: Tarjeta "
                            + "terminada en "
                            + pago.getUltimos4Tarjeta()
                            + "\n"

                            + "Fecha de transacción: "
                            + fechaPago
                            + "\n\n"

                            + "Su cita se encuentra "
                            + "confirmada y pagada.\n\n"

                            + "Este es un correo automático del "
                            + "Sistema Informático Hospitalario. "
                            + "No responda a este mensaje. "
                            + "Para consultas, comuníquese al "
                            + "teléfono 2222-2222.";

            /*
             * =================================================
             * HTML
             * =================================================
             */
            String contenidoHtml = """
                    <!DOCTYPE html>
                    <html lang="es">

                    <head>

                        <meta charset="UTF-8">

                        <meta name="viewport"
                              content="width=device-width, initial-scale=1.0">

                        <title>
                            Comprobante de Pago
                        </title>

                    </head>

                    <body style="
                        margin:0;
                        padding:0;
                        background:#eef5f7;
                        font-family:Arial,Helvetica,sans-serif;
                        color:#17324d;
                    ">

                    <table role="presentation"
                           width="100%"
                           cellspacing="0"
                           cellpadding="0"
                           border="0"
                           style="
                               background:#eef5f7;
                               padding:35px 15px;
                           ">

                        <tr>

                            <td align="center">

                                <table role="presentation"
                                       width="620"
                                       cellspacing="0"
                                       cellpadding="0"
                                       border="0"
                                       style="
                                           width:100%;
                                           max-width:620px;
                                           background:#ffffff;
                                           border-radius:16px;
                                           overflow:hidden;
                                           box-shadow:
                                               0 8px 24px
                                               rgba(23,50,77,0.14);
                                       ">

                                    <!-- ENCABEZADO -->
                                    <tr>

                                        <td style="
                                            background:#173b5c;
                                            padding:28px 35px;
                                        ">

                                            <table role="presentation"
                                                   width="100%"
                                                   cellspacing="0"
                                                   cellpadding="0"
                                                   border="0">

                                                <tr>

                                                    <td width="72"
                                                        valign="middle">

                                                        <div style="
                                                            width:58px;
                                                            height:58px;
                                                            line-height:58px;
                                                            background:#ffffff;
                                                            color:#1098a5;
                                                            border-radius:50%;
                                                            text-align:center;
                                                            font-size:38px;
                                                            font-weight:bold;
                                                        ">
                                                            ✚
                                                        </div>

                                                    </td>

                                                    <td valign="middle">

                                                        <div style="
                                                            color:#ffffff;
                                                            font-size:22px;
                                                            font-weight:bold;
                                                        ">
                                                            Sistema Hospitalario
                                                        </div>

                                                        <div style="
                                                            color:#69d0d7;
                                                            font-size:18px;
                                                            font-weight:bold;
                                                            margin-top:4px;
                                                        ">
                                                            Jboror
                                                        </div>

                                                    </td>

                                                </tr>

                                            </table>

                                        </td>

                                    </tr>

                                    <!-- CONTENIDO -->
                                    <tr>

                                        <td style="
                                            padding:38px;
                                        ">

                                            <div style="
                                                color:#168142;
                                                font-size:14px;
                                                font-weight:bold;
                                                letter-spacing:1px;
                                                text-transform:uppercase;
                                                margin-bottom:12px;
                                            ">
                                                ✓ Pago aprobado
                                            </div>

                                            <h1 style="
                                                margin:0 0 18px;
                                                color:#17324d;
                                                font-size:30px;
                                            ">
                                                Comprobante de Pago
                                            </h1>

                                            <p style="
                                                color:#445d72;
                                                font-size:16px;
                                                line-height:1.7;
                                            ">

                                                Estimado(a)

                                                <strong>
                                                    {{PACIENTE}}
                                                </strong>,

                                                su pago fue procesado
                                                correctamente.

                                            </p>

                                            <!-- TABLA DEL COMPROBANTE -->
                                            <table role="presentation"
                                                   width="100%"
                                                   cellspacing="0"
                                                   cellpadding="0"
                                                   border="0"
                                                   style="
                                                       margin-top:25px;
                                                       border:1px solid #dce7ed;
                                                       border-radius:10px;
                                                       overflow:hidden;
                                                   ">

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Número de cita
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        #{{CITA}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Transacción
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{TRANSACCION}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Paciente
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{PACIENTE}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Médico
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{MEDICO}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Especialidad
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{ESPECIALIDAD}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Sucursal
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{SUCURSAL}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Fecha de cita
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{FECHA_CITA}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Hora
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{HORA_CITA}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Forma de pago
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        Tarjeta •••• {{ULTIMOS4}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:12px 18px;
                                                        color:#607789;
                                                    ">
                                                        Fecha de pago
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:12px 18px;
                                                            font-weight:bold;
                                                        ">
                                                        {{FECHA_PAGO}}
                                                    </td>

                                                </tr>

                                                <tr>

                                                    <td style="
                                                        padding:16px 18px;
                                                        color:#17324d;
                                                        font-size:18px;
                                                        font-weight:bold;
                                                        background:#eef9fa;
                                                    ">
                                                        Total pagado
                                                    </td>

                                                    <td align="right"
                                                        style="
                                                            padding:16px 18px;
                                                            color:#1098a5;
                                                            font-size:21px;
                                                            font-weight:bold;
                                                            background:#eef9fa;
                                                        ">
                                                        Q{{MONTO}}
                                                    </td>

                                                </tr>

                                            </table>

                                            <div style="
                                                margin-top:25px;
                                                padding:18px;
                                                background:#eaf8ef;
                                                border:1px solid #b7dfc8;
                                                border-radius:9px;
                                                color:#21613d;
                                                line-height:1.6;
                                            ">

                                                ✓ Su cita se encuentra
                                                confirmada y pagada.

                                            </div>

                                        </td>

                                    </tr>

                                    <!-- PIE -->
                                    <tr>

                                        <td align="center"
                                            style="
                                                background:#f5f8fa;
                                                padding:22px 30px;
                                                color:#718392;
                                                font-size:12px;
                                                line-height:1.7;
                                            ">

                                            <strong style="
                                                color:#17324d;
                                            ">
                                                Sistema Hospitalario Jboror
                                            </strong>

                                            <br><br>

                                            Este es un correo automático del
                                            Sistema Informático Hospitalario.

                                            <br>

                                            No responda a este mensaje.

                                            <br>

                                            Para consultas, comuníquese al
                                            teléfono 2222-2222.

                                        </td>

                                    </tr>

                                </table>

                            </td>

                        </tr>

                    </table>

                    </body>

                    </html>
                    """;

            /*
             * =================================================
             * REEMPLAZAR VARIABLES
             * =================================================
             */
            contenidoHtml =
                    contenidoHtml
                            .replace(
                                    "{{PACIENTE}}",
                                    nombrePacienteSeguro
                            )
                            .replace(
                                    "{{CITA}}",
                                    String.valueOf(
                                            cita.getIdCita()
                                    )
                            )
                            .replace(
                                    "{{TRANSACCION}}",
                                    numeroTransaccionSeguro
                            )
                            .replace(
                                    "{{MEDICO}}",
                                    medicoSeguro
                            )
                            .replace(
                                    "{{ESPECIALIDAD}}",
                                    especialidadSegura
                            )
                            .replace(
                                    "{{SUCURSAL}}",
                                    sucursalSegura
                            )
                            .replace(
                                    "{{FECHA_CITA}}",
                                    fechaCita
                            )
                            .replace(
                                    "{{HORA_CITA}}",
                                    horaCita
                            )
                            .replace(
                                    "{{ULTIMOS4}}",
                                    ultimos4Seguro
                            )
                            .replace(
                                    "{{FECHA_PAGO}}",
                                    fechaPago
                            )
                            .replace(
                                    "{{MONTO}}",
                                    monto
                            );

            /*
             * Texto plano + HTML.
             */
            helper.setText(
                    textoPlano,
                    contenidoHtml
            );

            /*
             * Enviar.
             */
            javaMailSender.send(
                    mensaje
            );

        } catch (MessagingException ex) {

            throw new MailSendException(
                    "No fue posible construir el "
                            + "comprobante de pago.",
                    ex
            );
        }
    }

    /**
     * =====================================================
     * VALIDAR DATOS DEL COMPROBANTE
     * =====================================================
     */
    private void validarDatosComprobante(
            Cita cita,
            Pago pago
    ) {

        if (cita == null) {

            throw new IllegalArgumentException(
                    "La cita es obligatoria para "
                            + "enviar el comprobante."
            );
        }

        if (pago == null) {

            throw new IllegalArgumentException(
                    "El pago es obligatorio para "
                            + "enviar el comprobante."
            );
        }

        /*
         * Paciente.
         */
        if (cita.getPaciente() == null) {

            throw new IllegalArgumentException(
                    "La cita no posee un paciente."
            );
        }

        if (
                cita.getPaciente()
                        .getCorreoElectronico() == null
                        || cita.getPaciente()
                        .getCorreoElectronico()
                        .isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El paciente no posee un correo "
                            + "electrónico válido."
            );
        }

        if (
                cita.getPaciente()
                        .getNombreCompleto() == null
                        || cita.getPaciente()
                        .getNombreCompleto()
                        .isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El paciente no posee un nombre válido."
            );
        }

        /*
         * Médico.
         */
        if (
                cita.getMedico() == null
                        || cita.getMedico()
                        .getNombreCompleto() == null
                        || cita.getMedico()
                        .getNombreCompleto()
                        .isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La cita no posee un médico válido."
            );
        }

        /*
         * Especialidad.
         */
        if (
                cita.getEspecialidad() == null
                        || cita.getEspecialidad()
                        .getNombreEspecialidad() == null
                        || cita.getEspecialidad()
                        .getNombreEspecialidad()
                        .isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La cita no posee una especialidad válida."
            );
        }

        /*
         * Sucursal.
         */
        if (
                cita.getSucursal() == null
                        || cita.getSucursal()
                        .getNombreSucursal() == null
                        || cita.getSucursal()
                        .getNombreSucursal()
                        .isBlank()
        ) {

            throw new IllegalArgumentException(
                    "La cita no posee una sucursal válida."
            );
        }

        /*
         * Disponibilidad.
         */
        if (
                cita.getDisponibilidad() == null
                        || cita.getDisponibilidad()
                        .getFecha() == null
                        || cita.getDisponibilidad()
                        .getHoraInicio() == null
        ) {

            throw new IllegalArgumentException(
                    "La cita no posee información "
                            + "válida de fecha y horario."
            );
        }

        /*
         * Número de transacción.
         */
        if (
                pago.getNumeroTransaccion() == null
                        || pago.getNumeroTransaccion()
                        .isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El pago no posee número de transacción."
            );
        }

        /*
         * Monto.
         */
        if (
                pago.getMonto() == null
                        || pago.getMonto().signum() <= 0
        ) {

            throw new IllegalArgumentException(
                    "El pago no posee un monto válido."
            );
        }

        /*
         * Últimos cuatro dígitos.
         */
        if (
                pago.getUltimos4Tarjeta() == null
                        || !pago.getUltimos4Tarjeta()
                        .matches("\\d{4}")
        ) {

            throw new IllegalArgumentException(
                    "El pago no posee información "
                            + "válida de la tarjeta."
            );
        }
    }

    /**
     * =====================================================
     * CU-11
     * NOTIFICACIÓN DE SUSTITUCIÓN DE MEDICAMENTO
     * =====================================================
     *
     * Notifica al médico tratante cuando Farmacia
     * entrega un medicamento diferente al prescrito.
     *
     * La información recibida se valida y se protege
     * antes de incluirla dentro del contenido HTML.
     *
     * Se realizan hasta tres intentos de envío.
     */
    @Override
    public void enviarNotificacionSustitucionMedicamento(
            String destinatario,
            String nombreMedico,
            String numeroReceta,
            String medicamentoOriginal,
            String medicamentoSustituto,
            String motivo
    ) {

        // =====================================================
        // VALIDACIONES
        // =====================================================

        if (
                destinatario == null
                        ||
                        destinatario.trim().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El médico no posee un correo electrónico válido."
            );
        }


        if (
                nombreMedico == null
                        ||
                        nombreMedico.trim().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El nombre del médico es obligatorio."
            );
        }


        if (
                numeroReceta == null
                        ||
                        numeroReceta.trim().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El número de receta es obligatorio."
            );
        }


        if (
                medicamentoOriginal == null
                        ||
                        medicamentoOriginal.trim().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El medicamento original es obligatorio."
            );
        }


        if (
                medicamentoSustituto == null
                        ||
                        medicamentoSustituto.trim().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El medicamento sustituto es obligatorio."
            );
        }


        if (
                motivo == null
                        ||
                        motivo.trim().isBlank()
        ) {

            throw new IllegalArgumentException(
                    "El motivo de sustitución es obligatorio."
            );
        }


        // =====================================================
        // REINTENTOS
        // =====================================================

        final int maximoIntentos =
                3;

        MailException ultimoError =
                null;


        for (
                int intento = 1;
                intento <= maximoIntentos;
                intento++
        ) {

            try {

                enviarNotificacionSustitucionMedicamentoUnaVez(
                        destinatario,
                        nombreMedico,
                        numeroReceta,
                        medicamentoOriginal,
                        medicamentoSustituto,
                        motivo
                );


                return;


            } catch (MailException ex) {

                ultimoError =
                        ex;


                System.err.println(
                        "Error al enviar notificación de sustitución "
                                + "de medicamento al médico "
                                + nombreMedico
                                + ". Intento "
                                + intento
                                + " de "
                                + maximoIntentos
                                + "."
                );
            }
        }


        throw new MailSendException(
                "No fue posible enviar la notificación "
                        + "de sustitución de medicamento al médico "
                        + nombreMedico
                        + ". Se agotaron los reintentos automáticos.",
                ultimoError
        );
    }


    /**
     * =====================================================
     * CU-11
     * ENVÍO INDIVIDUAL DE SUSTITUCIÓN
     * =====================================================
     */
    private void enviarNotificacionSustitucionMedicamentoUnaVez(
            String destinatario,
            String nombreMedico,
            String numeroReceta,
            String medicamentoOriginal,
            String medicamentoSustituto,
            String motivo
    ) {

        // =====================================================
        // LIMPIAR DATOS
        // =====================================================

        String destinatarioLimpio =
                destinatario.trim();

        String nombreMedicoLimpio =
                nombreMedico.trim();

        String numeroRecetaLimpio =
                numeroReceta.trim();

        String medicamentoOriginalLimpio =
                medicamentoOriginal.trim();

        String medicamentoSustitutoLimpio =
                medicamentoSustituto.trim();

        String motivoLimpio =
                motivo.trim();


        // =====================================================
        // PROTEGER DATOS PARA HTML
        // =====================================================

        String nombreMedicoSeguro =
                HtmlUtils.htmlEscape(
                        nombreMedicoLimpio
                );

        String numeroRecetaSeguro =
                HtmlUtils.htmlEscape(
                        numeroRecetaLimpio
                );

        String medicamentoOriginalSeguro =
                HtmlUtils.htmlEscape(
                        medicamentoOriginalLimpio
                );

        String medicamentoSustitutoSeguro =
                HtmlUtils.htmlEscape(
                        medicamentoSustitutoLimpio
                );

        String motivoSeguro =
                HtmlUtils.htmlEscape(
                        motivoLimpio
                );


        // =====================================================
        // CREAR MENSAJE
        // =====================================================

        MimeMessage mensaje =
                javaMailSender.createMimeMessage();


        try {

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            mensaje,
                            true,
                            "UTF-8"
                    );


            helper.setFrom(
                    correoRemitente
            );


            helper.setTo(
                    destinatarioLimpio
            );


            helper.setSubject(
                    "Sustitución de medicamento - Receta "
                            + numeroRecetaLimpio
                            + " - Hospital Jboror"
            );


            // =================================================
            // TEXTO PLANO
            // =================================================

            String textoPlano =
                    "Estimado(a) Dr(a). "
                            + nombreMedicoLimpio
                            + ":\n\n"

                            + "Se informa que durante el despacho "
                            + "de la receta "
                            + numeroRecetaLimpio
                            + " se realizó una sustitución "
                            + "de medicamento.\n\n"

                            + "Medicamento prescrito: "
                            + medicamentoOriginalLimpio
                            + "\n"

                            + "Medicamento entregado: "
                            + medicamentoSustitutoLimpio
                            + "\n"

                            + "Motivo de sustitución: "
                            + motivoLimpio
                            + "\n\n"

                            + "Esta notificación fue generada "
                            + "automáticamente por el módulo de Farmacia "
                            + "del Sistema Hospitalario Jboror.";


            // =================================================
            // HTML
            // =================================================

            String contenidoHtml = """
                <!DOCTYPE html>
                <html lang="es">

                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <title>
                        Sustitución de Medicamento
                    </title>
                </head>

                <body style="
                    margin:0;
                    padding:0;
                    background:#eef5f7;
                    font-family:Arial,Helvetica,sans-serif;
                    color:#17324d;
                ">

                <table role="presentation"
                       width="100%"
                       cellspacing="0"
                       cellpadding="0"
                       border="0"
                       style="
                           background:#eef5f7;
                           padding:35px 15px;
                       ">

                    <tr>
                        <td align="center">

                            <table role="presentation"
                                   width="620"
                                   cellspacing="0"
                                   cellpadding="0"
                                   border="0"
                                   style="
                                       width:100%;
                                       max-width:620px;
                                       background:#ffffff;
                                       border-radius:16px;
                                       overflow:hidden;
                                       box-shadow:
                                           0 8px 24px
                                           rgba(23,50,77,0.14);
                                   ">

                                <!-- ENCABEZADO -->
                                <tr>
                                    <td style="
                                        background:#173b5c;
                                        padding:28px 35px;
                                    ">

                                        <div style="
                                            color:#ffffff;
                                            font-size:22px;
                                            font-weight:bold;
                                        ">
                                            Sistema Hospitalario
                                        </div>

                                        <div style="
                                            color:#69d0d7;
                                            font-size:18px;
                                            font-weight:bold;
                                            margin-top:4px;
                                        ">
                                            Jboror
                                        </div>

                                    </td>
                                </tr>


                                <!-- CONTENIDO -->
                                <tr>
                                    <td style="
                                        padding:38px;
                                    ">

                                        <div style="
                                            color:#d68b00;
                                            font-size:14px;
                                            font-weight:bold;
                                            letter-spacing:1px;
                                            text-transform:uppercase;
                                            margin-bottom:12px;
                                        ">
                                            Farmacia - CU-11
                                        </div>


                                        <h1 style="
                                            margin:0 0 18px;
                                            color:#17324d;
                                            font-size:28px;
                                        ">
                                            Sustitución de medicamento
                                        </h1>


                                        <p style="
                                            color:#445d72;
                                            font-size:16px;
                                            line-height:1.7;
                                        ">

                                            Estimado(a) Dr(a).

                                            <strong>
                                                {{MEDICO}}
                                            </strong>,

                                            durante el despacho de una receta
                                            emitida por usted se registró una
                                            sustitución de medicamento.

                                        </p>


                                        <table role="presentation"
                                               width="100%"
                                               cellspacing="0"
                                               cellpadding="0"
                                               border="0"
                                               style="
                                                   margin-top:25px;
                                                   border:1px solid #dce7ed;
                                                   border-radius:10px;
                                                   overflow:hidden;
                                               ">

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Receta
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{RECETA}}
                                                </td>
                                            </tr>


                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Medicamento prescrito
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{ORIGINAL}}
                                                </td>
                                            </tr>


                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Medicamento entregado
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                        color:#1098a5;
                                                    ">
                                                    {{SUSTITUTO}}
                                                </td>
                                            </tr>

                                        </table>


                                        <div style="
                                            margin-top:25px;
                                            padding:18px;
                                            background:#fff8e6;
                                            border:1px solid #f0d898;
                                            border-radius:9px;
                                            color:#6d5718;
                                            line-height:1.6;
                                        ">

                                            <strong>
                                                Motivo registrado por Farmacia:
                                            </strong>

                                            <br><br>

                                            {{MOTIVO}}

                                        </div>


                                        <p style="
                                            margin-top:25px;
                                            color:#718392;
                                            font-size:13px;
                                            line-height:1.7;
                                        ">

                                            Esta comunicación tiene como finalidad
                                            mantener la trazabilidad clínica de la
                                            receta y de los medicamentos entregados.

                                        </p>

                                    </td>
                                </tr>


                                <!-- PIE -->
                                <tr>
                                    <td align="center"
                                        style="
                                            background:#f5f8fa;
                                            padding:22px 30px;
                                            color:#718392;
                                            font-size:12px;
                                            line-height:1.7;
                                        ">

                                        <strong style="
                                            color:#17324d;
                                        ">
                                            Sistema Hospitalario Jboror
                                        </strong>

                                        <br><br>

                                        Mensaje automático generado
                                        por el módulo de Farmacia.

                                        <br>

                                        No responda directamente
                                        a este correo.

                                    </td>
                                </tr>

                            </table>

                        </td>
                    </tr>

                </table>

                </body>
                </html>
                """;


            // =================================================
            // REEMPLAZAR VARIABLES
            // =================================================

            contenidoHtml =
                    contenidoHtml
                            .replace(
                                    "{{MEDICO}}",
                                    nombreMedicoSeguro
                            )
                            .replace(
                                    "{{RECETA}}",
                                    numeroRecetaSeguro
                            )
                            .replace(
                                    "{{ORIGINAL}}",
                                    medicamentoOriginalSeguro
                            )
                            .replace(
                                    "{{SUSTITUTO}}",
                                    medicamentoSustitutoSeguro
                            )
                            .replace(
                                    "{{MOTIVO}}",
                                    motivoSeguro
                            );


            helper.setText(
                    textoPlano,
                    contenidoHtml
            );


            javaMailSender.send(
                    mensaje
            );


        } catch (MessagingException ex) {

            throw new MailSendException(
                    "No fue posible construir el correo "
                            + "de sustitución de medicamento.",
                    ex
            );
        }
    }

    // =====================================================
// CU-12
// CONFIRMACIÓN DE CITA DE SEGUIMIENTO
// RN-CU11-04
// =====================================================

    @Override
    public void enviarConfirmacionCitaSeguimiento(
            Cita cita
    ) {

        validarDatosCitaSeguimiento(
                cita
        );

        final int maximoIntentos =
                3;

        MailException ultimoError =
                null;

        for (
                int intento = 1;
                intento <= maximoIntentos;
                intento++
        ) {

            try {

                enviarConfirmacionSeguimientoUnaVez(
                        cita
                );

                return;

            } catch (MailException ex) {

                ultimoError =
                        ex;

                System.err.println(
                        "Error al enviar confirmación de cita "
                                + "de seguimiento al paciente "
                                + cita.getPaciente()
                                .getNombreCompleto()
                                + ". Intento "
                                + intento
                                + " de "
                                + maximoIntentos
                                + "."
                );
            }
        }

        throw new MailSendException(
                "No fue posible enviar la confirmación "
                        + "de la cita de seguimiento al paciente "
                        + cita.getPaciente()
                        .getNombreCompleto()
                        + ". Se agotaron los reintentos automáticos.",
                ultimoError
        );
    }


// =====================================================
// CU-12
// ENVÍO INDIVIDUAL DE CONFIRMACIÓN
// =====================================================

    private void enviarConfirmacionSeguimientoUnaVez(
            Cita cita
    ) {

        String destinatario =
                cita.getPaciente()
                        .getCorreoElectronico()
                        .trim();

        String nombrePaciente =
                cita.getPaciente()
                        .getNombreCompleto()
                        .trim();

        String nombrePacienteSeguro =
                HtmlUtils.htmlEscape(
                        nombrePaciente
                );

        String medico =
                cita.getMedico()
                        .getNombreCompleto()
                        .trim();

        String medicoSeguro =
                HtmlUtils.htmlEscape(
                        medico
                );

        String sucursal =
                cita.getSucursal()
                        .getNombreSucursal()
                        .trim();

        String sucursalSegura =
                HtmlUtils.htmlEscape(
                        sucursal
                );

        String observaciones =
                cita.getMotivoConsulta()
                        .trim();

        String observacionesSeguras =
                HtmlUtils.htmlEscape(
                        observaciones
                );

        String tipoSeguimiento =
                obtenerNombreTipoSeguimiento(
                        cita
                );

        String tipoSeguro =
                HtmlUtils.htmlEscape(
                        tipoSeguimiento
                );


        // =================================================
        // FECHA Y HORA
        // =================================================

        DateTimeFormatter formatoFecha =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy"
                );

        DateTimeFormatter formatoHora =
                DateTimeFormatter.ofPattern(
                        "HH:mm"
                );

        String fecha =
                cita.getDisponibilidad()
                        .getFecha()
                        .format(
                                formatoFecha
                        );

        String hora =
                cita.getDisponibilidad()
                        .getHoraInicio()
                        .format(
                                formatoHora
                        );


        // =================================================
        // MENSAJE
        // =================================================

        MimeMessage mensaje =
                javaMailSender
                        .createMimeMessage();

        try {

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            mensaje,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(
                    correoRemitente
            );

            helper.setTo(
                    destinatario
            );

            helper.setSubject(
                    "Cita de Seguimiento Agendada - Hospital Jboror"
            );


            // =================================================
            // TEXTO PLANO
            // =================================================

            String textoPlano =
                    "Estimado(a) "
                            + nombrePaciente
                            + ":\n\n"

                            + "Se ha agendado una cita de seguimiento.\n\n"

                            + "Número de cita: #"
                            + cita.getIdCita()
                            + "\n"

                            + "Fecha: "
                            + fecha
                            + "\n"

                            + "Hora: "
                            + hora
                            + "\n"

                            + "Tipo de seguimiento: "
                            + tipoSeguimiento
                            + "\n"

                            + "Médico: "
                            + medico
                            + "\n"

                            + "Sucursal: "
                            + sucursal
                            + "\n"

                            + "Observaciones: "
                            + observaciones
                            + "\n\n"

                            + "La cita se encuentra pendiente de pago. "
                            + "Complete el proceso de pago dentro del "
                            + "tiempo de reserva para conservar el horario."
                            + "\n\n"

                            + "Este es un correo automático del Sistema "
                            + "Informático Hospitalario. "
                            + "No responda a este mensaje. "
                            + "Para consultas, comuníquese al teléfono "
                            + "2222-2222.";


            // =================================================
            // HTML
            // =================================================

            String contenidoHtml = """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">
                    <title>Cita de Seguimiento Agendada</title>
                </head>

                <body style="
                    margin:0;
                    padding:0;
                    background:#eef5f7;
                    font-family:Arial,Helvetica,sans-serif;
                    color:#17324d;
                ">

                <table role="presentation"
                       width="100%"
                       cellspacing="0"
                       cellpadding="0"
                       border="0"
                       style="
                           background:#eef5f7;
                           padding:35px 15px;
                       ">

                    <tr>
                        <td align="center">

                            <table role="presentation"
                                   width="620"
                                   cellspacing="0"
                                   cellpadding="0"
                                   border="0"
                                   style="
                                       width:100%;
                                       max-width:620px;
                                       background:#ffffff;
                                       border-radius:16px;
                                       overflow:hidden;
                                       box-shadow:
                                           0 8px 24px
                                           rgba(23,50,77,0.14);
                                   ">

                                <tr>
                                    <td style="
                                        background:#173b5c;
                                        padding:28px 35px;
                                    ">

                                        <div style="
                                            color:#ffffff;
                                            font-size:22px;
                                            font-weight:bold;
                                        ">
                                            Sistema Hospitalario
                                        </div>

                                        <div style="
                                            color:#69d0d7;
                                            font-size:18px;
                                            font-weight:bold;
                                            margin-top:4px;
                                        ">
                                            Jboror
                                        </div>

                                    </td>
                                </tr>


                                <tr>
                                    <td style="padding:38px;">

                                        <div style="
                                            color:#1098a5;
                                            font-size:14px;
                                            font-weight:bold;
                                            letter-spacing:1px;
                                            text-transform:uppercase;
                                            margin-bottom:12px;
                                        ">
                                            Seguimiento médico
                                        </div>

                                        <h1 style="
                                            margin:0 0 18px;
                                            color:#17324d;
                                            font-size:28px;
                                        ">
                                            Cita de Seguimiento Agendada
                                        </h1>

                                        <p style="
                                            color:#445d72;
                                            font-size:16px;
                                            line-height:1.7;
                                        ">
                                            Estimado(a)
                                            <strong>
                                                {{PACIENTE}}
                                            </strong>,
                                            su cita de seguimiento
                                            fue agendada correctamente.
                                        </p>


                                        <table role="presentation"
                                               width="100%"
                                               cellspacing="0"
                                               cellpadding="0"
                                               border="0"
                                               style="
                                                   margin-top:25px;
                                                   border:1px solid #dce7ed;
                                                   border-radius:10px;
                                                   overflow:hidden;
                                               ">

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Número de cita
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    #{{CITA}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Fecha
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{FECHA}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Hora
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{HORA}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Tipo de seguimiento
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{TIPO}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Médico
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{MEDICO}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Sucursal
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{SUCURSAL}}
                                                </td>
                                            </tr>

                                        </table>


                                        <div style="
                                            margin-top:25px;
                                            padding:18px;
                                            background:#eef9fa;
                                            border:1px solid #bee8eb;
                                            border-radius:9px;
                                            color:#17324d;
                                            line-height:1.7;
                                        ">

                                            <strong>
                                                Observaciones:
                                            </strong>

                                            <br><br>

                                            {{OBSERVACIONES}}

                                        </div>


                                        <div style="
                                            margin-top:25px;
                                            padding:18px;
                                            background:#fff8e6;
                                            border:1px solid #f0d898;
                                            border-radius:9px;
                                            color:#6d5718;
                                            line-height:1.6;
                                        ">

                                            La cita se encuentra
                                            <strong>
                                                PENDIENTE DE PAGO
                                            </strong>.

                                            Complete el pago dentro
                                            del tiempo de reserva para
                                            conservar el horario.

                                        </div>

                                    </td>
                                </tr>


                                <tr>
                                    <td align="center"
                                        style="
                                            background:#f5f8fa;
                                            padding:22px 30px;
                                            color:#718392;
                                            font-size:12px;
                                            line-height:1.7;
                                        ">

                                        <strong style="
                                            color:#17324d;
                                        ">
                                            Sistema Hospitalario Jboror
                                        </strong>

                                        <br><br>

                                        Este es un correo automático del
                                        Sistema Informático Hospitalario.

                                        <br>

                                        No responda a este mensaje.

                                        <br>

                                        Para consultas, comuníquese al
                                        teléfono 2222-2222.

                                    </td>
                                </tr>

                            </table>

                        </td>
                    </tr>

                </table>

                </body>
                </html>
                """;


            // =================================================
            // REEMPLAZAR VARIABLES
            // =================================================

            contenidoHtml =
                    contenidoHtml

                            .replace(
                                    "{{PACIENTE}}",
                                    nombrePacienteSeguro
                            )

                            .replace(
                                    "{{CITA}}",
                                    String.valueOf(
                                            cita.getIdCita()
                                    )
                            )

                            .replace(
                                    "{{FECHA}}",
                                    fecha
                            )

                            .replace(
                                    "{{HORA}}",
                                    hora
                            )

                            .replace(
                                    "{{TIPO}}",
                                    tipoSeguro
                            )

                            .replace(
                                    "{{MEDICO}}",
                                    medicoSeguro
                            )

                            .replace(
                                    "{{SUCURSAL}}",
                                    sucursalSegura
                            )

                            .replace(
                                    "{{OBSERVACIONES}}",
                                    observacionesSeguras
                            );


            helper.setText(
                    textoPlano,
                    contenidoHtml
            );

            javaMailSender.send(
                    mensaje
            );


        } catch (MessagingException ex) {

            throw new MailSendException(
                    "No fue posible construir el correo "
                            + "de confirmación de seguimiento.",
                    ex
            );
        }
    }


// =====================================================
// CU-12
// RECORDATORIO DE CITA DE SEGUIMIENTO
// RN-CU11-05
// =====================================================

    @Override
    public void enviarRecordatorioCitaSeguimiento(
            Cita cita
    ) {

        validarDatosCitaSeguimiento(
                cita
        );


        // =================================================
        // NO ENVIAR SI LA CITA FUE CANCELADA
        // RN-CU11-05
        // =================================================

        if (Cita.EstadoCita.CANCELADA.equals(
                cita.getEstado()
        )) {

            return;
        }


        final int maximoIntentos =
                3;

        MailException ultimoError =
                null;

        for (
                int intento = 1;
                intento <= maximoIntentos;
                intento++
        ) {

            try {

                enviarRecordatorioSeguimientoUnaVez(
                        cita
                );

                return;

            } catch (MailException ex) {

                ultimoError =
                        ex;

                System.err.println(
                        "Error al enviar recordatorio de cita "
                                + "de seguimiento al paciente "
                                + cita.getPaciente()
                                .getNombreCompleto()
                                + ". Intento "
                                + intento
                                + " de "
                                + maximoIntentos
                                + "."
                );
            }
        }

        throw new MailSendException(
                "No fue posible enviar el recordatorio "
                        + "de la cita de seguimiento al paciente "
                        + cita.getPaciente()
                        .getNombreCompleto()
                        + ". Se agotaron los reintentos automáticos.",
                ultimoError
        );
    }


// =====================================================
// CU-12
// ENVÍO INDIVIDUAL DEL RECORDATORIO
// =====================================================

    private void enviarRecordatorioSeguimientoUnaVez(
            Cita cita
    ) {

        String destinatario =
                cita.getPaciente()
                        .getCorreoElectronico()
                        .trim();

        String nombrePaciente =
                cita.getPaciente()
                        .getNombreCompleto()
                        .trim();

        String nombrePacienteSeguro =
                HtmlUtils.htmlEscape(
                        nombrePaciente
                );

        String medico =
                cita.getMedico()
                        .getNombreCompleto()
                        .trim();

        String medicoSeguro =
                HtmlUtils.htmlEscape(
                        medico
                );

        String sucursal =
                cita.getSucursal()
                        .getNombreSucursal()
                        .trim();

        String sucursalSeguro =
                HtmlUtils.htmlEscape(
                        sucursal
                );

        String tipoSeguimiento =
                obtenerNombreTipoSeguimiento(
                        cita
                );

        String tipoSeguro =
                HtmlUtils.htmlEscape(
                        tipoSeguimiento
                );


        DateTimeFormatter formatoFecha =
                DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy"
                );

        DateTimeFormatter formatoHora =
                DateTimeFormatter.ofPattern(
                        "HH:mm"
                );

        String fecha =
                cita.getDisponibilidad()
                        .getFecha()
                        .format(
                                formatoFecha
                        );

        String hora =
                cita.getDisponibilidad()
                        .getHoraInicio()
                        .format(
                                formatoHora
                        );


        MimeMessage mensaje =
                javaMailSender
                        .createMimeMessage();

        try {

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            mensaje,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(
                    correoRemitente
            );

            helper.setTo(
                    destinatario
            );

            helper.setSubject(
                    "Recordatorio: Su Cita de Seguimiento Mañana"
            );


            String textoPlano =
                    "Estimado(a) "
                            + nombrePaciente
                            + ":\n\n"

                            + "Le recordamos que tiene una cita "
                            + "de seguimiento programada.\n\n"

                            + "Fecha: "
                            + fecha
                            + "\n"

                            + "Hora: "
                            + hora
                            + "\n"

                            + "Tipo de seguimiento: "
                            + tipoSeguimiento
                            + "\n"

                            + "Médico: "
                            + medico
                            + "\n"

                            + "Sucursal: "
                            + sucursal
                            + "\n\n"

                            + "Este es un correo automático del Sistema "
                            + "Informático Hospitalario. "
                            + "No responda a este mensaje. "
                            + "Para consultas, comuníquese al teléfono "
                            + "2222-2222.";


            String contenidoHtml = """
                <!DOCTYPE html>
                <html lang="es">

                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <title>
                        Recordatorio de Cita de Seguimiento
                    </title>
                </head>

                <body style="
                    margin:0;
                    padding:0;
                    background:#eef5f7;
                    font-family:Arial,Helvetica,sans-serif;
                    color:#17324d;
                ">

                <table role="presentation"
                       width="100%"
                       cellspacing="0"
                       cellpadding="0"
                       border="0"
                       style="
                           background:#eef5f7;
                           padding:35px 15px;
                       ">

                    <tr>
                        <td align="center">

                            <table role="presentation"
                                   width="620"
                                   cellspacing="0"
                                   cellpadding="0"
                                   border="0"
                                   style="
                                       width:100%;
                                       max-width:620px;
                                       background:#ffffff;
                                       border-radius:16px;
                                       overflow:hidden;
                                       box-shadow:
                                           0 8px 24px
                                           rgba(23,50,77,0.14);
                                   ">

                                <tr>
                                    <td style="
                                        background:#173b5c;
                                        padding:28px 35px;
                                    ">

                                        <div style="
                                            color:#ffffff;
                                            font-size:22px;
                                            font-weight:bold;
                                        ">
                                            Sistema Hospitalario
                                        </div>

                                        <div style="
                                            color:#69d0d7;
                                            font-size:18px;
                                            font-weight:bold;
                                            margin-top:4px;
                                        ">
                                            Jboror
                                        </div>

                                    </td>
                                </tr>


                                <tr>
                                    <td style="padding:38px;">

                                        <div style="
                                            color:#d68b00;
                                            font-size:14px;
                                            font-weight:bold;
                                            letter-spacing:1px;
                                            text-transform:uppercase;
                                            margin-bottom:12px;
                                        ">
                                            Recordatorio
                                        </div>

                                        <h1 style="
                                            margin:0 0 18px;
                                            color:#17324d;
                                            font-size:28px;
                                        ">
                                            Su cita de seguimiento es mañana
                                        </h1>

                                        <p style="
                                            color:#445d72;
                                            font-size:16px;
                                            line-height:1.7;
                                        ">

                                            Estimado(a)

                                            <strong>
                                                {{PACIENTE}}
                                            </strong>,

                                            le recordamos que tiene
                                            una cita de seguimiento
                                            programada.

                                        </p>


                                        <table role="presentation"
                                               width="100%"
                                               cellspacing="0"
                                               cellpadding="0"
                                               border="0"
                                               style="
                                                   margin-top:25px;
                                                   border:1px solid #dce7ed;
                                                   border-radius:10px;
                                                   overflow:hidden;
                                               ">

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Fecha
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{FECHA}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Hora
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{HORA}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Tipo
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{TIPO}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Médico
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{MEDICO}}
                                                </td>
                                            </tr>

                                            <tr>
                                                <td style="
                                                    padding:12px 18px;
                                                    color:#607789;
                                                ">
                                                    Sucursal
                                                </td>

                                                <td align="right"
                                                    style="
                                                        padding:12px 18px;
                                                        font-weight:bold;
                                                    ">
                                                    {{SUCURSAL}}
                                                </td>
                                            </tr>

                                        </table>

                                    </td>
                                </tr>


                                <tr>
                                    <td align="center"
                                        style="
                                            background:#f5f8fa;
                                            padding:22px 30px;
                                            color:#718392;
                                            font-size:12px;
                                            line-height:1.7;
                                        ">

                                        <strong style="
                                            color:#17324d;
                                        ">
                                            Sistema Hospitalario Jboror
                                        </strong>

                                        <br><br>

                                        Este es un correo automático del
                                        Sistema Informático Hospitalario.

                                        <br>

                                        No responda a este mensaje.

                                        <br>

                                        Para consultas, comuníquese al
                                        teléfono 2222-2222.

                                    </td>
                                </tr>

                            </table>

                        </td>
                    </tr>

                </table>

                </body>
                </html>
                """;


            contenidoHtml =
                    contenidoHtml

                            .replace(
                                    "{{PACIENTE}}",
                                    nombrePacienteSeguro
                            )

                            .replace(
                                    "{{FECHA}}",
                                    fecha
                            )

                            .replace(
                                    "{{HORA}}",
                                    hora
                            )

                            .replace(
                                    "{{TIPO}}",
                                    tipoSeguro
                            )

                            .replace(
                                    "{{MEDICO}}",
                                    medicoSeguro
                            )

                            .replace(
                                    "{{SUCURSAL}}",
                                    sucursalSeguro
                            );


            helper.setText(
                    textoPlano,
                    contenidoHtml
            );

            javaMailSender.send(
                    mensaje
            );


        } catch (MessagingException ex) {

            throw new MailSendException(
                    "No fue posible construir el correo "
                            + "recordatorio de seguimiento.",
                    ex
            );
        }
    }


// =====================================================
// CU-12
// VALIDACIONES DE CORREO DE SEGUIMIENTO
// =====================================================

    private void validarDatosCitaSeguimiento(
            Cita cita
    ) {

        if (cita == null) {

            throw new IllegalArgumentException(
                    "La cita de seguimiento es obligatoria."
            );
        }


        // =================================================
        // DEBE SER REALMENTE UNA CITA DE SEGUIMIENTO
        // =================================================

        if (!cita.esSeguimiento()) {

            throw new IllegalArgumentException(
                    "La cita indicada no corresponde "
                            + "a una cita de seguimiento."
            );
        }


        if (cita.getTipoSeguimiento() == null) {

            throw new IllegalArgumentException(
                    "La cita no posee un tipo de seguimiento."
            );
        }


        if (cita.getConsultaOrigen() == null
                ||
                cita.getConsultaOrigen()
                        .getIdConsultaMedica() == null) {

            throw new IllegalArgumentException(
                    "La cita no posee una consulta médica de origen válida."
            );
        }


        // =================================================
        // PACIENTE
        // =================================================

        if (cita.getPaciente() == null
                ||
                cita.getPaciente()
                        .getNombreCompleto() == null
                ||
                cita.getPaciente()
                        .getNombreCompleto()
                        .isBlank()
                ||
                cita.getPaciente()
                        .getCorreoElectronico() == null
                ||
                cita.getPaciente()
                        .getCorreoElectronico()
                        .isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee un paciente "
                            + "con correo electrónico válido."
            );
        }


        // =================================================
        // MÉDICO
        // =================================================

        if (cita.getMedico() == null
                ||
                cita.getMedico()
                        .getNombreCompleto() == null
                ||
                cita.getMedico()
                        .getNombreCompleto()
                        .isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee un médico válido."
            );
        }


        // =================================================
        // SUCURSAL
        // =================================================

        if (cita.getSucursal() == null
                ||
                cita.getSucursal()
                        .getNombreSucursal() == null
                ||
                cita.getSucursal()
                        .getNombreSucursal()
                        .isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee una sucursal válida."
            );
        }


        // =================================================
        // FECHA Y HORA
        // =================================================

        if (cita.getDisponibilidad() == null
                ||
                cita.getDisponibilidad()
                        .getFecha() == null
                ||
                cita.getDisponibilidad()
                        .getHoraInicio() == null) {

            throw new IllegalArgumentException(
                    "La cita no posee una fecha "
                            + "y hora válidas."
            );
        }


        // =================================================
        // OBSERVACIONES
        // =================================================

        if (cita.getMotivoConsulta() == null
                ||
                cita.getMotivoConsulta()
                        .isBlank()) {

            throw new IllegalArgumentException(
                    "La cita no posee observaciones "
                            + "de seguimiento."
            );
        }
    }


// =====================================================
// CU-12
// NOMBRE VISIBLE DEL TIPO DE SEGUIMIENTO
// =====================================================

    private String obtenerNombreTipoSeguimiento(
            Cita cita
    ) {

        if (cita == null
                ||
                cita.getTipoSeguimiento() == null) {

            throw new IllegalArgumentException(
                    "El tipo de seguimiento es obligatorio."
            );
        }

        return switch (
                cita.getTipoSeguimiento()
                ) {

            case MONITOREO_TRATAMIENTO ->
                    "Monitoreo de Tratamiento";

            case REVISION_RESULTADOS_LABORATORIO ->
                    "Revisión de Resultados de Laboratorio";
        };
    }
}
