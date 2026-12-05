// Espera a que todo el contenido HTML esté disponible.
document.addEventListener("DOMContentLoaded", function () {

    // =====================================================
    // ELEMENTOS DEL MODAL
    // =====================================================

    const modal =
        document.getElementById("modalVerificarDpi");

    const botonAbrirEncabezado =
        document.getElementById("abrirModalDpi");

    const botonAbrirInicio =
        document.getElementById("abrirModalDpiInicio");

    const botonCerrar =
        document.getElementById("cerrarModalDpi");

    const botonCancelar =
        document.getElementById("cancelarVerificacionDpi");

    // =====================================================
    // ELEMENTOS DEL FORMULARIO
    // =====================================================

    const formulario =
        document.getElementById("formularioVerificacionDpi");

    const campoDpi =
        document.getElementById("dpi");

    const contadorDpi =
        document.getElementById("contadorDpi");

    const mensajeError =
        document.getElementById("mensajeErrorDpi");

    const indicadorVerificando =
        document.getElementById("indicadorVerificando");

    const botonVerificar =
        document.getElementById("botonVerificarDpi");

    const mensajeResultado =
        document.getElementById("mensajeResultadoDpi");

    /*
     * Guarda temporalmente la redirección para poder
     * cancelarla si el modal se cierra.
     */
    let temporizadorRedireccion = null;

    // Verifica que los elementos principales existan.
    if (
        !modal ||
        !formulario ||
        !campoDpi ||
        !contadorDpi ||
        !mensajeError ||
        !indicadorVerificando ||
        !botonVerificar ||
        !mensajeResultado
    ) {

        console.error(
            "No se encontraron todos los elementos necesarios del modal."
        );

        return;
    }

    // =====================================================
    // ABRIR MODAL
    // =====================================================

    function abrirModal() {

        limpiarFormulario();

        modal.classList.add("activo");
        modal.setAttribute("aria-hidden", "false");

        // Evita desplazar el contenido que queda detrás.
        document.body.style.overflow = "hidden";

        // Coloca el cursor en el campo después de abrirlo.
        window.setTimeout(function () {
            campoDpi.focus();
        }, 100);
    }

    // =====================================================
    // CERRAR MODAL
    // =====================================================

    function cerrarModal() {

        modal.classList.remove("activo");
        modal.setAttribute("aria-hidden", "true");

        document.body.style.overflow = "";

        limpiarFormulario();
    }

    // =====================================================
    // LIMPIAR FORMULARIO
    // =====================================================

    function limpiarFormulario() {

        /*
         * Detiene una redirección pendiente si el usuario
         * cerró el modal antes de que terminara.
         */
        if (temporizadorRedireccion !== null) {

            window.clearTimeout(
                temporizadorRedireccion
            );

            temporizadorRedireccion = null;
        }

        formulario.reset();

        contadorDpi.textContent =
            "0/13 dígitos";

        mensajeError.textContent =
            "";

        mensajeResultado.textContent =
            "";

        mensajeResultado.hidden =
            true;

        indicadorVerificando.hidden =
            true;

        campoDpi.classList.remove(
            "campo-invalido"
        );

        campoDpi.disabled =
            false;

        botonVerificar.disabled =
            false;

        botonVerificar.textContent =
            "Verificar DPI";
    }

    // =====================================================
    // EVENTOS PARA ABRIR
    // =====================================================

    if (botonAbrirEncabezado) {

        botonAbrirEncabezado.addEventListener(
            "click",
            abrirModal
        );
    }

    if (botonAbrirInicio) {

        botonAbrirInicio.addEventListener(
            "click",
            abrirModal
        );
    }

    // =====================================================
    // EVENTOS PARA CERRAR
    // =====================================================

    if (botonCerrar) {

        botonCerrar.addEventListener(
            "click",
            cerrarModal
        );
    }

    if (botonCancelar) {

        botonCancelar.addEventListener(
            "click",
            cerrarModal
        );
    }

    // Cierra únicamente al hacer clic sobre el fondo oscuro.
    modal.addEventListener(
        "click",
        function (evento) {

            if (evento.target === modal) {
                cerrarModal();
            }
        }
    );

    // Permite cerrar con la tecla Escape.
    document.addEventListener(
        "keydown",
        function (evento) {

            const modalEstaAbierto =
                modal.classList.contains(
                    "activo"
                );

            if (
                evento.key === "Escape" &&
                modalEstaAbierto
            ) {
                cerrarModal();
            }
        }
    );

    // =====================================================
    // VALIDACIÓN DEL DPI EN TIEMPO REAL
    // =====================================================

    campoDpi.addEventListener(
        "input",
        function () {

            // Elimina letras, espacios y símbolos.
            campoDpi.value =
                campoDpi.value.replace(
                    /\D/g,
                    ""
                );

            // Impide ingresar más de 13 números.
            campoDpi.value =
                campoDpi.value.slice(
                    0,
                    13
                );

            const cantidadDigitos =
                campoDpi.value.length;

            contadorDpi.textContent =
                cantidadDigitos
                + "/13 dígitos";

            /*
             * Limpia los mensajes mientras el usuario
             * modifica el DPI.
             */
            mensajeError.textContent =
                "";

            mensajeResultado.textContent =
                "";

            mensajeResultado.hidden =
                true;

            campoDpi.classList.remove(
                "campo-invalido"
            );
        }
    );

    // =====================================================
    // ENVÍO DEL FORMULARIO
    // =====================================================

    formulario.addEventListener(
        "submit",
        async function (evento) {

            // Evita que la página se recargue.
            evento.preventDefault();

            const dpi =
                campoDpi.value.trim();

            mensajeError.textContent =
                "";

            mensajeResultado.textContent =
                "";

            mensajeResultado.hidden =
                true;

            campoDpi.classList.remove(
                "campo-invalido"
            );

            // Campo vacío.
            if (dpi === "") {

                mostrarError(
                    "El número de DPI es obligatorio."
                );

                return;
            }

            // Debe tener exactamente 13 números.
            if (!/^\d{13}$/.test(dpi)) {

                mostrarError(
                    "El DPI debe contener exactamente 13 dígitos."
                );

                return;
            }

            iniciarVerificacion();

            try {

                /*
                 * Prepara los datos con el mismo formato
                 * utilizado por un formulario HTML.
                 */
                const datosFormulario =
                    new URLSearchParams();

                datosFormulario.append(
                    "dpi",
                    dpi
                );

                /*
                 * Realiza la petición al controlador:
                 *
                 * POST /verificar-dpi
                 */
                const respuesta =
                    await fetch(
                        "/verificar-dpi",
                        {
                            method: "POST",

                            headers: {
                                "Content-Type":
                                    "application/x-www-form-urlencoded;charset=UTF-8",

                                "Accept":
                                    "application/json"
                            },

                            body:
                                datosFormulario.toString()
                        }
                    );

                /*
                 * Convierte la respuesta del controlador
                 * en un objeto JavaScript.
                 */
                const datos =
                    await respuesta.json();

                if (!respuesta.ok) {

                    throw new Error(
                        datos.mensaje
                        || "No fue posible verificar el DPI."
                    );
                }

                if (!datos.exito) {

                    throw new Error(
                        datos.mensaje
                        || "No fue posible verificar el DPI."
                    );
                }

                finalizarVerificacion();

                mensajeResultado.textContent =
                    datos.mensaje;

                mensajeResultado.hidden =
                    false;

                /*
                 * Espera un momento para que el usuario
                 * pueda leer el resultado y luego redirige.
                 */
                if (datos.destino) {

                    temporizadorRedireccion =
                        window.setTimeout(
                            function () {

                                window.location.href =
                                    datos.destino;
                            },
                            900
                        );
                }

            } catch (error) {

                finalizarVerificacion();

                mostrarError(
                    error.message
                    || "Ocurrió un error al verificar el DPI."
                );

                console.error(
                    "Error verificando DPI:",
                    error
                );
            }
        }
    );

    // =====================================================
    // FUNCIONES AUXILIARES
    // =====================================================

    function mostrarError(mensaje) {

        mensajeError.textContent =
            mensaje;

        mensajeResultado.textContent =
            "";

        mensajeResultado.hidden =
            true;

        campoDpi.classList.add(
            "campo-invalido"
        );

        campoDpi.focus();
    }

    function iniciarVerificacion() {

        indicadorVerificando.hidden =
            false;

        botonVerificar.disabled =
            true;

        botonVerificar.textContent =
            "Verificando...";

        campoDpi.disabled =
            true;
    }

    function finalizarVerificacion() {

        indicadorVerificando.hidden =
            true;

        botonVerificar.disabled =
            false;

        botonVerificar.textContent =
            "Verificar DPI";

        campoDpi.disabled =
            false;
    }
});