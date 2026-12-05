package com.hospital.sistemahospitalario.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * =========================================================
 * ENTIDAD: Cita
 * =========================================================
 *
 * Representa una cita médica agendada por un paciente.
 *
 * Utilizada en:
 *
 * - CU-03: Agendar Citas.
 * - CU-04: Pago en Línea.
 * - CU-05: Recepción y Verificación de Cita.
 * - CU-06: Cobro de Consulta en Caja.
 * - CU-07: Toma de Signos Vitales.
 * - CU-08: Consulta Médica.
 *
 * =========================================================
 */
@Entity
@Table(
        name = "citas",
        indexes = {

                @Index(
                        name = "idx_cita_paciente",
                        columnList = "id_paciente"
                ),

                @Index(
                        name = "idx_cita_medico",
                        columnList = "id_medico"
                ),

                @Index(
                        name = "idx_cita_disponibilidad",
                        columnList = "id_disponibilidad"
                ),

                @Index(
                        name = "idx_cita_estado",
                        columnList = "estado"
                ),

                @Index(
                        name = "idx_cita_limite_pago",
                        columnList = "fecha_limite_pago"
                ),

                @Index(
                        name = "idx_cita_prioridad",
                        columnList = "prioridad"
                ),

                @Index(
                        name = "idx_cita_consulta_origen",
                        columnList = "id_consulta_origen"
                )
        }
)
public class Cita {

    // =====================================================
    // ESTADOS
    // =====================================================

    public enum EstadoCita {

        /**
         * La cita fue creada pero todavía no se pagó.
         */
        PENDIENTE_PAGO,

        /**
         * El pago fue realizado correctamente.
         */
        PAGADA,

        /**
         * El paciente llegó físicamente a recepción.
         */
        PACIENTE_PRESENTE,

        /**
         * El paciente se encuentra en toma de signos vitales.
         *
         * CU-07
         */
        SIGNOS_VITALES,

        /**
         * Los signos vitales fueron registrados
         * y el paciente espera ser atendido por el médico.
         *
         * CU-07 / CU-08
         */
        ESPERA_CONSULTA,

        /**
         * El médico inició formalmente la consulta médica.
         *
         * CU-08
         */
        CONSULTA_MEDICA,

        /**
         * La evaluación médica terminó, pero todavía pueden
         * generarse recetas, órdenes de laboratorio o
         * citas de seguimiento antes del cierre definitivo.
         *
         * CU-08
         */
        EVALUADA_PENDIENTE_CIERRE,

        /**
         * Todo el proceso de atención médica fue finalizado.
         *
         * CU-08
         */
        ATENCION_FINALIZADA,

        /**
         * El paciente no se presentó al llamado del médico.
         *
         * CU-08 - FA06
         */
        NO_ASISTIO,

        /**
         * La cita fue cancelada.
         */
        CANCELADA,

        /**
         * El tiempo para realizar el pago venció.
         */
        EXPIRADA,

        /**
         * Estado anterior utilizado por funcionalidades
         * existentes.
         *
         * Se conserva temporalmente por compatibilidad.
         */
        ATENDIDA
    }

    // =====================================================
    // PRIORIDAD
    // =====================================================

    public enum PrioridadCita {

        NORMAL,

        EMERGENCIA
    }

    // =====================================================
    // CU-12
    // TIPO DE SEGUIMIENTO
    // =====================================================

    public enum TipoSeguimiento {

        MONITOREO_TRATAMIENTO,

        REVISION_RESULTADOS_LABORATORIO
    }

    // =====================================================
    // ID
    // =====================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cita")
    private Long idCita;

    // =====================================================
    // PACIENTE
    // =====================================================

    @NotNull(
            message = "El paciente es obligatorio."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_paciente",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_cita_paciente"
            )
    )
    private Usuario paciente;

    // =====================================================
    // MÉDICO
    // =====================================================

    @NotNull(
            message = "El médico es obligatorio."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_medico",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_cita_medico"
            )
    )
    private Usuario medico;

    // =====================================================
    // SUCURSAL
    // =====================================================

    @NotNull(
            message = "La sucursal es obligatoria."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_sucursal",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_cita_sucursal"
            )
    )
    private Sucursal sucursal;

    // =====================================================
    // ESPECIALIDAD
    // =====================================================

    @NotNull(
            message = "La especialidad es obligatoria."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_especialidad",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_cita_especialidad"
            )
    )
    private Especialidad especialidad;

    // =====================================================
    // DISPONIBILIDAD
    // =====================================================

    @NotNull(
            message = "El horario médico es obligatorio."
    )
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_disponibilidad",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_cita_disponibilidad"
            )
    )
    private DisponibilidadMedico disponibilidad;

    // =====================================================
    // MOTIVO DE CONSULTA
    // CU-03
    // =====================================================

    @NotBlank(
            message = "El motivo de la consulta es obligatorio."
    )
    @Size(
            min = 10,
            max = 2000,
            message =
                    "El motivo de la consulta debe contener entre 10 y 2000 caracteres."
    )
    @Column(
            name = "motivo_consulta",
            nullable = false,
            length = 2000
    )
    private String motivoConsulta;

    // =====================================================
    // MONTO DE CONSULTA
    // =====================================================

    @DecimalMin(
            value = "0.01",
            message =
                    "El monto de la consulta debe ser mayor a cero."
    )
    @Digits(
            integer = 8,
            fraction = 2,
            message =
                    "El monto de la consulta debe tener máximo 8 enteros y 2 decimales."
    )
    @Column(
            name = "monto_consulta",
            precision = 10,
            scale = 2
    )
    private BigDecimal montoConsulta;

    // =====================================================
    // ESTADO
    // =====================================================

    @NotNull(
            message = "El estado de la cita es obligatorio."
    )
    @Enumerated(EnumType.STRING)
    @Column(
            name = "estado",
            nullable = false,
            length = 30
    )
    private EstadoCita estado =
            EstadoCita.PENDIENTE_PAGO;

    // =====================================================
    // PRIORIDAD
    // =====================================================

    @NotNull(
            message = "La prioridad de la cita es obligatoria."
    )
    @Enumerated(EnumType.STRING)
    @Column(
            name = "prioridad",
            nullable = false,
            length = 20
    )
    private PrioridadCita prioridad =
            PrioridadCita.NORMAL;

    // =====================================================
    // CU-12
    // TIPO DE SEGUIMIENTO
    // =====================================================
    //
    // NULL  = cita normal.
    // VALOR = cita creada como seguimiento.
    // =====================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "tipo_seguimiento",
            length = 50
    )
    private TipoSeguimiento tipoSeguimiento;

    // =====================================================
    // CU-12
    // CONSULTA MÉDICA DE ORIGEN
    // =====================================================
    //
    // Relaciona una cita de seguimiento con la consulta
    // médica que la originó.
    //
    // Las citas normales mantienen este valor en NULL.
    // =====================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "id_consulta_origen",
            foreignKey = @ForeignKey(
                    name = "fk_cita_consulta_origen"
            )
    )
    private ConsultaMedica consultaOrigen;

    // =====================================================
    // FECHA DE CREACIÓN
    // =====================================================

    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaCreacion;

    // =====================================================
    // FECHA LÍMITE DE PAGO
    // =====================================================

    @Column(
            name = "fecha_limite_pago",
            nullable = false
    )
    private LocalDateTime fechaLimitePago;

    // =====================================================
    // FECHA DE PAGO
    // =====================================================

    @Column(
            name = "fecha_pago"
    )
    private LocalDateTime fechaPago;

    // =====================================================
    // FECHA/HORA DE LLEGADA
    // CU-05
    // =====================================================

    @Column(
            name = "fecha_hora_llegada"
    )
    private LocalDateTime fechaHoraLlegada;

    // =====================================================
    // NOTA DE REASIGNACIÓN
    // CU-05
    // =====================================================

    @Size(
            max = 500,
            message =
                    "La nota de reasignación no puede superar los 500 caracteres."
    )
    @Column(
            name = "nota_reasignacion",
            length = 500
    )
    private String notaReasignacion;

    // =====================================================
    // CONTROL DE CONCURRENCIA
    // =====================================================

    @Version
    @Column(
            name = "version",
            nullable = false
    )
    private Long version;

    // =====================================================
    // CONSTRUCTOR VACÍO
    // =====================================================

    public Cita() {
    }

    // =====================================================
    // CONSTRUCTOR PRINCIPAL
    // =====================================================

    public Cita(
            Usuario paciente,
            Usuario medico,
            Sucursal sucursal,
            Especialidad especialidad,
            DisponibilidadMedico disponibilidad,
            String motivoConsulta
    ) {

        this.paciente =
                paciente;

        this.medico =
                medico;

        this.sucursal =
                sucursal;

        this.especialidad =
                especialidad;

        this.disponibilidad =
                disponibilidad;

        this.motivoConsulta =
                motivoConsulta;

        this.estado =
                EstadoCita.PENDIENTE_PAGO;

        this.prioridad =
                PrioridadCita.NORMAL;
    }

    // =====================================================
    // PRE PERSIST
    // =====================================================

    @PrePersist
    private void prepararNuevaCita() {

        LocalDateTime momentoActual =
                LocalDateTime.now();

        if (fechaCreacion == null) {

            fechaCreacion =
                    momentoActual;
        }

        if (estado == null) {

            estado =
                    EstadoCita.PENDIENTE_PAGO;
        }

        if (prioridad == null) {

            prioridad =
                    PrioridadCita.NORMAL;
        }

        if (fechaLimitePago == null) {

            fechaLimitePago =
                    momentoActual.plusMinutes(5);
        }
    }

    // =====================================================
    // CU-04
    // CONFIRMAR PAGO
    // =====================================================

    public void confirmarPago() {

        if (!EstadoCita.PENDIENTE_PAGO.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "La cita no se encuentra pendiente de pago."
            );
        }

        LocalDateTime momentoActual =
                LocalDateTime.now();

        if (pagoExpirado(
                momentoActual
        )) {

            throw new IllegalStateException(
                    "El tiempo disponible para pagar la cita ha expirado."
            );
        }

        this.estado =
                EstadoCita.PAGADA;

        this.fechaPago =
                momentoActual;
    }

    // =====================================================
    // CU-05
    // REGISTRAR LLEGADA
    // =====================================================

    public void registrarLlegada() {

        registrarLlegada(
                LocalDateTime.now()
        );
    }

    public void registrarLlegada(
            LocalDateTime momentoLlegada
    ) {

        if (momentoLlegada == null) {

            throw new IllegalArgumentException(
                    "La fecha y hora de llegada son obligatorias."
            );
        }

        if (EstadoCita.PACIENTE_PRESENTE.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "La llegada del paciente ya fue registrada."
            );
        }

        if (EstadoCita.PENDIENTE_PAGO.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "La cita se encuentra pendiente de pago."
            );
        }

        if (EstadoCita.CANCELADA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "La cita fue cancelada."
            );
        }

        if (EstadoCita.EXPIRADA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "La cita se encuentra expirada."
            );
        }

        if (EstadoCita.ATENDIDA.equals(
                estado
        )
                || EstadoCita.ATENCION_FINALIZADA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "La cita ya fue atendida."
            );
        }

        if (EstadoCita.NO_ASISTIO.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "La cita fue marcada como no asistió."
            );
        }

        if (!EstadoCita.PAGADA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Operación no permitida para el estado actual de la cita."
            );
        }

        this.fechaHoraLlegada =
                momentoLlegada;

        this.estado =
                EstadoCita.PACIENTE_PRESENTE;
    }

    // =====================================================
    // CU-07
    // INICIAR TOMA DE SIGNOS VITALES
    // =====================================================

    public void iniciarTomaSignosVitales() {

        if (!EstadoCita.PACIENTE_PRESENTE.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Solo se puede iniciar la toma de signos vitales "
                            + "cuando el paciente se encuentra presente."
            );
        }

        this.estado =
                EstadoCita.SIGNOS_VITALES;
    }

    // =====================================================
    // CU-07
    // FINALIZAR TOMA DE SIGNOS VITALES
    // =====================================================

    public void finalizarTomaSignosVitales() {

        if (!EstadoCita.SIGNOS_VITALES.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Solo se puede finalizar la toma de signos "
                            + "cuando la cita se encuentra "
                            + "en toma de signos vitales."
            );
        }

        this.estado =
                EstadoCita.ESPERA_CONSULTA;
    }

    // =====================================================
    // CU-08
    // INICIAR CONSULTA MÉDICA
    // =====================================================

    public void iniciarConsultaMedica() {

        if (!EstadoCita.ESPERA_CONSULTA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Solo se puede iniciar la consulta médica "
                            + "cuando la cita se encuentra "
                            + "en espera de consulta."
            );
        }

        this.estado =
                EstadoCita.CONSULTA_MEDICA;
    }

    // =====================================================
    // CU-08
    // FINALIZAR EVALUACIÓN MÉDICA
    // =====================================================

    public void marcarEvaluadaPendienteCierre() {

        if (!EstadoCita.CONSULTA_MEDICA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Solo se puede finalizar la consulta médica "
                            + "cuando la cita se encuentra "
                            + "en consulta médica."
            );
        }

        this.estado =
                EstadoCita.EVALUADA_PENDIENTE_CIERRE;
    }

    // =====================================================
    // CU-08
    // FINALIZAR ATENCIÓN
    // =====================================================

    public void finalizarAtencion() {

        if (!EstadoCita.EVALUADA_PENDIENTE_CIERRE.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Solo se puede finalizar la atención "
                            + "cuando la consulta se encuentra "
                            + "evaluada y pendiente de cierre."
            );
        }

        this.estado =
                EstadoCita.ATENCION_FINALIZADA;
    }

    // =====================================================
    // CU-08 - FA06
    // PACIENTE NO ASISTIÓ
    // =====================================================

    public void marcarNoAsistio() {

        if (!EstadoCita.ESPERA_CONSULTA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Solo se puede marcar como no asistió "
                            + "una cita que se encuentra "
                            + "en espera de consulta."
            );
        }

        this.estado =
                EstadoCita.NO_ASISTIO;
    }

    // =====================================================
    // CU-05
    // REASIGNAR MÉDICO
    // =====================================================

    public void reasignarMedico(
            Usuario nuevoMedico,
            DisponibilidadMedico nuevaDisponibilidad
    ) {

        reasignarMedico(
                nuevoMedico,
                nuevaDisponibilidad,
                null
        );
    }

    public void reasignarMedico(
            Usuario nuevoMedico,
            DisponibilidadMedico nuevaDisponibilidad,
            String notaReasignacion
    ) {

        boolean estadoPermitido =
                EstadoCita.PAGADA.equals(
                        estado
                )
                        ||
                        EstadoCita.PACIENTE_PRESENTE.equals(
                                estado
                        )
                        ||
                        EstadoCita.ESPERA_CONSULTA.equals(
                                estado
                        );

        if (!estadoPermitido) {

            throw new IllegalStateException(
                    "La cita no se encuentra en un estado "
                            + "válido para reasignar médico."
            );
        }

        if (nuevoMedico == null
                || nuevoMedico.getIdUsuario() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un médico válido."
            );
        }

        if (nuevaDisponibilidad == null
                || nuevaDisponibilidad
                .getIdDisponibilidad() == null) {

            throw new IllegalArgumentException(
                    "La disponibilidad del nuevo médico "
                            + "es obligatoria."
            );
        }

        if (medico != null
                && medico.getIdUsuario() != null
                && medico.getIdUsuario().equals(
                nuevoMedico.getIdUsuario()
        )) {

            throw new IllegalStateException(
                    "El nuevo médico debe ser diferente "
                            + "al médico actualmente asignado."
            );
        }

        String notaLimpia =
                limpiarNotaReasignacion(
                        notaReasignacion
                );

        this.medico =
                nuevoMedico;

        this.disponibilidad =
                nuevaDisponibilidad;

        this.notaReasignacion =
                notaLimpia;
    }

    // =====================================================
    // NORMALIZAR NOTA DE REASIGNACIÓN
    // =====================================================

    private String limpiarNotaReasignacion(
            String notaReasignacion
    ) {

        if (notaReasignacion == null
                || notaReasignacion.isBlank()) {

            return null;
        }

        String notaLimpia =
                notaReasignacion.trim();

        if (notaLimpia.length() > 500) {

            throw new IllegalArgumentException(
                    "La nota de reasignación no puede "
                            + "superar los 500 caracteres."
            );
        }

        return notaLimpia;
    }

    // =====================================================
    // MARCAR EXPIRADA
    // =====================================================

    public void marcarExpirada() {

        if (!EstadoCita.PENDIENTE_PAGO.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Solo una cita pendiente de pago "
                            + "puede marcarse como expirada."
            );
        }

        this.estado =
                EstadoCita.EXPIRADA;

        this.fechaPago =
                null;
    }

    // =====================================================
    // CANCELAR CITA
    // =====================================================

    public void cancelar() {

        if (EstadoCita.ATENDIDA.equals(
                estado
        )
                || EstadoCita.ATENCION_FINALIZADA.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Una cita con atención finalizada "
                            + "no puede cancelarse."
            );
        }

        if (EstadoCita.NO_ASISTIO.equals(
                estado
        )) {

            throw new IllegalStateException(
                    "Una cita marcada como no asistió "
                            + "ya se encuentra cerrada."
            );
        }

        this.estado =
                EstadoCita.CANCELADA;
    }

    // =====================================================
    // ESTADO LEGACY
    // MARCAR ATENDIDA
    // =====================================================

    /**
     * Se conserva temporalmente para no romper
     * funcionalidades existentes.
     *
     * CU-08 debe utilizar:
     *
     * marcarEvaluadaPendienteCierre()
     * finalizarAtencion()
     */
    @Deprecated
    public void marcarAtendida() {

        boolean estadoPermitido =
                EstadoCita.PAGADA.equals(
                        estado
                )
                        ||
                        EstadoCita.PACIENTE_PRESENTE.equals(
                                estado
                        );

        if (!estadoPermitido) {

            throw new IllegalStateException(
                    "Solo una cita pagada o con paciente presente "
                            + "puede marcarse como atendida."
            );
        }

        this.estado =
                EstadoCita.ATENDIDA;
    }

    // =====================================================
    // CONSULTAS DE ESTADO
    // =====================================================

    public boolean estaPendientePago() {

        return EstadoCita.PENDIENTE_PAGO.equals(
                estado
        );
    }

    public boolean estaPagada() {

        return EstadoCita.PAGADA.equals(
                estado
        );
    }

    public boolean estaPacientePresente() {

        return EstadoCita.PACIENTE_PRESENTE.equals(
                estado
        );
    }

    public boolean estaEnSignosVitales() {

        return EstadoCita.SIGNOS_VITALES.equals(
                estado
        );
    }

    public boolean estaEnEsperaConsulta() {

        return EstadoCita.ESPERA_CONSULTA.equals(
                estado
        );
    }

    public boolean estaEnConsultaMedica() {

        return EstadoCita.CONSULTA_MEDICA.equals(
                estado
        );
    }

    public boolean estaEvaluadaPendienteCierre() {

        return EstadoCita.EVALUADA_PENDIENTE_CIERRE.equals(
                estado
        );
    }

    public boolean estaAtencionFinalizada() {

        return EstadoCita.ATENCION_FINALIZADA.equals(
                estado
        );
    }

    public boolean estaNoAsistio() {

        return EstadoCita.NO_ASISTIO.equals(
                estado
        );
    }

    public boolean estaCancelada() {

        return EstadoCita.CANCELADA.equals(
                estado
        );
    }

    public boolean estaExpirada() {

        return EstadoCita.EXPIRADA.equals(
                estado
        );
    }

    public boolean estaAtendida() {

        return EstadoCita.ATENDIDA.equals(
                estado
        );
    }

    // =====================================================
    // PRIORIDAD
    // =====================================================

    public boolean esEmergencia() {

        return PrioridadCita.EMERGENCIA.equals(
                prioridad
        );
    }

    // =====================================================
    // MONTO
    // =====================================================

    public boolean tieneMontoConsultaValido() {

        return montoConsulta != null
                &&
                montoConsulta.compareTo(
                        BigDecimal.ZERO
                ) > 0;
    }

    // =====================================================
    // VALIDAR EXPIRACIÓN
    // =====================================================

    public boolean pagoExpirado(
            LocalDateTime momentoActual
    ) {

        return EstadoCita.PENDIENTE_PAGO.equals(
                estado
        )
                &&
                fechaLimitePago != null
                &&
                momentoActual != null
                &&
                !fechaLimitePago.isAfter(
                        momentoActual
                );
    }

    // =====================================================
    // GETTERS Y SETTERS
    // =====================================================

    public Long getIdCita() {
        return idCita;
    }

    public void setIdCita(
            Long idCita
    ) {

        this.idCita =
                idCita;
    }

    public Usuario getPaciente() {
        return paciente;
    }

    public void setPaciente(
            Usuario paciente
    ) {

        this.paciente =
                paciente;
    }

    public Usuario getMedico() {
        return medico;
    }

    public void setMedico(
            Usuario medico
    ) {

        this.medico =
                medico;
    }

    public Sucursal getSucursal() {
        return sucursal;
    }

    public void setSucursal(
            Sucursal sucursal
    ) {

        this.sucursal =
                sucursal;
    }

    public Especialidad getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(
            Especialidad especialidad
    ) {

        this.especialidad =
                especialidad;
    }

    public DisponibilidadMedico getDisponibilidad() {
        return disponibilidad;
    }

    public void setDisponibilidad(
            DisponibilidadMedico disponibilidad
    ) {

        this.disponibilidad =
                disponibilidad;
    }
    // =====================================================
// FECHA Y HORA PROGRAMADA DE LA CITA
//
// La cita obtiene su fecha y hora desde
// DisponibilidadMedico.
// =====================================================

    public LocalDateTime getFechaHoraInicio() {

        if (disponibilidad == null
                || disponibilidad.getFecha() == null
                || disponibilidad.getHoraInicio() == null) {

            return null;
        }

        return LocalDateTime.of(
                disponibilidad.getFecha(),
                disponibilidad.getHoraInicio()
        );
    }

    public String getMotivoConsulta() {
        return motivoConsulta;
    }

    public void setMotivoConsulta(
            String motivoConsulta
    ) {

        this.motivoConsulta =
                motivoConsulta;
    }

    public BigDecimal getMontoConsulta() {
        return montoConsulta;
    }

    public void setMontoConsulta(
            BigDecimal montoConsulta
    ) {

        this.montoConsulta =
                montoConsulta;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public void setEstado(
            EstadoCita estado
    ) {

        this.estado =
                estado;
    }

    public PrioridadCita getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(
            PrioridadCita prioridad
    ) {

        this.prioridad =
                prioridad;
    }

    public TipoSeguimiento getTipoSeguimiento() {
        return tipoSeguimiento;
    }

    public void setTipoSeguimiento(
            TipoSeguimiento tipoSeguimiento
    ) {

        this.tipoSeguimiento =
                tipoSeguimiento;
    }

    public ConsultaMedica getConsultaOrigen() {
        return consultaOrigen;
    }

    public void setConsultaOrigen(
            ConsultaMedica consultaOrigen
    ) {

        this.consultaOrigen =
                consultaOrigen;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(
            LocalDateTime fechaCreacion
    ) {

        this.fechaCreacion =
                fechaCreacion;
    }

    public LocalDateTime getFechaLimitePago() {
        return fechaLimitePago;
    }

    public void setFechaLimitePago(
            LocalDateTime fechaLimitePago
    ) {

        this.fechaLimitePago =
                fechaLimitePago;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(
            LocalDateTime fechaPago
    ) {

        this.fechaPago =
                fechaPago;
    }

    public LocalDateTime getFechaHoraLlegada() {
        return fechaHoraLlegada;
    }

    public void setFechaHoraLlegada(
            LocalDateTime fechaHoraLlegada
    ) {

        this.fechaHoraLlegada =
                fechaHoraLlegada;
    }

    public String getNotaReasignacion() {
        return notaReasignacion;
    }

    public void setNotaReasignacion(
            String notaReasignacion
    ) {

        this.notaReasignacion =
                limpiarNotaReasignacion(
                        notaReasignacion
                );
    }

    public Long getVersion() {
        return version;
    }

    // =====================================================
    // CU-12
    // IDENTIFICAR CITA DE SEGUIMIENTO
    // =====================================================

    public boolean esSeguimiento() {

        return tipoSeguimiento != null
                && consultaOrigen != null;
    }

    // =====================================================
    // TO STRING
    // =====================================================

    @Override
    public String toString() {

        return "Cita "
                + idCita
                + " - "
                + estado;
    }
}
