
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.TareaMedica;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.repository.TareaMedicaRepository;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * =========================================================
 * CU-16 - SERVICE IMPL: TareaMedica
 * =========================================================
 *
 * Implementa las operaciones del panel lateral TaskPanel.
 *
 * Seguridad:
 * - Médico activo.
 * - Rol Médico activo.
 * - Sucursal correspondiente.
 * - Acceso únicamente a tareas propias.
 *
 * Las operaciones de escritura son transaccionales.
 *
 * =========================================================
 */
@Service
public class TareaMedicaServiceImpl
        implements TareaMedicaService {

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final TareaMedicaRepository tareaRepository;

    private final EntityManager entityManager;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public TareaMedicaServiceImpl(
            TareaMedicaRepository tareaRepository,
            EntityManager entityManager
    ) {
        this.tareaRepository = tareaRepository;
        this.entityManager = entityManager;
    }

    // =====================================================
    // LISTAR TAREAS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<TareaMedica> listarTareas(
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal);

        return tareaRepository
                .findByMedicoIdUsuarioAndSucursalIdSucursalOrderByFechaLimiteAsc(
                        idMedico,
                        idSucursal
                );
    }

    // =====================================================
    // CONSULTAR POR FECHA
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<TareaMedica> listarTareasPorFecha(
            Long idMedico,
            Long idSucursal,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin
    ) {

        validarMedico(idMedico, idSucursal);

        if (fechaInicio == null
                || fechaFin == null
                || !fechaFin.isAfter(fechaInicio)) {

            throw new IllegalArgumentException(
                    "Debe indicar un rango de fechas válido."
            );
        }

        return tareaRepository.buscarTareasPorFecha(
                idMedico,
                idSucursal,
                fechaInicio,
                fechaFin
        );
    }

    // =====================================================
    // FILTRAR POR ESTADO
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<TareaMedica> filtrarPorEstado(
            Long idMedico,
            Long idSucursal,
            Boolean completada
    ) {

        validarMedico(idMedico, idSucursal);

        if (completada == null) {
            return tareaRepository
                    .findByMedicoIdUsuarioAndSucursalIdSucursalOrderByFechaLimiteAsc(
                            idMedico,
                            idSucursal
                    );
        }

        return tareaRepository
                .findByMedicoIdUsuarioAndSucursalIdSucursalAndCompletadaOrderByFechaLimiteAsc(
                        idMedico,
                        idSucursal,
                        completada
                );
    }

    // =====================================================
    // BUSCAR TAREA PROPIA
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public TareaMedica buscarTarea(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal);

        return obtenerTareaPropia(
                idTarea,
                idMedico,
                idSucursal
        );
    }

    // =====================================================
    // CREAR TAREA
    // =====================================================

    @Override
    @Transactional
    public TareaMedica crearTarea(
            Long idMedico,
            Long idSucursal,
            TareaMedica tarea
    ) {

        Usuario medico = validarMedico(
                idMedico,
                idSucursal
        );

        validarDatosTarea(tarea);

        // La identidad y sucursal se obtienen
        // del usuario autenticado, no del formulario.

        tarea.setIdTarea(null);
        tarea.setMedico(medico);
        tarea.setSucursal(medico.getSucursal());
        tarea.setCompletada(false);

        return tareaRepository.saveAndFlush(tarea);
    }

    // =====================================================
    // COMPLETAR TAREA
    // =====================================================

    @Override
    @Transactional
    public TareaMedica completarTarea(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal);

        TareaMedica tarea = obtenerTareaPropia(
                idTarea,
                idMedico,
                idSucursal
        );

        tarea.completar();

        return tareaRepository.saveAndFlush(tarea);
    }

    // =====================================================
    // MARCAR PENDIENTE
    // =====================================================

    @Override
    @Transactional
    public TareaMedica marcarPendiente(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal);

        TareaMedica tarea = obtenerTareaPropia(
                idTarea,
                idMedico,
                idSucursal
        );

        tarea.marcarPendiente();

        return tareaRepository.saveAndFlush(tarea);
    }

    // =====================================================
    // ELIMINAR TAREA
    // =====================================================

    @Override
    @Transactional
    public void eliminarTarea(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    ) {

        validarMedico(idMedico, idSucursal);

        TareaMedica tarea = obtenerTareaPropia(
                idTarea,
                idMedico,
                idSucursal
        );

        tareaRepository.delete(tarea);
        tareaRepository.flush();
    }

    // =====================================================
    // CONTAR TAREAS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public long contarTareas(
            Long idMedico,
            Long idSucursal,
            Boolean completada
    ) {

        validarMedico(idMedico, idSucursal);

        if (completada == null) {
            return tareaRepository
                    .findByMedicoIdUsuarioAndSucursalIdSucursalOrderByFechaLimiteAsc(
                            idMedico,
                            idSucursal
                    )
                    .size();
        }

        return tareaRepository
                .countByMedicoIdUsuarioAndSucursalIdSucursalAndCompletada(
                        idMedico,
                        idSucursal,
                        completada
                );
    }

    // =====================================================
    // VALIDAR MÉDICO Y SUCURSAL
    // =====================================================

    private Usuario validarMedico(
            Long idMedico,
            Long idSucursal
    ) {

        if (idMedico == null || idMedico <= 0
                || idSucursal == null || idSucursal <= 0) {

            throw new IllegalArgumentException(
                    "El médico y la sucursal son obligatorios."
            );
        }

        Usuario medico = entityManager.find(
                Usuario.class,
                idMedico
        );

        if (medico == null) {
            throw new IllegalArgumentException(
                    "El médico indicado no existe."
            );
        }

        if (!Boolean.TRUE.equals(medico.getEstado())) {
            throw new IllegalStateException(
                    "El médico se encuentra inactivo."
            );
        }

        if (medico.getRol() == null
                || !Boolean.TRUE.equals(
                medico.getRol().getActivo()
        )
                || medico.getRol().getNombreRol() == null
                || !"Médico".equalsIgnoreCase(
                medico.getRol().getNombreRol().trim()
        )) {

            throw new IllegalStateException(
                    "El usuario no tiene un rol Médico activo."
            );
        }

        if (medico.getSucursal() == null
                || !idSucursal.equals(
                medico.getSucursal().getIdSucursal()
        )) {

            throw new IllegalStateException(
                    "El médico no pertenece a la sucursal indicada."
            );
        }

        return medico;
    }

    // =====================================================
    // BUSCAR TAREA VERIFICANDO PROPIEDAD
    // =====================================================

    private TareaMedica obtenerTareaPropia(
            Long idTarea,
            Long idMedico,
            Long idSucursal
    ) {

        if (idTarea == null || idTarea <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una tarea válida."
            );
        }

        return tareaRepository
                .findByIdTareaAndMedicoIdUsuarioAndSucursalIdSucursal(
                        idTarea,
                        idMedico,
                        idSucursal
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "La tarea no existe o no pertenece al médico."
                        )
                );
    }

    // =====================================================
    // VALIDAR DATOS DE LA TAREA
    // =====================================================

    private void validarDatosTarea(TareaMedica tarea) {

        if (tarea == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos de la tarea."
            );
        }

        if (tarea.getTitulo() == null
                || tarea.getTitulo().isBlank()) {

            throw new IllegalArgumentException(
                    "El título de la tarea es obligatorio."
            );
        }

        String titulo = tarea.getTitulo().trim();

        if (titulo.length() < 5 || titulo.length() > 200) {
            throw new IllegalArgumentException(
                    "El título debe contener entre 5 y 200 caracteres."
            );
        }

        if (tarea.getDescripcion() != null
                && tarea.getDescripcion().length() > 1000) {

            throw new IllegalArgumentException(
                    "La descripción no puede superar los 1000 caracteres."
            );
        }

        if (tarea.getPrioridad() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una prioridad."
            );
        }

        if (tarea.getFechaLimite() == null) {
            throw new IllegalArgumentException(
                    "La fecha límite es obligatoria."
            );
        }

        tarea.setTitulo(titulo);

        if (tarea.getDescripcion() != null) {
            tarea.setDescripcion(
                    tarea.getDescripcion().trim()
            );
        }
    }
}
