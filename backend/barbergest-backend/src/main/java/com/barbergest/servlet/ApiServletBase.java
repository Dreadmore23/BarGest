package com.barbergest.servlet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.Strictness;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/** Funciones comunes para los controladores REST de BarberGest. */
public abstract class ApiServletBase extends HttpServlet {

    protected final Gson gson;

    protected ApiServletBase() {
        this(new GsonBuilder().setStrictness(Strictness.STRICT).create());
    }

    protected ApiServletBase(Gson gson) {
        this.gson = gson;
    }

    // Obtiene y valida el identificador de la ruta.
    protected Integer obtenerId(HttpServletRequest request) {

        String ruta = request.getPathInfo();

        if (ruta == null || "/".equals(ruta)) {
            return null;
        }

        if (!ruta.matches("/[0-9]+")) {
            throw new IllegalArgumentException("Ruta no valida");
        }

        int id = Integer.parseInt(ruta.substring(1));

        if (id <= 0) {
            throw new IllegalArgumentException("ID no valido");
        }

        return id;
    }

    // Comprueba el tipo de contenido y lee JSON estricto.
    protected JsonObject leerJSON(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        String tipoContenido = request.getContentType();

        if (tipoContenido == null
                || !tipoContenido.split(";")[0].trim()
                        .equalsIgnoreCase("application/json")) {

            responderMensaje(
                    response, 415,
                    "Se requiere formato JSON"
            );

            return null;
        }

        request.setCharacterEncoding("UTF-8");

        JsonObject datos = gson.fromJson(
                request.getReader(),
                JsonObject.class
        );

        if (datos == null) {

            responderMensaje(response, 400, "Datos requeridos");
        }

        return datos;
    }

    // Extrae un campo de texto sin convertir otros tipos.
    protected String obtenerCampo(
            JsonObject datos, String campo) {

        JsonElement valor = datos.get(campo);

        if (valor == null || valor.isJsonNull()
                || !valor.isJsonPrimitive()
                || !valor.getAsJsonPrimitive().isString()) {

            return null;
        }

        return valor.getAsString();
    }

    // Configura las respuestas JSON en UTF-8.
    protected void prepararRespuesta(
            HttpServletResponse response) {

        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setHeader("Cache-Control", "no-store");
    }

    // Escribe el objeto y el estado HTTP.
    protected void responderJSON(
            HttpServletResponse response,
            int codigo,
            Object datos) throws IOException {

        response.setStatus(codigo);
        response.getWriter().write(gson.toJson(datos));
    }

    // Escribe un mensaje JSON.
    protected void responderMensaje(
            HttpServletResponse response,
            int codigo,
            String mensaje) throws IOException {

        responderJSON(
                response, codigo,
                Map.of("mensaje", mensaje)
        );
    }

    // Registra errores internos sin exponer detalles.
    protected void responderError(
            HttpServletResponse response,
            Exception e) throws IOException {

        log("Error interno en " + getClass().getSimpleName(), e);

        responderMensaje(
                response, 500,
                "Error interno del servidor"
        );
    }

    // Valida nombre y telefono de clientes y barberos.
    protected boolean datosValidos(
            String nombre, String telefono) {

        return nombre != null
                && !nombre.isBlank()
                && nombre.trim().length() <= 100
                && telefono != null
                && !telefono.isBlank()
                && telefono.trim().length() <= 20;
    }

    // Extrae un entero exacto del JSON.
    protected Integer obtenerEntero(
            JsonObject datos, String campo) {

        JsonElement valor = datos.get(campo);

        if (valor == null || valor.isJsonNull()
                || !valor.isJsonPrimitive()
                || !valor.getAsJsonPrimitive().isNumber()) {

            return null;
        }

        try {

            return valor.getAsBigDecimal().intValueExact();

        } catch (ArithmeticException | NumberFormatException e) {

            return null;
        }
    }
}
