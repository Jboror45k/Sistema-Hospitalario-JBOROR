package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.NotificacionLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.ResultadoLaboratorio;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.NotificacionLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.ResultadoLaboratorioNotificacionRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class NotificacionLaboratorioService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    NotificacionLaboratorioService.class
            );

    private static final String ROL_MEDICO =
            "Médico";


    private final NotificacionLaboratorioRepository
            notificacionLaboratorioRepository;

    private final ResultadoLaboratorioNotificacionRepository
            resultadoLaboratorioNotificacionRepository;

    private final UsuarioRepository
            usuarioRepository;


    public NotificacionLaboratorioService(
            NotificacionLaboratorioRepository notificacionLaboratorioRepository,
            ResultadoLaboratorioNotificacionRepository resultadoLaboratorioNotificacionRepository,
            UsuarioRepository usuarioRepository
    ) {

        this.notificacionLaboratorioRepository =
                notificacionLaboratorioRepository;

        this.resultadoLaboratorioNotificacionRepository =
                resultadoLaboratorioNotificacionRepository;

        this.usuarioRepository =
                usuarioRepository;
    }


    // =====================================================
    // GENERAR NOTIFICACIONES AUTOMÁTICAMENTE
    //
    // Se ejecuta cada 30 segundos.
    // =====================================================

    @Scheduled(
            initialDelay = 5000,
            fixedDelay = 30000
    )
    public void generarNotificacionesPendientes() {

        List<ResultadoLaboratorio> resultados =
                resultadoLaboratorioNotificacionRepository
                        .listarPublicadosSinNotificacion();

        for (ResultadoLaboratorio resultado : resultados) {

            try {

                crearSiCorresponde(
                        resultado
                );

            } catch (DataIntegrityViolationException ex) {

                /*
                 * Protección contra duplicados.
                 */
                LOGGER.debug(
                        "La notificación ya fue registrada."
                );

            } catch (RuntimeException ex) {

                /*
                 * Si una notificación falla,
                 * las demás continúan procesándose.
                 */
                LOGGER.error(
                        "No fue posible generar una notificación "
                                + "de laboratorio.",
                        ex
                );
            }
        }
    }


    // =====================================================
    // CREAR NOTIFICACIÓN
    // =====================================================

    @Transactional
    public NotificacionLaboratorio crearSiCorresponde(
            ResultadoLaboratorio resultado
    ) {

        if (resultado == null
                ||
                resultado.getIdResultadoLaboratorio() == null) {

            throw new IllegalArgumentException(
                    "El resultado de laboratorio no es válido."
            );
        }


        if (!resultado.estaPublicado()) {

            throw new IllegalStateException(
                    "Solo pueden notificarse resultados publicados."
            );
        }


        OffsetDateTime fechaPublicacion =
                resultado.getFechaHoraPublicacion();

        if (fechaPublicacion == null) {

            throw new IllegalStateException(
                    "El resultado publicado no posee fecha de publicación."
            );
        }


        // =================================================
        // EVITAR DUPLICADOS
        // =================================================

        NotificacionLaboratorio existente =
                notificacionLaboratorioRepository
                        .findByResultadoLaboratorioIdResultadoLaboratorioAndFechaHoraPublicacionResultado(
                                resultado.getIdResultadoLaboratorio(),
                                fechaPublicacion
                        )
                        .orElse(null);

        if (existente != null) {

            return existente;
        }


        // =================================================
        // ORDEN
        // =================================================

        if (resultado.getDetalleOrdenLaboratorio() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio() == null) {

            throw new IllegalStateException(
                    "El resultado no posee una orden válida."
            );
        }


        OrdenLaboratorio orden =
                resultado
                        .getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio();


        if (orden.isOrdenExterna()) {

            throw new IllegalStateException(
                    "Las órdenes externas no generan "
                            + "notificaciones de resultados internos."
            );
        }


        // =================================================
        // MÉDICO
        // =================================================

        Usuario medico =
                orden.getMedico();

        if (medico == null
                ||
                medico.getIdUsuario() == null) {

            throw new IllegalStateException(
                    "La orden no posee un médico responsable válido."
            );
        }


        // =================================================
        // DATOS DEL MENSAJE
        // =================================================

        String nombreExamen =
                resultado
                        .getDetalleOrdenLaboratorio()
                        .getNombreExamen();

        if (nombreExamen == null
                ||
                nombreExamen.isBlank()) {

            nombreExamen =
                    "examen de laboratorio";
        }


        String numeroOrden =
                orden.getNumeroOrden();

        if (numeroOrden == null
                ||
                numeroOrden.isBlank()) {

            numeroOrden =
                    "sin número";
        }


        String titulo =
                "Resultado de laboratorio disponible";


        String mensaje =
                "El resultado de "
                        + nombreExamen
                        + " de la orden "
                        + numeroOrden
                        + " ya fue publicado y está disponible "
                        + "para consulta.";


        if (resultado.estaFueraRango()) {

            mensaje +=
                    " El resultado está marcado como fuera de rango.";
        }


        // =================================================
        // CREAR
        // =================================================

        NotificacionLaboratorio notificacion =
                new NotificacionLaboratorio(
                        medico,
                        orden,
                        resultado,
                        titulo,
                        mensaje
                );


        return notificacionLaboratorioRepository
                .saveAndFlush(
                        notificacion
                );
    }


    // =====================================================
    // LISTAR NOTIFICACIONES DEL MÉDICO
    // =====================================================

    @Transactional(readOnly = true)
    public List<NotificacionLaboratorio> listarRecientes(
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(
                idMedico,
                idSucursal
        );


        return notificacionLaboratorioRepository
                .listarRecientes(
                        idMedico,
                        idSucursal,
                        PageRequest.of(
                                0,
                                30
                        )
                );
    }


    // =====================================================
    // CONTAR NO LEÍDAS
    // =====================================================

    @Transactional(readOnly = true)
    public long contarNoLeidas(
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(
                idMedico,
                idSucursal
        );


        return notificacionLaboratorioRepository
                .contarNoLeidas(
                        idMedico,
                        idSucursal
                );
    }


    // =====================================================
    // MARCAR COMO LEÍDA
    // =====================================================

    @Transactional
    public NotificacionLaboratorio marcarComoLeida(
            Long idNotificacion,
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idNotificacion,
                "notificación"
        );


        validarMedico(
                idMedico,
                idSucursal
        );


        NotificacionLaboratorio notificacion =
                notificacionLaboratorioRepository
                        .buscarSegura(
                                idNotificacion,
                                idMedico,
                                idSucursal
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "La notificación no existe "
                                                        + "o no pertenece al médico."
                                        )
                        );


        notificacion.marcarComoLeida();


        return notificacionLaboratorioRepository
                .saveAndFlush(
                        notificacion
                );
    }


    // =====================================================
    // VALIDAR MÉDICO
    // =====================================================

    private Usuario validarMedico(
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idMedico,
                "médico"
        );

        validarId(
                idSucursal,
                "sucursal"
        );


        Usuario medico =
                usuarioRepository
                        .findById(
                                idMedico
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El médico no existe."
                                        )
                        );


        if (!Boolean.TRUE.equals(
                medico.getEstado()
        )) {

            throw new IllegalStateException(
                    "El médico se encuentra inactivo."
            );
        }


        if (medico.getRol() == null
                ||
                medico.getRol()
                        .getNombreRol() == null
                ||
                !ROL_MEDICO
                        .equalsIgnoreCase(
                                medico.getRol()
                                        .getNombreRol()
                                        .trim()
                        )) {

            throw new IllegalStateException(
                    "El usuario no tiene rol de Médico."
            );
        }


        if (medico.getSucursal() == null
                ||
                medico.getSucursal()
                        .getIdSucursal() == null
                ||
                !Objects.equals(
                        medico.getSucursal()
                                .getIdSucursal(),
                        idSucursal
                )) {

            throw new IllegalStateException(
                    "El médico no pertenece a la sucursal indicada."
            );
        }


        return medico;
    }


    // =====================================================
    // VALIDAR ID
    // =====================================================

    private void validarId(
            Long id,
            String nombre
    ) {

        if (id == null
                ||
                id <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de "
                            + nombre
                            + " no es válido."
            );
        }
    }
}