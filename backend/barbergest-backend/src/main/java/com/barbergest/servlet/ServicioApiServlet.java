package com.barbergest.servlet;

import com.barbergest.Servicio;
import com.barbergest.ServicioDAO;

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
import java.math.BigDecimal;
import java.util.Map;

//API REST para gestionar los servicios de BarberGest. Permite consultar, registrar, actualizar y eliminar servicios.
 
@WebServlet("/api/servicios/*")
public class ServicioApiServlet extends HttpServlet {

    private final ServicioDAO servicioDAO = new ServicioDAO();

    private final Gson gson = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .serializeNulls()
            .create();

    // GET - Consultar todos los servicios o uno por su ID.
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
                        servicioDAO.obtenerServicios()
                );

            } else {

                Servicio servicio = servicioDAO.buscarServicioPorId(id);

                if (servicio == null) {

                    responderMensaje(
                            response, 404,
                            "Servicio no encontrado"
                    );

                } else {

                    responderJSON(response, 200, servicio);
                }
            }

        } catch (IllegalArgumentException e) {

            responderMensaje(response, 400, "ID no valido");

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // POST - Registrar un nuevo servicio.
    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        guardarServicio(request, response, false);
    }

    // PUT - Actualizar un servicio existente.
    @Override
    protected void doPut(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        guardarServicio(request, response, true);
    }

    // Procesa las operaciones de registro y actualizacion.
    private void guardarServicio(
            HttpServletRequest request,
            HttpServletResponse response,
            boolean actualizar) throws IOException {

        prepararRespuesta(response);

        try {

            Integer id = obtenerId(request);

            if (actualizar && id == null) {

                responderMensaje(
                        response, 400,
                        "Debe indicar el ID del servicio"
                );

                return;
            }

            if (!actualizar && id != null) {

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
            String descripcion = obtenerCampo(datos, "descripcion");

            Integer duracion = obtenerEntero(datos, "duracion");
            BigDecimal precio = obtenerDecimal(datos, "precio");

            // Validar el nombre.
            if (nombre == null
                    || nombre.isBlank()
                    || nombre.trim().length() > 100) {

                responderMensaje(
                        response, 400,
                        "Nombre no valido"
                );

                return;
            }

            // Validar la descripcion opcional.
            JsonElement campoDescripcion = datos.get("descripcion");

            if (campoDescripcion != null
                    && !campoDescripcion.isJsonNull()
                    && descripcion == null) {

                responderMensaje(
                        response, 400,
                        "Descripcion no valida"
                );

                return;
            }

            if (descripcion != null && descripcion.length() > 255) {

                responderMensaje(
                        response, 400,
                        "Descripcion no valida"
                );

                return;
            }

            // Validar la duracion del servicio.
            if (duracion == null || duracion <= 0) {

                responderMensaje(
                        response, 400,
                        "Duracion no valida"
                );

                return;
            }

            // Validar el precio segun DECIMAL(10,2).
            if (precio == null
                    || precio.signum() < 0
                    || precio.stripTrailingZeros().scale() > 2
                    || precio.compareTo(
                            new BigDecimal("99999999.99")) > 0) {

                responderMensaje(
                        response, 400,
                        "Precio no valido"
                );

                return;
            }

            if (descripcion != null) {
                descripcion = descripcion.trim();
            }

            // Determinar si se registra o actualiza.
            if (actualizar) {

                boolean actualizado =
                        servicioDAO.actualizarServicioAPI(
                                id,
                                nombre.trim(),
                                descripcion,
                                duracion,
                                precio
                        );

                if (actualizado) {

                    responderMensaje(
                            response, 200,
                            "Servicio actualizado correctamente"
                    );

                } else {

                    responderMensaje(
                            response, 404,
                            "Servicio no encontrado"
                    );
                }

            } else {

                servicioDAO.registrarServicioAPI(
                        nombre.trim(),
                        descripcion,
                        duracion,
                        precio
                );

                responderMensaje(
                        response, 201,
                        "Servicio registrado correctamente"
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
                    "Conflicto al guardar el servicio"
            );

        } catch (RuntimeException e) {

            responderError(response, e);
        }
    }

    // DELETE - Eliminar un servicio mediante su ID.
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
                        "Debe indicar el ID del servicio"
                );

                return;
            }

            boolean eliminado =
                    servicioDAO.eliminarServicioAPI(id);

            if (eliminado) {

                response.setStatus(
                        HttpServletResponse.SC_NO_CONTENT
                );

            } else {

                responderMensaje(
                        response, 404,
                        "Servicio no encontrado"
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
                    "No se puede eliminar el servicio por sus relaciones existentes"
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

    // Extrae un numero entero sin perder informacion.
    private Integer obtenerEntero(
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

    // Extrae un numero decimal para valores monetarios.
    private BigDecimal obtenerDecimal(
            JsonObject datos, String campo) {

        JsonElement valor = datos.get(campo);

        if (valor == null || valor.isJsonNull()
                || !valor.isJsonPrimitive()
                || !valor.getAsJsonPrimitive().isNumber()) {

            return null;
        }

        try {

            return valor.getAsBigDecimal();

        } catch (NumberFormatException e) {

            return null;
        }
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

        log("Error interno en la API de servicios", e);

        responderMensaje(
                response, 500,
                "Error interno del servidor"
        );
    }
}