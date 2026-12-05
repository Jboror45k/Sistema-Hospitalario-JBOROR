package com.hospital.sistemahospitalario.controller;

import com.hospital.sistemahospitalario.model.Despacho;
import com.hospital.sistemahospitalario.model.DetalleRecetaMedica;
import com.hospital.sistemahospitalario.model.InventarioFarmacia;
import com.hospital.sistemahospitalario.model.RecetaMedica;
import com.hospital.sistemahospitalario.service.DespachoMedicamentoService;

import jakarta.servlet.http.HttpSession;

import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * =========================================================
 * CONTROLLER: FarmaciaController
 * =========================================================
 *
 * CU-11 - Despacho de Medicamentos
 *
 * Permite:
 *
 * - Mostrar el panel de Farmacia.
 * - Buscar receta por ID.
 * - Buscar receta por número RX.
 * - Buscar receta por ID de consulta.
 * - Mostrar medicamentos prescritos.
 * - Consultar inventario de la sucursal.
 * - Confirmar el despacho.
 * - Manejar conflictos de concurrencia de inventario.
 *
 * SEGURIDAD:
 *
 * 1. /farmacia/** está protegido por FarmaciaInterceptor.
 *
 * 2. El id del farmacéutico se obtiene de la sesión.
 *
 * 3. DespachoMedicamentoService vuelve a validar:
 *
 *    - usuario;
 *    - estado;
 *    - rol Farmacéutico;
 *    - sucursal;
 *    - receta;
 *    - vigencia;
 *    - inventario;
 *    - cantidades;
 *    - precios.
 *
 * 4. Los conflictos de @Version del inventario
 *    se manejan sin mostrar un error 500 al usuario.
 *
 * =========================================================
 */
@Controller
@RequestMapping("/farmacia")
public class FarmaciaController {


    // =====================================================
    // SERVICIO
    // =====================================================

    private final DespachoMedicamentoService
            despachoMedicamentoService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public FarmaciaController(
            DespachoMedicamentoService despachoMedicamentoService
    ) {

        this.despachoMedicamentoService =
                despachoMedicamentoService;
    }


    // =====================================================
    // PANEL PRINCIPAL
    // =====================================================

    @GetMapping
    public String mostrarPanel(
            HttpSession session,
            Model model
    ) {

        Long idFarmaceutico =
                obtenerIdUsuarioSesion(
                        session
                );


        cargarDatosGenerales(
                session,
                idFarmaceutico,
                model
        );


        return "farmacia/index";
    }

    // =====================================================
// CU-11
// FILTRAR RECETAS DE FARMACIA
// =====================================================

    @GetMapping("/filtrar-recetas")
    public String filtrarRecetas(

            @RequestParam(
                    name = "filtro",
                    defaultValue = "VIGENTES"
            )
            String filtro,

            HttpSession session,
            Model model
    ) {

        Long idFarmaceutico =
                obtenerIdUsuarioSesion(session);

        cargarDatosGenerales(
                session,
                idFarmaceutico,
                model
        );

        String filtroAplicado =
                filtro == null
                        ? "VIGENTES"
                        : filtro.trim().toUpperCase(
                        java.util.Locale.ROOT
                );

        if (!List.of(
                "TODAS",
                "VIGENTES",
                "VENCIDAS",
                "SURTIDAS"
        ).contains(filtroAplicado)) {

            filtroAplicado = "VIGENTES";
        }

        List<RecetaMedica> todas =
                despachoMedicamentoService
                        .listarRecetasSucursal(idFarmaceutico);

        OffsetDateTime ahora = OffsetDateTime.now();

        final String filtroFinal = filtroAplicado;

        List<RecetaMedica> resultado =
                todas.stream()
                        .filter(receta -> {

                            boolean despachable =
                                    esRecetaDespachable(receta, ahora);

                            boolean vencida =
                                    receta.getEstado()
                                            == RecetaMedica.EstadoReceta.PENDIENTE
                                            && receta.getFechaHoraCreacion() != null
                                            && Duration.between(
                                            receta.getFechaHoraCreacion(),
                                            ahora
                                    ).compareTo(
                                            Duration.ofDays(7)
                                    ) > 0;

                            return switch (filtroFinal) {

                                case "VIGENTES" -> despachable;

                                case "VENCIDAS" -> vencida;

                                case "SURTIDAS" ->
                                        receta.getEstado()
                                                == RecetaMedica.EstadoReceta.SURTIDA;

                                default -> true;
                            };
                        })
                        .toList();

        model.addAttribute(
                "recetasFiltradas",
                resultado
        );

        model.addAttribute(
                "filtroSeleccionado",
                filtroAplicado
        );

        model.addAttribute(
                "recetasDespachables",
                obtenerMapaDespachables(resultado)
        );

        return "farmacia/index";
    }


// =====================================================
// CU-11
// COMPROBAR SI LA RECETA PUEDE DESPACHARSE
// =====================================================

    private boolean esRecetaDespachable(
            RecetaMedica receta,
            OffsetDateTime ahora
    ) {

        if (receta == null
                || receta.getEstado()
                != RecetaMedica.EstadoReceta.PENDIENTE
                || receta.getFechaHoraCreacion() == null) {

            return false;
        }

        OffsetDateTime fecha =
                receta.getFechaHoraCreacion();

        if (fecha.isAfter(ahora)) {
            return false;
        }

        return Duration.between(fecha, ahora)
                .compareTo(Duration.ofDays(7)) <= 0;
    }


// =====================================================
// CU-11
// DISPONIBILIDAD DE DESPACHO PARA LA VISTA
// =====================================================

    private Map<Long, Boolean> obtenerMapaDespachables(
            List<RecetaMedica> recetas
    ) {

        Map<Long, Boolean> resultado =
                new HashMap<>();

        OffsetDateTime ahora = OffsetDateTime.now();

        for (RecetaMedica receta : recetas) {

            resultado.put(
                    receta.getIdRecetaMedica(),
                    esRecetaDespachable(receta, ahora)
            );
        }

        return resultado;
    }

    // =====================================================
    // BUSCAR RECETA
    // =====================================================
    //
    // ESTE MISMO ENDPOINT ACEPTA:
    //
    // 4
    //
    // o:
    //
    // RX-20260927-8EE2C224
    //
    // =====================================================

    @GetMapping("/buscar-receta")
    public String buscarReceta(

            @RequestParam("criterioReceta")
            String criterioReceta,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        try {

            // =============================================
            // FARMACÉUTICO DESDE SESIÓN
            // =============================================

            Long idFarmaceutico =
                    obtenerIdUsuarioSesion(
                            session
                    );


            // =============================================
            // VALIDAR CRITERIO
            // =============================================

            if (
                    criterioReceta == null
                            ||
                            criterioReceta.trim().isBlank()
            ) {

                throw new IllegalStateException(
                        "Debe ingresar el ID o número de receta."
                );
            }


            String criterio =
                    criterioReceta.trim();


            // =============================================
            // RECETA ENCONTRADA
            // =============================================

            RecetaMedica receta;


            // =============================================
            // SI SOLO CONTIENE NÚMEROS
            // BUSCAMOS POR ID INTERNO
            // =============================================

            if (
                    criterio.matches(
                            "\\d+"
                    )
            ) {

                Long idReceta;


                try {

                    idReceta =
                            Long.parseLong(
                                    criterio
                            );

                } catch (
                        NumberFormatException ex
                ) {

                    throw new IllegalStateException(
                            "El identificador de la receta no es válido."
                    );
                }


                if (idReceta <= 0) {

                    throw new IllegalStateException(
                            "El identificador de la receta debe ser mayor a cero."
                    );
                }


                receta =
                        despachoMedicamentoService
                                .buscarRecetaParaFarmacia(
                                        idReceta,
                                        idFarmaceutico
                                );

            } else {

                // =========================================
                // SI CONTIENE LETRAS / GUIONES
                // BUSCAMOS POR NÚMERO RX
                // =========================================

                receta =
                        despachoMedicamentoService
                                .buscarRecetaPorNumero(
                                        criterio,
                                        idFarmaceutico
                                );
            }


            // =============================================
            // OBTENER DETALLES
            // =============================================

            List<DetalleRecetaMedica> detalles =
                    despachoMedicamentoService
                            .listarDetallesReceta(
                                    receta.getIdRecetaMedica(),
                                    idFarmaceutico
                            );


            // =============================================
            // INVENTARIO DE LA SUCURSAL
            // =============================================

            List<InventarioFarmacia> inventario =
                    despachoMedicamentoService
                            .listarInventarioSucursal(
                                    idFarmaceutico
                            );


            // =============================================
            // MODELO
            // =============================================

            model.addAttribute(
                    "receta",
                    receta
            );


            model.addAttribute(
                    "detalles",
                    detalles
            );


            model.addAttribute(
                    "inventario",
                    inventario
            );


            cargarDatosSesion(
                    session,
                    model
            );


            return "farmacia/despacho";


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );


            return "redirect:/farmacia";
        }
    }


    // =====================================================
    // BUSCAR RECETA POR ID DE CONSULTA
    // =====================================================

    @GetMapping("/buscar-consulta")
    public String buscarPorConsulta(

            @RequestParam("idConsulta")
            Long idConsulta,

            HttpSession session,

            Model model,

            RedirectAttributes redirectAttributes
    ) {

        try {


            // =============================================
            // VALIDAR CONSULTA
            // =============================================

            if (
                    idConsulta == null
                            ||
                            idConsulta <= 0
            ) {

                throw new IllegalStateException(
                        "Debe ingresar un ID de consulta válido."
                );
            }


            Long idFarmaceutico =
                    obtenerIdUsuarioSesion(
                            session
                    );


            // =============================================
            // BUSCAR RECETAS
            // =============================================

            List<RecetaMedica> recetas =
                    despachoMedicamentoService
                            .buscarRecetasPorConsulta(
                                    idConsulta,
                                    idFarmaceutico
                            );


            if (
                    recetas == null
                            ||
                            recetas.isEmpty()
            ) {

                throw new IllegalStateException(
                        "No se encontraron recetas pendientes "
                                + "y vigentes para la consulta indicada "
                                + "en esta sucursal."
                );
            }


            // =================================================
            // SI SOLO EXISTE UNA RECETA
            // =================================================

            if (recetas.size() == 1
                    && recetas.get(0).getEstado()
                    == RecetaMedica.EstadoReceta.PENDIENTE
                    && recetas.get(0).getFechaHoraCreacion() != null
                    && !recetas.get(0).getFechaHoraCreacion()
                    .isAfter(java.time.OffsetDateTime.now())
                    && !recetas.get(0).getFechaHoraCreacion()
                    .isBefore(
                            java.time.OffsetDateTime.now().minusDays(7)
                    )) {

                RecetaMedica receta =
                        recetas.get(0);


                /*
                 * Redirigimos utilizando el número visible
                 * de receta.
                 */

                return "redirect:/farmacia/buscar-receta?criterioReceta="
                        + receta.getNumeroReceta();
            }


            // =================================================
            // SI EXISTEN VARIAS RECETAS
            // =================================================

            model.addAttribute(
                    "recetasEncontradas",
                    recetas
            );

            model.addAttribute(
                    "recetasDespachables",
                    obtenerMapaDespachables(recetas)
            );


            model.addAttribute(
                    "idConsultaBuscada",
                    idConsulta
            );


            cargarDatosGenerales(
                    session,
                    idFarmaceutico,
                    model
            );


            return "farmacia/index";


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );


            return "redirect:/farmacia";
        }
    }


    // =====================================================
    // CONFIRMAR DESPACHO
    // =====================================================

    @PostMapping("/confirmar")
    public String confirmarDespacho(

            @RequestParam("idReceta")
            Long idReceta,

            @RequestParam("idDetalleReceta")
            List<Long> idsDetalleReceta,

            @RequestParam("idMedicamentoEntregado")
            List<Long> idsMedicamentoEntregado,

            @RequestParam("cantidadEntregada")
            List<Integer> cantidadesEntregadas,

            @RequestParam("adquirido")
            List<Boolean> adquiridos,

            @RequestParam("sustituido")
            List<Boolean> sustituidos,

            @RequestParam("motivoSustitucion")
            List<String> motivosSustitucion,

            @RequestParam(
                    name = "observaciones",
                    required = false
            )
            String observaciones,

            HttpSession session,

            RedirectAttributes redirectAttributes
    ) {

        try {

            // =================================================
            // FARMACÉUTICO DESDE SESIÓN
            // =================================================
            //
            // No aceptamos idFarmaceutico desde HTML.
            //
            // =================================================

            Long idFarmaceutico =
                    obtenerIdUsuarioSesion(
                            session
                    );


            // =================================================
            // CONFIRMAR DESPACHO
            // =================================================

            Despacho despacho =
                    despachoMedicamentoService
                            .confirmarDespacho(

                                    idReceta,

                                    idFarmaceutico,

                                    idsDetalleReceta,

                                    idsMedicamentoEntregado,

                                    cantidadesEntregadas,

                                    adquiridos,

                                    sustituidos,

                                    motivosSustitucion,

                                    observaciones
                            );


            // =================================================
            // MENSAJE
            // =================================================

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Despacho realizado correctamente. "
                            + "Código de despacho: "
                            + despacho.getIdDespacho()
                            + ". Total: Q"
                            + despacho.getTotal()
            );


            return "redirect:/farmacia";


        } catch (
                OptimisticLockingFailureException ex
        ) {

            // =================================================
            // CONFLICTO DE CONCURRENCIA
            // =================================================
            //
            // Puede ocurrir si dos usuarios cargaron el mismo
            // inventario y ambos intentan modificarlo antes de
            // que uno de ellos actualice su información.
            //
            // @Version detecta que el registro cambió.
            //
            // No mostramos detalles técnicos al usuario.
            //
            // =================================================

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El inventario cambió mientras realizabas "
                            + "el despacho. Los datos fueron actualizados "
                            + "por otro proceso. Revise nuevamente "
                            + "el stock antes de confirmar."
            );


            // =================================================
            // VOLVER A CARGAR LA RECETA
            // =================================================
            //
            // Así el farmacéutico recibe los datos actuales
            // del inventario desde PostgreSQL.
            //
            // =================================================

            if (idReceta != null) {

                return "redirect:/farmacia/buscar-receta?criterioReceta="
                        + idReceta;
            }


            return "redirect:/farmacia";


        } catch (
                IllegalArgumentException
                | IllegalStateException ex
        ) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );


            /*
             * Regresamos a la receta para que el usuario
             * pueda corregir el despacho.
             */

            if (idReceta != null) {

                return "redirect:/farmacia/buscar-receta?criterioReceta="
                        + idReceta;
            }


            return "redirect:/farmacia";
        }
    }


    // =====================================================
    // CARGAR DATOS GENERALES DEL PANEL
    // =====================================================

    private void cargarDatosGenerales(

            HttpSession session,

            Long idFarmaceutico,

            Model model
    ) {

        // =================================================
        // DATOS DE SESIÓN PARA MOSTRAR
        // =================================================

        cargarDatosSesion(
                session,
                model
        );


        // =================================================
        // INVENTARIO
        // =================================================

        List<InventarioFarmacia> inventario =
                despachoMedicamentoService
                        .listarInventarioSucursal(
                                idFarmaceutico
                        );


        model.addAttribute(
                "inventario",
                inventario
        );
    }


    // =====================================================
    // CARGAR DATOS DE SESIÓN PARA LA VISTA
    // =====================================================

    private void cargarDatosSesion(

            HttpSession session,

            Model model
    ) {

        model.addAttribute(
                "nombreUsuario",
                session.getAttribute(
                        "nombreCompleto"
                )
        );


        model.addAttribute(
                "nombreSucursal",
                session.getAttribute(
                        "nombreSucursalUsuario"
                )
        );
    }


    // =====================================================
    // OBTENER ID DE USUARIO DE LA SESIÓN
    // =====================================================
    //
    // Centralizamos aquí la lectura para no repetir
    // conversiones inseguras en cada endpoint.
    //
    // =====================================================

    private Long obtenerIdUsuarioSesion(
            HttpSession session
    ) {

        if (session == null) {

            throw new IllegalStateException(
                    "No existe una sesión activa."
            );
        }


        Object idUsuario =
                session.getAttribute(
                        "idUsuario"
                );


        if (!(idUsuario instanceof Number numero)) {

            throw new IllegalStateException(
                    "No se pudo identificar "
                            + "al usuario autenticado."
            );
        }


        Long id =
                numero.longValue();


        if (id <= 0) {

            throw new IllegalStateException(
                    "El identificador del usuario autenticado "
                            + "no es válido."
            );
        }


        return id;
    }
}