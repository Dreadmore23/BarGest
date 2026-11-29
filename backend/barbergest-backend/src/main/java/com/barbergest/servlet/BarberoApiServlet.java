package com.barbergest.servlet;

import com.barbergest.Barbero;
import com.barbergest.BarberoDAO;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DataIntegrityViolationException;

import java.io.IOException;
import java.util.Map;

/**
 * API REST para gestionar los barberos de BarberGest.
 * Permite consultar, registrar, actualizar y eliminar barberos.
 */
@WebServlet("/api/barberos/*")
public class BarberoApiServlet extends HttpServlet {

    private final BarberoDAO barberoDAO = new BarberoDAO();

    private final Gson gson = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .create();

    // GET - Consultar todos los barberos o uno por su ID.
    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (id == null) {

                responderJSON(
                        response, 200,
                        barberoDAO.obtenerBarberos()
                );

            } else {

                Barbero barbero = barberoDAO.buscarBarberoPorId(id);

                if (barbero == null) {

                    responderMensaje(
                            response, 404,
                            "Barbero no encontrado"
                    );

                } else {

                    responderJSON(response, 200, barbero);
                }
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // POST - Registrar un nuevo barbero.
    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            if (obtenerId(request) != null) {

                responderMensaje(
                        response, 400,
                        "El registro no requiere un ID"
                );

                return;
            }

            JsonObject datos = leerJSON(request, response);

            if (datos == null) {
                return;
            }

            String nombre = obtenerCampo(datos, "nombre");
            String telefono = obtenerCampo(datos, "telefono");

            if (!datosValidos(nombre, telefono)) {

                responderMensaje(
                        response, 400,
                        "Nombre o telefono no valido"
                );

                return;
            }

            barberoDAO.registrarBarberoAPI(
                    nombre.trim(),
                    telefono.trim()
            );

            responderMensaje(
                    response, 201,
                    "Barbero registrado correctamente"
            );

        } catch (JsonParseException e) {

            responderMensaje(
                    response, 400,
                    "Formato JSON incorrecto"
            );

        } catch (IllegalArgumentException e) {

            responderMensaje(
                    response, 400,
                    "Solicitud no valida"
            );

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "Conflicto al registrar el barbero"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // PUT - Actualizar los datos de un barbero.
    @Override
    protected void doPut(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (id == null) {

                responderMensaje(
                        response, 400,
                        "Debe indicar el ID del barbero"
                );

                return;
            }

            JsonObject datos = leerJSON(request, response);

            if (datos == null) {
                return;
            }

            String nombre = obtenerCampo(datos, "nombre");
            String telefono = obtenerCampo(datos, "telefono");

            if (!datosValidos(nombre, telefono)) {

                responderMensaje(
                        response, 400,
                        "Nombre o telefono no valido"
                );

                return;
            }

            boolean actualizado = barberoDAO.actualizarBarberoAPI(
                    id,
                    nombre.trim(),
                    telefono.trim()
            );

            if (actualizado) {

                responderMensaje(
                        response, 200,
                        "Barbero actualizado correctamente"
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Barbero no encontrado"
                );
            }

        } catch (JsonParseException e) {

            responderMensaje(
                    response, 400,
                    "Formato JSON incorrecto"
            );

        } catch (IllegalArgumentException e) {

            responderMensaje(
                    response, 400,
                    "Solicitud no valida"
            );

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "Conflicto al actualizar el barbero"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // DELETE - Eliminar un barbero mediante su ID.
    @Override
    protected void doDelete(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (id == null) {

                responderMensaje(
                        response, 400,
                        "Debe indicar el ID del barbero"
                );

                return;
            }

            boolean eliminado = barberoDAO.eliminarBarberoAPI(id);

            if (eliminado) {

                response.setStatus(
                        HttpServletResponse.SC_NO_CONTENT
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Barbero no encontrado"
                );
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(
                    response, 400,
                    "ID no valido"
            );

        } catch (DataIntegrityViolationException e) {

            responderMensaje(
                    response, 409,
                    "No se puede eliminar el barbero por sus relaciones existentes"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // Obtiene el identificador incluido en la URL.
    private Integer obtenerId(HttpServletRequest request) {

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

    // Lee y valida el formato JSON de la peticion.
    private JsonObject leerJSON(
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

            responderMensaje(
                    response, 400,
                    "Datos requeridos"
            );
        }

        return datos;
    }

    // Extrae un campo de texto del JSON.
    private String obtenerCampo(
            JsonObject datos, String campo) {

        JsonElement valor = datos.get(campo);

        if (valor == null || valor.isJsonNull()
                || !valor.isJsonPrimitive()
                || !valor.getAsJsonPrimitive().isString()) {

            return null;
        }

        return valor.getAsString();
    }

    // Valida los datos segun la estructura de la tabla barbero.
    private boolean datosValidos(
            String nombre, String telefono) {

        return nombre != null
                && !nombre.isBlank()
                && nombre.trim().length() <= 100
                && telefono != null
                && !telefono.isBlank()
                && telefono.trim().length() <= 20;
    }

    // Configura el formato de las respuestas.
    private void prepararRespuesta(
            HttpServletResponse response) {

        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.setHeader("Cache-Control", "no-store");
    }

    // Devuelve objetos Java convertidos a JSON.
    private void responderJSON(
            HttpServletResponse response,
            int codigo,
            Object datos) throws IOException {

        response.setStatus(codigo);
        response.getWriter().write(gson.toJson(datos));
    }

    // Devuelve mensajes de resultado en formato JSON.
    private void responderMensaje(
            HttpServletResponse response,
            int codigo,
            String mensaje) throws IOException {

        responderJSON(
                response, codigo,
                Map.of("mensaje", mensaje)
        );
    }

    // Registra errores internos sin exponerlos al usuario.
    private void responderError(
            HttpServletResponse response,
            Exception e) throws IOException {

        log("Error interno en la API de barberos", e);

        responderMensaje(
                response, 500,
                "Error interno del servidor"
        );
    }
}